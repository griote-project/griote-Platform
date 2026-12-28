package com.grioteproject.platform.member.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;

/** What a member shows of themselves; sign-in details stay with the account. */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class MemberProfile {

    private static final int MAX_AGE_YEARS = 120;

    private Long accountId;

    private String bio;

    private LocalDate dateOfBirth;

    private String linkedinUrl;

    private String githubUrl;

    private String websiteUrl;

    private String country;

    /** Where the picture lives in object storage; null when there is none. */
    private String pictureKey;

    /** Whether readers may write to this member through the platform; only authors are ever written to. */
    @Builder.Default
    private boolean contactable = true;

    /** Whether the member chose to show their address on their public page; never the case unless they asked. */
    private boolean emailPublic;
    @Builder.Default
    private Instant updatedAt = Instant.now();

    public static MemberProfile empty(Long accountId) {
        return MemberProfile.builder().accountId(accountId).build();
    }

    /** Applies the changes, or refuses them all: nothing is modified when one value is invalid. */
    public void apply(ProfileChanges changes, LocalDate today) {
        LocalDate birth = changes.dateOfBirth() == null ? dateOfBirth : checkedBirth(changes.dateOfBirth(), today);
        String linkedin = text(changes.linkedinUrl(), linkedinUrl, "URL LinkedIn invalide.", true);
        String github = text(changes.githubUrl(), githubUrl, "URL GitHub invalide.", true);
        String website = text(changes.websiteUrl(), websiteUrl, "URL du site web invalide.", true);
        String newCountry = text(changes.country(), country, null, false);
        String newBio = text(changes.bio(), bio, null, false);
        dateOfBirth = birth;
        linkedinUrl = linkedin;
        githubUrl = github;
        websiteUrl = website;
        country = newCountry;
        bio = newBio;
        updatedAt = Instant.now();
    }

    private static LocalDate checkedBirth(LocalDate birth, LocalDate today) {
        if (birth.isAfter(today)) throw new BadRequestException("La date de naissance ne peut pas être dans le futur.");
        if (birth.isBefore(today.minusYears(MAX_AGE_YEARS))) throw new BadRequestException("Date de naissance invalide.");
        return birth;
    }

    private static String text(String proposed, String current, String urlError, boolean url) {
        if (proposed == null) return current;
        String value = proposed.trim();
        if (value.isEmpty()) return null;
        if (url && !isWebAddress(value)) throw new BadRequestException(urlError);
        return value;
    }

    private static boolean isWebAddress(String value) {
        try {
            URI uri = URI.create(value);
            return ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme())) && uri.getHost() != null;
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }
}
