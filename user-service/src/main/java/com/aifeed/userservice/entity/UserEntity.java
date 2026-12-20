package com.aifeed.userservice.entity;

import com.aifeed.userservice.dto.UserAccount;
import com.aifeed.userservice.dto.UserProfile;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "users", schema = "user_service")
@SecondaryTable(name = "user_profiles", schema = "user_service",
        pkJoinColumns = @PrimaryKeyJoinColumn(name = "user_id"))
public class UserEntity {
    @Id
    private UUID id;
    private String username;
    private String email;
    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;
    @Column(name = "updated_at", insertable = false, updatable = false)
    private OffsetDateTime updatedAt;
    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;
    @Column(table = "user_profiles", name = "display_name")
    private String displayName;
    @Column(table = "user_profiles")
    private String bio;
    @Column(table = "user_profiles", name = "avatar_url")
    private String avatarUrl;

    protected UserEntity() {}

    public UserAccount toAccount() {
        var profile = new UserProfile(id, username, displayName, bio, avatarUrl);
        return new UserAccount(profile, email, createdAt, updatedAt);
    }
}
