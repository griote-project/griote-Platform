package com.grioteproject.platform.account.api.dto;

import com.grioteproject.platform.account.application.Registration;
import com.grioteproject.platform.account.domain.model.ProfileSeed;
import com.grioteproject.platform.shared.exception.BadRequestException;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** The sign-up form. A {@code role} sent by a client is ignored: accounts are always plain members. */
public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 100) String firstName,
        @NotBlank @Size(min = 2, max = 100) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 128, message = "Le mot de passe doit contenir au moins 8 caractères.") String password,
        String passwordConfirm,
        @AssertTrue(message = "Vous devez accepter les conditions d'utilisation.") boolean acceptsTerms,
        @Size(max = 100) String country,
        @JsonProperty("date_of_birth") LocalDate dateOfBirth,
        @Size(max = 5000) String bio,
        @JsonProperty("linkedin_url") @Size(max = 1000) String linkedinUrl,
        @JsonProperty("github_url") @Size(max = 1000) String githubUrl,
        @JsonProperty("website_url") @Size(max = 1000) String websiteUrl) {

    public Registration toRegistration() {
        if (passwordConfirm != null && !passwordConfirm.equals(password)) {
            throw new BadRequestException("Les mots de passe ne correspondent pas.");
        }
        return new Registration(email, password, firstName, lastName,
                new ProfileSeed(country, dateOfBirth, bio, linkedinUrl, githubUrl, websiteUrl));
    }
}
