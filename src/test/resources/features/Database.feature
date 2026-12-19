@all
@database
Feature: Example database scenarios
  Uses the database configured in application.yml: by default an embedded H2 database with example data.

  Scenario: A reference customer can be read from the database
    When I look up the customer "standard_customer" in the database
    Then the customer should have first name "Sam" and postal code "1011 AB"

  Scenario: A customer inserted by the scenario can be read back
    Given I inserted a new customer in the database
    When I look up the new customer in the database
    Then the database should return the new customer
