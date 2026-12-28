package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import java.util.List;
import java.util.Set;

/**
 * A depot with the category, tags and owner it points at, resolved: what the API shows.
 *
 * @param ownerBadges the kinds of work its owner has online, whatever the state of this depot
 */
public record DepotView(Depot depot, Category category, List<Tag> tags, AccountSummary owner,
                        Set<DepotKind> ownerBadges) {
}
