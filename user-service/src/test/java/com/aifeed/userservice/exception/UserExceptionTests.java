package com.aifeed.userservice.exception;

import com.aifeed.userservice.controller.UserController;
import com.aifeed.userservice.controller.UserExceptionHandler;
import com.aifeed.userservice.dao.UserDao;
import com.aifeed.userservice.dto.UserInput;
import com.aifeed.userservice.repository.UserJpaRepository;
import com.aifeed.userservice.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserExceptionTests {
    private final UUID id = UUID.randomUUID();
    private final UserJpaRepository repository = mock(UserJpaRepository.class);
    private final UserDao dao = new UserDao(repository);
    private final UserService service = new UserService(dao);

    private MockMvc mvc(UserService users) {
        return MockMvcBuilders.standaloneSetup(new UserController(users, id + "=test"))
                .setControllerAdvice(new UserExceptionHandler()).build();
    }

    @Test
    void preservesFailureChainAndHidesDatabaseDetails() throws Exception {
        var failure = new DataAccessResourceFailureException("private SQL details");
        when(repository.findProfile(id)).thenThrow(failure);
        var error = assertThrows(ServiceException.class, () -> service.get(id));
        assertEquals(UserException.Code.DATABASE_ERROR, error.code());
        assertInstanceOf(DaoException.class, error.getCause());
        assertSame(failure, error.getCause().getCause());

        mvc(service).perform(get("/api/v1/users/" + id)).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("DATABASE_ERROR"))
                .andExpect(jsonPath("$.message").value("Unable to complete the user database operation."));
    }

    @Test
    void distinguishesAccountConflictsFromOutboxFailures() {
        var failure = new DuplicateKeyException("private key details");
        when(repository.insertAccount(id, "alice", "alice@example.org")).thenThrow(failure);
        when(repository.insertEvent(id, "USER_CREATED")).thenThrow(failure);
        var input = new UserInput("alice", "alice@example.org", null, null, null);
        var conflict = assertThrows(ServiceException.class, () -> service.create(id, input));
        assertEquals(UserException.Code.USER_CONFLICT, conflict.code());
        assertSame(failure, conflict.getCause().getCause());
        var outbox = assertThrows(DaoException.class, () -> dao.event(id, "USER_CREATED"));
        assertEquals(UserException.Code.DATABASE_ERROR, outbox.code());
    }

    @Test
    void handlesTransactionFailuresOutsideTheDao() throws Exception {
        var users = mock(UserService.class);
        doThrow(new CannotCreateTransactionException("private connection details")).when(users).delete(id);
        mvc(users).perform(delete("/api/v1/users/me").header("Authorization", "Bearer test"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("DATABASE_ERROR"))
                .andExpect(jsonPath("$.message").value("Unable to complete the user database operation."));
    }

    @Test
    void returnsValidationReasonForMalformedAvatar() throws Exception {
        mvc(service).perform(post("/api/v1/users").header("Authorization", "Bearer test")
                        .contentType("application/json").content("""
                                {"username":"alice","email":"alice@example.org","avatarUrl":"bad url"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid avatar URL"));
        verifyNoInteractions(repository);
    }
}
