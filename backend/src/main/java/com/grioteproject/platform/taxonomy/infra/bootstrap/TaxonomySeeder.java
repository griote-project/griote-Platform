package com.grioteproject.platform.taxonomy.infra.bootstrap;

import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;
import com.grioteproject.platform.taxonomy.domain.model.Category;
import com.grioteproject.platform.taxonomy.domain.model.Tag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The categories and tags every installation starts with. Idempotent: what an admin renamed or
 * deleted afterwards is not put back, because a name that exists is skipped, never overwritten.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-taxonomy", havingValue = "true", matchIfMissing = true)
class TaxonomySeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(TaxonomySeeder.class);

    /** Fields of technology shared by theses and blog posts: a thesis adds its discipline, a post its kind. */
    private static final List<Category> CATEGORIES = List.of(
            category("Génie logiciel", "Conception, architecture, qualité et maintenance des logiciels"),
            category("Web et mobile", "Applications web, applications mobiles, interfaces"),
            category("Intelligence artificielle", "Apprentissage automatique, vision, traitement du langage"),
            category("Science des données", "Bases de données, analyse, visualisation, big data"),
            category("Cybersécurité", "Sécurité des systèmes et des réseaux, cryptographie"),
            category("Réseaux et télécommunications", "Protocoles, réseaux mobiles, transmission"),
            category("Cloud et DevOps", "Virtualisation, systèmes distribués, déploiement, exploitation"),
            category("Systèmes embarqués et IoT", "Objets connectés, électronique programmable, robotique"),
            category("Systèmes d'information", "Urbanisation, gouvernance, progiciels, transformation numérique"));

    private static final List<Tag> TAGS = List.of("Afrique", "Open source", "Machine learning", "Python", "Java",
            "JavaScript", "API", "Android", "Linux", "Blockchain", "Fintech", "E-santé", "Agritech", "Innovation")
            .stream().map(name -> Tag.builder().name(name).slug(Slugs.from(name)).build()).toList();

    private final TaxonomyService taxonomy;

    TaxonomySeeder(TaxonomyService taxonomy) {
        this.taxonomy = taxonomy;
    }

    @Override
    public void run(String... args) {
        int created = taxonomy.ensure(CATEGORIES, TAGS);
        if (created > 0) log.info("Seeded {} categories and tags", created);
    }

    private static Category category(String name, String description) {
        return Category.builder().name(name).slug(Slugs.from(name)).description(description).build();
    }
}
