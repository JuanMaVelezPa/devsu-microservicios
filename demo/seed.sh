#!/bin/sh
# Loads sample data through the public APIs, so it also goes through the outbox, Kafka and the metrics.
# Safe to run again: it looks for each item first and creates only what is missing.
# All names and numbers are fictional.
set -eu

CUSTOMER_API_URL=${CUSTOMER_API_URL:-http://localhost:18110}
ACCOUNT_API_URL=${ACCOUNT_API_URL:-http://localhost:18111}
# Pause between groups of new data. Longer than the Prometheus scrape interval,
# so the counters grow across several scrapes and the dashboard shows activity.
PAUSE_SECONDS=${PAUSE_SECONDS:-16}
SYNC_TIMEOUT_SECONDS=${SYNC_TIMEOUT_SECONDS:-60}

FROM=2026-11-01
TO=2026-11-30

created=0
STATUS=
BODY=

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

# request METHOD URL [JSON]: sets STATUS and BODY
request() {
  if [ $# -eq 3 ]; then
    response=$(curl -sS --max-time 15 -w '\n%{http_code}' -X "$1" "$2" \
      -H 'Content-Type: application/json' -d "$3") || fail "$1 $2: no response"
  else
    response=$(curl -sS --max-time 15 -w '\n%{http_code}' -X "$1" "$2") || fail "$1 $2: no response"
  fi
  STATUS=$(printf '%s\n' "$response" | tail -n 1)
  BODY=$(printf '%s\n' "$response" | sed '$d')
}

# expect STATUS WHAT: stops unless the last request returned that status
expect() {
  [ "$STATUS" = "$1" ] || fail "$2: expected $1, got $STATUS: $BODY"
}

json() {
  printf '%s' "$BODY" | jq -r "$@"
}

# find_item URL FIELD VALUE: sets ITEM to the matching item of a paginated list, or to nothing
find_item() {
  page=0
  ITEM=
  while :; do
    request GET "$1?page=$page&size=100"
    expect 200 "List $1"
    ITEM=$(json -c --arg field "$2" --arg value "$3" '.data.content[] | select(.[$field] == $value)')
    if [ -n "$ITEM" ] || [ "$(json '.data.last')" = true ]; then
      return
    fi
    page=$((page + 1))
  done
}

item() {
  printf '%s' "$ITEM" | jq -r "$1"
}

customer_json() {
  jq -nc --arg identification "$1" --arg name "$2" --arg gender "$3" --argjson age "$4" \
    --arg phone "$5" --arg address "$6" \
    '{identification: $identification, name: $name, gender: $gender, age: $age, phone: $phone,
      address: $address, password: "demo-password", active: true}'
}

# customer IDENTIFICATION NAME GENDER AGE PHONE ADDRESS: sets CUSTOMER_ID
customer() {
  find_item "$CUSTOMER_API_URL/api/customers" identification "$1"
  if [ -n "$ITEM" ]; then
    CUSTOMER_ID=$(item .id)
    return
  fi
  [ "$created" -eq 0 ] || sleep "$PAUSE_SECONDS"
  request POST "$CUSTOMER_API_URL/api/customers" "$(customer_json "$@")"
  expect 201 "Create customer $1"
  CUSTOMER_ID=$(json .data.id)
  created=$((created + 1))
  echo "Customer $2"
}

# change_address, with the arguments of customer: updates the address if it is different
change_address() {
  find_item "$CUSTOMER_API_URL/api/customers" identification "$1"
  [ "$(item .address)" != "$6" ] || return 0
  request PUT "$CUSTOMER_API_URL/api/customers/$(item .id)" "$(customer_json "$@")"
  expect 200 "Update customer $1"
  created=$((created + 1))
  echo "  New address for $2"
}

# account NUMBER TYPE INITIAL_BALANCE: for the current CUSTOMER_ID
account() {
  find_item "$ACCOUNT_API_URL/api/accounts" accountNumber "$1"
  [ -z "$ITEM" ] || return 0
  body=$(jq -nc --argjson customerId "$CUSTOMER_ID" --arg number "$1" --arg type "$2" --argjson balance "$3" \
    '{customerId: $customerId, accountNumber: $number, accountType: $type, initialBalance: $balance}')
  waited=0
  while :; do
    request POST "$ACCOUNT_API_URL/api/accounts" "$body"
    # A new customer reaches account-service through Kafka a few seconds later
    [ "$(json '.error.code // empty')" = CUSTOMER_NOT_FOUND ] || break
    [ "$waited" -lt "$SYNC_TIMEOUT_SECONDS" ] || fail "Customer $CUSTOMER_ID did not reach account-service"
    sleep 1
    waited=$((waited + 1))
  done
  expect 201 "Create account $1"
  created=$((created + 1))
  echo "  Account $1 ($2)"
}

# transaction ACCOUNT_NUMBER DATE AMOUNT: the date identifies it within the account
transaction() {
  request GET "$ACCOUNT_API_URL/api/reports?customerId=$CUSTOMER_ID&from=$FROM&to=$TO"
  expect 200 "Report of customer $CUSTOMER_ID"
  found=$(json --arg number "$1" --arg date "$2" \
    '[.data.accounts[] | select(.accountNumber == $number) | .transactions[] | select(.date == $date)] | length')
  [ "$found" -eq 0 ] || return 0
  request POST "$ACCOUNT_API_URL/api/transactions" "$(transaction_json "$@")"
  expect 201 "Transaction of $3 on account $1"
  created=$((created + 1))
  echo "    $2  $3"
}

transaction_json() {
  jq -nc --arg number "$1" --arg date "$2" --argjson amount "$3" \
    '{accountNumber: $number, date: $date, amount: $amount}'
}

# overdraw ACCOUNT_NUMBER: a withdrawal that is always rejected, so it stores nothing
overdraw() {
  request POST "$ACCOUNT_API_URL/api/transactions" "$(transaction_json "$1" "${TO}T12:00:00" -9000000)"
  expect 422 "Overdraw account $1"
}

# deactivate_account NUMBER
deactivate_account() {
  find_item "$ACCOUNT_API_URL/api/accounts" accountNumber "$1"
  [ "$(item .status)" = ACTIVE ] || return 0
  request PUT "$ACCOUNT_API_URL/api/accounts/$(item .id)" \
    "$(printf '%s' "$ITEM" | jq -c '{accountType, status: "INACTIVE"}')"
  expect 200 "Deactivate account $1"
  created=$((created + 1))
  echo "  Account $1 is now INACTIVE"
}

# deactivate_customer IDENTIFICATION
deactivate_customer() {
  find_item "$CUSTOMER_API_URL/api/customers" identification "$1"
  [ "$(item .active)" = true ] || return 0
  request DELETE "$CUSTOMER_API_URL/api/customers/$(item .id)"
  expect 200 "Deactivate customer $1"
  created=$((created + 1))
  echo "  Customer $(item .name) is now inactive"
}

customer DEMO-0001 "Nora Whitfield" F 34 555-0101 "12 Harbor Street"
account 9001000001 SAVINGS 1500
transaction 9001000001 2026-11-02T09:15:00 2400.00
transaction 9001000001 2026-11-05T18:40:00 -320.50
overdraw 9001000001
account 9001000002 CHECKING 300
transaction 9001000002 2026-11-06T08:05:00 150.00
transaction 9001000002 2026-11-09T13:20:00 -89.99

customer DEMO-0002 "Tomas Ferreira" M 41 555-0102 "48 Mill Road"
account 9001000003 CHECKING 5000
transaction 9001000003 2026-11-03T10:00:00 -1250.00
transaction 9001000003 2026-11-10T16:30:00 780.25
overdraw 9001000003
change_address DEMO-0002 "Tomas Ferreira" M 41 555-0102 "7 Orchard Lane"

customer DEMO-0003 "Amara Lindqvist" F 28 555-0103 "210 Station Avenue"
account 9001000004 SAVINGS 0
transaction 9001000004 2026-11-04T11:45:00 600.00
transaction 9001000004 2026-11-12T19:10:00 -45.75
overdraw 9001000004
account 9001000005 CHECKING 80
transaction 9001000005 2026-11-13T09:00:00 -80.00
deactivate_account 9001000005

customer DEMO-0004 "Victor Okonjo" M 55 555-0104 "3 Lakeside Court"
account 9001000006 SAVINGS 950
transaction 9001000006 2026-11-07T14:25:00 -200.00
transaction 9001000006 2026-11-16T10:50:00 125.00
overdraw 9001000006
deactivate_customer DEMO-0004

if [ "$created" -eq 0 ]; then
  echo "The sample data was already loaded. Nothing to add."
else
  echo "Sample data loaded: $created changes."
fi
