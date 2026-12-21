package mb.testframeworks.java.integrated.hooks;

import io.cucumber.java.Before;
import lombok.extern.slf4j.Slf4j;
import mb.demos.openapi.generated.api.client.petstore.api.PetApi;
import mb.demos.openapi.generated.api.client.petstore.client.ApiException;
import mb.demos.openapi.generated.api.client.petstore.model.Pet;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static mb.testframeworks.java.utils.Retries.withRetries;

/**
 * Deletes all pets from the petstore once, before the first petstore scenario of the run.
 * <p>
 * Not a Cucumber {@code @BeforeAll}: that is static, so it can't use the Spring-configured {@link PetApi}, and it would
 * also call the petstore in runs without petstore scenarios. Instead every petstore scenario passes this hook, and only
 * the first one does the cleanup. The others wait for it, also when scenarios run in parallel.
 * <p>
 * By default the petstore is a fresh container, which comes with example pets: deleting those makes the scenarios start
 * from the same empty petstore as with an existing petstore. Note: with PETSTORE_BASE_URL set to the public petstore,
 * this also deletes pets that other people added.
 */
@Slf4j
public class PetstoreHooks {
    private static boolean cleanedUp;

    private final PetApi petApi;

    public PetstoreHooks(PetApi petApi) {
        this.petApi = petApi;
    }

    @Before(value = "@petstore", order = 0)
    public void deleteAllPetsOnce() {
        synchronized (PetstoreHooks.class) {
            if (cleanedUp) {
                return;
            }
            cleanedUp = true;
            try {
                deleteAllPets();
            } catch (Exception e) {
                // best effort: the scenarios don't need an empty petstore, so a failing cleanup must not fail them all
                log.warn("could not delete all pets from the petstore, continuing with the scenarios", e);
            }
        }
    }

    private void deleteAllPets() {
        // the petstore has no "get all pets": collect them per status
        List<Long> ids = Arrays.stream(Pet.StatusEnum.values())
                .flatMap(status -> withRetries("findPetsByStatus " + status,
                        () -> petApi.findPetsByStatus(status.getValue())).stream())
                .map(Pet::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        log.info("deleting {} pets from the petstore before the petstore scenarios", ids.size());
        ids.forEach(this::deletePet);
    }

    private void deletePet(long id) {
        withRetries("deletePet " + id, () -> {
            try {
                petApi.deletePet(id, null);
            } catch (ApiException e) {
                // already deleted (e.g. by someone else in the meantime): that's fine
                if (e.getCode() != 404) {
                    throw e;
                }
            }
            return true;
        });
    }
}
