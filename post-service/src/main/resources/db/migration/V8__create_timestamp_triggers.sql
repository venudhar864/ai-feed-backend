CREATE FUNCTION post_service.set_updated_at()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := statement_timestamp();
    RETURN NEW;
END;
$$;

CREATE TRIGGER posts_set_updated_at
    BEFORE UPDATE ON post_service.posts
    FOR EACH ROW EXECUTE FUNCTION post_service.set_updated_at();

CREATE TRIGGER post_media_set_updated_at
    BEFORE UPDATE ON post_service.post_media
    FOR EACH ROW EXECUTE FUNCTION post_service.set_updated_at();

CREATE TRIGGER post_metadata_set_updated_at
    BEFORE UPDATE ON post_service.post_metadata
    FOR EACH ROW EXECUTE FUNCTION post_service.set_updated_at();
