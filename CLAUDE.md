# Event Bank

Two Spring Boot services in one Maven repo: `customer-service` and `account-service`.
Read `docs/architecture.md` before changing events, locking or error codes.

## Commands

```bash
./mvnw clean verify                                      # all tests; needs Docker running
./mvnw -pl account-service test -Dtest=AccountApiTest    # one test class
docker compose up -d --build                             # full stack, ports 18110-18115
docker compose --profile demo up -d                      # sample data; safe to repeat
```

## Rules

- Everything is in English: code, API, tables, messages, commits and docs.
- The services never call each other over REST, and there is no shared module.
- The event contract exists in both services. Change both in the same commit.
  A mismatch does not break the build, so check it on the running stack.
- `application` and `domain` must not import `infrastructure`, `api` or Spring Data.
  Add a port in `application/port` instead. `ArchitectureTest` checks it.
- Every write to an account first reads it with a `...ForUpdate` method of `AccountRepositoryPort`.
- Flyway owns the schemas. Add a new `V<n>__*.sql` file, and do not edit one that is already merged.
- Domain errors extend `ResourceNotFoundException` (404) or `DomainException` (422).
  `GlobalExceptionHandler` maps them, and `docs/architecture.md` lists the codes.
- Never log or publish a customer password.
- Compose ports stay on `127.0.0.1`, because the API has no authentication.

## CI

- `.github/workflows/ci.yml` runs `verify`, `config` and `e2e` on every pull request and push to `main`.
  The ruleset `Protect main` requires those three names: renaming a job means updating the ruleset.
- Do not add path filters. A required check that is skipped blocks the merge forever.
- Runners stay pinned to `ubuntu-26.04`, never `ubuntu-latest`.
- Workflows use no repository secret, no `pull_request_target` and no self-hosted runner.
- A `vX.Y.Z` tag publishes a release. The steps are in `docs/getting-started.md`.

## When you change

- An endpoint or an error code: update the OpenAPI annotations, `docs/postman/` and `docs/architecture.md`.
- A metric name: update the Grafana dashboard in `infra/grafana/`.
- Something a user notices: add it under `## Unreleased` in `CHANGELOG.md`.
- A setting: update `.env.example` and `docs/getting-started.md`.

Specs are in `specs/`. They record decisions, so do not rewrite an implemented one.
