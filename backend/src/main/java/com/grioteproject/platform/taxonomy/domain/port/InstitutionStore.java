package com.grioteproject.platform.taxonomy.domain.port;

import com.grioteproject.platform.taxonomy.domain.model.Institution;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InstitutionStore {

    /** By name. */
    List<Institution> findAll();

    Optional<Institution> findById(Long id);

    /** Ignores case. */
    Optional<Institution> findByName(String name);

    Optional<Institution> findBySlug(String slug);

    Institution save(Institution institution);

    void delete(Long id);

    /** How many a member added since this instant: the bound on what one account can propose in a day. */
    long countProposedSince(Long accountId, Instant since);
}
