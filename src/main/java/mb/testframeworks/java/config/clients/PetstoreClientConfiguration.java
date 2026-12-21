package mb.testframeworks.java.config.clients;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.deser.ValueInstantiator;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import mb.demos.openapi.generated.api.client.petstore.api.PetApi;
import mb.demos.openapi.generated.api.client.petstore.client.ApiClient;
import mb.demos.openapi.generated.api.client.petstore.model.Tag;
import mb.testframeworks.java.utils.JerseyRequestFilter;
import org.glassfish.jersey.client.JerseyClient;
import org.glassfish.jersey.client.JerseyClientBuilder;
import org.glassfish.jersey.jackson.internal.jackson.jaxrs.json.JacksonJsonProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

import java.io.IOException;

/**
 * Petstore API client. By default against a petstore of its own, started in Docker with Testcontainers; with
 * PETSTORE_BASE_URL against an existing petstore instead, such as the public one.
 * <p>
 * The beans are lazy: runs without petstore scenarios never start the container.
 */
@Lazy
@Configuration
@Slf4j
public class PetstoreClientConfiguration {
    private static final int PETSTORE_PORT = 8080;

    @Value("${mb-testframeworks-java.services.petstore-v3.base-url}")
    private String baseUrl;

    @Value("${mb-testframeworks-java.services.petstore-v3.image}")
    private String image;

    private GenericContainer<?> petstore;

    @Value("${mb-testframeworks-java.services.petstore-v3.connection-timeout}")
    private Integer connectionTimeout;

    @Bean
    public PetApi petApi(ObjectMapper objectMapper) {
        return new PetApi(createApiClient(objectMapper));
    }

    /**
     * The public petstore accepts pets with plain string tags (e.g. "tags": ["name"]), which violates its own spec.
     * Read those as a tag with only a name, so one malformed pet does not break the entire response.
     */
    public static ObjectMapper createLenientObjectMapper(ObjectMapper objectMapper) {
        return objectMapper.copy().addHandler(new DeserializationProblemHandler() {
            @Override
            public Object handleMissingInstantiator(DeserializationContext ctxt, Class<?> instClass, ValueInstantiator valueInstantiator, JsonParser p, String msg) throws IOException {
                if (instClass == Tag.class && p.hasToken(JsonToken.VALUE_STRING)) {
                    return new Tag().name(p.getText());
                }
                return NOT_HANDLED;
            }
        });
    }

    private ApiClient createApiClient(ObjectMapper objectMapper) {
        final ApiClient apiClient = new ApiClient();
        apiClient.setBasePath(baseUrl.isBlank() ? startPetstore() : baseUrl);
        apiClient.setConnectTimeout(connectionTimeout);
        apiClient.setHttpClient(createJerseyClient(objectMapper));
        return apiClient;
    }

    private JerseyClient createJerseyClient(ObjectMapper objectMapper) {
        final JerseyClient client = JerseyClientBuilder.createClient();
        JacksonJsonProvider jacksonJsonProvider = new JacksonJsonProvider();
        jacksonJsonProvider.setMapper(createLenientObjectMapper(objectMapper));
        client.register(jacksonJsonProvider, 1);
        client.property("jersey.config.client.connectTimeout", connectionTimeout);
        client.register(new JerseyRequestFilter(PetstoreClientConfiguration.class));
        return client;
    }

    /** Starts the petstore in Docker and returns its base URL. */
    private String startPetstore() {
        if (!DockerClientFactory.instance().isDockerAvailable()) {
            throw new IllegalStateException("The petstore scenarios start a petstore in Docker, but Docker is not available. "
                    + "Start Docker, or set PETSTORE_BASE_URL to use an existing petstore, e.g. https://petstore3.swagger.io/api/v3");
        }
        log.info("starting petstore container '{}'", image);
        petstore = new GenericContainer<>(image)
                .withExposedPorts(PETSTORE_PORT)
                .waitingFor(Wait.forHttp("/api/v3/openapi.json").forStatusCode(200));
        petstore.start();
        String containerUrl = "http://" + petstore.getHost() + ":" + petstore.getMappedPort(PETSTORE_PORT) + "/api/v3";
        log.info("petstore container is running at '{}'", containerUrl);
        return containerUrl;
    }

    @PreDestroy
    public void stopPetstore() {
        // Testcontainers also removes the container when the JVM exits, this just does it sooner
        if (petstore != null) {
            petstore.stop();
        }
    }
}
