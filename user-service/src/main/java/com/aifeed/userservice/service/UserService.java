package com.aifeed.userservice.service;

import com.aifeed.userservice.exception.DaoException;
import com.aifeed.userservice.exception.ServiceException;
import com.aifeed.userservice.dao.UserDao;
import com.aifeed.userservice.dto.UserAccount;
import com.aifeed.userservice.dto.UserInput;
import com.aifeed.userservice.dto.UserProfile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class UserService {
    private final UserDao users;

    public UserService(UserDao users) {
        this.users = users;
    }

    public UserProfile get(UUID id) {
        return execute(() -> users.find(id).orElseThrow(ServiceException::notFound));
    }

    public UserAccount account(UUID id) {
        return execute(() -> users.account(id).orElseThrow(ServiceException::notFound));
    }

    public List<UserProfile> list(int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0) {
            throw ServiceException.invalidPage();
        }
        return execute(() -> users.list(limit, offset));
    }

    @Transactional
    public UserAccount create(UUID id, UserInput input) {
        return execute(() -> {
            users.insert(id, input);
            users.saveProfile(id, input);
            users.event(id, "USER_CREATED");
            return account(id);
        });
    }

    @Transactional
    public UserAccount replace(UUID id, UserInput input) {
        return execute(() -> {
            if (!users.update(id, input)) {
                throw ServiceException.notFound();
            }
            users.saveProfile(id, input);
            users.event(id, "USER_UPDATED");
            return account(id);
        });
    }

    @Transactional
    public void delete(UUID id) {
        execute(() -> {
            if (!users.delete(id)) {
                throw ServiceException.notFound();
            }
            users.event(id, "USER_DELETED");
            return null;
        });
    }

    private <T> T execute(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DaoException ex) {
            throw new ServiceException(ex);
        }
    }
}
