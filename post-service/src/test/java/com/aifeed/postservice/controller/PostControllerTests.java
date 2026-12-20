package com.aifeed.postservice.controller;

import com.aifeed.postservice.dao.PostDao;
import com.aifeed.postservice.dto.PostInput;
import com.aifeed.postservice.dto.PostResponse;
import com.aifeed.postservice.exception.PostExceptionHandler;
import com.aifeed.postservice.service.impl.PostServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PostControllerTests {
    private static final String PATH = "/api/v1/posts";
    private final UUID actor = UUID.randomUUID();
    private final UUID id = UUID.randomUUID();
    private final PostDao dao = mock(PostDao.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
                    new PostController(new PostServiceImpl(dao), actor + "=test"))
            .setControllerAdvice(new PostExceptionHandler())
            .build();

    private PostResponse postResponse(UUID postId) {
        return new PostResponse(postId, actor, "hello", PostResponse.Visibility.PUBLIC,
                List.of(), List.of(), List.of(), null, null, null);
    }

    @Test
    void createReturnsLocationMatchingTheSavedPost() throws Exception {
        when(dao.get(any(UUID.class), eq(actor))).thenAnswer(call ->
                Optional.of(postResponse(call.getArgument(0))));
        var result = mvc.perform(post(PATH).header("Authorization", "bearer test")
                        .contentType("application/json").content("{\"content\":\" hello \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").value(actor.toString()))
                .andReturn();

        var location = result.getResponse().getHeader("Location");
        var created = UUID.fromString(location.substring(PATH.length() + 1));
        header().string("Location", PATH + "/" + created).match(result);
        jsonPath("$.id").value(created.toString()).match(result);
        var order = inOrder(dao);
        order.verify(dao).create(created, actor, new PostInput("hello", null, null, null, null, null));
        order.verify(dao).get(created, actor);
    }

    @Test
    void anonymousListUsesDefaultPage() throws Exception {
        when(dao.list(null, null, null, 20, 0)).thenReturn(List.of(postResponse(id)));
        mvc.perform(get(PATH)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()));
    }

    @ParameterizedTest
    @CsvSource({"1,0", "100,5"})
    void listForwardsViewerFiltersAndPage(int limit, int offset) throws Exception {
        when(dao.list(actor, id, "java", limit, offset)).thenReturn(List.of(postResponse(id)));
        mvc.perform(get(PATH).header("Authorization", "Bearer test")
                        .param("authorId", id.toString()).param("hashtag", "java")
                        .param("limit", String.valueOf(limit)).param("offset", String.valueOf(offset)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].content").value("hello"));
    }

    @ParameterizedTest
    @CsvSource({"0,0", "101,0", "20,-1"})
    void invalidPagesNeverReachStorage(int limit, int offset) throws Exception {
        mvc.perform(get(PATH).param("limit", String.valueOf(limit)).param("offset", String.valueOf(offset)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(dao);
    }

    @Test
    void missingWriteTokenAndInvalidReadTokenChallengeTheCaller() throws Exception {
        for (var request : List.of(delete(PATH + "/" + id), get(PATH).header("Authorization", "Bearer wrong"))) {
            mvc.perform(request).andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", "Bearer"))
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
        verifyNoInteractions(dao);
    }

    @Test
    void validationMessageSurvivesJsonDeserialization() throws Exception {
        mvc.perform(post(PATH).header("Authorization", "Bearer test").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Supply content or media"));
        verifyNoInteractions(dao);
    }

    @Test
    void rejectedReplacementDoesNotReadBackThePost() throws Exception {
        mvc.perform(put(PATH + "/" + id).header("Authorization", "Bearer test")
                        .contentType("application/json").content("{\"content\":\"edit\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        verify(dao).replace(eq(id), eq(actor), any(PostInput.class));
        verifyNoMoreInteractions(dao);
    }

    @Test
    void ownerCanDeletePost() throws Exception {
        when(dao.delete(id, actor)).thenReturn(true);
        mvc.perform(delete(PATH + "/" + id).header("Authorization", "Bearer test"))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
    }
}
