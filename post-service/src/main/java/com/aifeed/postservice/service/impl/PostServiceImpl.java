package com.aifeed.postservice.service.impl;

import com.aifeed.postservice.exception.DaoException;
import com.aifeed.postservice.exception.ServiceException;
import com.aifeed.postservice.dao.PostDao;
import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;
import com.aifeed.postservice.service.PostService;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostServiceImpl implements PostService {
    private final PostDao dao;

    public PostServiceImpl(PostDao dao) {
        this.dao = dao;
    }

    @Override
    public PostResponse get(UUID id, UUID viewer) {
        return execute(() -> findVisible(id, viewer));
    }

    @Override
    public List<PostResponse> list(UUID viewer, UUID author, String tag, int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0) {
            throw ServiceException.invalidPagination();
        }
        return execute(() -> dao.list(viewer, author, tag, limit, offset));
    }

    @Override
    @Transactional
    public PostResponse create(UUID id, UUID actor, PostInput input) {
        return execute(() -> {
            dao.create(id, actor, input);
            return findVisible(id, actor);
        });
    }

    @Override
    @Transactional
    public PostResponse replace(UUID id, UUID actor, PostInput input) {
        return execute(() -> {
            if (!dao.replace(id, actor, input)) {
                throw ServiceException.postNotFound();
            }
            return findVisible(id, actor);
        });
    }

    @Override
    @Transactional
    public void delete(UUID id, UUID actor) {
        if (!execute(() -> dao.delete(id, actor))) {
            throw ServiceException.postNotFound();
        }
    }

    private PostResponse findVisible(UUID id, UUID viewer) {
        return dao.get(id, viewer).orElseThrow(ServiceException::postNotFound);
    }

    private <T> T execute(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DaoException ex) {
            throw new ServiceException(ex);
        }
    }
}
