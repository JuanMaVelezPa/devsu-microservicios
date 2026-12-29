# Architecture

Event Bank has two services. `customer-service` owns the customers. `account-service` owns the accounts,
the transactions and the reports. They never call each other: customer changes travel as Kafka events.

- [Overview](#overview)
- [How a customer reaches account-service](#how-a-customer-reaches-account-service)
- [Layers](#layers)
- [API](#api)
- [Data model](#data-model)
- [Observability](#observability)
- [Decisions](#decisions)
- [Known limits](#known-limits)

## Overview

```mermaid
flowchart LR
  client([API client])

  subgraph cs[customer-service]
    capi[Customers API]
    pub[Outbox publisher]
  end

  subgraph as[account-service]
    aapi[Accounts, transactions<br/>and reports API]
    con[Event consumer]
  end

  subgraph pg[PostgreSQL]
    cdb[(schema customer)]
    adb[(schema account)]
  end

  topic[[eventbank.customer.events]]
  dlt[[eventbank.customer.events.dlt]]

  client --> capi
  client --> aapi
  capi --> cdb
  cdb --> pub
  pub --> topic
  topic --> con
  con --> adb
  con -. failed events .-> dlt
  aapi --> adb
```

Prometheus reads the metrics of both services, and Grafana shows them.

## How a customer reaches account-service

```mermaid
sequenceDiagram
  actor C as API client
  participant CS as customer-service
  participant DB1 as schema customer
  participant K as Kafka
  participant AS as account-service
  participant DB2 as schema account

  C->>CS: POST /api/customers
  rect rgba(128, 128, 128, 0.15)
    Note over CS,DB1: One database transaction
    CS->>DB1: Insert the customer
    CS->>DB1: Insert the event in outbox_event
  end
  CS-->>C: 201 Created
  loop Every 3 seconds
    CS->>DB1: Read the pending events
    CS->>K: Publish each one
    CS->>DB1: Set published_at
  end
  K->>AS: CustomerCreated
  rect rgba(128, 128, 128, 0.15)
    Note over AS,DB2: One database transaction
    AS->>DB2: Skip the event if it is in processed_event
    AS->>DB2: Insert or update customer_reference
    AS->>DB2: Insert the event in processed_event
  end
```

**Nothing is lost if Kafka is down.** The customer and its event are saved together. An event that could not be sent
keeps `published_at` empty, and the publisher tries again in its next run.

**An event can arrive twice, but it counts once.** If the publisher stops between sending an event and marking it,
it sends it again. The consumer stores the ID of each processed event and ignores repeated ones.

**A bad event does not block the topic.** The consumer retries a failed event 3 times, after 1, 2 and 4 seconds,
and then moves it to `eventbank.customer.events.dlt`. An event with a missing header, an unknown type
or an invalid payload goes there at once, because a retry cannot fix it.

### Events

| Type | Sent after | Payload |
| ---- | ---------- | ------- |
| `CustomerCreated` | `POST /api/customers` | `id`, `name`, `identification`, `active` |
| `CustomerUpdated` | `PUT /api/customers/{id}` | `id`, `name`, `identification`, `active` |
| `CustomerDeleted` | `DELETE /api/customers/{id}` | `id` |

The message key is the customer ID. The headers are `eventId`, `eventType` and `correlationId`.
The password is never in an event.

## Layers

Both services have the same four packages:

```mermaid
flowchart LR
  api[api<br/>controllers, DTOs, errors] --> application[application<br/>use cases, ports]
  infrastructure[infrastructure<br/>JPA, Kafka, metrics] --> application
  application --> domain[domain<br/>entities, exceptions]
  api --> domain
  infrastructure --> domain
```

`application` declares the ports it needs, such as repositories and metrics, and `infrastructure` implements them.
An ArchUnit test in each service fails if `application` or `domain` imports `infrastructure`, `api` or Spring Data.

The core is not free of frameworks: the domain classes carry JPA annotations, and the use cases carry
Spring's `@Service` and `@Transactional`. See [Decisions](#decisions).

## API

| Service | Endpoints |
| ------- | --------- |
| customer-service | `POST`, `GET`, `PUT` and `DELETE` on `/api/customers` |
| account-service | `POST`, `GET` and `PUT` on `/api/accounts` |
| account-service | `POST` and `GET` on `/api/transactions` |
| account-service | `GET /api/reports?customerId=&from=&to=` |

Swagger UI has the fields of each request and response. These rules apply to all of them:

- Every response has the same envelope: `success`, `data`, `error` and `correlationId`.
- Lists take `page` (from 0) and `size` (20 by default, 100 at most).
- A positive `amount` is a deposit, and a negative one is a withdrawal.
- `DELETE` on a customer only deactivates it. Its data stays.
- Transactions cannot be changed or deleted.

### Error codes

| HTTP | Code | When |
| ---- | ---- | ---- |
| 400 | `VALIDATION_ERROR` | A field, a parameter or the body is invalid or missing |
| 404 | `CUSTOMER_NOT_FOUND`, `ACCOUNT_NOT_FOUND`, `TRANSACTION_NOT_FOUND` | The item does not exist, or the customer is not synced yet |
| 404 | `NOT_FOUND` | The URL does not exist |
| 405 | `METHOD_NOT_ALLOWED` | The URL does not support the method |
| 409 | `CUSTOMER_DUPLICATE`, `ACCOUNT_DUPLICATE` | The identification or the account number is taken |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | The body is not JSON |
| 422 | `INSUFFICIENT_FUNDS` | The withdrawal is larger than the balance |
| 422 | `ACCOUNT_INACTIVE`, `CUSTOMER_INACTIVE` | The account or its customer is inactive |
| 500 | `INTERNAL_ERROR` | Unexpected failure. The log has the detail |

## Data model

One PostgreSQL database with one schema per service. No foreign key crosses from one schema to the other.

```mermaid
erDiagram
  person ||--o| customer : "same id"
  customer ||..o{ outbox_event : "aggregate_id"

  person {
    bigint id PK
    varchar name
    varchar identification UK
    varchar gender
    int age
    varchar address
    varchar phone
  }
  customer {
    bigint id PK, FK
    varchar password "BCrypt hash"
    boolean active
  }
  outbox_event {
    uuid id PK
    varchar event_type
    bigint aggregate_id
    jsonb payload
    uuid correlation_id
    timestamp published_at "null while pending"
  }
```

```mermaid
erDiagram
  customer_reference ||--o{ account : has
  account ||--o{ transaction : records

  customer_reference {
    bigint id PK "ID from customer-service"
    varchar name
    varchar identification UK
    boolean active
    timestamp synced_at
  }
  account {
    bigint id PK
    bigint customer_id FK
    varchar account_number UK
    varchar account_type "SAVINGS or CHECKING"
    decimal balance "never below 0"
    varchar status "ACTIVE or INACTIVE"
  }
  transaction {
    bigint id PK
    bigint account_id FK
    timestamp date
    varchar type "DEPOSIT or WITHDRAWAL"
    decimal amount "never 0"
    decimal balance_after
  }
  processed_event {
    uuid event_id PK
    timestamp processed_at
  }
```

Flyway creates each schema from `src/main/resources/db/migration` of its service, with a separate history table.
Hibernate only checks that the entities match (`ddl-auto: validate`).
The database also enforces the main rules: unique numbers, valid types and no negative balance.

## Observability

- **Metrics.** Both services count business operations under `eventbank_*`: customers, outbox events, accounts,
  transactions, rejections, reports and Kafka events. A counter appears after its first operation.
- **Dashboard.** Compose loads the Grafana dashboard from `infra/grafana`.
- **Tracing one request.** The `X-Correlation-Id` header is accepted or generated, and returned in the response.
  It is in every log line and, when it is a UUID, it follows the event through Kafka to `account-service`.
- **Logs.** Readable text in the console, and JSON in `logs/` inside each service.

## Decisions

**Kafka events instead of a REST call between services.** `account-service` keeps a small copy of each customer
in `customer_reference`. It can create accounts, move money and build reports while `customer-service` is down.
The cost is a delay of a few seconds, explained below.

**Transactional outbox.** Saving the customer and publishing directly to Kafka could fail halfway,
and leave one without the other. With the outbox, one database transaction covers both.

**Pessimistic lock on the account.** Each transaction reads the account with `SELECT ... FOR UPDATE`.
Without it, two simultaneous deposits could read the same balance, and one would be lost.
Transactions on one account must run in order anyway, and the caller never has to handle a conflict.
Different accounts do not wait for each other.

**A delay when a customer is deactivated.** `account-service` rejects the transactions of a customer only after
the event arrives, usually within a few seconds. Until then it still accepts them. Deactivating the *account*
has no delay, because the account is in the same service. The alternatives were:

| Alternative | Why not |
| ----------- | ------- |
| A shorter outbox interval | Makes the delay shorter but does not remove it. It is a setting, so it is still available |
| A synchronous call on each transaction | Ties every transaction to the availability of `customer-service` |
| Deactivation in two steps, confirmed by `account-service` | Exact, but adds states and messages that this project does not need |
| Correct the late transactions afterwards | Useful in a real bank, but it needs its own process and rules |

**One database, two schemas.** Simpler to run than two PostgreSQL servers. Each service uses only its schema,
so moving one to its own server is a configuration change.

**JPA annotations on the domain classes.** Separate entities and mappers would repeat every field for little gain
at this size. The architecture test protects the boundary that matters here: the core does not depend on adapters.

**Reports by customer ID.** Names can repeat, and an identification in the URL would put personal data in the logs.

**An envelope instead of Problem Details (RFC 9457).** The envelope gives the same shape to success and error.
Problem Details would be the choice for a new public API.

## Known limits

- **No authentication.** Anyone who reaches the ports can use the API. The customer password is stored as a hash,
  but nothing uses it to log in. Do not publish the services as they are.
- **One outbox publisher.** Two instances of `customer-service` would publish the same events twice.
  The consumer ignores the repeated ones, but the work is wasted. It needs a lock or a leader first.
- **Order after a failed send.** The publisher moves on to the next event when one fails. A newer event of the same customer
  can then arrive first, and the older one overwrites it later.
- **Nothing reads the dead-letter topic.** The events there need a manual review.
- **Backdated transactions.** A request can set the `date`. Reports sort by it, but `balanceAfter` is the balance
  when the transaction was registered.
- **No alerts.** Grafana shows the metrics, but nothing notifies when they look wrong.
