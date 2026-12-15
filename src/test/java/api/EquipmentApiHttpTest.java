package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import hero.api.EquipmentResource;
import hero.application.getEquipment.GetEquipmentUseCase;
import hero.application.listEquipment.ListEquipmentUseCase;
import hero.application.port.EquipmentCatalog;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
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
import java.security.Principal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EquipmentApiHttpTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String EQUIPMENT_PATH = "/equipment";
    private static final String DAGGER_JSON = """
            {"id":"dagger","name":"Dague","type":"WEAPON","damageDie":"1d4","ability":"DEXTERITY"}
            """;

    @Test
    void returnsTheEquipmentCatalogAsJson() throws Exception {
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), EQUIPMENT_PATH);

        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        JsonNode equipment = JSON.readTree(response.body());
        assertTrue(equipment.isArray());
        assertEquals(9, equipment.size());
        assertContains(equipment, DAGGER_JSON);
        assertContains(equipment, """
                {"id":"longsword","name":"Épée longue","type":"WEAPON","damageDie":"1d8","ability":"STRENGTH"}
                """);
        assertContains(equipment, """
                {"id":"leather-armor","name":"Armure de cuir","type":"ARMOR","category":"LIGHT",
                 "baseArmorClass":11,"ability":"DEXTERITY"}
                """);
        assertContains(equipment, """
                {"id":"chain-mail","name":"Armure de mailles","type":"ARMOR","category":"HEAVY",
                 "baseArmorClass":16,"ability":null}
                """);
        assertContains(equipment, """
                {"id":"healing-potion","name":"Potion de soin","type":"POTION","healing":"2d4 + 2"}
                """);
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
        assertEquals(JSON.readTree(DAGGER_JSON), JSON.readTree(response.body()));
    }

    @Test
    void returns404ForAnUnknownEquipmentId() throws Exception {
        String path = EQUIPMENT_PATH + "/unknown";
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), path);

        assertEquals(404, response.statusCode(), response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals("EQUIPMENT_NOT_FOUND", error.path("error").asText());
    }

    private void assertContains(JsonNode equipment, String expectedJson) throws Exception {
        JsonNode expected = JSON.readTree(expectedJson);
        assertTrue(StreamSupport.stream(equipment.spliterator(), false).anyMatch(expected::equals),
                "Équipement absent du catalogue : " + expectedJson);
    }

    @Test
    void theCatalogRequiresAnAuthenticatedPlayer() throws Exception {
        HttpResponse<String> response = getEquipment(new ApiConfiguration(), EQUIPMENT_PATH, null);

        assertEquals(401, response.statusCode(), response.body());
        assertEquals("NOT_AUTHENTICATED", JSON.readTree(response.body()).path("error").asText());
    }

    private HttpResponse<String> getEquipment(ResourceConfig configuration, String path) throws Exception {
        return getEquipment(configuration, path, UUID.randomUUID().toString());
    }

    private HttpResponse<String> getEquipment(ResourceConfig configuration, String path, String playerId)
            throws Exception {
        configuration.register(new TestAuthenticationFilter());
        HttpServer server = GrizzlyHttpServerFactory.createHttpServer(URI.create("http://127.0.0.1:0/"), configuration);
        try (HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build()) {
            int port = server.getListeners().iterator().next().getPort();
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                    .timeout(Duration.ofSeconds(5))
                    .GET();
            if (playerId != null) {
                request.header("Authorization", "Bearer " + playerId);
            }
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } finally {
            server.shutdownNow();
        }
    }

    @Priority(Priorities.AUTHENTICATION)
    private static final class TestAuthenticationFilter implements ContainerRequestFilter {

        @Override
        public void filter(ContainerRequestContext requestContext) {
            String authorization = requestContext.getHeaderString("Authorization");
            if (authorization == null) {
                return;
            }
            String playerId = authorization.substring("Bearer ".length());
            requestContext.setSecurityContext(new SecurityContext() {
                @Override
                public Principal getUserPrincipal() {
                    return () -> playerId;
                }

                @Override
                public boolean isUserInRole(String role) {
                    return false;
                }

                @Override
                public boolean isSecure() {
                    return false;
                }

                @Override
                public String getAuthenticationScheme() {
                    return "TEST";
                }
            });
        }
    }
}
