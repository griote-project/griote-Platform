package com.grioteproject.platform.content.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.content.domain.model.Article;
import com.grioteproject.platform.content.domain.model.Comment;
import com.grioteproject.platform.content.domain.model.ReportedComment;
import com.grioteproject.platform.content.domain.port.ArticleStore;
import com.grioteproject.platform.content.domain.port.CommentStore;
import com.grioteproject.platform.depot.application.PublishedWorks;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ForbiddenException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;
import com.grioteproject.platform.shared.paging.PageQuery;
import com.grioteproject.platform.shared.paging.Paged;
import com.grioteproject.platform.shared.publication.Viewer;

import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CommentServiceImpl implements CommentService {

    /** Enough for a real conversation, too few for a flood. */
    static final int MAX_PER_WINDOW = 5;
    static final Duration WINDOW = Duration.ofMinutes(10);
    static final int MAX_REASON = 500;

    private final CommentStore comments;
    private final ArticleStore articles;
    private final AccountDirectory accounts;
    private final PublishedWorks works;
    private final Clock clock;

    public CommentServiceImpl(CommentStore comments, ArticleStore articles, AccountDirectory accounts,
                              PublishedWorks works, Clock clock) {
        this.comments = comments;
        this.articles = articles;
        this.accounts = accounts;
        this.works = works;
        this.clock = clock;
    }

    @Override
    public CommentView add(Long authorId, Long articleId, String body) {
        requirePublished(articleId);
        Comment draft = Comment.write(articleId, authorId, body, clock.instant());
        if (comments.countByAuthorSince(authorId, clock.instant().minus(WINDOW)) >= MAX_PER_WINDOW) {
            throw new TooManyRequestsException("Vous commentez trop vite : réessayez dans quelques minutes.");
        }
        return views(List.of(comments.save(draft))).get(0);
    }

    @Override
    public Paged<CommentView> list(Long articleId, PageQuery page) {
        requirePublished(articleId);
        Paged<Comment> found = comments.findByArticle(articleId, page);
        List<CommentView> items = views(found.items());
        return new Paged<>(items, found.page(), found.size(), found.total());
    }

    @Override
    public void delete(Viewer viewer, Long commentId) {
        Comment comment = required(commentId);
        if (!viewer.canEdit(comment.authorId())) throw new ForbiddenException("Vous ne pouvez pas supprimer ce commentaire.");
        comments.delete(commentId);
    }

    @Override
    public void report(Long reporterId, Long commentId, String reason) {
        Comment comment = required(commentId);
        if (comment.authorId().equals(reporterId)) throw new BadRequestException("Vous ne pouvez pas signaler votre propre commentaire.");
        String clean = reason == null || reason.isBlank() ? null : reason.strip();
        if (clean != null && clean.length() > MAX_REASON) {
            throw new BadRequestException("Le motif ne doit pas dépasser " + MAX_REASON + " caractères.");
        }
        comments.report(commentId, reporterId, clean);
    }

    @Override
    public Paged<ReportedCommentView> listReported(PageQuery page) {
        Paged<ReportedComment> found = comments.findReported(page);
        Map<Long, CommentView> views = views(found.items().stream().map(ReportedComment::comment).toList()).stream()
                .collect(Collectors.toMap(view -> view.comment().id(), view -> view));
        List<ReportedCommentView> items = found.items().stream()
                .map(reported -> new ReportedCommentView(views.get(reported.comment().id()), reported.reports(), reported.lastReason()))
                .toList();
        return new Paged<>(items, found.page(), found.size(), found.total());
    }

    @Override
    public void dismissReports(Long commentId) {
        required(commentId);
        comments.clearReports(commentId);
    }

    private Article requirePublished(Long articleId) {
        return articles.findById(articleId).filter(Article::isPublished)
                .orElseThrow(() -> new NotFoundException("Article", "id", articleId));
    }

    private Comment required(Long commentId) {
        return comments.findById(commentId).orElseThrow(() -> new NotFoundException("Commentaire", "id", commentId));
    }

    /** The authors of a whole page in one query, their badges in another. */
    private List<CommentView> views(Collection<Comment> found) {
        Set<Long> authorIds = found.stream().map(Comment::authorId).collect(Collectors.toSet());
        Map<Long, AccountSummary> authors = accounts.findAll(authorIds);
        Map<Long, Set<DepotKind>> badges = works.findKindsByOwner(authorIds);
        return found.stream().map(comment -> new CommentView(comment, authors.get(comment.authorId()),
                badges.getOrDefault(comment.authorId(), Set.of()))).toList();
    }
}
