package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Categories and tags: managed by admins, read by everyone and by the modules that classify content. */
public interface TaxonomyService {

    List<Category> listCategories();

    Category createCategory(CategoryChanges category);

    Category updateCategory(Long id, CategoryChanges changes);

    /** Content that used the category keeps existing, without one. */
    void deleteCategory(Long id);

    /**
     * What a member adds when their field is not in the list: the category with that name if one exists, else a
     * new one marked as proposed. A member adds a limited number a day.
     */
    Category proposeCategory(Long accountId, String name);

    /** Same as {@link #proposeCategory} for a keyword. */
    Tag proposeTag(Long accountId, String name);

    List<Tag> listTags();

    Tag createTag(String name);

    Tag renameTag(Long id, String name);

    void deleteTag(Long id);

    /** Adds the categories and tags that are missing, by name; returns how many were created. */
    int ensure(List<Category> categories, List<Tag> tags);

    Category requireCategory(Long id);

    /** The tags for these ids, or a refusal when one does not exist. */
    List<Tag> requireTags(Collection<Long> ids);

    /** One query for the whole set; unknown ids are absent. */
    Map<Long, Category> findCategories(Collection<Long> ids);

    Map<Long, Tag> findTags(Collection<Long> ids);
}
