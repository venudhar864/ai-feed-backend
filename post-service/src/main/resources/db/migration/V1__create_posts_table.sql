-- User IDs belong to user-service. A media-only post can omit content.
CREATE TABLE post_service.posts (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    author_id uuid NOT NULL,
    content text CHECK (btrim(content) <> ''),
    visibility text NOT NULL DEFAULT 'PUBLIC'
        CHECK (visibility IN ('PUBLIC', 'FOLLOWERS', 'PRIVATE')),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);
