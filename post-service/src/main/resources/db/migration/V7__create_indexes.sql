CREATE INDEX posts_author_recent_idx
    ON post_service.posts (author_id, created_at DESC, id DESC)
    WHERE deleted_at IS NULL;

CREATE INDEX posts_public_recent_idx
    ON post_service.posts (created_at DESC, id DESC)
    WHERE deleted_at IS NULL AND visibility = 'PUBLIC';

CREATE INDEX post_hashtags_tag_idx
    ON post_service.post_hashtags (hashtag_id, post_id);

CREATE INDEX post_mentions_user_idx
    ON post_service.post_mentions (mentioned_user_id, created_at DESC, post_id);

CREATE INDEX post_outbox_pending_idx
    ON post_service.post_outbox (available_at, created_at, id)
    WHERE published_at IS NULL;
