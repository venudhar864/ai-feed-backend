package com.aifeed.postservice.service;

import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;

import java.util.List;
import java.util.UUID;


public interface PostService {
    PostResponse get(UUID id, UUID viewer);

    List<PostResponse> list(UUID viewer, UUID author, String tag, int limit, int offset);

    PostResponse create(UUID id, UUID actor, PostInput input);

    PostResponse replace(UUID id, UUID actor, PostInput input);

    void delete(UUID id, UUID actor);
}
