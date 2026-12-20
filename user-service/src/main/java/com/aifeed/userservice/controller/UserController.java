package com.aifeed.userservice.controller;

import com.aifeed.userservice.exception.ControllerException;
import com.aifeed.userservice.dto.UserAccount;
import com.aifeed.userservice.dto.UserInput;
import com.aifeed.userservice.dto.UserProfile;
import com.aifeed.userservice.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService users;
    private final Map<UUID, byte[]> tokens = new HashMap<>();

    public UserController(UserService users, @Value("${USER_TOKENS:}") String config) {
        this.users = users;
        if (!config.isBlank()) {
            for (String entry : config.split(",", -1)) {
                String[] pair = entry.split("=", 2);
                if (pair.length != 2 || pair[1].isBlank()) {
                    throw new IllegalArgumentException("Expected USER_TOKENS entries of UUID=token");
                }
                UUID id = UUID.fromString(pair[0]);
                byte[] token = pair[1].getBytes(StandardCharsets.UTF_8);
                if (tokens.containsKey(id) || tokens.values().stream().anyMatch(t -> MessageDigest.isEqual(t, token))) {
                    throw new IllegalArgumentException("Duplicate user ID or token");
                }
                tokens.put(id, token);
            }
        }
    }

    private UUID actor(String auth) {
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            byte[] token = auth.substring(7).getBytes(StandardCharsets.UTF_8);
            for (var entry : tokens.entrySet()) {
                if (MessageDigest.isEqual(entry.getValue(), token)) {
                    return entry.getKey();
                }
            }
        }
        throw ControllerException.unauthorized();
    }

    @PostMapping
    public ResponseEntity<UserAccount> create(@RequestHeader(value = "Authorization", required = false) String auth,
                                               @RequestBody UserInput input) {
        UUID id = actor(auth);
        return ResponseEntity.created(URI.create("/api/v1/users/" + id)).cacheControl(CacheControl.noStore())
                .body(users.create(id, input));
    }

    @GetMapping("/{id}")
    public UserProfile get(@PathVariable("id") UUID id) {
        return users.get(id);
    }

    @GetMapping
    public List<UserProfile> list(@RequestParam(value = "limit", defaultValue = "20") int limit,
                                  @RequestParam(value = "offset", defaultValue = "0") int offset) {
        return users.list(limit, offset);
    }

    @GetMapping("/me")
    public ResponseEntity<UserAccount> account(@RequestHeader(value = "Authorization", required = false) String auth) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(users.account(actor(auth)));
    }

    @PutMapping("/me")
    public ResponseEntity<UserAccount> replace(@RequestHeader(value = "Authorization", required = false) String auth,
                                               @RequestBody UserInput input) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(users.replace(actor(auth), input));
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "Authorization", required = false) String auth) {
        users.delete(actor(auth));
    }
}
