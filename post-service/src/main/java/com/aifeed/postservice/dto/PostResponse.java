package com.aifeed.postservice.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A live post with its related rows. PostgreSQL assigns the timestamps. */
public record PostResponse(
        UUID id,
        UUID authorId,
        String content,
        Visibility visibility,
        List<Media> media,
        List<String> hashtags,
        List<UUID> mentions,
        Map<String, Object> metadata,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {

    public enum Visibility { PUBLIC, FOLLOWERS, PRIVATE }
    public enum MediaType { IMAGE, VIDEO }
    public record Media(String url, MediaType type, String altText) {}
}
