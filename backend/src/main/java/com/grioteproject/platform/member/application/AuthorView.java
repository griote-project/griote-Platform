package com.grioteproject.platform.member.application;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.member.domain.model.MemberProfile;

import java.util.Set;

/** An author with their profile and the kinds of work they have online. */
public record AuthorView(AccountSummary account, MemberProfile profile, Set<DepotKind> badges) {
}
