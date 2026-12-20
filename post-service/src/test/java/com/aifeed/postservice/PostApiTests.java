package com.aifeed.postservice;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "POST_DB_TEST", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "POST_TOKENS=00000000-0000-0000-0000-000000000001=alice,00000000-0000-0000-0000-000000000002=bob")
class PostApiTests {
    @Value("${local.server.port}") int port;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;
    private final HttpClient client = HttpClient.newHttpClient();

    private JsonNode request(String method, String path, String token, String body, int expected) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/posts" + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        var response = client.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), method + path + response.body());
        return response.body().isBlank() ? null : json.readTree(response.body());
    }

    @Test
    void errorResponsesUseStableCodes() throws Exception {
        assertEquals("INVALID_REQUEST", request("GET", "/bad-id", null, null, 400).get("code").asString());
        assertEquals("INVALID_REQUEST", request("POST", "", "alice", "{", 400).get("code").asString());
        assertEquals("Supply content or media", request("POST", "", "alice", "{}", 400).get("message").asString());
        assertEquals("UNAUTHORIZED", request("GET", "", "invalid", null, 401).get("code").asString());
        assertEquals("INVALID_REQUEST", request("GET", "?limit=0", null, null, 400).get("code").asString());
        assertEquals("POST_NOT_FOUND", request("GET", "/" + UUID.randomUUID(), null, null, 404)
                .get("code").asString());
    }

    @Test
    void postLifecycle() throws Exception {
        request("POST", "", null, "{}", 400);
        request("POST", "", null, "{\"content\":\"hello\"}", 401);
        request("POST", "", "alice", "{\"content\":\"  \"}", 400);
        request("GET", "?limit=101", null, null, 400);
        String tag = UUID.randomUUID().toString();
        var post = request("POST", "", "alice", """
                {"media":[{"type":"IMAGE","url":"https://example.org/img"}],
                 "mentions":["00000000-0000-0000-0000-000000000002"],
                 "hashtags":["%s","%s"],"metadata":{"source":"mobile"}}
                """.formatted(tag, tag.toUpperCase()), 201);
        String id = post.get("id").asString();
        String path = "/" + id;
        assertEquals(1, post.get("hashtags").size());
        assertEquals(1, post.get("mentions").size());
        assertEquals("mobile", post.at("/metadata/source").asString());
        assertEquals(post, request("GET", path, null, null, 200));
        String filter = "?hashtag=" + tag + "&authorId=" + post.get("authorId").asString();
        assertEquals(post, request("GET", filter, null, null, 200).get(0));
        request("DELETE", path, "bob", null, 404);
        String edit = "{\"content\":\"edited\",\"visibility\":\"PRIVATE\"}";
        request("PUT", path, "bob", edit, 404);
        var updated = request("PUT", path, "alice", edit, 200);
        assertEquals(0, updated.get("media").size());
        assertTrue(updated.get("metadata").isNull());
        assertEquals(updated, request("GET", path, "alice", null, 200));
        var replacement = request("PUT", path, "alice", "{\"content\":\"still private\"}", 200);
        assertEquals("PRIVATE", replacement.get("visibility").asString());
        request("GET", path, "bob", null, 404);
        request("GET", path, null, null, 404);
        request("DELETE", path, "alice", null, 204);
        request("GET", path, "alice", null, 404);
        assertEquals(4, db.queryForObject("SELECT count(*) FROM post_outbox WHERE post_id = ?",
                Integer.class, UUID.fromString(id)));
    }
}
