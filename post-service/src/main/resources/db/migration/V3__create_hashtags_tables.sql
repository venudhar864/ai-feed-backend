-- Store the tag without its leading # and preserve the original casing.
CREATE TABLE post_service.hashtags (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name text NOT NULL CHECK (name ~ '^[^#[:space:]]+$'),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX hashtags_name_ci_idx ON post_service.hashtags (lower(name));

CREATE TABLE post_service.post_hashtags (
    post_id uuid NOT NULL REFERENCES post_service.posts(id) ON DELETE CASCADE,
    hashtag_id uuid NOT NULL REFERENCES post_service.hashtags(id) ON DELETE CASCADE,
    PRIMARY KEY (post_id, hashtag_id)
);
