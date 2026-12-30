# Event Bank

Event-driven banking microservices for customers, accounts, transactions and statements, built with Spring Boot and Kafka.

[![CI](https://github.com/JuanMaVelezPa/event-bank/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/JuanMaVelezPa/event-bank/actions/workflows/ci.yml?query=branch%3Amain)
[![CodeQL](https://github.com/JuanMaVelezPa/event-bank/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/JuanMaVelezPa/event-bank/actions/workflows/codeql.yml?query=branch%3Amain)
[![Latest release](https://img.shields.io/github/v/release/JuanMaVelezPa/event-bank)](https://github.com/JuanMaVelezPa/event-bank/releases/latest)

## Highlights

- **No lost updates.** Simultaneous transactions on one account wait for each other. A test sends 200 deposits, 20 at a time, and checks that every one counts.
- **Transactional outbox.** A customer change and its event are saved in the same database transaction, so one never exists without the other.
- **Each event counts once.** The consumer recognizes an event that arrives twice and ignores it.
- **Retries and a dead-letter topic.** A failed event is retried 3 times. A malformed one is set aside at once, and the next events continue.
- **Clear errors.** Every error has a stable code and the right HTTP status, from `INSUFFICIENT_FUNDS` to an unknown URL.
- **Layers checked by a test.** The build fails if the business code imports the API, the infrastructure or Spring Data.
- **Tests on real PostgreSQL.** Testcontainers starts it, and Flyway creates the same schema as in the running stack.

## Architecture

The services never call each other. `account-service` keeps its own copy of the customers, updated through Kafka.

```mermaid
flowchart LR
  client([API client]) --> cs[customer-service]
  client --> as[account-service]
  cs --> cdb[(customers<br/>and outbox)]
  cs -- customer events --> kafka[[Kafka]]
  kafka --> as
  as --> adb[(accounts and<br/>transactions)]
  as -. failed events .-> dlt[[Dead-letter topic]]
```

[Architecture](docs/architecture.md) explains the event flow, the data model and the reasons behind each decision.

**Grafana dashboard with the sample data**

![Grafana dashboard with customer, outbox, account, transaction, rejection and report metrics](docs/images/grafana-dashboard.png)

<details>
<summary><b>Swagger UI of both services</b></summary>

![Swagger UI of customer-service](docs/images/swagger-customer-service.png)

![Swagger UI of account-service](docs/images/swagger-account-service.png)

</details>

## Tech stack

| Area | Technology |
| ---- | ---------- |
| Language and framework | Java 25, Spring Boot 4 |
| Data | PostgreSQL 19, Spring Data JPA, Flyway |
| Messaging | Apache Kafka 4 |
| API | REST, OpenAPI with Swagger UI |
| Observability | Micrometer, Prometheus, Grafana, JSON logs with a correlation ID |
| Tests | JUnit 5, Mockito, Testcontainers, ArchUnit |
| Build and run | Maven, Docker Compose, GitHub Actions |

## Quick start

You need Docker with the Compose plugin.

```bash
git clone https://github.com/JuanMaVelezPa/event-bank.git
cd event-bank
cp .env.example .env
docker compose up -d --build

# Optional: load the sample data, in about a minute
docker compose --profile demo up -d
```

| Service | URL |
| ------- | --- |
| Customers API | <http://localhost:18110/swagger-ui.html> |
| Accounts API | <http://localhost:18111/swagger-ui.html> |
| Grafana (`admin` / `admin`) | <http://localhost:18112> |

To run the tests, you need Java 25 and Docker running:

```bash
./mvnw clean verify
```

## Known limits

- **No authentication.** Run it only on your machine. Compose publishes every port on `127.0.0.1`.
- **One outbox publisher.** Several instances of `customer-service` would publish the same events more than once.
- **Outbox order.** After a failed send, a newer event of the same customer can arrive before the older one.

[Architecture](docs/architecture.md#known-limits) has the details and the other limits.

## Documentation

- [Getting started](docs/getting-started.md): Docker, Maven, tests, sample data and Postman
- [Architecture](docs/architecture.md): diagrams, API rules, data model, decisions and limits
- [Maintenance](docs/maintenance.md): monthly review of versions and alerts
- [Changelog](CHANGELOG.md): what each release brings

## Origin

This project started as a technical test, and I later reworked it into a portfolio project.

## Author

**Juan Manuel Vélez Parra — Java Backend Engineer**

[jotaeme.dev](https://jotaeme.dev) · [LinkedIn](https://www.linkedin.com/in/juanmavelezpa) · [GitHub](https://github.com/JuanMaVelezPa)

## License

[MIT](LICENSE)
