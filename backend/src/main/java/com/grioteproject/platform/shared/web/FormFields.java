package com.grioteproject.platform.shared.web;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.publication.ReviewStatus;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reads the text parts of a multipart form, which arrive as strings. */
public final class FormFields {

    private static final ObjectMapper JSON = new ObjectMapper();

    private FormFields() {
    }

    /** An id (of a category, an owner): absent or empty means none. */
    public static Long id(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Long.valueOf(raw.trim());
        } catch (NumberFormatException notANumber) {
            throw new BadRequestException("Valeur invalide pour " + field + ".");
        }
    }

    /** "true" or "false" (as a browser form sends them); absent or empty means "not given". */
    public static Boolean bool(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("true")) return true;
        if (text.equals("false")) return false;
        throw new BadRequestException("Valeur invalide pour " + field + ".");
    }

    /** A whole number that fits the SMALLINT columns; absent or empty means "not given". */
    public static Integer smallInt(String raw, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            int value = Integer.parseInt(raw.trim());
            if (value < Short.MIN_VALUE || value > Short.MAX_VALUE) throw new NumberFormatException(raw);
            return value;
        } catch (NumberFormatException notANumber) {
            throw new BadRequestException("Valeur invalide pour " + field + ".");
        }
    }

    /** A JSON array of ids ({@code [1,"2"]}) or a comma-separated list; absent means "not given". */
    public static List<Long> ids(String raw) {
        if (raw == null) return null;
        String text = raw.trim();
        if (text.isEmpty()) return new ArrayList<>();
        try {
            if (text.startsWith("[")) {
                List<Object> parts = JSON.readValue(text, new TypeReference<>() { });
                return parts.stream().map(part -> id(String.valueOf(part), "tag_ids")).toList();
            }
            return List.of(text.split(",")).stream().map(part -> id(part, "tag_ids")).toList();
        } catch (JacksonException malformed) {
            throw new BadRequestException("tag_ids doit être une liste d'identifiants.");
        }
    }

    public static ReviewStatus status(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return ReviewStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new BadRequestException("Statut invalide : " + raw);
        }
    }

    /** A value of {@code type}, in any case; absent or empty means "not given". */
    public static <E extends Enum<E>> E choice(String raw, Class<E> type, String field) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new BadRequestException("Valeur invalide pour " + field + " : " + raw);
        }
    }
}
