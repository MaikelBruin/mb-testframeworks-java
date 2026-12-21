# mb-testframeworks-java

[![Test pipeline](https://github.com/MaikelBruin/mb-testframeworks-java/actions/workflows/test-pipeline.yml/badge.svg)](https://github.com/MaikelBruin/mb-testframeworks-java/actions/workflows/test-pipeline.yml)
[![Allure report](https://img.shields.io/badge/Allure-latest%20report-orange)](https://maikelbruin.github.io/mb-testframeworks-java/)
![Java 21](https://img.shields.io/badge/Java-21-blue)
![Cucumber 8](https://img.shields.io/badge/Cucumber-8-green)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4-brightgreen)
![JUnit 6](https://img.shields.io/badge/JUnit-6-blue)

A **ready-to-use** test automation framework for API and UI testing, built to the same standards as production code. Clone it, drop in the OpenAPI spec of the service you want to test, and start writing scenarios. API clients are generated during the build, Cucumber and Spring are wired up, and the pipeline publishes an Allure report.

No accounts, tokens or private registries are needed: `mvn test` works straight after cloning, with Docker running for the API and database scenarios.

> Looking for the showcase version, with extra demo services and a comparison of generated vs. hand-written clients? See [mb-demo-testframework-java](https://github.com/MaikelBruin/mb-demo-testframework-java).

## Highlights

- **API clients generated from specs in the repo**: the [openapi-generator-maven-plugin](https://github.com/OpenAPITools/openapi-generator/tree/master/modules/openapi-generator-maven-plugin) turns every spec in `openapi/specs` into a typed Java client during the build. There are no hand-written HTTP calls, and a contract change shows up as a compile error.
- **UI tests with page objects**: Selenium WebDriver scenarios against the [Sauce Labs demo shop](https://www.saucedemo.com), with explicit waits, one browser per scenario, Chrome or Firefox in Docker (or a Selenium Grid or a local browser), and a screenshot in the report when a scenario fails.
- **API tests against a service of their own**: the petstore scenarios start the [Swagger Petstore](https://github.com/swagger-api/swagger-petstore) in Docker with [Testcontainers](https://testcontainers.com/), so every run has its own petstore: no outages and no data of others. Point them to an existing petstore with `PETSTORE_BASE_URL`.
- **Database access**: an example database connection with Spring JDBC (`JdbcClient`), configured in `application.yml`. It runs on PostgreSQL: by default a database of its own in Docker with Testcontainers, or an existing database configured with environment variables.
- **Spring dependency injection**: clients, WebDriver, ObjectMapper and soft assertions are Spring beans, shared between step definitions with scenario scope.
- **Works without configuration**: sensible defaults in `application.yml`, which you can override with environment variables or a property file.
- **Environment-driven configuration**: Spring profiles (`tst`, `acc`) separate environment-specific settings.
- **Parallel execution**: independent scenarios run on 4 threads, each with its own test data and browser.
- **Tag-based test selection**: Maven profiles map to Cucumber tag expressions, so one pipeline can run focused suites.
- **Unit-tested framework code**: the framework's own utilities (for example deserialization) have unit tests that run separately from the integration suite.
- **CI/CD**: unit and integration suites run as separate jobs on every push to `main` and `feat/**`, and JUnit reports are published as GitHub checks.
- **Reporting**: Allure report with trend history, published to GitHub Pages.

## Test strategy

The goal of this framework is **valuable feedback about the quality of the systems under test (SUTs), fast**. These principles guide what we automate and how.

1. **Fast, valuable feedback.** Tests run on every push and give an answer within minutes. A failure points to a real problem in the SUT and shows what went wrong, with clear assertion messages, logs and screenshots in the Allure report.
2. **Complementary, not duplicate.** This framework adds to the tests that already exist, such as unit and component tests in the SUT's own repository. It covers what those can't: integration between services, contracts at the API boundary, and the most important end-to-end user journeys. If a lower-level test already covers a behaviour, we don't test it again here.
3. **Test at the lowest level that gives confidence.** API tests are preferred over UI tests because they are faster and more stable. UI tests are kept for critical user journeys and for what only a browser can show.
4. **Risk-based.** What we test, and how deeply, depends on the impact and likelihood of a failure. Not every path needs an automated test; exploratory testing covers what is hard to automate.
5. **Stable or fixed.** A flaky test is a bug and gets fixed or removed right away, never ignored or re-run until it turns green. Tests wait for conditions instead of sleeping. The only retries are on calls to unstable external demo services, never on assertions.
6. **Single purpose.** Each scenario checks one behaviour, and its name says which. When it fails, it is immediately clear what broke.
7. **Independent.** Scenarios create their own test data, clean up after themselves, and don't depend on order or on each other, so they can run in any order and in parallel.
8. **Readable as documentation.** Scenarios describe behaviour in business language (what, not how). The implementation details live in step definitions, API clients and page objects.
9. **Maintained like production code.** Code reviews, CI on every change, up-to-date dependencies, and clients generated from the API contract, so a contract change shows up as a compile error instead of a failing test.

## Tech stack

| Area | Tools |
|---|---|
| Language & build | Java 21, Maven |
| BDD & test runner | Cucumber 8, JUnit 6 Platform Suite |
| DI & configuration | Spring (cucumber-spring, spring-boot-test) |
| API | Clients generated with openapi-generator 7.15 (Jersey 3, Jackson) |
| UI | Selenium WebDriver 4 |
| Assertions | AssertJ (incl. soft assertions) |
| Test data | JavaFaker |
| Reporting | Allure, dorny/test-reporter |
| CI | GitHub Actions, GitHub Pages |

## Project structure

```
openapi
├── specs                   # OpenAPI specs: one generated client per spec
└── generator
    └── java-jersey3.yaml   # Shared generator settings for all clients
src
├── main
│   ├── java/mb/testframeworks/java
│   │   ├── config          # Spring config: API clients, WebDriver, ObjectMapper, soft assertions
│   │   ├── data            # Test data models & builders, database repositories (data/db)
│   │   ├── pages           # Page objects (BasePage + saucedemo pages)
│   │   └── utils           # Reusable helpers
│   └── resources
│       ├── application*.yml  # Service base URLs, database, timeouts, per-environment overrides
│       └── db                # Schema and example data for the embedded database
└── test
    ├── java/mb/testframeworks/java
    │   ├── integrated
    │   │   ├── config      # Cucumber ↔ Spring glue
    │   │   ├── hooks       # Before/After hooks
    │   │   ├── runner      # JUnit Platform suite runner
    │   │   └── steps       # Step definitions
    │   └── unit            # Unit tests for framework code
    └── resources
        └── features        # Gherkin feature files
properties/                 # Optional property files per run context (github.properties for CI)
```

## Getting started

### Prerequisites

- JDK 21
- Maven 3.9+
- Docker (for the petstore, database and UI scenarios)
- Recommended IntelliJ plugins: *Cucumber for Java*, *Gherkin* (JetBrains)

### Build

```bash
mvn clean compile test-compile
```

This also generates the API clients into `target/generated-sources/openapi`. In IntelliJ, run *Maven → Generate Sources and Update Folders* once, so the generated code is picked up.

### Configuration

Everything has a default, so no setup is needed. To override a setting, use an environment variable or put it in `properties/secret.properties`. That file is git-ignored, so it is safe for local secrets.

| Variable | Default | Meaning |
|---|---|---|
| `TEST_ENV` | `tst` | Spring profile, selects `application-<env>.yml` |
| `IS_CI` | `false` | Runs a local browser (`BROWSER_LOCAL=true`) headless when `true` |
| `BROWSER` | `chrome` | Browser for the UI scenarios: `chrome` or `firefox` |
| `SELENIUM_REMOTE_URL` | *(empty)* | Selenium Grid URL; empty starts the browser in Docker with Testcontainers |
| `BROWSER_LOCAL` | `false` | `true` uses a browser installed on this machine instead, e.g. for debugging |
| `CHROME_IMAGE` / `FIREFOX_IMAGE` | `selenium/standalone-chrome:4.55.0-20261212` / `selenium/standalone-firefox:4.55.0-20261212` | Docker image of the browser |
| `PETSTORE_BASE_URL` | *(empty)* | Petstore to test; empty starts one in Docker with Testcontainers. E.g. `https://petstore3.swagger.io/api/v3` for the public one |
| `PETSTORE_IMAGE` | `swaggerapi/petstore3:1.0.29` | Docker image of the petstore when `PETSTORE_BASE_URL` is empty |
| `SAUCEDEMO_PASSWORD` | `secret_sauce` | Password of the saucedemo demo users |
| `DB_URL` | *(empty)* | JDBC URL of an existing PostgreSQL database; empty starts one in Docker with Testcontainers |
| `DB_USERNAME` / `DB_PASSWORD` | *(empty)* | Credentials of the database in `DB_URL` |
| `DB_INITIALIZE` | `false` | Run `db/schema.sql` and `db/data.sql` on the database in `DB_URL` at startup (always done on the container) |
| `DB_IMAGE` | `postgres:18-alpine` | Docker image of the database when `DB_URL` is empty |

To use another property file, pass `-Dproperties.file=<name>` (CI uses `github`).

## Running tests

| Command | What it runs |
|---|---|
| `mvn clean test -Punit` | Unit tests for the framework itself |
| `mvn clean test -Pintegrated` | All scenarios tagged `@all`, excluding `@devUtils` |
| `mvn clean test -Pintegrated-petstore` | Petstore scenarios only (needs Docker) |
| `mvn clean test -Pintegrated-ui` | UI scenarios only, in Chrome (needs Docker) |
| `BROWSER=firefox mvn clean test -Pintegrated-ui` | UI scenarios only, in Firefox |
| `mvn clean test -Pintegrated-database` | Database scenarios only (needs Docker) |
| `mvn clean test -Pintegrated-custom -DTAGS="@petstore"` | Any Cucumber tag expression |

Scenarios run **in parallel** (4 threads, set in `src/test/resources/junit-platform.properties`). To debug a single run sequentially, add `-Dcucumber.execution.parallel.enabled=false`.

### Tags

| Tag | Meaning |
|---|---|
| `@all` | Part of the full regression run |
| `@petstore` | Scenarios against the Petstore API |
| `@saucedemo` | Scenarios against the Sauce Labs demo shop |
| `@database` | Scenarios against the test database |
| `@testType.ui` | UI scenarios: a screenshot is attached when they fail |
| `@devUtils` | Utility scenarios (for example data cleanup), never run in regression |

### Example scenario

```gherkin
Scenario: A created pet can be retrieved and deleted
  Given I added a pet named "Ratjetoe" with tag "rat" using the petstore api
  When I get the created pet by id using the petstore api
  Then the retrieved pet should be equal to the created pet
  When I delete the created pet using the petstore api
  Then getting the created pet by id should return status code 404
```

## Testing your own API

1. **Add the spec**: put your OpenAPI file in `openapi/specs`, for example `openapi/specs/orders-api.yaml`.
2. **Add a generator execution** in `pom.xml`, next to the petstore one:
   ```xml
   <execution>
       <id>generate-orders-client</id>
       <goals>
           <goal>generate</goal>
       </goals>
       <configuration>
           <inputSpec>${project.basedir}/openapi/specs/orders-api.yaml</inputSpec>
           <output>${project.build.directory}/generated-sources/openapi/orders</output>
           <apiPackage>${openapi.base-package}.orders.api</apiPackage>
           <modelPackage>${openapi.base-package}.orders.model</modelPackage>
           <invokerPackage>${openapi.base-package}.orders.client</invokerPackage>
       </configuration>
   </execution>
   ```
3. **Build**: `mvn compile` generates the `OrdersApi` client class, with models.
4. **Wire it up**: copy `config/clients/PetstoreClientConfiguration.java`, then add the base URL to `application.yml` under `mb-testframeworks-java.services`.
5. **Write scenarios**: inject the API interface into your step definitions and add a feature file.

Shared generator settings (Jackson, Jakarta EE, Jersey 3) live in `openapi/generator/java-jersey3.yaml`, so every client is generated the same way.

## The petstore in Docker

The petstore scenarios don't use the public [Swagger Petstore](https://petstore3.swagger.io): it is shared with everyone, others change its data at any moment, and it is down now and then. Instead, [Testcontainers](https://testcontainers.com/) starts the official `swaggerapi/petstore3` image for the first petstore scenario of a run, and removes it afterwards. Runs without petstore scenarios don't start it.

Before the first petstore scenario, `PetstoreHooks` deletes all pets, so the scenarios always start from an empty petstore. Without Docker the petstore scenarios fail with a clear message. To test an existing petstore instead, set `PETSTORE_BASE_URL`:

```bash
PETSTORE_BASE_URL=https://petstore3.swagger.io/api/v3 mvn test -Pintegrated-petstore
```

This also deletes all pets in that petstore. Calls are retried a few times (`utils/Retries`), because the public petstore fails now and then.

## The browser in Docker

The UI scenarios run in Chrome (default) or Firefox (`BROWSER=firefox`). [Testcontainers](https://testcontainers.com/) starts the official Selenium image of that browser in Docker for the first UI scenario of a run, and removes it afterwards. The browser version is pinned in the image, so every machine and the pipeline run the same version. One container serves all parallel scenarios, each with its own browser session. Runs without UI scenarios don't start it.

The log shows a link to watch the browser live (noVNC), e.g. `watch the browser at http://localhost:58853/?autoconnect=1&resize=scale`. To debug in a browser on your own machine instead, set `BROWSER_LOCAL=true`. To use a Selenium Grid, set `SELENIUM_REMOTE_URL`.

## The database in Docker

The database scenarios run on PostgreSQL. [Testcontainers](https://testcontainers.com/) starts `postgres:18-alpine` (override with `DB_IMAGE`) in Docker for the first database scenario of a run, runs `db/schema.sql` and `db/data.sql`, and removes the container afterwards. Runs without database scenarios don't start it. Without Docker the database scenarios fail with a clear message.

## Connecting to your own database

1. Set `DB_URL` (e.g. `jdbc:postgresql://localhost:5432/mydb`), `DB_USERNAME` and `DB_PASSWORD`. In CI, store the password as a repository secret. The example schema is not created there, unless you set `DB_INITIALIZE=true`.
2. Write a repository like `data/db/CustomerRepository.java`: plain SQL with named parameters through Spring's `JdbcClient`, mapped to records.

For a database other than PostgreSQL, also add its JDBC driver to `pom.xml`. The database beans are lazy, so scenarios that don't use the database never open a connection.

## Reports

Allure results are written to `target/allure-results/`, so `mvn clean` clears them before every run. View the report with the Allure Maven plugin:

```bash
mvn allure:serve    # build the report and open it in your browser
mvn allure:report   # or write a static report to target/site/allure-maven-plugin
```

In CI, JUnit results are published as GitHub check runs on every pipeline run. For every run on `main`, a combined Allure report of all test jobs, with trend history, is published to **[GitHub Pages](https://maikelbruin.github.io/mb-testframeworks-java/)**.

## CI pipeline

[`.github/workflows/test-pipeline.yml`](.github/workflows/test-pipeline.yml) runs four test jobs in parallel, followed by a publish job:

1. **run-unit-tests**: `mvn clean test -Punit`
2. **run-integrated-tests-petstore**: `mvn clean test -Pintegrated-petstore` (petstore in Docker)
3. **run-integrated-tests-database**: `mvn clean test -Pintegrated-database` (PostgreSQL in Docker)
4. **run-integrated-tests-ui**: `mvn clean test -Pintegrated-ui`, twice: in Chrome and in Firefox, each in Docker
5. **publish-allure-report** (on `main` only, also when tests fail): merges the Allure results of all test jobs, restores history from the previous report, and deploys the report to GitHub Pages

It triggers on pushes to `main` and `feat/**`, and can be started manually (`workflow_dispatch`). A nightly scheduled run is prepared but disabled: uncomment the `schedule` trigger in the workflow to enable it. No secrets are needed. To publish the report from your own copy, set **Settings → Pages → Source** to **GitHub Actions**.

## Roadmap

The next features are listed in [TODO.md](TODO.md).

## License

See [LICENSE](LICENSE).
