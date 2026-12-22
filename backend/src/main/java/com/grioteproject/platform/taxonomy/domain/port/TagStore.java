package com.grioteproject.platform.taxonomy.domain.port;

import com.grioteproject.platform.taxonomy.domain.model.Tag;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TagStore {

    /** By name. */
    List<Tag> findAll();

    /** One query, whatever the number of ids; unknown ids are absent. */
    List<Tag> findAllById(Collection<Long> ids);

    Optional<Tag> findById(Long id);

    /** Ignores case. */
    Optional<Tag> findByName(String name);

    Optional<Tag> findBySlug(String slug);

    Tag save(Tag tag);

    void delete(Long id);

    /** How many a member added since this instant: the bound on what one account can propose in a day. */
    long countProposedSince(Long accountId, java.time.Instant since);
}
