package com.grioteproject.platform.taxonomy.application;

import com.grioteproject.platform.taxonomy.domain.model.Institution;
import com.grioteproject.platform.taxonomy.domain.model.InstitutionKind;

import java.util.List;

/** The schools a thesis can be filed under: managed by admins, read by everyone, completed by members. */
public interface InstitutionService {

    List<Institution> listInstitutions();

    Institution createInstitution(InstitutionChanges institution);

    /** A review: whoever proposed it no longer shows as its author. */
    Institution updateInstitution(Long id, InstitutionChanges changes);

    void deleteInstitution(Long id);

    /**
     * What a member adds when their school is not in the list: the one with that name if it exists, else a new one
     * marked as proposed. A member adds a limited number a day.
     */
    Institution proposeInstitution(Long accountId, String name, InstitutionKind kind);

    /** Adds the institutions that are missing, by name; returns how many were created. */
    int ensureInstitutions(List<Institution> institutions);
}
