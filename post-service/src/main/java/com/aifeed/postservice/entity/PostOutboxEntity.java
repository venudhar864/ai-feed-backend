package com.aifeed.postservice.entity;

import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "post_outbox", schema = "post_service")
public class PostOutboxEntity {
    public enum EventType { POST_CREATED, POST_UPDATED, POST_DELETED }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "post_id")
    private UUID postId;
    @Enumerated(EnumType.STRING)
    @Column(name = "event_type")
    private EventType eventType;
    @Column(columnDefinition = "jsonb")
    @org.hibernate.annotations.ColumnTransformer(write = "cast(? as jsonb)")
    private String payload;

    protected PostOutboxEntity() {}

    public PostOutboxEntity(UUID postId, UUID authorId, EventType eventType) {
        this.postId = postId;
        this.eventType = eventType;
        this.payload = "{\"postId\":\"" + postId + "\",\"authorId\":\"" + authorId + "\"}";
    }
}
