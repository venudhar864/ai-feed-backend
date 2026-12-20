package com.aifeed.userservice.dto;

import java.util.UUID;

public record UserProfile(UUID id, String username, String displayName, String bio, String avatarUrl) {}
