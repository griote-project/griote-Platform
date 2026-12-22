package com.grioteproject.platform.depot.api.dto;

import com.grioteproject.platform.depot.domain.model.AcademicDetails;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.InstitutionType;
import com.grioteproject.platform.shared.web.FormFields;

import org.springframework.web.bind.annotation.BindParam;

/** The academic fields of the multipart form, all optional: a draft may be incomplete. */
public record DepotDetailsRequest(
        String level,
        @BindParam("institution_type") String institutionType,
        String institution,
        String discipline,
        @BindParam("defense_year") String defenseYear,
        String language,
        String supervisor,
        @BindParam("research_unit") String researchUnit,
        String doi,
        String venue) {

    public AcademicDetails toDetails() {
        return new AcademicDetails(FormFields.choice(level, AcademicLevel.class, "level"),
                FormFields.choice(institutionType, InstitutionType.class, "institution_type"), institution, discipline,
                FormFields.smallInt(defenseYear, "defense_year"), language, supervisor, researchUnit, doi, venue);
    }
}
