# SPEC 01 — Rename to event-bank and get the repo ready to publish

> **Status:** Implemented
> **Depends on:** none
> **Date:** 2026-12-28
> **Objective:** Turn `<company>-microservicios` into `event-bank`, an English, up-to-date and correct banking microservices repo that is ready to present as a portfolio project.

## Why this spec exists

The owner wants this to be the next project on `jotaeme.dev`. `jotaeme-dev` already lists it in `src/content/code.json` as `<company>-microservicios` with status `soon`.

The work is split in three specs, in this order:

1. **This spec:** the repo.
2. **A later spec in this repo:** the public demo on the server.
3. **A later spec in `jotaeme-dev`:** the card on `/code`.

### Baseline, checked on 2026-12-28 in a throwaway copy

What works:

- `clean verify` passes: 37 tests, 0 failures, 42 s.
- The Compose stack starts and is healthy. Swagger UI, `/v3/api-docs` and the three Prometheus targets respond.
- A new customer reaches `account-service` through Kafka in about 2 s.

Bugs reproduced on the running stack:

| # | Test | Result today |
| - | ---- | ------------ |
| B1 | 200 deposits of 10 to one account, 20 at a time | All return 201, but the balance is 190 instead of 2000 |
| B2 | A deposit to an `INACTIVA` account | Accepted with 201 |
| B3 | A report for a name that two customers share | 500 `INTERNAL_ERROR` |
| B4 | An account number longer than 20 characters | 409 `CUENTA_DUPLICADA`, which is false |
| B5 | A request to a URL that does not exist | 500 `INTERNAL_ERROR` |

Problems found by reading the repo:

- The name of the company behind the technical test appears in 156 files, and the README presents a technical test.
- The README shows the personal email and the retired LinkedIn URL `/juanmavelezdev`.
- There is no license, CI, screenshot or architecture picture.
- `mvnw` is not executable, and `documentation/queries-verificacion-async.sql` is linked but does not exist.
- The API tests run on H2, not PostgreSQL.
- `application` imports `infrastructure.observability.BusinessMetrics` and Spring Data types, so the Clean Architecture claim does not hold.
- The Kafka consumer has no error handler or dead-letter topic of its own.
- Spring Boot is 4.0.6 (latest: 4.2.1). springdoc is 2.8.9 (latest: 3.3.1).
- Compose publishes every port on all interfaces.

## Scope

**In:**

- **Rename and translation.** Everything becomes English: code, API paths and fields, error codes and messages, tables, events, metrics, logs, Postman and docs. The map is in "Data model".
- **Upgrades.** Spring Boot, springdoc, `logstash-logback-encoder` and the Compose images move to their latest stable versions.
- **Bug fixes.** B1 to B5, each with a test that fails before the fix.
- **Technical base.**
  - Flyway owns the schema of each service and replaces `BaseDatos.sql`.
  - Testcontainers (PostgreSQL) replaces H2.
  - The Kafka consumer gets retries and a dead-letter topic.
  - `application` stops depending on `infrastructure` and Spring Data.
- **Sample data.** A one-shot Compose container, in the profile `demo`, that calls the public APIs.
- **CI.** One GitHub Actions workflow and its README badge.
- **Presentation.** New README, `docs/`, Mermaid diagrams, screenshots, MIT `LICENSE` and `CLAUDE.md`.
- **GitHub.** Pull request, repo rename, description, website and topics.

**Out of scope (for future specs):**

- The public demo: `edge` network, hostname, access rules, data reset. The API has no authentication, so it must not be published as it is.
- The card in `jotaeme-dev`, and the port block in `jotaeme-ingress/REGISTRY.md`.
- Authentication and authorization.
- A web frontend.
- Outbox ordering after a failed send. Today the publisher moves on to the next event, so a newer event of the same customer can arrive first.
- Running more than one instance of the outbox publisher.
- Splitting JPA entities from the domain model.
- Alerting, tracing, and transfers between accounts.
- Rewriting the git history, and renaming the local folder.

## Data model

There is no data to migrate. Existing local volumes are discarded.

### Names

| Today | New |
| ----- | --- |
| Repo and Maven artifact `<company>-microservicios` / `<company>` | `event-bank` |
| `groupId` `com.<company>`; packages `com.<company>.client`, `com.<company>.account` | `dev.jotaeme.eventbank`; `dev.jotaeme.eventbank.customer`, `dev.jotaeme.eventbank.account` |
| Module `client-service` | `customer-service` |
| `<Company>Properties`, config prefix `<company>.*` | `EventBankProperties`, `eventbank.*` |
| Database and user `<company>_db` / `<company>` | `eventbank` / `eventbank` |
| Schema `client` | `customer` |
| Topic `<company>.client.events` | `eventbank.customer.events` |
| Containers `<company>-*` | `event-bank-*`, with Compose project `name: event-bank` |
| Metrics `<company>.*` | `eventbank.*` |
| `postman/<Company>*.json` | `docs/postman/event-bank.*.json` |
| Dashboard `<company>-negocio.json` | `event-bank.json` |

### Domain and tables

| Today | New |
| ----- | --- |
| `Persona`, `Cliente` (`client.persona`, `client.cliente`) | `Person`, `Customer` (`customer.person`, `customer.customer`) |
| `ClienteReferencia` (`account.cliente_referencia`) | `CustomerReference` (`account.customer_reference`) |
| `Cuenta` (`account.cuenta`) | `Account` (`account.account`) |
| `Movimiento` (`account.movimiento`) | `Transaction` (`account.transaction`) |
| `AHORROS`, `CORRIENTE` | `SAVINGS`, `CHECKING` |
| `ACTIVA`, `INACTIVA` | `ACTIVE`, `INACTIVE` |
| `DEPOSITO`, `RETIRO` | `DEPOSIT`, `WITHDRAWAL` |
| `ClienteCreado`, `ClienteActualizado`, `ClienteEliminado` | `CustomerCreated`, `CustomerUpdated`, `CustomerDeleted` |

`outbox_event` and `processed_event` keep their names.

### API

| Today | New |
| ----- | --- |
| `/api/clientes` | `/api/customers` |
| `/api/cuentas` | `/api/accounts` |
| `/api/movimientos` | `/api/transactions` |
| `/api/reportes?fechaDesde=&fechaHasta=&cliente=` | `/api/reports?customerId=&from=&to=` |

```ts
type Customer = { id; name; identification; address; phone; gender; age; active };  // the request also takes password
type Account = { id; customerId; accountNumber; accountType; balance; status };     // create takes initialBalance
type Transaction = { id; accountId; accountNumber; date; type; amount; balanceAfter };
type Report = {
  customerId; customerName; from; to;
  accounts: { accountNumber; currentBalance; transactions: { date; amount; balanceAfter }[] }[];
};
type CustomerEvent = { id; name; identification; active };  // CustomerDeleted carries only { id }
```

The `ApiResponse` envelope, `PageResponse`, `X-Correlation-Id` and the Kafka headers do not change.

### Error codes

| Today | New | HTTP |
| ----- | --- | ---- |
| `CLIENTE_NOT_FOUND`, `CUENTA_NOT_FOUND`, `MOVIMIENTO_NOT_FOUND` | `CUSTOMER_NOT_FOUND`, `ACCOUNT_NOT_FOUND`, `TRANSACTION_NOT_FOUND` | 404 |
| `CLIENTE_DUPLICADO`, `CUENTA_DUPLICADA` | `CUSTOMER_DUPLICATE`, `ACCOUNT_DUPLICATE` | 409 |
| `SALDO_NO_DISPONIBLE` | `INSUFFICIENT_FUNDS` | 422 |
| `CLIENTE_INACTIVO` | `CUSTOMER_INACTIVE` | 422 |
| (none) | `ACCOUNT_INACTIVE` | 422 |
| (none) | `NOT_FOUND`, `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE` | 404, 405, 415 |
| `VALIDATION_ERROR`, `INTERNAL_ERROR` | unchanged | 400, 500 |

### Behavior rules

- **B1:** every write to an account first reads its row with a pessimistic lock (`SELECT ... FOR UPDATE`). This covers transactions and `PUT /api/accounts/{id}`, which also saves the balance.
- **B2:** deposits and withdrawals are rejected when the account is `INACTIVE`, or when its customer is inactive in `customer_reference`.
- **B3:** the report finds the customer by `customerId`. Names may repeat.
- **B4:** request fields are validated against the column sizes, including amounts (`DECIMAL(12,2)`). Only a unique-constraint violation returns a `*_DUPLICATE` code.
- **B5:** an unknown URL returns 404 `NOT_FOUND`, and an unsupported method returns 405 `METHOD_NOT_ALLOWED`. An unsupported content type returns 415 `UNSUPPORTED_MEDIA_TYPE`. A malformed body, or a missing or invalid parameter, returns 400 `VALIDATION_ERROR`. `INTERNAL_ERROR` is only for unexpected failures.
- **Kafka:** a failed event is retried 3 times with exponential backoff (1 s, 2 s, 4 s), then goes to `eventbank.customer.events.dlt`. An event with a missing header, an unknown type or an invalid payload goes there without retries.

### Flyway

Each service has `src/main/resources/db/migration/V1__init_schema.sql`, and manages only its own schema with its own history table. Hibernate stays on `ddl-auto: validate`.

### Host ports

All on `127.0.0.1`, in the next free block of the server registry (18110–18119).

| Port | Service |
| ---- | ------- |
| 18110 | `customer-service` |
| 18111 | `account-service` |
| 18112 | Grafana |
| 18113 | Prometheus |
| 18114 | PostgreSQL |
| 18115 | Kafka |

### Files

```text
event-bank/
├── .github/workflows/ci.yml     NEW
├── CLAUDE.md, LICENSE           NEW
├── README.md                    REWRITTEN
├── customer-service/            RENAMED from client-service/
├── account-service/
├── demo/seed.sh                 NEW: sample data through the APIs
├── docs/                        REPLACES documentation/
│   ├── README.md                index
│   ├── architecture.md          diagrams, decisions, data model, limits
│   ├── getting-started.md       Docker, local run, tests, sample data
│   ├── images/                  Swagger and Grafana screenshots
│   └── postman/                 MOVED from postman/
├── infra/                       Prometheus and Grafana
├── specs/
└── docker-compose.yml
```

Deleted: `BaseDatos.sql`, `documentation/`, `gradle/`, and `PlatformTestController` from the main sources of both services. Its tests move to a test-only controller.

## Implementation plan

Everything goes in one branch and one pull request, with at least one commit per step. `./mvnw clean verify` passes after each step. Renames are mechanical, so steps 3 and 4 are large on purpose.

**Phase A — Update**

1. Make `mvnw` executable and delete `gradle/`. Run the tests and the stack as the baseline.
2. Upgrade Spring Boot to the latest 4.x, springdoc to 3.x, `logstash-logback-encoder` and the Compose images. Read the release notes first.

**Phase B — Rename, with no behavior change**

3. Rename Maven coordinates, packages, the `customer-service` module, config prefix, database, topic, metrics, containers, dashboard and `.vscode/`.
4. Translate the domain, tables, API, events, error codes, messages, logs, comments and tests, one service at a time. The event contract changes in both services in the same commit.
5. Bind Compose to the new ports on `127.0.0.1`.

**Phase C — Technical base**

6. Add Flyway to both services and delete `BaseDatos.sql`.
7. Replace H2 with a shared Testcontainers PostgreSQL.
8. Add a metrics port and framework-free pagination types to `application`. Add a test that fails if `application` or `domain` imports `infrastructure`, `api` or Spring Data.
9. Add the retries and the dead-letter topic, with an integration test.

**Phase D — Bugs**

10. B1: concurrency test, then the lock.
11. B2: tests, then the two rejections.
12. B3: report by `customerId`, with a test for two customers of the same name.
13. B4 and B5: field validation, the narrower duplicate handling and the client errors that return 500 today, with tests.

**Phase E — Presentation**

14. Add `demo/seed.sh` and its container with `profiles: [demo]`. Use fictional names. Running it twice does not fail or duplicate data.
15. Add the CI workflow: `./mvnw -B clean verify` on pull requests and on `main`.
16. Write `docs/`, rescuing what is still true from `documentation/`, and update the Postman collection. Delete `documentation/`.
17. Take the screenshots with the sample data loaded.
18. Write the README, `LICENSE` (`Copyright (c) 2026 Juan Manuel Vélez Parra`) and `CLAUDE.md`.

**Phase F — GitHub**

19. After the owner confirms, push the branch and open the pull request. The owner merges it.
20. After the merge and a second confirmation, run:

```bash
gh repo rename event-bank --repo JuanMaVelezPa/<company>-microservicios
git remote set-url origin https://github.com/JuanMaVelezPa/event-bank.git
gh repo edit JuanMaVelezPa/event-bank \
  --description "Event-driven banking microservices: Spring Boot 4 (Java 25), Kafka with a transactional outbox, PostgreSQL, Prometheus and Grafana." \
  --homepage "https://jotaeme.dev" \
  --remove-topic <company> --add-topic transactional-outbox --add-topic event-driven --add-topic testcontainers
```

### README content, in order

1. Name, one-sentence description and CI badge.
2. Highlights. Each one names something the code does and a test covers.
3. Architecture diagram (Mermaid) and screenshots.
4. Tech stack.
5. Quick start, with the sample data command.
6. Known limits: no authentication, single publisher instance, outbox ordering.
7. Documentation links.
8. One line on the origin: it started as a technical test, with no company name.
9. Author: "Juan Manuel Vélez Parra — Java Backend Engineer", with links to `jotaeme.dev`, `linkedin.com/in/juanmavelezpa` and GitHub. No email.
10. MIT license.

## Acceptance criteria

**Rename and language**

- [x] `git grep -i` with the old company name prints nothing.
- [x] No tracked path contains the old company name, `client-service`, `cliente`, `cuenta` or `movimiento`.
- [x] Code, API, tables, messages, docs and Postman have no Spanish text. Proper names are the exception.
- [x] `git grep -n "juanmavelezpa@gmail.com"` and `git grep -n "juanmavelezdev"` print nothing outside `specs/`.

**Build and technical base**

- [x] `./mvnw clean verify` passes from a fresh clone, with Docker running and no `chmod`.
- [x] The parent is the latest stable Spring Boot 4.x at implementation time, 4.2.1 or newer.
- [x] H2 is not in any `pom.xml`, and the API tests run on PostgreSQL.
- [x] On an empty volume, Flyway creates both schemas, and each one has its own history table.
- [x] The architecture test fails when a class in `application` imports `infrastructure`.
- [x] A malformed customer event ends in `eventbank.customer.events.dlt`, and the next valid event is processed.

**Bugs**

- [x] 200 concurrent deposits of 10 on an account with balance 0 leave a balance of 2000 and 200 transactions.
- [x] A deposit and a withdrawal on an `INACTIVE` account return 422 `ACCOUNT_INACTIVE`, and the balance does not change.
- [x] After `DELETE /api/customers/{id}` is synced, a deposit to that customer's account returns 422 `CUSTOMER_INACTIVE`.
- [x] With two customers of the same name, the report for each `customerId` returns 200 with only that customer's accounts.
- [x] A 30-character account number returns 400 `VALIDATION_ERROR`. A repeated one returns 409 `ACCOUNT_DUPLICATE`.
- [x] An unknown URL returns 404 `NOT_FOUND`, and `DELETE /api/accounts/{id}` returns 405 `METHOD_NOT_ALLOWED`. Malformed JSON and a missing report parameter return 400 `VALIDATION_ERROR`.

**Stack and sample data**

- [x] `cp .env.example .env && docker compose up -d --build` ends with both services healthy.
- [x] Every published port is bound to `127.0.0.1`.
- [x] `docker compose --profile demo up -d` loads the sample data. A second run exits with code 0 and adds nothing.
- [x] With the sample data loaded, every panel of the Grafana dashboard for customers, accounts, transactions and the outbox shows data.
- [x] The Postman collection runs without failed tests against the stack.

**Presentation and GitHub**

- [x] The README has the ten parts, in order, and every relative link in `README.md` and `docs/` opens an existing file.
- [x] The Mermaid diagrams render on GitHub.
- [x] CI passes on the pull request.
- [x] `https://github.com/JuanMaVelezPa/event-bank` opens, the old URL redirects to it, and GitHub detects the MIT license.
- [x] The repo has the new description, website and topics, without the topic of the old company name.

## Decisions

**Taken by the owner on 2026-12-28**

- **Yes:** three specs, with the repo first. **No:** repo, demo and site in one spec.
- **Yes:** the name `event-bank`. **No:** `corebank-events`, which promises a core banking system. **No:** `bank-ledger`, which suggests double-entry accounting.
- **Yes:** everything in English, including the API and the tables. **No:** English docs over a Spanish domain, which leaves the repo mixed.
- **Yes:** `customer-service`. "Client" can be read as an HTTP client.
- **Yes:** bugs, technical base and presentation in this one spec, by phases. The recommendation was two specs.
- **Yes:** keep the git history and remove the brand. The history shows the work by phases. **No:** a new history with a force push.
- **Yes:** the report by `customerId`. **No:** by identification, which puts personal data in URLs and logs. **No:** by name with several results.
- **Yes:** reject transactions for an inactive account and for an inactive customer.
- **Yes:** sample data through the APIs, so it goes through the outbox, Kafka and the metrics. **No:** direct SQL.
- **Yes:** CI, Flyway, screenshots and diagrams.
- **Yes:** Claude runs the GitHub steps, with a confirmation before each one. The owner merges.

- **Yes:** B5, found during step 4 and added to step 13.
- **Yes:** publish latency histogram buckets, found during step 14. Without them the latency panel in Grafana is empty.
- **Yes:** remove the company name from this spec too, before the pull request. `<company>` marks where it was.
- **Yes:** accept the delay between deactivating a customer and rejecting its transactions, and explain it in `docs/architecture.md` with the alternatives: a shorter outbox interval, a synchronous call, a two-step deactivation or a later correction. Deactivating the account itself has no delay.

**Defaults set in this spec, to check in review**

- Pessimistic lock instead of optimistic with retries. Transactions on one account must run in order anyway, and the caller never sees a conflict error.
- 3 retries, and malformed events straight to the dead-letter topic. Retrying them cannot help.
- Keep the `ApiResponse` envelope instead of Problem Details. It works, and the change adds no value here.
- Keep JPA annotations on the domain classes, and say so in `docs/architecture.md`.
- Package `dev.jotaeme.eventbank`, MIT license, author block and ports follow Branch Hub and the `jotaeme-ingress` conventions.

## Risks

| Risk | Mitigation |
| ---- | ---------- |
| One pull request is large and hard to review | One commit per step, with renames apart from behavior changes. |
| Spring Boot 4.2 or springdoc 3 changes behavior | The upgrade is step 2, checked alone against the baseline. |
| A wrong event rename breaks the sync without a compile error | Both services change in one commit, and the running stack is checked after step 4. |
| Old local volumes fail with the new schema | `docs/getting-started.md` says to run `docker compose down -v`, which deletes local data. |
| The old commits still name the company in a public repo | Accepted with the decision to keep the history. |
| The CI badge points to `event-bank` before the rename | It shows as broken only between steps 18 and 20. |

## What is **not** in this spec

- The public demo and authentication.
- The card on `jotaeme.dev/code`.
- A web frontend, transfers, alerting and tracing.
- Outbox ordering and more than one publisher.
- A rewritten git history.

Each one, if it lands, goes in its own spec.
