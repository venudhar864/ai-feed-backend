package com.aifeed.userservice.repository;

import com.aifeed.userservice.dto.UserProfile;
import com.aifeed.userservice.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByIdAndDeletedAtIsNull(UUID id);

    String PUBLIC_PROFILE = """
            SELECT u.id, u.username, p.display_name, p.bio, p.avatar_url
            FROM user_service.users u LEFT JOIN user_service.user_profiles p ON p.user_id = u.id
            WHERE u.deleted_at IS NULL
            """;

    @Query(value = PUBLIC_PROFILE + " AND u.id = ?1", nativeQuery = true)
    Optional<UserProfile> findProfile(UUID id);

    @Query(value = PUBLIC_PROFILE + " ORDER BY u.created_at DESC, u.id DESC LIMIT ?1 OFFSET ?2", nativeQuery = true)
    List<UserProfile> listProfiles(int limit, int offset);

    // An assigned identity must never merge into an existing or soft-deleted account.
    @Modifying
    @Query(value = "INSERT INTO user_service.users(id, username, email) VALUES (?1, ?2, ?3)", nativeQuery = true)
    int insertAccount(UUID id, String username, String email);

    @Modifying
    @Query("UPDATE UserEntity u SET u.username = ?2, u.email = ?3 WHERE u.id = ?1 AND u.deletedAt IS NULL")
    int updateAccount(UUID id, String username, String email);

    @Modifying
    @Query(value = """
            INSERT INTO user_service.user_profiles(user_id, display_name, bio, avatar_url)
            VALUES (?1, ?2, ?3, ?4)
            ON CONFLICT (user_id) DO UPDATE SET display_name = excluded.display_name,
                bio = excluded.bio, avatar_url = excluded.avatar_url
            """, nativeQuery = true)
    int upsertProfile(UUID id, String displayName, String bio, String avatarUrl);

    @Modifying
    @Query(value = "UPDATE user_service.users SET deleted_at = now() WHERE id = ?1 AND deleted_at IS NULL",
            nativeQuery = true)
    int softDelete(UUID id);

    @Modifying
    @Query(value = """
            INSERT INTO user_service.user_outbox(user_id, event_type, payload)
            VALUES (?1, ?2, jsonb_build_object('userId', CAST(?1 AS uuid)))
            """, nativeQuery = true)
    int insertEvent(UUID id, String type);
}
