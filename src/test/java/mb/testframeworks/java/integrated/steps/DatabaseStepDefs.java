package mb.testframeworks.java.integrated.steps;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import mb.testframeworks.java.data.db.Customer;
import mb.testframeworks.java.data.db.CustomerRepository;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Example database steps: reading reference data and writing (and cleaning up) scenario-specific data.
 */
public class DatabaseStepDefs {
    private final CustomerRepository customerRepository;

    private Customer createdCustomer;
    private Optional<Customer> foundCustomer;

    public DatabaseStepDefs(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @When("I look up the customer {string} in the database")
    public void iLookUpTheCustomerInTheDatabase(String username) {
        foundCustomer = customerRepository.findByUsername(username);
    }

    @Then("the customer should have first name {string} and postal code {string}")
    public void theCustomerShouldHaveFirstNameAndPostalCode(String firstName, String postalCode) {
        assertThat(foundCustomer).hasValueSatisfying(customer -> {
            assertThat(customer.firstName()).isEqualTo(firstName);
            assertThat(customer.postalCode()).isEqualTo(postalCode);
        });
    }

    @Given("I inserted a new customer in the database")
    public void iInsertedANewCustomerInTheDatabase() {
        // unique username: scenarios run in parallel against the same database
        String username = "customer-" + UUID.randomUUID();
        Customer customer = new Customer(null, username, "Nina", "New", "1234 AB");
        long id = customerRepository.insert(customer);
        createdCustomer = new Customer(id, username, customer.firstName(), customer.lastName(), customer.postalCode());
    }

    @When("I look up the new customer in the database")
    public void iLookUpTheNewCustomerInTheDatabase() {
        foundCustomer = customerRepository.findByUsername(createdCustomer.username());
    }

    @Then("the database should return the new customer")
    public void theDatabaseShouldReturnTheNewCustomer() {
        assertThat(foundCustomer).contains(createdCustomer);
    }

    /** Remove data this scenario created, also when the scenario failed. */
    @After("@database")
    public void deleteCreatedCustomer() {
        if (createdCustomer != null) {
            customerRepository.deleteByUsername(createdCustomer.username());
        }
    }
}
