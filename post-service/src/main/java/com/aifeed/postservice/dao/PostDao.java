package com.aifeed.postservice.dao;

import com.aifeed.postservice.exception.DaoException;
import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;
import com.aifeed.postservice.entity.PostEntity;
import com.aifeed.postservice.entity.PostOutboxEntity;
import com.aifeed.postservice.repository.PostJpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

@Component
public class PostDao {
    private final PostJpaRepository repository;

    public PostDao(PostJpaRepository repository) {
        this.repository = repository;
    }

    public Optional<PostResponse> get(UUID id, UUID viewer) {
        return execute(() -> repository.get(id, viewer));
    }

    public List<PostResponse> list(UUID viewer, UUID author, String tag, int limit, int offset) {
        return execute(() -> repository.list(viewer, author, tag, limit, offset));
    }

    public void create(UUID id, UUID actor, PostInput input) {
        execute(() -> {
            repository.insert(new PostEntity(id, actor, input.content(), input.visibility()));
            repository.insertLinks(id, input);
            if (input.metadata() != null) {
                repository.upsertMetadata(id, input.metadata());
            }
            repository.event(new PostOutboxEntity(id, actor, PostOutboxEntity.EventType.POST_CREATED));
            return null;
        });
    }

    public boolean replace(UUID id, UUID actor, PostInput input) {
        return execute(() -> {
            if (repository.updateOwned(id, actor, input.content(), input.visibility()) != 1) {
                return false;
            }
            repository.clearLinks(id);
            repository.insertLinks(id, input);
            if (input.metadata() == null) {
                repository.deleteMetadata(id);
            } else {
                repository.upsertMetadata(id, input.metadata());
            }
            repository.event(new PostOutboxEntity(id, actor, PostOutboxEntity.EventType.POST_UPDATED));
            return true;
        });
    }

    public boolean delete(UUID id, UUID actor) {
        return execute(() -> {
            if (repository.deleteOwned(id, actor, java.time.OffsetDateTime.now()) != 1) {
                return false;
            }
            repository.event(new PostOutboxEntity(id, actor, PostOutboxEntity.EventType.POST_DELETED));
            return true;
        });
    }

    private <T> T execute(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException | JacksonException ex) {
            throw new DaoException(ex);
        }
    }
}
