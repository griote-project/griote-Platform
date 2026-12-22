package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.ConflictException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.util.Slugs;
import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;
import com.grioteproject.platform.taxonomy.domain.port.InstitutionStore;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

public class InstitutionServiceImpl implements InstitutionService {

    /** A member who adds a school for every thesis cannot flood the list. */
    static final int PROPOSALS_PER_DAY = 10;

    private final InstitutionStore institutions;

    public InstitutionServiceImpl(InstitutionStore institutions) {
        this.institutions = institutions;
    }

    @Override
    public List<Institution> listInstitutions() {
        return institutions.findAll();
    }

    @Override
    public Institution createInstitution(InstitutionChanges changes) {
        String name = name(changes.name());
        if (changes.kind() == null) throw new BadRequestException("Indiquez si l'établissement est public ou privé.");
        if (institutions.findByName(name).isPresent()) throw new ConflictException("Cet établissement existe déjà.");
        return institutions.save(Institution.builder().name(name).acronym(acronym(changes.acronym())).kind(changes.kind())
                .slug(Slugs.uniqueFrom(name, slug -> institutions.findBySlug(slug).isPresent())).build());
    }

    @Override
    public Institution updateInstitution(Long id, InstitutionChanges changes) {
        Institution institution = require(id);
        if (changes.name() != null) {
            String name = name(changes.name());
            if (institutions.findByName(name).filter(other -> !other.getId().equals(id)).isPresent()) {
                throw new ConflictException("Un autre établissement porte déjà ce nom.");
            }
            if (!name.equals(institution.getName())) {
                institution.setSlug(Slugs.uniqueFrom(name,
                        slug -> institutions.findBySlug(slug).filter(other -> !other.getId().equals(id)).isPresent()));
            }
            institution.setName(name);
        }
        if (changes.acronym() != null) institution.setAcronym(acronym(changes.acronym()));
        if (changes.kind() != null) institution.setKind(changes.kind());
        institution.setProposedBy(null);
        institution.setUpdatedAt(Instant.now());
        return institutions.save(institution);
    }

    @Override
    public void deleteInstitution(Long id) {
        institutions.delete(require(id).getId());
    }

    @Override
    public Institution proposeInstitution(Long accountId, String name, InstitutionKind kind) {
        String clean = name(name);
        return institutions.findByName(clean).orElseGet(() -> {
            if (kind == null) throw new BadRequestException("Indiquez si l'établissement est public ou privé.");
            if (institutions.countProposedSince(accountId, Instant.now().minus(Duration.ofDays(1))) >= PROPOSALS_PER_DAY) {
                throw new BadRequestException("Vous avez déjà ajouté " + PROPOSALS_PER_DAY
                        + " établissements aujourd'hui. Choisissez dans la liste ou écrivez-nous.");
            }
            return institutions.save(Institution.builder().name(clean).kind(kind)
                    .slug(Slugs.uniqueFrom(clean, slug -> institutions.findBySlug(slug).isPresent()))
                    .proposedBy(accountId).build());
        });
    }

    @Override
    public int ensureInstitutions(List<Institution> wanted) {
        int created = 0;
        for (Institution institution : wanted) {
            if (institutions.findByName(institution.getName()).isPresent() || institutions.findBySlug(institution.getSlug()).isPresent()) continue;
            institutions.save(institution.toBuilder().id(null).build());
            created++;
        }
        return created;
    }

    private Institution require(Long id) {
        return institutions.findById(id).orElseThrow(() -> new NotFoundException("Établissement", "id", id));
    }

    private static String name(String value) {
        if (value == null || value.isBlank()) throw new BadRequestException("Le nom de l'établissement est obligatoire.");
        String clean = value.strip();
        if (clean.length() > 255) throw new BadRequestException("Le nom ne doit pas dépasser 255 caractères.");
        return clean;
    }

    private static String acronym(String value) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip();
        if (clean.length() > 30) throw new BadRequestException("Le sigle ne doit pas dépasser 30 caractères.");
        return clean;
    }
}
