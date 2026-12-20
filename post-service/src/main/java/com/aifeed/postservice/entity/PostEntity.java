package com.aifeed.postservice.entity;

import com.aifeed.postservice.dto.PostResponse.Visibility;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "posts", schema = "post_service")
public class PostEntity {
    @Id
    private UUID id;
    @Column(name = "author_id", nullable = false, updatable = false)
    private UUID authorId;
    private String content;
    @Enumerated(EnumType.STRING)
    private Visibility visibility;
    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    protected PostEntity() {}

    public PostEntity(UUID id, UUID authorId, String content, Visibility visibility) {
        this.id = id;
        this.authorId = authorId;
        this.content = content;
        this.visibility = visibility == null ? Visibility.PUBLIC : visibility;
    }
}
