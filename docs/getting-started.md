# Getting started

## Run everything with Docker

You need Docker with the Compose plugin.

```bash
cp .env.example .env
docker compose up -d --build
docker compose ps
```

The stack is ready when `customer-service` and `account-service` are `healthy`.
All ports are bound to `127.0.0.1`, so nothing is reachable from other machines.

| Service | URL |
| ------- | --- |
| customer-service, Swagger UI | <http://localhost:18110/swagger-ui.html> |
| account-service, Swagger UI | <http://localhost:18111/swagger-ui.html> |
| Grafana (`admin` / `admin`) | <http://localhost:18112> |
| Prometheus | <http://localhost:18113> |
| PostgreSQL | `localhost:18114` |
| Kafka | `localhost:18115` |

To stop it, run `docker compose down`. Add `-v` to delete the data too.

If you have volumes from a version before the rename to Event Bank, the new schema does not fit them.
`docker compose down -v` deletes them, with all their data.

## Load the sample data

```bash
docker compose --profile demo up -d
docker compose logs -f demo-seed
```

The `demo-seed` container calls the public APIs, so the data goes through the outbox, Kafka and the metrics.
It takes about a minute, because it spreads the activity over several Prometheus scrapes.
It creates only what is missing, so you can run it again.

Then try a report. The sample transactions are from November 2026:

```bash
# Take the id of a customer from this list
curl "http://localhost:18110/api/customers"
curl "http://localhost:18111/api/reports?customerId=1&from=2026-11-01&to=2026-11-30"
```

The dashboard is in Grafana, in the folder **Event Bank**.

## Run the services with Maven

You need Java 25. Docker runs only PostgreSQL and Kafka:

```bash
docker compose up -d postgres kafka
./mvnw -pl customer-service spring-boot:run   # http://localhost:8081
./mvnw -pl account-service spring-boot:run    # http://localhost:8082, in another terminal
```

The default settings of the services match `.env.example`. Maven does not read `.env`:
if you change a value there, export it in the terminal too.

## Run the tests

```bash
./mvnw clean verify
```

You need Java 25 and Docker running. The tests start their own PostgreSQL with Testcontainers
and an embedded Kafka broker, so the Compose stack is not needed.

## What CI runs

GitHub Actions runs these jobs on every pull request and on every push to `main`:

| Job | What it checks | Required to merge |
| --- | -------------- | ----------------- |
| `verify` | All the tests. If one fails, the run has the reports in the artifact `test-reports` | Yes |
| `config` | The Compose file, with and without the `demo` profile, and the Prometheus configuration | Yes |
| `e2e` | The running stack: the whole Postman collection, and the sample data loaded twice | Yes |
| `analyze` | CodeQL looks for security problems in the Java code, also once a week. The results are in the Security tab | No |

`e2e` is the only job that notices when the two services disagree about an event.

## Use Postman

Import the two files of [`postman/`](postman/):

- [`event-bank.postman_collection.json`](postman/event-bank.postman_collection.json)
- [`event-bank.postman_environment.json`](postman/event-bank.postman_environment.json)

Run the whole collection in order with the Collection Runner. Each run creates its own customers and accounts,
so you can repeat it. Two requests repeat themselves until a Kafka event arrives.
If you send the requests one by one, send those two again until their tests pass.

You can also run it without Postman:

```bash
docker run --rm --network host -v "$PWD/docs/postman:/etc/newman:ro" postman/newman:6.1.3-alpine \
  run event-bank.postman_collection.json -e event-bank.postman_environment.json
```

`--network host` needs Linux, or Docker Desktop with host networking enabled.

## See the events in the database

No endpoint shows the outbox or the synced customers. Read them in PostgreSQL:

```bash
docker compose exec postgres psql -U eventbank -d eventbank
```

```sql
-- published_at is empty until the event reaches Kafka
SELECT event_type, aggregate_id, created_at, published_at
FROM customer.outbox_event ORDER BY created_at;

-- The copy of each customer that account-service keeps
SELECT id, name, active, synced_at FROM account.customer_reference ORDER BY id;
```

## Settings

`.env.example` lists every setting. These control the events:

| Variable | Default | Effect |
| -------- | ------- | ------ |
| `OUTBOX_PUBLISH_INTERVAL_MS` | 3000 | Pause between two runs of the outbox publisher |
| `OUTBOX_BATCH_SIZE` | 50 | Most events published in one run |
| `KAFKA_CONSUMER_MAX_POLL_RECORDS` | 500 | Most events the consumer takes in one poll |

After a change, run `docker compose up -d`.

## Publish a release

1. In a pull request, set the new version in the three `pom.xml` files, without `-SNAPSHOT`:

   ```bash
   grep -n -m1 '<version>[0-9.]*</version>' customer-service/pom.xml account-service/pom.xml
   grep -n -A1 '<artifactId>event-bank</artifactId>' pom.xml
   ```

2. In the same pull request, move the `Unreleased` content of [CHANGELOG.md](../CHANGELOG.md) under a new
   `## vX.Y.Z` heading, and leave an empty `## Unreleased` on top. Preview the notes:

   ```bash
   .github/scripts/changelog-section.sh vX.Y.Z
   ```

3. Merge the pull request, then tag the merge commit:

   ```bash
   git switch main && git pull
   git tag -a vX.Y.Z -m "vX.Y.Z"
   git push origin vX.Y.Z
   ```

The `Release` workflow creates the GitHub Release with that section as its notes. It fails if the tagged commit
is not on `main`, or if the changelog has no section for the tag. It does not publish images or deploy anything.
