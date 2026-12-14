package mb.testframeworks.java.config.clients;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.deser.ValueInstantiator;
import mb.demos.openapi.generated.api.client.petstore.api.PetApi;
import mb.demos.openapi.generated.api.client.petstore.api.PetApiClient;
import mb.demos.openapi.generated.api.client.petstore.client.ApiClient;
import mb.demos.openapi.generated.api.client.petstore.model.Tag;
import mb.testframeworks.java.utils.JerseyRequestFilter;
import org.glassfish.jersey.client.JerseyClient;
import org.glassfish.jersey.client.JerseyClientBuilder;
import org.glassfish.jersey.jackson.internal.jackson.jaxrs.json.JacksonJsonProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Configuration
public class PetstoreClientConfiguration {

    private static final Logger log = LoggerFactory.getLogger(PetstoreClientConfiguration.class);

    @Value("${mb-testframeworks-java.services.petstore-v3.base-url}")
    private String baseUrl;

    @Value("${mb-testframeworks-java.services.petstore-v3.connection-timeout}")
    private Integer connectionTimeout;

    @Bean
    public PetApi petApi(ObjectMapper objectMapper) {
        return new PetApiClient(createApiClient(objectMapper));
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
        apiClient.setBasePath(baseUrl);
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
}
