@all
@saucedemo
@testType.ui
Feature: Sauce Labs demo shop
  Example UI scenarios with Selenium WebDriver and page objects against https://www.saucedemo.com.
  A screenshot is attached to the report when a scenario fails.

  Scenario: A standard user can log in
    Given I log in to the sauce demo shop as "standard_user"
    Then I should see the products page

  Scenario: A locked out user cannot log in
    Given I log in to the sauce demo shop as "locked_out_user"
    Then I should see the login error "Epic sadface: Sorry, this user has been locked out."

  Scenario: Added products end up in the cart
    Given I log in to the sauce demo shop as "standard_user"
    When I add the following products to the cart:
      | Sauce Labs Backpack     |
      | Sauce Labs Bike Light   |
    Then the cart badge should show 2
    And the cart should contain exactly:
      | Sauce Labs Backpack     |
      | Sauce Labs Bike Light   |

  Scenario Outline: Products can be sorted by <sort option>
    Given I log in to the sauce demo shop as "standard_user"
    When I sort the products by "<sort option>"
    Then the <check>

    Examples:
      | sort option         | check                                            |
      | Price (low to high) | product prices should be sorted from low to high |
      | Name (Z to A)       | product names should be sorted from Z to A       |

  Scenario: A customer can complete an order
    Given I log in to the sauce demo shop as "standard_user"
    When I add the following products to the cart:
      | Sauce Labs Fleece Jacket |
    And I check out with random customer details
    Then I should see the order confirmation "Thank you for your order!"

  Scenario: A customer from the test database can complete an order
    Given I log in to the sauce demo shop as "standard_user"
    When I add the following products to the cart:
      | Sauce Labs Onesie |
    And I check out with the details of database customer "business_customer"
    Then I should see the order confirmation "Thank you for your order!"
