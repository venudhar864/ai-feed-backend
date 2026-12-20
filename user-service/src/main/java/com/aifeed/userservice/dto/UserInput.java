package com.aifeed.userservice.dto;

import com.aifeed.userservice.exception.ValidationException;

import java.net.URI;
import java.util.regex.Pattern;

public record UserInput(String username, String email, String displayName, String bio, String avatarUrl) {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.-]{1,64}");
    private static final Pattern EMAIL = Pattern.compile("(?U)[^@\\s]+@[^@\\s.]+(?:\\.[^@\\s.]+)+");

    public UserInput {
        username = clean(username, 64);
        email = clean(email, 254);
        displayName = clean(displayName, 100);
        bio = clean(bio, 1000);
        avatarUrl = clean(avatarUrl, 2048);
        if (username == null || !NAME.matcher(username).matches()
                || email == null || !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Invalid username or email");
        }
        if (avatarUrl != null) {
            URI uri;
            try {
                uri = URI.create(avatarUrl);
            } catch (IllegalArgumentException ex) {
                throw new ValidationException("Invalid avatar URL");
            }
            if (uri.getHost() == null || uri.getUserInfo() != null
                    || !("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))) {
                throw new ValidationException("Invalid avatar URL");
            }
        }
    }

    private static String clean(String value, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.length() > max || trimmed.indexOf('\0') >= 0) {
            throw new ValidationException("Invalid user field");
        }
        return trimmed;
    }
}
