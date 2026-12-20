package com.aifeed.postservice.repository;

import com.aifeed.postservice.entity.PostEntity;
import com.aifeed.postservice.dto.PostResponse.Visibility;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PostJpaRepository extends JpaRepository<PostEntity, UUID>, PostJpaOperations {
    @Modifying
    @Query("""
            update PostEntity p set p.content = ?3, p.visibility = coalesce(?4, p.visibility)
            where p.id = ?1 and p.authorId = ?2 and p.deletedAt is null
            """)
    int updateOwned(UUID id, UUID actor, String content, Visibility visibility);

    @Modifying
    @Query("""
            update PostEntity p set p.deletedAt = ?3
            where p.id = ?1 and p.authorId = ?2 and p.deletedAt is null
            """)
    int deleteOwned(UUID id, UUID actor, java.time.OffsetDateTime deletedAt);
}

