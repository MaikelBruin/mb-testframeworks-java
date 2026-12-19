# TODO

The three features that add the most value next, highest first.

## 1. Validate API responses against the OpenAPI spec
**Why:** the generated clients catch contract changes at compile time, but only for what the client reads. A response can still break the spec without anyone noticing: a missing required field, a wrong type or format, an undocumented status code. Validating every response against the spec that is already in `openapi/specs` turns each API scenario into a contract test, without writing extra assertions.

**Done when:**
- [ ] A Jersey client filter (e.g. with `swagger-request-validator`) validates each response against its spec
- [ ] A violation fails the scenario, and the report shows the exact rule that was broken
- [ ] Known deviations of an SUT can be whitelisted per rule. The public petstore already breaks its own spec with plain string tags, see `PetstoreClientConfiguration`

## 2. Accessibility checks in the UI tests
**Why:** accessibility is a legal requirement in more and more places (European Accessibility Act, in force since June 2025), and it's rarely covered by existing tests. Every UI scenario already visits the most important pages, so checking those pages costs little extra run time and finds issues that functional tests never will.

**Done when:**
- [ ] An axe-core check (`axe-core/selenium`) is available as a step and from the page objects
- [ ] Violations are attached to the Allure report with rule, impact and element
- [ ] Configurable threshold: fail on `critical`/`serious` violations, report the rest
- [ ] Example scenario for the saucedemo login and inventory pages

## 3. Real dependencies with Testcontainers
**Why:** the embedded H2 database keeps the framework runnable out of the box, but it isn't the database the SUTs use. SQL that works on H2 can fail on PostgreSQL. Testcontainers starts the real database (and optionally a Selenium browser) in Docker, both locally and in GitHub Actions, without any shared environment.

**Done when:**
- [ ] Maven profile/property to run the database scenarios on PostgreSQL in a container, with H2 remaining the default when Docker isn't available
- [ ] The same `db/schema.sql` and `db/data.sql` run on both
- [ ] Optional: browsers in containers (Chrome and Firefox), which also enables cross-browser runs
- [ ] Pipeline job that runs the database scenarios on PostgreSQL
