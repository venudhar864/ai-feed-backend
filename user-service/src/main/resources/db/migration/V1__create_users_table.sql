CREATE TABLE user_service.users (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    username text NOT NULL CHECK (username <> '' AND username !~ '[[:space:]]'),
    email text NOT NULL CHECK (email <> '' AND email !~ '[[:space:]]'),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    deleted_at timestamptz
);

-- Reserve identifiers while an account is soft deleted.
CREATE UNIQUE INDEX users_username_lower_idx ON user_service.users (lower(username));
CREATE UNIQUE INDEX users_email_lower_idx ON user_service.users (lower(email));
