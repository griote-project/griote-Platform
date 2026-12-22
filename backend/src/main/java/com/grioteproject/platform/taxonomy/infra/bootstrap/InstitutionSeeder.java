package com.grioteproject.platform.taxonomy.infra.bootstrap;

import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.taxonomy.application.InstitutionService;
import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.grioteproject.platform.taxonomy.domain.model.InstitutionKind.PRIVATE;
import static com.grioteproject.platform.taxonomy.domain.model.InstitutionKind.PUBLIC;

/**
 * The schools of Cameroon a thesis is most often defended at: a starting point the team completes and corrects
 * in the back office, and members complete when theirs is missing. It only runs on an empty list: an admin who
 * renamed or deleted a school must not find the original back at the next start.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-taxonomy", havingValue = "true", matchIfMissing = true)
class InstitutionSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(InstitutionSeeder.class);

    private static final List<Institution> INSTITUTIONS = List.of(
            school("Université de Yaoundé I", "UY1", PUBLIC),
            school("Université de Yaoundé II", "UY2", PUBLIC),
            school("Université de Douala", "UD", PUBLIC),
            school("Université de Dschang", "UDs", PUBLIC),
            school("Université de Buea", "UB", PUBLIC),
            school("Université de Bamenda", "UBa", PUBLIC),
            school("Université de Ngaoundéré", "UN", PUBLIC),
            school("Université de Maroua", "UMa", PUBLIC),
            school("Université d'Ebolowa", "UEb", PUBLIC),
            school("École Nationale Supérieure Polytechnique de Yaoundé", "ENSPY", PUBLIC),
            school("École Nationale Supérieure Polytechnique de Douala", "ENSPD", PUBLIC),
            school("École Normale Supérieure de Yaoundé", "ENS", PUBLIC),
            school("École Normale Supérieure d'Enseignement Technique de Douala", "ENSET", PUBLIC),
            school("École Supérieure des Sciences et Techniques de l'Information et de la Communication", "ESSTIC", PUBLIC),
            school("École Nationale Supérieure des Postes, des Télécommunications et des TIC", "SUP'PTIC", PUBLIC),
            school("Institut Universitaire de Technologie de Douala", "IUT Douala", PUBLIC),
            school("Institut Universitaire de Technologie Fotso Victor de Bandjoun", "IUT-FV", PUBLIC),
            school("Institut Africain d'Informatique", "IAI-Cameroun", PUBLIC),
            school("Université Catholique d'Afrique Centrale", "UCAC", PRIVATE),
            school("Université des Montagnes", "UdM", PRIVATE),
            school("Institut Universitaire de la Côte", "IUC", PRIVATE),
            school("Université Protestante d'Afrique Centrale", "UPAC", PRIVATE),
            school("Université Catholique Saint-Jérôme de Douala", "UCSJ", PRIVATE),
            school("Université Adventiste Cosendai", "UAC", PRIVATE),
            school("Catholic University of Cameroon, Bamenda", "CATUC", PRIVATE),
            school("Université Évangélique du Cameroun", "UEC", PRIVATE),
            school("Université Siantou", "Siantou", PRIVATE),
            school("ICT University", "ICTU", PRIVATE));

    private final InstitutionService institutions;

    InstitutionSeeder(InstitutionService institutions) {
        this.institutions = institutions;
    }

    @Override
    public void run(String... args) {
        if (!institutions.listInstitutions().isEmpty()) return;
        log.info("Seeded {} institutions", institutions.ensureInstitutions(INSTITUTIONS));
    }

    private static Institution school(String name, String acronym, InstitutionKind kind) {
        return Institution.builder().name(name).acronym(acronym).slug(Slugs.from(name)).kind(kind).build();
    }
}
