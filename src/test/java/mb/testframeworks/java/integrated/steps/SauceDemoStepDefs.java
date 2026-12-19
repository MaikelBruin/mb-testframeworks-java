package mb.testframeworks.java.integrated.steps;

import com.github.javafaker.Faker;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import mb.testframeworks.java.data.db.Customer;
import mb.testframeworks.java.data.db.CustomerRepository;
import mb.testframeworks.java.pages.saucedemo.CartPage;
import mb.testframeworks.java.pages.saucedemo.CheckoutPage;
import mb.testframeworks.java.pages.saucedemo.InventoryPage;
import mb.testframeworks.java.pages.saucedemo.LoginPage;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Example UI steps against the Sauce Labs demo shop (https://www.saucedemo.com), using page objects.
 */
public class SauceDemoStepDefs {
    private final RemoteWebDriver driver;
    private final CustomerRepository customerRepository;
    private final Faker faker = new Faker();

    @Value("${mb-testframeworks-java.services.saucedemo.base-url}")
    private String baseUrl;

    @Value("${mb-testframeworks-java.services.saucedemo.password}")
    private String password;

    @Value("${mb-testframeworks-java.services.saucedemo.timeout-seconds}")
    private long timeoutSeconds;

    private CartPage cartPage;
    private CheckoutPage checkoutPage;

    public SauceDemoStepDefs(RemoteWebDriver driver, CustomerRepository customerRepository) {
        this.driver = driver;
        this.customerRepository = customerRepository;
    }

    @Given("I log in to the sauce demo shop as {string}")
    public void iLogInToTheSauceDemoShopAs(String username) {
        loginPage().open(baseUrl).loginAs(username, password);
    }

    @Then("I should see the products page")
    public void iShouldSeeTheProductsPage() {
        assertThat(inventoryPage().title()).isEqualTo("Products");
        assertThat(inventoryPage().productNames()).isNotEmpty();
    }

    @Then("I should see the login error {string}")
    public void iShouldSeeTheLoginError(String expectedError) {
        assertThat(loginPage().errorMessage()).isEqualTo(expectedError);
    }

    @When("I add the following products to the cart:")
    public void iAddTheFollowingProductsToTheCart(List<String> products) {
        products.forEach(product -> inventoryPage().addToCart(product));
    }

    @Then("the cart badge should show {int}")
    public void theCartBadgeShouldShow(int expectedCount) {
        assertThat(inventoryPage().cartCount()).isEqualTo(expectedCount);
    }

    @Then("the cart should contain exactly:")
    public void theCartShouldContainExactly(List<String> expectedProducts) {
        cartPage = inventoryPage().openCart();
        assertThat(cartPage.itemNames()).containsExactlyInAnyOrderElementsOf(expectedProducts);
    }

    @When("I sort the products by {string}")
    public void iSortTheProductsBy(String sortOption) {
        inventoryPage().sortBy(sortOption);
    }

    @Then("the product prices should be sorted from low to high")
    public void theProductPricesShouldBeSortedFromLowToHigh() {
        assertThat(inventoryPage().productPrices()).isSortedAccordingTo(Comparator.<BigDecimal>naturalOrder());
    }

    @Then("the product names should be sorted from Z to A")
    public void theProductNamesShouldBeSortedFromZToA() {
        assertThat(inventoryPage().productNames()).isSortedAccordingTo(Comparator.<String>reverseOrder());
    }

    @When("I check out with random customer details")
    public void iCheckOutWithRandomCustomerDetails() {
        checkOut(faker.name().firstName(), faker.name().lastName(), faker.address().zipCode());
    }

    @When("I check out with the details of database customer {string}")
    public void iCheckOutWithTheDetailsOfDatabaseCustomer(String username) {
        Customer customer = customerRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("customer '" + username + "' not found in the test database"));
        checkOut(customer.firstName(), customer.lastName(), customer.postalCode());
    }

    private void checkOut(String firstName, String lastName, String postalCode) {
        if (cartPage == null) {
            cartPage = inventoryPage().openCart();
        }
        checkoutPage = cartPage.checkout()
                .enterDetails(firstName, lastName, postalCode)
                .finish();
    }

    @Then("I should see the order confirmation {string}")
    public void iShouldSeeTheOrderConfirmation(String expectedHeader) {
        assertThat(checkoutPage.completeHeader()).isEqualTo(expectedHeader);
    }

    private LoginPage loginPage() {
        return new LoginPage(driver, timeout());
    }

    private InventoryPage inventoryPage() {
        return new InventoryPage(driver, timeout()).waitUntilLoaded();
    }

    private Duration timeout() {
        return Duration.ofSeconds(timeoutSeconds);
    }
}
