package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.account.application.AccountDirectory;
import com.grioteproject.platform.account.application.AccountSummary;
import com.grioteproject.platform.depot.domain.model.Depot;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.port.DepotStore;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Resolves the category, tags, owner and badges of depots: one query for each, whatever the number of depots. */
final class DepotViews {

    private final DepotStore store;
    private final TaxonomyService taxonomy;

    private final AccountDirectory accounts;

    DepotViews(DepotStore store, TaxonomyService taxonomy, AccountDirectory accounts) {
        this.store = store;
        this.taxonomy = taxonomy;
        this.accounts = accounts;
    }

    DepotView of(Depot depot) {
        return ofAll(List.of(depot)).get(0);
    }

    List<DepotView> ofAll(List<Depot> depots) {
        Set<Long> categoryIds = depots.stream().map(Depot::getCategoryId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> tagIds = depots.stream().flatMap(depot -> depot.getTagIds().stream()).collect(Collectors.toSet());
        Map<Long, Category> categories = taxonomy.findCategories(categoryIds);
        Map<Long, Tag> tags = taxonomy.findTags(tagIds);
        Set<Long> ownerIds = depots.stream().map(Depot::getOwnerId).collect(Collectors.toSet());
        Map<Long, AccountSummary> owners = accounts.findAll(ownerIds);
        Map<Long, Set<DepotKind>> badges = store.findPublishedKinds(ownerIds);
        return depots.stream().map(depot -> new DepotView(depot,
                depot.getCategoryId() == null ? null : categories.get(depot.getCategoryId()),
                depot.getTagIds().stream().map(tags::get).filter(Objects::nonNull).toList(),
                owners.get(depot.getOwnerId()), badges.getOrDefault(depot.getOwnerId(), Set.of()))).toList();
    }
}
