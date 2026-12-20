CREATE TABLE post_service.post_mentions (
    post_id uuid NOT NULL REFERENCES post_service.posts(id) ON DELETE CASCADE,
    mentioned_user_id uuid NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (post_id, mentioned_user_id)
);
