package com.aifeed.postservice;

import com.aifeed.postservice.dao.PostDao;
import com.aifeed.postservice.exception.DaoException;
import com.aifeed.postservice.exception.ServiceException;
import com.aifeed.postservice.service.impl.PostServiceImpl;
import com.aifeed.postservice.exception.PostException;
import com.aifeed.postservice.exception.PostExceptionHandler;
import com.aifeed.postservice.repository.PostJpaRepository;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostExceptionTests {
    @Test
    void serviceErrorsDistinguishInvalidPaginationAndMissingPosts() {
        var service = new PostServiceImpl(mock(PostDao.class));
        var invalid = assertThrows(ServiceException.class, () -> service.list(null, null, null, 0, 0));
        assertEquals(PostException.Code.INVALID_REQUEST, invalid.code());
        var missing = assertThrows(ServiceException.class, () -> service.get(UUID.randomUUID(), null));
        assertEquals(PostException.Code.POST_NOT_FOUND, missing.code());
    }

    @Test
    void databaseDetailsStayOutOfResponse() {
        var repository = mock(PostJpaRepository.class);
        var id = UUID.randomUUID();
        var failure = new DataAccessResourceFailureException("internal SQL details");
        when(repository.get(id, null)).thenThrow(failure);
        var dao = new PostDao(repository);
        var error = assertThrows(DaoException.class, () -> dao.get(id, null));
        assertSame(failure, error.getCause());
        var service = new PostServiceImpl(dao);
        var serviceError = assertThrows(ServiceException.class, () -> service.get(id, null));
        assertInstanceOf(DaoException.class, serviceError.getCause());
        assertSame(failure, serviceError.getCause().getCause());
        var response = new PostExceptionHandler().handle(serviceError);
        assertEquals(500, response.getStatusCode().value());
        assertEquals(PostException.Code.DATABASE_ERROR, response.getBody().code());
        assertFalse(response.getBody().message().contains("internal SQL details"));
    }

    @Test
    void translatesDaoFailuresOnListAndWrites() {
        var dao = mock(PostDao.class);
        var service = new PostServiceImpl(dao);
        var id = UUID.randomUUID();
        var actor = UUID.randomUUID();
        var error = new DaoException(new DataAccessResourceFailureException("offline"));
        when(dao.list(null, null, null, 10, 0)).thenThrow(error);
        doThrow(error).when(dao).create(id, actor, null);
        when(dao.replace(id, actor, null)).thenThrow(error);
        when(dao.delete(id, actor)).thenThrow(error);

        assertSame(error, assertThrows(ServiceException.class, () -> service.list(null, null, null, 10, 0)).getCause());
        assertSame(error, assertThrows(ServiceException.class, () -> service.create(id, actor, null)).getCause());
        assertSame(error, assertThrows(ServiceException.class, () -> service.replace(id, actor, null)).getCause());
        assertSame(error, assertThrows(ServiceException.class, () -> service.delete(id, actor)).getCause());
    }
}
