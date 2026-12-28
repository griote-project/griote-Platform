package com.grioteproject.platform.member.api.dto;

import com.grioteproject.platform.member.application.MemberView;
import com.grioteproject.platform.storage.domain.StoredFiles;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.LocalDate;

/**
 * An account with its profile, in the snake_case shape the frontend reads. The verified flag
 * keeps both names it has been known by.
 */
public record MemberResponse(
        @JsonProperty("user_id") Long userId,
        @JsonProperty("first_name") String firstName,
        @JsonProperty("last_name") String lastName,
        String email,
        String role,
        @JsonProperty("is_email_verified") boolean isEmailVerified,
        @JsonProperty("email_verified") boolean emailVerified,
        String bio,
        @JsonProperty("date_of_birth") LocalDate dateOfBirth,
        @JsonProperty("linkedin_url") String linkedinUrl,
        @JsonProperty("github_url") String githubUrl,
        @JsonProperty("website_url") String websiteUrl,
        String country,
        @JsonProperty("profile_picture") String profilePicture,
        boolean contactable,
        @JsonProperty("email_public") boolean emailPublic,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt) {

    public static MemberResponse of(MemberView view) {
        var account = view.account();
        var profile = view.profile();
        return new MemberResponse(account.id(), account.firstName(), account.lastName(), account.email(),
                account.role().name(), account.emailVerified(), account.emailVerified(),
                profile.getBio(), profile.getDateOfBirth(), profile.getLinkedinUrl(), profile.getGithubUrl(),
                profile.getWebsiteUrl(), profile.getCountry(), StoredFiles.publicPath(profile.getPictureKey()),
                profile.isContactable(), profile.isEmailPublic(), account.createdAt(), account.updatedAt());
    }
}
