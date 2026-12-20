package com.aifeed.userservice.dto;

import java.time.OffsetDateTime;

public record UserAccount(UserProfile profile, String email, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
