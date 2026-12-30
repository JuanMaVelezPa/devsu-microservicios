# SPEC 02 — Continuous integration aligned with Branch Hub

> **Status:** Implemented
> **Depends on:** SPEC 01
> **Date:** 2026-12-30
> **Objective:** Bring the CI of `event-bank` to the level of `branch-hub`, so that every change is checked on the running stack and every version tag publishes a release.

## Why this spec exists

SPEC 01 added one job, `verify`, which runs `./mvnw -B clean verify`. After that, `branch-hub` got a more complete pipeline (its SPEC 06 and SPEC 07). This spec brings the parts that apply here.

The largest gap is the event contract. It exists in both services, and a mismatch does not break the build. Today nothing in CI detects it.

State on 2026-12-30:

| Piece | `branch-hub` | `event-bank` |
| ----- | ------------ | ------------ |
| Runner | `ubuntu-26.04` | `ubuntu-latest` |
| Compose and Prometheus validation | Job `config` | None |
| Test on the running stack | Job `e2e` | None |
| CodeQL | Yes | No |
| Test reports when a job fails | Uploaded | No |
| Releases and changelog | Yes | No tags, no `CHANGELOG.md` |
| Dependabot alerts | On | Off |
| Ruleset of `main` | Four checks, admin bypass | Only `verify`, no bypass |

Checked in a throwaway clone on the same day:

- `docker compose config` needs a `.env` file, because the services use `env_file: .env`. With a copy of `.env.example` it passes.
- `promtool` accepts `infra/prometheus/prometheus.yml`, on 3.17.0 and on 3.13.7.
- `./mvnw -B clean verify` passes with Maven 3.10.3 and wrapper 3.4.0.
- Prometheus 3.13.7 starts on a new volume that 3.17.0 wrote for a few seconds.

## Scope

**In:**

- **`CI` workflow** (`.github/workflows/ci.yml`) with three jobs:
  - `verify`: the current job, which also uploads the test reports when it fails.
  - `config`: validates the Compose file, with and without the `demo` profile, and the Prometheus configuration.
  - `e2e`: builds and starts the stack, runs the Postman collection with Newman, and loads the sample data twice.
- **`CodeQL` workflow** (`.github/workflows/codeql.yml`) for `java-kotlin`, on pull requests, on pushes to `main` and once a week.
- **`Release` workflow** (`.github/workflows/release.yml`): a pushed `vX.Y.Z` tag creates a GitHub Release with that section of `CHANGELOG.md`.
- **First release, `v1.0.0`**, with a new `CHANGELOG.md` and the Maven version `1.0.0`.
- **Version upgrades**, listed in "Data model".
- **Maintenance:** Dependabot alerts, and a monthly checklist in `docs/maintenance.md`.
- **Ruleset `Protect main`:** requires `verify`, `config` and `e2e`, and allows the admin bypass.
- **Docs:** `README.md` (badges), `docs/README.md`, `docs/getting-started.md` and `CLAUDE.md`.

**Out of scope (for future specs):**

- Publishing images and automatic deployment.
- Dependabot or Renovate pull requests.
- Coverage, formatting and lint checks.
- A vulnerability check that blocks a pull request. `branch-hub` has one only for npm.
- Validating the Grafana dashboard, and checking the Prometheus targets on the running stack.
- New requests in the Postman collection, and changes to the services or to the event contract.
- Changes to `branch-hub`.

## Data model

This feature introduces no application data, no migration and no API change. It adds the following configuration.

### Files

| Path | Change |
| ---- | ------ |
| `.github/workflows/ci.yml` | Jobs `verify`, `config` and `e2e` |
| `.github/workflows/codeql.yml` | New. Job `analyze` |
| `.github/workflows/release.yml` | New. Job `release` |
| `.github/scripts/changelog-section.sh` | New. Copied from `branch-hub` |
| `CHANGELOG.md` | New. An empty `## Unreleased` on top, then `## v1.0.0` |
| `docs/maintenance.md` | New |
| `pom.xml`, `customer-service/pom.xml`, `account-service/pom.xml` | `0.1.0-SNAPSHOT` → `1.0.0` |
| `.mvn/wrapper/maven-wrapper.properties`, `mvnw`, `mvnw.cmd` | Maven and wrapper upgrade |
| `docker-compose.yml` | Prometheus and Alpine tags |
| `README.md`, `docs/README.md`, `docs/getting-started.md`, `CLAUDE.md` | Badges, what CI runs, how to publish a release |

### Workflow conventions

- `ci.yml` keeps its triggers, `permissions: contents: read` and `concurrency` block. `codeql.yml` uses the same `concurrency` shape, with its own group.
- Every job runs on `ubuntu-26.04`, never on `ubuntu-latest`.
- No path filters. A required check that is skipped leaves the pull request waiting forever.
- `timeout-minutes` is 15 for `verify`, `config` and `release`, and 30 for `e2e` and `analyze`.
- Actions use their major tag: `actions/checkout@v7`, `actions/setup-java@v6`, `actions/upload-artifact@v7` and `github/codeql-action@v4`.
- Only `release` gets `contents: write`, and only `analyze` gets `security-events: write`.
- No workflow uses a repository secret, `pull_request_target` or a self-hosted runner.

### Job `config`

1. Copy `.env.example` to `.env`.
2. Run `docker compose config --quiet`, then the same with `--profile demo`.
3. Read the Prometheus image from `docker compose config --format json`, and run its `promtool check config`. The version is then written in one place only.

### Job `e2e`

1. Copy `.env.example` to `.env`.
2. Run `docker compose up -d --build --wait customer-service account-service`. Compose also starts `postgres` and `kafka`. Prometheus and Grafana are not needed.
3. Run the Postman collection with the image `postman/newman:6.1.3-alpine` and `--network host`. The committed environment file already points to `localhost:18110` and `localhost:18111`.
4. Run the `demo-seed` service twice with `docker compose run --rm`, and with `PAUSE_SECONDS=0`. The second run must print `The sample data was already loaded. Nothing to add.`
5. If a step fails, print `docker compose logs --no-color`.

The collection covers the event contract. It waits until `account-service` accepts a customer created in `customer-service`, and until it rejects a deposit of a deactivated one.

### Versions

| Piece | Today | New |
| ----- | ----- | --- |
| Maven | 3.9.11 | 3.10.3 |
| Maven wrapper | 3.3.4 | 3.4.0 |
| Alpine (`demo-seed`) | 3.23 | 3.25 |
| Prometheus | 3.17.0, supported until 2027-01-22 | 3.13.7 LTS, supported until 2027-07-31 |
| Newman | `alpine`, a moving tag | `6.1.3-alpine` |

These were already on the latest stable version on 2026-12-30, so they do not change: Spring Boot 4.2.1, springdoc 3.3.1, `logstash-logback-encoder` 9.0, ArchUnit 1.5.1, PostgreSQL 19.0, Kafka 4.4.0 and Grafana 13.4.1. Java stays on 25, the LTS.

### Ruleset `Protect main`

| Setting | Today | New |
| ------- | ----- | --- |
| Required checks | `verify` | `verify`, `config`, `e2e` |
| Bypass | Nobody | Repository admin role, always |

The other settings do not change: pull request with 0 approvals, no force push and no deletion.

## Implementation plan

Everything goes in one branch, `spec-02-continuous-integration`, and one pull request, with at least one commit per step. Steps marked *(owner confirms)* change GitHub, and Claude runs them only after a confirmation. The owner merges.

1. **Versions.** Apply the "Versions" table, with one commit for Maven and one for the images. Regenerate `mvnw` and `mvnw.cmd` with the wrapper plugin, and keep `mvnw` executable. Check: `./mvnw -B clean verify` passes.
2. **Job `verify`.** Move it to `ubuntu-26.04`. When it fails, upload `*/target/surefire-reports/` as `test-reports`. Keep the job name.
3. **Job `config`.** Add it as described above. Check: run its commands in a clean clone.
4. **Job `e2e`.** Add it as described above. Update the Newman tag in `docs/getting-started.md` in the same commit.
5. **CodeQL.** Add `codeql.yml` with `build-mode: none` and a weekly `schedule`.
6. **Release workflow.** Add `changelog-section.sh` and `release.yml`. The job fails if the tagged commit is not on `main`, or if the changelog has no section for the tag.
7. **Maintenance.** Write `docs/maintenance.md`, adapted from `branch-hub`: Dependabot alerts, Maven and its dependencies, images, actions, runner and support end dates. Link it from `docs/README.md`.
8. **Version 1.0.0 and docs.** Set the Maven version, write the `## v1.0.0` section, and add the CodeQL and release badges. Document the pipeline and the release steps in `docs/getting-started.md`, and the CI rules in `CLAUDE.md`. Check: `changelog-section.sh v1.0.0` prints the section, and `v9.9.9` fails.
9. *(owner confirms)* **Pull request.** Push the branch and open it. All the checks pass. Then push two temporary commits, one at a time, and drop them afterwards:
   - A failing test. `verify` fails and uploads the reports.
   - An event type renamed only in `customer-service`. `e2e` fails.
10. **Merge** *(owner)*, with every check green.
11. *(owner confirms)* **GitHub settings.** Update the ruleset `Protect main` (id `30830646`), and turn on the alerts with `gh api -X PUT repos/JuanMaVelezPa/event-bank/vulnerability-alerts`. Leave automated security fixes off.
12. *(owner confirms)* **Publish `v1.0.0`.** Tag the merge commit and push the tag.

**Rollback:** restore the ruleset to `verify` only, then revert the pull request. The behavior of the services does not change in any step.

## Acceptance criteria

**CI**

- [x] A pull request to `main` and a push to `main` run `verify`, `config` and `e2e`, and the three pass.
- [x] Every job of the three workflows runs on `ubuntu-26.04`.
- [x] A failing test makes `verify` fail, and the run has the artifact `test-reports`.
- [x] `config` runs `promtool` from the image tag in `docker-compose.yml`, with no version written in the workflow.
- [x] `e2e` runs the whole Postman collection with 0 failed tests.
- [x] An event type renamed in only one service makes `e2e` fail.
- [x] In `e2e`, the second run of `demo-seed` exits with code 0 and adds nothing.
- [x] A failed `e2e` run has the Compose logs in its output.
- [x] CodeQL reports results for `java-kotlin` in the Security tab.
- [x] The workflows use no repository secret, no `pull_request_target` and no self-hosted runner.

**Versions and maintenance**

- [x] `./mvnw -v` prints Maven 3.10.3, and `./mvnw clean verify` passes from a fresh clone with no `chmod`.
- [x] `docker-compose.yml` uses `prom/prometheus:v3.13.7`, and the three Prometheus targets are up on the running stack.
- [x] `docs/maintenance.md` exists, `docs/README.md` links to it, and each of its commands runs without errors.
- [x] `gh api repos/JuanMaVelezPa/event-bank/vulnerability-alerts` returns 204, and Dependabot opens no pull request.

**Release and ruleset**

- [x] The three `pom.xml` files have the version `1.0.0`.
- [x] `changelog-section.sh` exits with an error for a version that has no section.
- [x] The tag `v1.0.0` creates a GitHub Release whose notes equal the `## v1.0.0` section of `CHANGELOG.md`.
- [x] `README.md` shows the CI, CodeQL and release badges, and each one links to its page.
- [x] The ruleset requires `verify`, `config` and `e2e`, and lists the admin role as bypass.

## Decisions

**Taken by the owner on 2026-12-30**

- **Yes:** Newman plus the sample data twice in `e2e`. **No:** only Newman, which leaves `demo/seed.sh` untested. **No:** no `e2e`, which leaves the event contract unchecked.
- **Yes:** releases from a tag, starting at `v1.0.0`. SPEC 01 left the project ready to publish. **No:** `v0.1.0`, which says that it is not stable yet.
- **Yes:** the new checks are required, with the admin bypass, as in `branch-hub`. A GitHub Actions outage must not block an urgent fix. **No:** keeping the rule without exceptions.
- **Yes:** Dependabot alerts and `docs/maintenance.md`.
- **Yes:** version upgrades in this spec. In `branch-hub` they were a separate spec, but here only a few pieces are behind.

**Defaults set in this spec, to check in review**

- **Prometheus goes back from 3.17 to the 3.13 LTS.** 3.17 loses support in three weeks, and `branch-hub` already follows the LTS. The alternative is to stay on 3.17 and upgrade about every six weeks.
- **The job name `verify` stays**, instead of `backend`. It is a required check today, and this repo has no frontend to tell it apart from.
- **`config` and `e2e` are jobs of their own**, so they run in parallel with `verify` and each failure is easy to find.
- **CodeQL is not required.** A new query release must not block unrelated work.
- **CodeQL covers only `java-kotlin`**, as `branch-hub` covers only its application languages. GitHub also offers `actions`.
- **Major tags for actions**, instead of commit hashes, as in `branch-hub`. No secret is exposed, and only official GitHub actions are used.
- **The Maven version is the last published release**, with no `-SNAPSHOT` between releases. The artifacts are not published to any Maven repository.

## Risks

| Risk | Mitigation |
| ---- | ---------- |
| `e2e` is flaky, because Kafka and the services start slowly on a small runner | `--wait` uses the existing health checks, the collection retries up to 30 times while it waits for an event, and the job prints the logs. |
| Docker Hub limits the downloads of shared runners | Run the job again. If it repeats, a later change can add a login or a mirror. |
| Prometheus 3.13 cannot read a local volume with weeks of 3.17 data | Only a small new volume was tested. If it fails, delete only the volume `event-bank_prometheus_data`, which holds metrics and no business data. |
| Renaming a job leaves a required check that never reports | `CLAUDE.md` lists the three names, and says to update the ruleset with them. |
| The release badge shows no release until step 12 | Expected between the merge and the tag. |
| The Maven version and the tag drift apart | The release steps in `docs/getting-started.md` start with the version in the three `pom.xml` files. |

## What is **not** in this spec

- Image publishing and automatic deployment.
- Automatic upgrade pull requests.
- Coverage, formatting, lint and blocking vulnerability checks.
- Changes to the services, the event contract or `branch-hub`.

Each one, if it lands, goes in its own spec.
