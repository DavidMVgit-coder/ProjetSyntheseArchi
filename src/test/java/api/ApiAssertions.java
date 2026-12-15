package api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ApiAssertions {

    private static final ObjectMapper JSON = new ObjectMapper();

    private ApiAssertions() {
    }

    static void assertError(HttpResponse<String> response, int status, String code) throws IOException {
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"),
                response.body());
        JsonNode error = JSON.readTree(response.body());
        assertEquals(code, error.path("error").asText(), response.body());
        assertFalse(error.path("description").asText().isBlank(), response.body());
        assertEquals(2, error.size(), response.body());
    }
}
