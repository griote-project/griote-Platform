package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;
import com.grioteproject.platform.taxonomy.domain.port.CategoryStore;
import com.grioteproject.platform.taxonomy.domain.port.TagStore;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class TaxonomyServiceImpl implements TaxonomyService {
    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    /** A member who adds a field or a keyword for every thesis cannot flood the lists. */
    static final int PROPOSALS_PER_DAY = 10;

    private final CategoryStore categories;
    private final TagStore tags;

    public TaxonomyServiceImpl(CategoryStore categories, TagStore tags) {
        this.categories = categories;
        this.tags = tags;
    }

    @Override
    public List<Category> listCategories() {
        return categories.findAll();
    }

    @Override
    public Category createCategory(CategoryChanges changes) {
        String name = name(changes.name(), 100, "Le nom de la catégorie est obligatoire.");
        if (categories.findByName(name).isPresent()) {
            throw new ConflictException("Une catégorie porte déjà ce nom.");
        }
        return categories.save(Category.builder().name(name)
                .slug(Slugs.uniqueFrom(name, slug -> categories.findBySlug(slug).isPresent()))
                .description(blankToNull(changes.description()))
                .color(color(changes.color()))
                .build());
    }

    @Override
    public Category proposeCategory(Long accountId, String name) {
        String clean = name(name, 100, "Le nom du domaine est obligatoire.");
        return categories.findByName(clean).orElseGet(() -> {
            checkDailyLimit(categories.countProposedSince(accountId, since()));
            return categories.save(Category.builder().name(clean)
                    .slug(Slugs.uniqueFrom(clean, slug -> categories.findBySlug(slug).isPresent()))
                    .proposedBy(accountId).build());
        });
    }

    @Override
    public Tag proposeTag(Long accountId, String name) {
        String clean = name(name, 50, "Le mot-clé est obligatoire.");
        return tags.findByName(clean).orElseGet(() -> {
            checkDailyLimit(tags.countProposedSince(accountId, since()));
            return tags.save(Tag.builder().name(clean)
                    .slug(Slugs.uniqueFrom(clean, slug -> tags.findBySlug(slug).isPresent()))
                    .proposedBy(accountId).build());
        });
    }

    @Override
    public Category updateCategory(Long id, CategoryChanges changes) {
        Category category = requireCategory(id);
        if (changes.name() != null) {
            String name = name(changes.name(), 100, "Le nom de la catégorie est obligatoire.");
            if (categories.findByName(name).filter(other -> !other.getId().equals(id)).isPresent()) {
                throw new ConflictException("Une autre catégorie porte déjà ce nom.");
            }
            if (!name.equals(category.getName())) {
                category.setSlug(Slugs.uniqueFrom(name,
                        slug -> categories.findBySlug(slug).filter(other -> !other.getId().equals(id)).isPresent()));
            }
            category.setName(name);
        }
        if (changes.description() != null) category.setDescription(blankToNull(changes.description()));
        if (changes.color() != null) category.setColor(color(changes.color()));
        category.setProposedBy(null);
        category.setUpdatedAt(Instant.now());
        return categories.save(category);
    }

    @Override
    public void deleteCategory(Long id) {
        requireCategory(id);
        categories.delete(id);
    }

    @Override
    public List<Tag> listTags() {
        return tags.findAll();
    }

    @Override
    public Tag createTag(String name) {
        String clean = name(name, 50, "Le nom du tag est obligatoire.");
        if (tags.findByName(clean).isPresent()) {
            throw new ConflictException("Ce tag existe déjà.");
        }
        return tags.save(Tag.builder().name(clean)
                .slug(Slugs.uniqueFrom(clean, slug -> tags.findBySlug(slug).isPresent())).build());
    }

    @Override
    public Tag renameTag(Long id, String name) {
        Tag tag = requireTag(id);
        String clean = name(name, 50, "Le nom du tag est obligatoire.");
        if (tags.findByName(clean).filter(other -> !other.getId().equals(id)).isPresent()) {
            throw new ConflictException("Ce tag existe déjà.");
        }
        if (!clean.equals(tag.getName())) {
            tag.setSlug(Slugs.uniqueFrom(clean, slug -> tags.findBySlug(slug).filter(other -> !other.getId().equals(id)).isPresent()));
        }
        tag.setName(clean);
        tag.setProposedBy(null);
        tag.setUpdatedAt(Instant.now());
        return tags.save(tag);
    }

    @Override
    public void deleteTag(Long id) {
        tags.delete(requireTag(id).getId());
    }

    @Override
    public int ensure(List<Category> wantedCategories, List<Tag> wantedTags) {
        int created = 0;
        for (Category wanted : wantedCategories) {
            if (categories.findByName(wanted.getName()).isPresent() || categories.findBySlug(wanted.getSlug()).isPresent()) continue;
            categories.save(wanted.toBuilder().id(null).build());
            created++;
        }
        for (Tag wanted : wantedTags) {
            if (tags.findByName(wanted.getName()).isPresent() || tags.findBySlug(wanted.getSlug()).isPresent()) continue;
            tags.save(wanted.toBuilder().id(null).build());
            created++;
        }
        return created;
    }

    @Override
    public Category requireCategory(Long id) {
        return categories.findById(id).orElseThrow(() -> new NotFoundException("Catégorie", "id", id));
    }

    @Override
    public List<Tag> requireTags(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        List<Tag> found = tags.findAllById(ids);
        if (found.size() != Set.copyOf(ids).size()) {
            throw new BadRequestException("Un ou plusieurs tags n'existent pas.");
        }
        return found;
    }

    @Override
    public Map<Long, Category> findCategories(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return categories.findAllById(ids).stream().collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    @Override
    public Map<Long, Tag> findTags(Collection<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        return tags.findAllById(ids).stream().collect(Collectors.toMap(Tag::getId, Function.identity()));
    }

    private static Instant since() {
        return Instant.now().minus(java.time.Duration.ofDays(1));
    }

    private static void checkDailyLimit(long proposedToday) {
        if (proposedToday >= PROPOSALS_PER_DAY) {
            throw new BadRequestException("Vous avez déjà ajouté " + PROPOSALS_PER_DAY
                    + " éléments aujourd'hui. Choisissez dans la liste ou écrivez-nous.");
        }
    }

    private Tag requireTag(Long id) {
        return tags.findById(id).orElseThrow(() -> new NotFoundException("Tag", "id", id));
    }

    private static String name(String value, int max, String missing) {
        if (value == null || value.isBlank()) throw new BadRequestException(missing);
        String clean = value.strip();
        if (clean.length() > max) throw new BadRequestException("Le nom ne doit pas dépasser " + max + " caractères.");
        return clean;
    }

    private static String color(String value) {
        String clean = blankToNull(value);
        if (clean != null && !COLOR.matcher(clean).matches()) {
            throw new BadRequestException("La couleur doit être au format #RRGGBB.");
        }
        return clean;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
