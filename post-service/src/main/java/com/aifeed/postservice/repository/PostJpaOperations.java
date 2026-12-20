package com.aifeed.postservice.repository;

import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;
import com.aifeed.postservice.entity.PostEntity;
import com.aifeed.postservice.entity.PostOutboxEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Custom Spring Data fragment for PostgreSQL projections and related rows. */
public interface PostJpaOperations {
    Optional<PostResponse> get(UUID id, UUID viewer);

    List<PostResponse> list(UUID viewer, UUID author, String tag, int limit, int offset);

    void insert(PostEntity post);

    void clearLinks(UUID id);

    void insertLinks(UUID id, PostInput post);

    void upsertMetadata(UUID id, Map<String, Object> metadata);

    void deleteMetadata(UUID id);

    void event(PostOutboxEntity event);
}
