# Changelog

All notable changes to Event Bank. Each version here has a tag and a GitHub Release with the same notes.

## Unreleased

## v1.0.0

**First release.** Two Spring Boot services for a small bank. They share customer data only through Kafka events.

- **`customer-service`:** create, read, update and deactivate customers. Passwords are stored as BCrypt hashes, and are never in an event.
- **`account-service`:** accounts, deposits, withdrawals and a statement per customer and period. Simultaneous transactions on one account wait for each other, so no update is lost.
- **Events:** a transactional outbox publishes each customer change. The consumer ignores repeated events, retries a failed one 3 times and then moves it to a dead-letter topic.
- **Errors:** every error has a stable code and the right HTTP status.
- **Observability:** Prometheus metrics, a Grafana dashboard and JSON logs with a correlation ID.
- **Sample data:** `docker compose --profile demo up -d` loads fictional customers, accounts and transactions through the public APIs.
- **CI:** each change runs the tests, validates the configuration, and checks both services and their events on the running stack. CodeQL analyzes the Java code.
- **Stack:** Java 25, Spring Boot 4.2, PostgreSQL 19, Kafka 4.4, Prometheus 3.13 LTS and Grafana 13.4.

**Run it only on your machine:** the API has no authentication. See the [known limits](https://github.com/JuanMaVelezPa/event-bank/blob/v1.0.0/docs/architecture.md#known-limits).

[Getting started](https://github.com/JuanMaVelezPa/event-bank/blob/v1.0.0/docs/getting-started.md) explains how to run it.
