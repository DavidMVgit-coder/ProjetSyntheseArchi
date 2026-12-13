package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.api.EquipmentResource;
import hero.application.getEquipment.GetEquipmentUseCase;
import hero.application.listEquipment.ListEquipmentUseCase;
import hero.application.port.EquipmentCatalog;
import org.glassfish.grizzly.http.server.HttpServer;
import org.glassfish.hk2.utilities.binding.AbstractBinder;
import org.glassfish.jersey.grizzly2.httpserver.GrizzlyHttpServerFactory;
import org.glassfish.jersey.jackson.JacksonFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EquipmentApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String EQUIPMENT_PATH = "/equipment";
    private static final JsonNode DAGGER = JSON.createObjectNode()
            .put("id", "dagger")
            .put("name", "Dague")
            .put("type", "WEAPON");

    @Test
    void returnsTheEquipmentCatalogAsJson() throws Exception {
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), EQUIPMENT_PATH);

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode equipment = JSON.readTree(response.body());
        assertTrue(equipment.isArray());
        assertEquals(9, equipment.size());
        assertTrue(StreamSupport.stream(equipment.spliterator(), false).anyMatch(DAGGER::equals));
    }

    @Test
    void returnsAnEmptyJsonArrayWhenTheCatalogIsEmpty() throws Exception {
        EquipmentCatalog emptyCatalog = mock(EquipmentCatalog.class);
        when(emptyCatalog.findAll()).thenReturn(List.of());
        ResourceConfig configuration = new ResourceConfig(EquipmentResource.class, JsonConfiguration.class);
        configuration.register(JacksonFeature.withoutExceptionMappers());
        configuration.register(new AbstractBinder() {
            @Override
            protected void configure() {
                bind(new ListEquipmentUseCase(emptyCatalog)).to(ListEquipmentUseCase.class);
                bind(new GetEquipmentUseCase(emptyCatalog)).to(GetEquipmentUseCase.class);
            }
        });

        HttpResponse<String> response = getEquipment(configuration, EQUIPMENT_PATH);

        assertEquals(200, response.statusCode(), response.body());
        assertEquals(JSON.readTree("[]"), JSON.readTree(response.body()));
    }

    @Test
    void returnsTheSameEquipmentDetailsAsTheCatalog() throws Exception {
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), EQUIPMENT_PATH + "/dagger");

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        assertEquals(DAGGER, JSON.readTree(response.body()));
    }

    @Test
    void returns404ForAnUnknownEquipmentId() throws Exception {
        String path = EQUIPMENT_PATH + "/unknown";
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), path);

        assertEquals(404, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(404, error.path("status").asInt());
        assertEquals("EQUIPMENT_NOT_FOUND", error.path("code").asText());
        assertEquals(path, error.path("path").asText());
    }

    private HttpResponse<String> getEquipment(ResourceConfig configuration, String path) throws Exception {
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            int port = server.getListeners().iterator().next().getPort();
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        } finally {
            server.shutdownNow();
        }
    }
}
