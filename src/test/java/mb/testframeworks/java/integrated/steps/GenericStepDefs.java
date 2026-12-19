package mb.testframeworks.java.integrated.steps;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.SneakyThrows;
import mb.demos.openapi.generated.api.client.petstore.api.PetApi;
import mb.demos.openapi.generated.api.client.petstore.client.ApiException;
import mb.demos.openapi.generated.api.client.petstore.model.Pet;
import mb.demos.openapi.generated.api.client.petstore.model.Tag;
import mb.testframeworks.java.data.test.TestDataHolder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

public class GenericStepDefs {
    private static final Logger log = LoggerFactory.getLogger(GenericStepDefs.class);
    private static final int MAX_RETRIES = 5;
    private static final long RETRY_DELAY_MS = 2000;

    private final TestDataHolder testDataHolder;
    private final PetApi petApi;
    private final ObjectMapper objectMapper;

    public GenericStepDefs(final TestDataHolder testDataHolder, final PetApi petApi, final ObjectMapper objectMapper) {
        this.testDataHolder = testDataHolder;
        this.petApi = petApi;
        this.objectMapper = objectMapper;
    }

    @When("I get all pets with status {string} using the petstore api")
    public void iGetAllPetsWithStatusUsingThePetstoreApi(String status) {
        testDataHolder.setPetstoreFindByStatusResponse(withRetries("findPetsByStatus", () -> petApi.findPetsByStatus(status)));
    }

    @When("I get all pets by tag {string} using the petstore api")
    public void iGetAllPetsByTagUsingThePetstoreApi(String tag) {
        testDataHolder.setPetstoreFindByTagsResponse(withRetries("findPetsByTags", () -> petApi.findPetsByTags(List.of(tag))));
    }

    @Then("the petstore get pets by status response should not be null")
    public void thePetstoreGetPetsByStatusResponseShouldNotBeNull() {
        assertThat(testDataHolder.getPetstoreFindByStatusResponse()).isNotNull();
    }

    @Then("the petstore get pets by tag response should not be null")
    public void thePetstoreGetPetsByTagResponseShouldNotBeNull() {
        assertThat(testDataHolder.getPetstoreFindByTagsResponse()).isNotNull();
    }

    @Then("every pet in the response should have status {string}")
    public void everyPetInTheResponseShouldHaveStatus(String status) {
        assertThat(testDataHolder.getPetstoreFindByStatusResponse())
                .isNotEmpty()
                .allSatisfy(pet -> assertThat(pet.getStatus()).isEqualTo(Pet.StatusEnum.fromValue(status)));
    }

    @SneakyThrows
    @Given("I added a pet named {string} with tag {string} using the petstore api")
    public void iAddedAPetNamedWithTagUsingThePetstoreApi(String name, String tag) {
        // The public petstore is shared by everyone: use a random id to avoid clashing with other users' data
        Pet pet = new Pet()
                .id(ThreadLocalRandom.current().nextLong(1_000_000_000L, 9_000_000_000L))
                .name(name)
                .status(Pet.StatusEnum.AVAILABLE)
                .tags(List.of(new Tag().id(1L).name(tag)));
        log.info("adding pet with body '{}'", objectMapper.writeValueAsString(pet));
        testDataHolder.setCreatedPet(withRetries("addPet", () -> petApi.addPet(pet)));
    }

    @When("I get the created pet by id using the petstore api")
    public void iGetTheCreatedPetByIdUsingThePetstoreApi() {
        long id = testDataHolder.getCreatedPet().getId();
        testDataHolder.setPetstoreGetPetByIdResponse(withRetries("getPetById", () -> petApi.getPetById(id)));
    }

    @Then("the retrieved pet should be equal to the created pet")
    public void theRetrievedPetShouldBeEqualToTheCreatedPet() {
        assertThat(testDataHolder.getPetstoreGetPetByIdResponse())
                .usingRecursiveComparison()
                .comparingOnlyFields("id", "name", "status", "tags")
                .isEqualTo(testDataHolder.getCreatedPet());
    }

    @When("I delete the created pet using the petstore api")
    public void iDeleteTheCreatedPetUsingThePetstoreApi() {
        long id = testDataHolder.getCreatedPet().getId();
        withRetries("deletePet", () -> {
            petApi.deletePet(id, null);
            return true;
        });
    }

    @Then("getting the created pet by id should return status code {int}")
    public void gettingTheCreatedPetByIdShouldReturnStatusCode(int expectedStatusCode) {
        long id = testDataHolder.getCreatedPet().getId();
        Throwable thrown = catchThrowable(() -> petApi.getPetById(id));
        assertThat(thrown).as("expected an ApiException for pet %s", id).isInstanceOf(ApiException.class);
        assertThat(((ApiException) thrown).getCode()).isEqualTo(expectedStatusCode);
    }

    /**
     * The public petstore is a shared demo service that fails now and then. Retry a call a few times before failing.
     */
    @SneakyThrows
    private <T> T withRetries(String description, Callable<T> call) {
        Exception lastException = null;
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return call.call();
            } catch (Exception e) {
                lastException = e;
                log.warn("{} failed (attempt {}/{}), retrying in {} ms...", description, attempt, MAX_RETRIES, RETRY_DELAY_MS, e);
                Thread.sleep(RETRY_DELAY_MS);
            }
        }
        throw lastException;
    }
}
