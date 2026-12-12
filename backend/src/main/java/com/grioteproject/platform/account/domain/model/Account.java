package com.grioteproject.platform.account.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * What lets a person sign in: an email, a password, a role. The public profile is the member
 * module's.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class Account {

    private Long id;

    private String email;

    private String passwordHash;

    private String firstName;

    private String lastName;

    @Builder.Default
    private Role role = Role.USER;

    private boolean emailVerified;

    private Instant termsAcceptedAt;

    @Builder.Default
    private Instant createdAt = Instant.now();

    @Builder.Default
    private Instant updatedAt = Instant.now();

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /**
     * A member becomes a verified author; an author stays one and an admin stays an admin, so being
     * recognised never takes anything away. Tells whether the role changed.
     */
    public boolean recogniseAsAuthor() {
        if (role != Role.USER) return false;
        role = Role.AUTHOR;
        return true;
    }
}
