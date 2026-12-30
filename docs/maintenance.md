# Maintenance

A review once a month keeps the stack on supported versions. Nothing updates by itself:
Dependabot only sends **alerts** about known vulnerabilities, and opens no pull requests.

**The rule:** patches and minors go together in one monthly pull request. A major gets its own.

## Monthly review

Run the commands from the repository root. They need Docker, `gh`, `curl` and `jq`, and a `.env` file.

### 1. Open Dependabot alerts

```bash
gh api "repos/{owner}/{repo}/dependabot/alerts?state=open" \
  -q '.[] | [.security_advisory.severity, .dependency.package.name, .html_url] | @tsv'
```

It prints nothing when there are no open alerts. A high or critical alert does not wait for the next review.

The alerts can miss libraries whose version comes from Spring Boot, because the `pom.xml` files do not name it.
Step 2 covers them: a new Spring Boot patch brings their fixes.

### 2. Maven and its dependencies

Compare the latest releases with the `pom.xml` files and `.mvn/wrapper/maven-wrapper.properties`:

```bash
for a in org/springframework/boot/spring-boot \
         org/springdoc/springdoc-openapi-starter-webmvc-ui \
         net/logstash/logback/logstash-logback-encoder \
         com/tngtech/archunit/archunit-junit5 \
         org/apache/maven/wrapper/maven-wrapper; do
  echo "$a $(curl -s "https://repo.maven.apache.org/maven2/$a/maven-metadata.xml" | sed -n 's/.*<release>\(.*\)<.*/\1/p')"
done
curl -s https://endoflife.date/api/v1/products/apache-maven/ | jq -r '"maven \(.result.releases[0].latest.name)"'
```

- Spring Boot sets the version of most other libraries, so upgrading it upgrades them too.
  Check that the springdoc version supports it.
- The springdoc version is in the `pom.xml` of both services. Keep both the same.
- To upgrade Maven, regenerate the wrapper with the new versions. Do not edit `mvnw` by hand:

  ```bash
  ./mvnw -N org.apache.maven.plugins:maven-wrapper-plugin:3.4.0:wrapper -Dmaven=3.10.3 -Dtype=only-script
  ```

### 3. Container images

List what the repository uses, then look for newer tags on Docker Hub:

```bash
docker compose config --images
sed -n 's/^ *FROM \([^ ]*\).*/\1/p' */Dockerfile docker-compose.yml | sort -u
grep -rhoE 'postman/newman:[^ ]+' .github docs/getting-started.md | sort -u
```

- `eclipse-temurin:25-*` already follows the patches: `docker compose build --pull` downloads the newest one.
- `postgres` is also in the `PostgresTestConfiguration` of both services. Keep the three the same.
  A new **major** cannot read the old volume: it needs a dump and a restore into a new one.
- `postman/newman` is in `ci.yml` and in [getting started](getting-started.md#use-postman). The last command must print one line.

### 4. GitHub Actions and runner

The workflows use major tags, so only a new major needs a change:

```bash
grep -rhoE 'uses: [^ ]+' .github/workflows | sort -u
for a in actions/checkout actions/setup-java actions/upload-artifact; do
  echo "$a $(gh api "repos/$a/releases/latest" -q .tag_name)"
done
```

Check `github/codeql-action` on its [releases page](https://github.com/github/codeql-action/releases),
because its latest release is a CodeQL bundle, not an action version.

Every job runs on `ubuntu-26.04`. The [runner images](https://github.com/actions/runner-images#available-images)
page lists the available ones, and announces when one is removed.

### 5. Support end dates

```bash
for p in spring-boot eclipse-temurin postgresql apache-kafka prometheus grafana alpine-linux; do
  curl -s "https://endoflife.date/api/v1/products/$p/" \
    | jq -r --arg p "$p" '.result.releases[:3][] | "\($p) \(.name) latest=\(.latest.name) eol=\(.eolFrom)"'
done
```

Plan the upgrade before the date, not after. State on 2026-12-30:

| Piece | Version | Supported until |
| ----- | ------- | --------------- |
| Spring Boot | 4.2 | 2027-12-31 |
| Java (Temurin) | 25 (LTS) | 2033-09-30 |
| PostgreSQL | 19 | 2031-11-19 |
| Kafka | 4.4 | No date yet |
| Prometheus | 3.13 (LTS) | 2027-07-31 |
| Grafana | 13.4 | 2028-03-08 |
| Alpine (`demo-seed`) | 3.25 | 2028-11-01 |

Prometheus supports a normal minor for about six weeks, and an LTS for a year. Stay on the LTS: in the review,
take its patches, and move to the next LTS when it comes out. This command shows which versions are LTS:

```bash
curl -s https://endoflife.date/api/v1/products/prometheus/ \
  | jq -r '.result.releases[] | select(.isLts) | "\(.name) latest=\(.latest.name) eol=\(.eolFrom)"' | head -n 3
```

### 6. Known warnings

Flyway warns that PostgreSQL 19 is newer than the version it was verified with. The migrations work.
The warning goes away when Spring Boot brings a Flyway version that supports PostgreSQL 19.
With the stack running, this counts the services that still print it:

```bash
docker compose logs customer-service account-service | grep "newer than" | wc -l
```

## After the review

1. Open the pull request. The three required checks, `verify`, `config` and `e2e`, must pass.
2. Update the table of support end dates above, and [CHANGELOG.md](../CHANGELOG.md).
