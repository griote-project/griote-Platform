package com.grioteproject.platform.taxonomy.domain.port;

import com.grioteproject.platform.taxonomy.domain.model.Category;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CategoryStore {

    /** By name. */
    List<Category> findAll();

    /** One query, whatever the number of ids; unknown ids are absent. */
    List<Category> findAllById(Collection<Long> ids);

    Optional<Category> findById(Long id);

    /** Ignores case. */
    Optional<Category> findByName(String name);

    Optional<Category> findBySlug(String slug);

    Category save(Category category);

    void delete(Long id);

    /** How many a member added since this instant: the bound on what one account can propose in a day. */
    long countProposedSince(Long accountId, java.time.Instant since);
}
