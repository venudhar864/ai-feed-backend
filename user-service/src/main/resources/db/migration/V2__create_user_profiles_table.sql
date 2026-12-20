CREATE TABLE user_service.user_profiles (
    user_id uuid PRIMARY KEY REFERENCES user_service.users(id) ON DELETE CASCADE,
    display_name text CHECK (btrim(display_name) <> ''),
    bio text,
    avatar_url text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);
