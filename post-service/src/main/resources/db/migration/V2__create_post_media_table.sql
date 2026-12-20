CREATE TABLE post_service.post_media (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    post_id uuid NOT NULL REFERENCES post_service.posts(id) ON DELETE CASCADE,
    media_url text NOT NULL CHECK (btrim(media_url) <> ''),
    media_type text NOT NULL CHECK (media_type IN ('IMAGE', 'VIDEO')),
    alt_text text,
    position integer NOT NULL DEFAULT 0 CHECK (position >= 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (post_id, position)
);
