package com.aifeed.postservice.repository;

import com.aifeed.postservice.entity.PostEntity;
import com.aifeed.postservice.entity.PostOutboxEntity;

import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;

import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
class PostJpaOperationsImpl implements PostJpaOperations {
    // Aggregate each relationship separately to avoid multiplying rows across joins.
    private static final String SELECT = """
            SELECT CAST(jsonb_build_object(
                'id', p.id, 'authorId', p.author_id, 'content', p.content,
                'visibility', p.visibility, 'createdAt', p.created_at, 'updatedAt', p.updated_at,
                'media', COALESCE((SELECT jsonb_agg(jsonb_build_object(
                    'url', m.media_url, 'type', m.media_type, 'altText', m.alt_text)
                    ORDER BY m.position) FROM post_media m WHERE m.post_id = p.id), '[]'),
                'hashtags', COALESCE((SELECT jsonb_agg(h.name ORDER BY h.name)
                    FROM post_hashtags ph JOIN hashtags h ON h.id = ph.hashtag_id
                    WHERE ph.post_id = p.id), '[]'),
                'mentions', COALESCE((SELECT jsonb_agg(mentioned_user_id ORDER BY mentioned_user_id)
                    FROM post_mentions WHERE post_id = p.id), '[]'),
                'metadata', (SELECT metadata FROM post_metadata WHERE post_id = p.id)
            ) AS text)
            FROM posts p
            WHERE p.deleted_at IS NULL AND (p.visibility = 'PUBLIC' OR p.author_id = CAST(:viewer AS uuid))
            """;

    private final EntityManager em;

    private final ObjectMapper json;

    PostJpaOperationsImpl(EntityManager em, ObjectMapper json) {
        this.em = em;

        this.json = json;
    }

    @Override
    public Optional<PostResponse> get(UUID id, UUID viewer) {
        Query query = em.createNativeQuery(SELECT + " AND p.id = :id")
                .setParameter("viewer", viewer).setParameter("id", id);
        return read(query).stream().findFirst();
    }

    @Override
    public List<PostResponse> list(UUID viewer, UUID author, String tag, int limit, int offset) {
        String sql = SELECT;
        if (author != null) {
            sql += " AND p.author_id = :author";
        }
        if (tag != null) {
            sql += """
                     AND EXISTS (SELECT 1 FROM post_hashtags ph JOIN hashtags h ON h.id = ph.hashtag_id
                                 WHERE ph.post_id = p.id AND lower(h.name) = lower(:tag))
                    """;
        }
        Query query = em.createNativeQuery(sql + " ORDER BY p.created_at DESC, p.id DESC")
                .setParameter("viewer", viewer).setFirstResult(offset).setMaxResults(limit);
        if (author != null) {
            query.setParameter("author", author);
        }
        if (tag != null) {
            query.setParameter("tag", tag);
        }
        return read(query);
    }

    private List<PostResponse> read(Query query) {
        List<?> rows = query.getResultList();
        return rows.stream().map(row -> json.readValue((String) row, PostResponse.class)).toList();
    }

    @Override
    public void insert(PostEntity post) {
        em.persist(post);
    }

    private void execute(String sql, Object... params) {
        Query query = em.createNativeQuery(sql);
        for (int i = 0; i < params.length; i++) {
            query.setParameter(i + 1, params[i]);
        }
        query.executeUpdate();
    }

    @Override
    public void clearLinks(UUID id) {
        execute("DELETE FROM post_media WHERE post_id = ?", id);
        execute("DELETE FROM post_hashtags WHERE post_id = ?", id);
        execute("DELETE FROM post_mentions WHERE post_id = ?", id);
    }

    @Override
    public void insertLinks(UUID id, PostInput post) {
        int position = 0;
        for (var item : post.media()) {
            execute("""
                    INSERT INTO post_media(post_id, media_url, media_type, alt_text, position)
                    VALUES (?, ?, ?, ?, ?)
                    """, id, item.url(), item.type().name(), item.altText(), position++);
        }
        for (String tag : post.hashtags().stream().sorted().toList()) {
            execute("INSERT INTO hashtags(name) VALUES (?) ON CONFLICT DO NOTHING", tag);
            execute("""
                    INSERT INTO post_hashtags(post_id, hashtag_id)
                    SELECT ?, id FROM hashtags WHERE lower(name) = lower(?) ON CONFLICT DO NOTHING
                    """, id, tag);
        }
        for (UUID mention : post.mentions()) {
            execute("""
                    INSERT INTO post_mentions(post_id, mentioned_user_id) VALUES (?, ?)
                    ON CONFLICT DO NOTHING
                    """, id, mention);
        }
    }

    @Override
    public void upsertMetadata(UUID id, Map<String, Object> metadata) {
        execute("""
                INSERT INTO post_metadata(post_id, metadata) VALUES (?, CAST(? AS jsonb))
                ON CONFLICT (post_id) DO UPDATE SET metadata = excluded.metadata
                """, id, json.writeValueAsString(metadata));
    }

    @Override
    public void deleteMetadata(UUID id) {
        execute("DELETE FROM post_metadata WHERE post_id = ?", id);
    }

    @Override
    public void event(PostOutboxEntity event) {
        em.persist(event);
        em.flush();
    }
}

