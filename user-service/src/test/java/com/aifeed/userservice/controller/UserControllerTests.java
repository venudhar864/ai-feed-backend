package com.aifeed.userservice.controller;

import com.aifeed.userservice.dao.UserDao;
import com.aifeed.userservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerTests {
    private static final String PATH = "/api/v1/users";
    private final UserDao dao = mock(UserDao.class);
    private final UserService users = new UserService(dao);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new UserController(users, UUID.randomUUID() + "=test"))
            .setControllerAdvice(new UserExceptionHandler()).build();

    @Test
    void rejectsAmbiguousTokens() {
        assertThrows(IllegalArgumentException.class, () -> new UserController(users,
                UUID.randomUUID() + "=test," + UUID.randomUUID() + "=test"));
    }

    @Test
    void requiresBearerTokenForPrivateOperations() throws Exception {
        mvc.perform(get(PATH + "/me")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(delete(PATH + "/me").header("Authorization", "Bearer wrong"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
        verifyNoInteractions(dao);
    }

    @ParameterizedTest
    @ValueSource(strings = {"?limit=0", "?limit=101", "?offset=-1", "/bad-id"})
    void rejectsInvalidParameters(String suffix) throws Exception {
        mvc.perform(get(PATH + suffix)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(dao);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "{}", "{\"username\":\"bad name\",\"email\":\"a@example.org\"}",
            "{\"username\":\"alice\",\"email\":\"invalid\"}",
            "{\"username\":\"alice\",\"email\":\"a@example.org\",\"avatarUrl\":\"file:///tmp/photo\"}"})
    void rejectsInvalidAccounts(String body) throws Exception {
        mvc.perform(post(PATH).header("Authorization", "Bearer test").contentType("application/json").content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(dao);
    }
}
