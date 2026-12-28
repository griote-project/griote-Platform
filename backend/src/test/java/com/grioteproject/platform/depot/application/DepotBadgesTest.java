package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.DepotKind;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DepotBadgesTest {

    private final DepotFixture fixture = new DepotFixture();
    private final PublishedWorks works = new PublishedWorksImpl(fixture.depots);

    @Test
    @DisplayName("a badge is earned by a work that is online, not by one that was only sent")
    void earnedOncePublished() {
        DepotView sent = fixture.ready(fixture.owner, "Un memoire");
        assertThat(sent.ownerBadges()).isEmpty();
        fixture.review.submit(fixture.owner.getId(), sent.depot().getId(), true);
        assertThat(works.findKindsByOwner(List.of(fixture.owner.getId()))).isEmpty();

        DepotView published = fixture.review.approve(fixture.admin.getId(), sent.depot().getId(), DepotFixture.ALL_CHECKED);

        assertThat(published.ownerBadges()).containsExactly(DepotKind.THESIS);
        assertThat(works.findKindsByOwner(List.of(fixture.owner.getId(), fixture.other.getId())))
                .containsOnlyKeys(fixture.owner.getId());
    }
}
