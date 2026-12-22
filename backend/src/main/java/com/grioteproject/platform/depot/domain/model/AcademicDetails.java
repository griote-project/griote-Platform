package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * What identifies a thesis academically. The discipline is no longer asked (the category is the field
 * of the work) and stays only for the theses that already carry one. Every field may be empty while the depot is a draft;
 * {@link #missing()} tells what is still needed before it can be sent to review.
 */
public record AcademicDetails(AcademicLevel level, InstitutionType institutionType, String institution,
                              String discipline, Integer defenseYear, String language, String supervisor) {

    static final int FIRST_YEAR = 1950;

    public AcademicDetails {
        institution = text(institution, 255, "L'établissement");
        discipline = text(discipline, 255, "La discipline");
        language = text(language, 50, "La langue");
        supervisor = text(supervisor, 255, "Le nom du directeur de mémoire");
        if (defenseYear != null && (defenseYear < FIRST_YEAR || defenseYear > Year.now().getValue())) {
            throw new BadRequestException("L'année de soutenance doit être comprise entre " + FIRST_YEAR
                    + " et " + Year.now().getValue() + ".");
        }
    }

    public static AcademicDetails none() {
        return new AcademicDetails(null, null, null, null, null, null, null);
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
                changes.supervisor() != null ? changes.supervisor() : supervisor);
    }

    /** French labels of the required fields that are still empty, in the order of the form. */
    public List<String> missing() {
        List<String> missing = new ArrayList<>();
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

    private static String text(String value, int max, String label) {
        if (value == null || value.isBlank()) return null;
        String clean = value.strip();
        if (clean.length() > max) throw new BadRequestException(label + " ne doit pas dépasser " + max + " caractères.");
        return clean;
    }
}
