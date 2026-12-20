package com.aifeed.userservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "USER_DB_TEST", matches = "true")
class UserApiTests {
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    @DynamicPropertySource
    static void tokens(DynamicPropertyRegistry registry) {
        registry.add("USER_TOKENS", () -> ALICE + "=alice," + BOB + "=bob");
    }

    @Value("${local.server.port}") int port;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    private final HttpClient client = HttpClient.newHttpClient();

    private JsonNode request(String method, String path, String token, String body, int expected) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/users" + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        var response = client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + path + response.body());
        if (expected == 201) {
            assertEquals("/api/v1/users/" + ALICE, response.headers().firstValue("Location").orElseThrow());
        }
        if (expected == 204) {
            assertEquals("", response.body());
            return null;
        }
        return json.readTree(response.body());
    }

    @Test
    void accountLifecycle() throws Exception {
        String body = """
                {"username":"%s","email":"%s@example.org","displayName":" Alice ","bio":"Hello"}
                """.formatted(ALICE, ALICE);
        try {
            var created = request("POST", "", "alice", body, 201);
            assertEquals(ALICE.toString(), created.at("/profile/id").asString());
            assertEquals("Alice", created.at("/profile/displayName").asString());
            assertEquals(ALICE + "@example.org", created.get("email").asString());
            assertEquals(created, request("GET", "/me", "alice", null, 200));
            var profile = request("GET", "/" + ALICE, null, null, 200);
            assertEquals(created.get("profile"), profile);
            assertFalse(profile.has("email"));
            var page = request("GET", "?limit=1", null, null, 200);
            assertEquals(profile, page.get(0));
            assertEquals("USER_CONFLICT", request("POST", "", "bob", body.replace(ALICE.toString(),
                    ALICE.toString().toUpperCase(java.util.Locale.ROOT)), 409).get("code").asString());
            assertEquals("USER_NOT_FOUND", request("PUT", "/me", "bob", body, 404).get("code").asString());
            var updated = request("PUT", "/me", "alice", body.replace(",\"bio\":\"Hello\"", "")
                    .replace(" Alice ", "Updated"), 200);
            assertTrue(updated.at("/profile/bio").isNull());
            assertEquals("Updated", updated.at("/profile/displayName").asString());
            request("DELETE", "/me", "alice", null, 204);
            assertEquals("USER_NOT_FOUND", request("GET", "/" + ALICE, null, null, 404).get("code").asString());
            request("DELETE", "/me", "alice", null, 404);
            assertEquals(List.of("USER_CREATED", "USER_DELETED", "USER_UPDATED"), db.queryForList(
                    "SELECT event_type FROM user_service.user_outbox WHERE user_id = ? ORDER BY event_type",
                    String.class, ALICE));
            assertEquals(0, db.queryForObject("SELECT count(*) FROM user_service.user_outbox WHERE user_id = ?",
                    Integer.class, BOB));
        } finally {
            db.update("DELETE FROM user_service.user_outbox WHERE user_id IN (?, ?)", ALICE, BOB);
            db.update("DELETE FROM user_service.users WHERE id IN (?, ?)", ALICE, BOB);
        }
    }
}
