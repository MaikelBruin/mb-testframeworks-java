# mb-testframeworks-java

[![Test pipeline](https://github.com/MaikelBruin/mb-testframeworks-java/actions/workflows/test-pipeline.yml/badge.svg)](https://github.com/MaikelBruin/mb-testframeworks-java/actions/workflows/test-pipeline.yml)
[![Allure report](https://img.shields.io/badge/Allure-latest%20report-orange)](https://maikelbruin.github.io/mb-testframeworks-java/)
![Java 21](https://img.shields.io/badge/Java-21-blue)
![Cucumber 7](https://img.shields.io/badge/Cucumber-7-green)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3-brightgreen)

A reference test automation framework for API and UI testing, built to the same standards as production code. It shows how to structure a BDD test suite with **Cucumber + Spring**, call services through **generated OpenAPI clients**, and run everything in a **GitHub Actions pipeline** with published reports.

## Highlights

- **Generated API clients**: REST clients are generated from OpenAPI specs in [mb-pipelines-openapi-generator](https://github.com/MaikelBruin/mb-pipelines-openapi-generator) and consumed as versioned Maven artifacts from GitHub Packages. There are no hand-written HTTP calls, and a contract change shows up as a compile error.
- **Spring dependency injection**: clients, WebDriver, ObjectMapper and soft assertions are Spring beans, shared between step definitions with scenario scope.
- **Environment-driven configuration**: Spring profiles (`tst`, `acc`) and property files separate local, CI and environment-specific settings.
- **Tag-based test selection**: Maven profiles map to Cucumber tag expressions, so one pipeline can run focused suites.
- **Unit-tested framework code**: the framework's own utilities (for example deserialization) have unit tests that run separately from the integration suite.
- **CI/CD**: unit and integration suites run as separate jobs on every push to `main` and `feat/**`, and JUnit reports are published as GitHub checks.
- **Reporting**: Allure results for Cucumber and JUnit.

## Tech stack

| Area | Tools |
|---|---|
| Language & build | Java 21, Maven |
| BDD & test runner | Cucumber 7, JUnit 5 Platform Suite |
| DI & configuration | Spring (cucumber-spring, spring-boot-test) |
| API | OpenAPI-generated clients (Jersey 3, Jackson) |
| UI | Selenium WebDriver 4 |
| Assertions | AssertJ (incl. soft assertions) |
| Test data | JavaFaker |
| Reporting | Allure, dorny/test-reporter |
| CI | GitHub Actions |

## Project structure

```
src
├── main
│   ├── java/mb/testframeworks/java
│   │   ├── config          # Spring config: API clients, WebDriver, ObjectMapper, soft assertions
│   │   ├── data            # Test data models & builders
│   │   └── utils           # Reusable helpers
│   └── resources
│       └── application*.yml  # Service base URLs, timeouts, per-environment overrides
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
properties/                 # Property files per run context (github.properties for CI)
```

## Systems under test

| Service | Default URL | Notes |
|---|---|---|
| Swagger Petstore v3 | `https://petstore3.swagger.io/api/v3` | Public demo API |
| Petstore Analyzer v1 | `http://localhost:8080` | Run [mb-demo-applications-petstore-analyzer](https://github.com/MaikelBruin/mb-demo-applications-petstore-analyzer) locally for `@petstore-analyzer` scenarios |

## Getting started

### Prerequisites

- JDK 21
- Maven 3.9+
- Chrome (for UI scenarios)
- A GitHub personal access token with `read:packages` scope, to download the generated clients from GitHub Packages
- Recommended IntelliJ plugins: *Cucumber for Java*, *Gherkin* (JetBrains)

### 1. Configure GitHub Packages access

Add a server entry to `~/.m2/settings.xml` whose `id` matches the repository id in the `pom.xml`:

```xml
<settings>
  <servers>
    <server>
      <id>github</id>
      <username>YOUR_GITHUB_USERNAME</username>
      <password>YOUR_PAT_WITH_READ_PACKAGES</password>
    </server>
  </servers>
</settings>
```

### 2. Create local properties

By default the build reads `properties/secret.properties`. This file is git-ignored, so it is safe for local secrets. Create it with at least:

```properties
IS_CI=false
CHROME_VERSION=stable
```

CI uses `properties/github.properties` instead (`-Dproperties.file=github`).

### 3. Build

```bash
mvn clean compile test-compile
```

## Running tests

| Command | What it runs |
|---|---|
| `mvn clean test -Punit` | Unit tests for the framework itself |
| `mvn clean test -Pintegrated` | All scenarios tagged `@all`, excluding `@devUtils` |
| `mvn clean test -Pintegrated-petstore` | Petstore scenarios only (no local analyzer needed) |
| `mvn clean test -Pintegrated-custom -DTAGS="@petstore-analyzer"` | Any Cucumber tag expression |

Select a target environment with the `TEST_ENV` environment variable (`tst` by default, or `acc`).

### Tags

| Tag | Meaning |
|---|---|
| `@all` | Part of the full regression run |
| `@petstore` | Scenarios against the Petstore API |
| `@petstore-analyzer` | Scenarios that also need the Petstore Analyzer service |
| `@devUtils` | Utility scenarios (for example data cleanup), never run in regression |

### Example scenario

```gherkin
@petstore-analyzer
Scenario Outline: Petstore analyzer should correctly count number of pets labeled dog
  Given I get all pets by tag "<tag>" using the petstore api
  When I get the total number of pets tagged "<tag>" using the petstore analyzer api
  Then the total number of tagged pets from the analyzer api should be equal to the total of the petstore api

  Examples: tags
    | tag |
    | dog |
    | cat |
```

## Reports

Allure results are written to `target/allure-results/`, so `mvn clean` clears them before every run. View the report with the Allure Maven plugin:

```bash
mvn allure:serve    # build the report and open it in your browser
mvn allure:report   # or write a static report to target/site/allure-maven-plugin
```

In CI, JUnit results are published as GitHub check runs on every pipeline run. For every run on `main`, a combined Allure report of all test jobs, with trend history, is published to **[GitHub Pages](https://maikelbruin.github.io/mb-testframeworks-java/)**.

## CI pipeline

[`.github/workflows/test-pipeline.yml`](.github/workflows/test-pipeline.yml) runs two test jobs in parallel, followed by a publish job:

1. **run-unit-tests**: `mvn clean test -Punit`
2. **run-integrated-tests-petstore**: `mvn clean test -Pintegrated-petstore`
3. **publish-allure-report** (on `main` only, also when tests fail): merges the Allure results of both jobs, restores history from the previous report, and deploys the report to GitHub Pages

It triggers on pushes to `main` and `feat/**`, and can be started manually (`workflow_dispatch`). Generated clients are downloaded from GitHub Packages using the `MB_PAT` repository secret.

## Branches

| Branch | Purpose |
|---|---|
| `feat/generated-clients` | Tests using OpenAPI-generated clients |
| `feat/manual-clients` | The same tests with hand-written clients, for comparison |
| `*-new-scenarios` | Extended scenario sets for each approach |

## License

See [LICENSE](LICENSE).
