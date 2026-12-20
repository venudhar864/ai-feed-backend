package com.aifeed.postservice.controller;

import com.aifeed.postservice.exception.PostException;
import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;
import com.aifeed.postservice.service.PostService;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/posts")
public class PostController {
    private final PostService posts;
    private final Map<UUID, byte[]> tokens = new HashMap<>();

    public PostController(PostService posts, @Value("${POST_TOKENS:}") String config) {
        this.posts = posts;
        if (!config.isBlank()) {
            for (String entry : config.split(",")) {
                String[] pair = entry.split("=", 2);
                if (pair.length != 2 || pair[1].isBlank()) {
                    throw new IllegalArgumentException("Expected POST_TOKENS entries of UUID=token");
                }
                tokens.put(UUID.fromString(pair[0]), pair[1].getBytes(StandardCharsets.UTF_8));
            }
        }
    }

    private UUID actor(String header, boolean required) {
        if (header == null && !required) {
            return null;
        }
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            byte[] token = header.substring(7).getBytes(StandardCharsets.UTF_8);
            for (var entry : tokens.entrySet()) {
                if (MessageDigest.isEqual(entry.getValue(), token)) {
                    return entry.getKey();
                }
            }
        }
        throw new PostException(PostException.Code.UNAUTHORIZED, "A valid bearer token is required.");
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(@RequestHeader(value = "Authorization", required = false) String auth,
                                    @RequestBody PostInput input) {
        UUID id = UUID.randomUUID();
        PostResponse post = posts.create(id, actor(auth, true), input);
        return ResponseEntity.created(URI.create("/api/v1/posts/" + id)).body(post);
    }

    @GetMapping("/{id}")
    public PostResponse get(@PathVariable("id") UUID id,
                 @RequestHeader(value = "Authorization", required = false) String auth) {
        return posts.get(id, actor(auth, false));
    }

    @GetMapping
    public List<PostResponse> list(@RequestHeader(value = "Authorization", required = false) String auth,
                        @RequestParam(value = "authorId", required = false) UUID author,
                        @RequestParam(value = "hashtag", required = false) String tag,
                        @RequestParam(value = "limit", defaultValue = "20") int limit,
                        @RequestParam(value = "offset", defaultValue = "0") int offset) {
        return posts.list(actor(auth, false), author, tag, limit, offset);
    }

    @PutMapping("/{id}")
    public PostResponse replace(@PathVariable("id") UUID id,
                     @RequestHeader(value = "Authorization", required = false) String auth,
                     @RequestBody PostInput input) {
        return posts.replace(id, actor(auth, true), input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") UUID id,
                @RequestHeader(value = "Authorization", required = false) String auth) {
        posts.delete(id, actor(auth, true));
    }
}
