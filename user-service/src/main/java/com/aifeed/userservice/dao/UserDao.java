package com.aifeed.userservice.dao;

import com.aifeed.userservice.dto.UserAccount;
import com.aifeed.userservice.dto.UserInput;
import com.aifeed.userservice.dto.UserProfile;
import com.aifeed.userservice.entity.UserEntity;
import com.aifeed.userservice.exception.DaoException;
import com.aifeed.userservice.repository.UserJpaRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

@Component
public class UserDao {
    private final UserJpaRepository repository;

    public UserDao(UserJpaRepository repository) {
        this.repository = repository;
    }

    public Optional<UserProfile> find(UUID id) {
        return execute(() -> repository.findProfile(id));
    }

    public Optional<UserAccount> account(UUID id) {
        return execute(() -> repository.findByIdAndDeletedAtIsNull(id).map(UserEntity::toAccount));
    }

    public List<UserProfile> list(int limit, int offset) {
        return execute(() -> repository.listProfiles(limit, offset));
    }

    public void insert(UUID id, UserInput input) {
        accountWrite(() -> repository.insertAccount(id, input.username(), input.email()));
    }

    public boolean update(UUID id, UserInput input) {
        return accountWrite(() -> repository.updateAccount(id, input.username(), input.email())) == 1;
    }

    public void saveProfile(UUID id, UserInput input) {
        execute(() -> repository.upsertProfile(id, input.displayName(), input.bio(), input.avatarUrl()));
    }

    public boolean delete(UUID id) {
        return execute(() -> repository.softDelete(id)) == 1;
    }

    public void event(UUID id, String type) {
        execute(() -> repository.insertEvent(id, type));
    }

    private int accountWrite(Supplier<Integer> operation) {
        return execute(() -> {
            try {
                return operation.get();
            } catch (DataIntegrityViolationException ex) {
                // Hibernate may wrap PostgreSQL unique violations without a DuplicateKeyException.
                if (ex instanceof DuplicateKeyException
                        || ex.getMostSpecificCause() instanceof SQLException sql && "23505".equals(sql.getSQLState())) {
                    throw DaoException.conflict(ex);
                }
                throw ex;
            }
        });
    }

    private <T> T execute(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (DataAccessException ex) {
            throw new DaoException(ex);
        }
    }
}
