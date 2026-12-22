package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * What identifies a thesis academically. The discipline is no longer asked (the category is the field
 * of the work) and stays only for the theses that already carry one. Every field may be empty while the depot is a draft;
 * {@link #missing()} tells what is still needed before it can be sent to review.
 */
public record AcademicDetails(AcademicLevel level, InstitutionType institutionType, String institution,
                              String discipline, Integer defenseYear, String language, String supervisor,
                              String researchUnit, String doi, String venue) {

    static final int FIRST_YEAR = 1950;

    private static final Pattern DOI = Pattern.compile("10\\.\\d{4,9}/\\S+");

    /** A thesis' details: the fields of a publication are empty. */
    public AcademicDetails(AcademicLevel level, InstitutionType institutionType, String institution,
                           String discipline, Integer defenseYear, String language, String supervisor) {
        this(level, institutionType, institution, discipline, defenseYear, language, supervisor, null, null, null);
    }

    public AcademicDetails {
        institution = text(institution, 255, "L'établissement");
        discipline = text(discipline, 255, "La discipline");
        language = text(language, 50, "La langue");
        supervisor = text(supervisor, 255, "Le nom du directeur de mémoire");
        researchUnit = text(researchUnit, 255, "L'unité de recherche");
        venue = text(venue, 255, "La revue ou la conférence");
        doi = doi(doi);
        if (defenseYear != null && (defenseYear < FIRST_YEAR || defenseYear > Year.now().getValue())) {
            throw new BadRequestException("L'année de soutenance doit être comprise entre " + FIRST_YEAR
                    + " et " + Year.now().getValue() + ".");
        }
    }

    public static AcademicDetails none() {
        return new AcademicDetails(null, null, null, null, null, null, null, null, null, null);
    }

    /** These details with every field {@code changes} gives replaced; a field it leaves empty stays as it is. */
    public AcademicDetails overriddenBy(AcademicDetails changes) {
        return new AcademicDetails(
                changes.level() != null ? changes.level() : level,
                changes.institutionType() != null ? changes.institutionType() : institutionType,
                changes.institution() != null ? changes.institution() : institution,
                changes.discipline() != null ? changes.discipline() : discipline,
                changes.defenseYear() != null ? changes.defenseYear() : defenseYear,
                changes.language() != null ? changes.language() : language,
                changes.supervisor() != null ? changes.supervisor() : supervisor,
                changes.researchUnit() != null ? changes.researchUnit() : researchUnit,
                changes.doi() != null ? changes.doi() : doi,
                changes.venue() != null ? changes.venue() : venue);
    }

    /** French labels of the required fields that are still empty, in the order of the form. */
    public List<String> missing() {
        return missing(DepotKind.THESIS);
    }

    /** A publication needs a research unit, a year and a language; the school and the level are a thesis' own. */
    public List<String> missing(DepotKind kind) {
        List<String> missing = new ArrayList<>();
        if (kind == DepotKind.PUBLICATION) {
            if (researchUnit == null) missing.add("l'unité de recherche");
            if (defenseYear == null) missing.add("l'année de publication");
            if (language == null) missing.add("la langue");
            return missing;
        }
        if (level == null) missing.add("le niveau");
        if (institutionType == null) missing.add("le type d'établissement");
        if (institution == null) missing.add("l'établissement");
        if (defenseYear == null) missing.add("l'année de soutenance");
        if (language == null) missing.add("la langue");
        return missing;
    }

    public boolean isComplete() {
        return missing().isEmpty();
    }

    /** Accepts the bare DOI or its link, and keeps the bare form. */
    private static String doi(String value) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip().replaceFirst("(?i)^(https?://(dx\\.)?doi\\.org/|doi:\\s*)", "");
        if (!DOI.matcher(clean).matches() || clean.length() > 255) {
            throw new BadRequestException("Le DOI n'est pas valide (exemple : 10.1000/xyz123).");
        }
        return clean;
    }

    private static String text(String value, int max, String label) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip();
        if (clean.length() > max) throw new BadRequestException(label + " ne doit pas dépasser " + max + " caractères.");
        return clean;
    }
}
