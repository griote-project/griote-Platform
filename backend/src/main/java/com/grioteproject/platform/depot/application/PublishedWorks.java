package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotKind;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/** What other modules may know about the works of people: the badges shown beside their names come from here. */
public interface PublishedWorks {

    /** The kinds of work each person has online; someone with nothing published is absent. One query. */
    Map<Long, Set<DepotKind>> findKindsByOwner(Collection<Long> ownerIds);
}
