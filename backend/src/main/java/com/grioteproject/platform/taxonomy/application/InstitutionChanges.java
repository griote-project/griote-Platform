package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;

/** A null field stays as it is; a blank acronym clears it. */
public record InstitutionChanges(String name, String acronym, InstitutionKind kind) {
}
