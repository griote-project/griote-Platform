package com.grioteproject.platform.shared.publication;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;

import java.time.Instant;

/**
 * The review lifecycle shared by depots and articles: an author submits, an admin approves or
 * rejects, an admin archives. Content keeps its own fields and holds one of these for its state;
 * every transition returns the next state, so a copy of the content never shares one with the
 * original.
 */
public record Reviewed(ReviewStatus status, String rejectionReason, Instant publishedAt) {

    public Reviewed {
        if (status == null) status = ReviewStatus.DRAFT;
    }

    public static Reviewed draft() {
        return new Reviewed(ReviewStatus.DRAFT, null, null);
    }

    public static Reviewed ofStatus(ReviewStatus status) {
        return new Reviewed(status, null, status == ReviewStatus.PUBLISHED ? Instant.now() : null);
    }

    public boolean isPublished() {
        return status == ReviewStatus.PUBLISHED;
    }

    /** True while the move is the author's: a draft to finish, a rejected piece to correct, a file to complete. */
    public boolean awaitsAuthor() {
        return status == ReviewStatus.DRAFT || status == ReviewStatus.REJECTED || status == ReviewStatus.CHANGES_REQUESTED;
    }

    /** Only the author sends a draft or a rejected piece back to review. */
    public Reviewed submit(Long ownerId, Long requesterId) {
        if (!ownerId.equals(requesterId)) {
            throw new ForbiddenException("Seul l'auteur peut soumettre ce contenu à vérification.");
        }
        if (!awaitsAuthor()) {
            throw new BadRequestException("Seul un brouillon, un contenu refusé ou à compléter peut être soumis.");
        }
        return new Reviewed(ReviewStatus.PENDING, rejectionReason, publishedAt);
    }

    public Reviewed approve(Instant now) {
        return new Reviewed(ReviewStatus.PUBLISHED, null, now);
    }

    public Reviewed reject(String reason) {
        String clean = reason == null || reason.isBlank() ? null : reason.strip();
        return new Reviewed(ReviewStatus.REJECTED, clean, publishedAt);
    }

    /** The reviewer sends a pending piece back to be completed, saying what is missing. */
    public Reviewed requestChanges(String note) {
        if (status != ReviewStatus.PENDING) {
            throw new BadRequestException("Seul un contenu en attente peut être renvoyé pour complément.");
        }
        if (note == null || note.isBlank()) throw new BadRequestException("Précisez ce qu'il faut compléter.");
        return new Reviewed(ReviewStatus.CHANGES_REQUESTED, note.strip(), publishedAt);
    }

    /**
     * A published piece its author starts to change is theirs again: a draft, offline, until they send it back to
     * review. Not straight to review, which would lock it after the first of several changes. Its first publication
     * date is kept.
     */
    public Reviewed reopen() {
        if (status != ReviewStatus.PUBLISHED) {
            throw new BadRequestException("Seul un contenu publié peut être remis en vérification.");
        }
        return new Reviewed(ReviewStatus.DRAFT, null, publishedAt);
    }

    public Reviewed archive() {
        return new Reviewed(ReviewStatus.ARCHIVED, rejectionReason, publishedAt);
    }

    /** Puts an archived piece back online without touching the date it was first published. */
    public Reviewed unarchive() {
        if (status != ReviewStatus.ARCHIVED) {
            throw new BadRequestException("Seul un contenu archivé peut être republié.");
        }
        return new Reviewed(ReviewStatus.PUBLISHED, rejectionReason, publishedAt);
    }
}
