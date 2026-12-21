@all
@petstore
Feature: Petstore scenarios
  Example scenarios against a Swagger Petstore of their own, started in Docker (swaggerapi/petstore3),
  or the petstore in PETSTORE_BASE_URL, using the API client that is generated from openapi/specs/petstore-api.yaml during the build.

  Scenario: Get available pets
    Given I added a pet named "Bello" with tag "dog" using the petstore api
    When I get all pets with status "available" using the petstore api
    Then the petstore get pets by status response should not be null
    And every pet in the response should have status "available"

  Scenario Outline: Get pets by tag
    When I get all pets by tag "<tag>" using the petstore api
    Then the petstore get pets by tag response should not be null

    Examples: tags
      | tag |
      | dog |
      | cat |

  Scenario: A created pet can be retrieved and deleted
    Given I added a pet named "Ratjetoe" with tag "rat" using the petstore api
    When I get the created pet by id using the petstore api
    Then the retrieved pet should be equal to the created pet
    When I delete the created pet using the petstore api
    Then getting the created pet by id should return status code 404
