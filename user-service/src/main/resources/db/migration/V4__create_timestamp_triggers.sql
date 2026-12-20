CREATE FUNCTION user_service.set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := statement_timestamp();
    RETURN NEW;
END;
$$;

CREATE TRIGGER users_set_updated_at
    BEFORE UPDATE ON user_service.users
    FOR EACH ROW EXECUTE FUNCTION user_service.set_updated_at();

CREATE TRIGGER user_profiles_set_updated_at
    BEFORE UPDATE ON user_service.user_profiles
    FOR EACH ROW EXECUTE FUNCTION user_service.set_updated_at();
