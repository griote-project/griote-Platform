package com.grioteproject.platform.depot.application;

/** The review of a depot: the author submits, an admin decides. */
public interface DepotReviewService {

    /** What the depot still needs before it can be submitted, in French; empty when it is ready. Owner or admin. */
    java.util.List<String> listMissingForReview(com.grioteproject.platform.shared.publication.Viewer viewer, Long id);

    /**
     * Author only: a draft or rejected depot goes to review. {@code rightsConfirmed} is the author's declaration that
     * they hold the rights and have their supervisor's agreement: refused without it, dated with it, asked every time.
     */
    DepotView submit(Long requesterId, Long id, boolean rightsConfirmed);

    /**
     * Publishes a pending depot and tells its author. The reviewer must have confirmed every check, and cannot
     * review their own thesis.
     */
    DepotView approve(Long reviewerId, Long id, ReviewChecklist checks);

    /** Refuses a pending depot, with a mandatory reason, and tells its author. */
    DepotView reject(Long reviewerId, Long id, String reason);

    /** Sends a pending depot back to be completed, saying what is missing, and tells its author. */
    DepotView requestChanges(Long reviewerId, Long id, String note);

    DepotView archive(Long id);

    DepotView unarchive(Long id);
}
