package com.grioteproject.platform.content.api.dto;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.content.application.CommentView;
import com.grioteproject.platform.content.application.ReportedCommentView;
import com.grioteproject.platform.content.domain.model.Comment;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.grioteproject.platform.depot.domain.model.DepotKind;

import java.time.Instant;
import java.util.Set;

/** A comment in the snake_case shape of the other responses. The author's email is never part of it. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CommentResponse(
        @JsonProperty("comment_id") Long commentId,
        @JsonProperty("article_id") Long articleId,
        String content,
        @JsonProperty("created_at") Instant createdAt,
        AuthorRef author,
        Long reports,
        @JsonProperty("last_reason") String lastReason) {

    public record AuthorRef(@JsonProperty("user_id") Long userId, @JsonProperty("first_name") String firstName,
                            @JsonProperty("last_name") String lastName, Set<DepotKind> badges) {
    }

    public static CommentResponse of(CommentView view) {
        return build(view, null, null);
    }

    /** For the moderation queue: the same comment plus how many readers flagged it and the latest reason. */
    public static CommentResponse of(ReportedCommentView view) {
        return build(view.comment(), view.reports(), view.lastReason());
    }

    private static CommentResponse build(CommentView view, Long reports, String lastReason) {
        Comment comment = view.comment();
        AccountSummary author = view.author();
        return new CommentResponse(comment.id(), comment.articleId(), comment.body(), comment.createdAt(),
                author == null ? null : new AuthorRef(author.id(), author.firstName(), author.lastName(), view.authorBadges()), reports, lastReason);
    }
}
