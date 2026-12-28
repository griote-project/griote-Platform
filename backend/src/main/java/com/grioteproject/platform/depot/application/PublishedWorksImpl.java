package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.port.DepotStore;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

public class PublishedWorksImpl implements PublishedWorks {

    private final DepotStore depots;

    public PublishedWorksImpl(DepotStore depots) {
        this.depots = depots;
    }

    @Override
    public Map<Long, Set<DepotKind>> findKindsByOwner(Collection<Long> ownerIds) {
        return depots.findPublishedKinds(ownerIds);
    }
}
