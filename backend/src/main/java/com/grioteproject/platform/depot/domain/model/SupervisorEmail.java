package com.grioteproject.platform.depot.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import java.util.regex.Pattern;

/** The address of the person who supervised a thesis, as the depositor typed it: optional, never public. */
public final class SupervisorEmail {

    private static final int MAX_LENGTH = 255;
    private static final Pattern SHAPE = Pattern.compile("[^\\s@<>]+@[^\\s@<>.]+\\.[^\\s@<>]+");

    private SupervisorEmail() {
    }

    /** The trimmed address, or null when nothing was given. */
    public static String clean(String value) {
        if (value == null || value.isBlank()) return null;
        String email = value.strip();
        if (email.length() > MAX_LENGTH || !SHAPE.matcher(email).matches()) {
            throw new BadRequestException("L'adresse e-mail de l'encadreur n'est pas valide.");
        }
        return email;
    }
}
