package com.grioteproject.platform.content.application;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.content.domain.model.Comment;
import com.grioteproject.platform.depot.domain.model.DepotKind;

import java.util.Set;

/** A comment with the person who wrote it, null when that account is gone, and the kinds of work they have online. */
public record CommentView(Comment comment, AccountSummary author, Set<DepotKind> authorBadges) {
}
