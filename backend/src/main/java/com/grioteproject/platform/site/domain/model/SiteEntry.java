package com.grioteproject.platform.site.domain.model;

import com.grioteproject.platform.shared.exception.BadRequestException;

import java.util.regex.Pattern;

/**
 * One value of the public site changed from the back office. The web app owns the list of keys and
 * their original values; a key is the lasting identifier of a place on the site.
 */
public record SiteEntry(String key, String value) {

    public static final int MAX_KEY_LENGTH = 80;
    public static final int MAX_VALUE_LENGTH = 4000;

    private static final Pattern KEY = Pattern.compile("^[a-z0-9]+([.-][a-z0-9]+)*$");
    private static final Pattern WEB_ADDRESS = Pattern.compile("^https?://\\S+$");
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@.]+\\.[^\\s@]+$");

    public SiteEntry {
        requireKey(key);
        if (value == null) throw new BadRequestException("La valeur du champ « " + key + " » est manquante.");
        value = value.strip();
        if (value.length() > MAX_VALUE_LENGTH) {
            throw new BadRequestException("Le champ « " + key + " » dépasse " + MAX_VALUE_LENGTH + " caractères.");
        }
        // An empty value hides an optional element, so only a filled one is checked.
        if (!value.isEmpty() && key.endsWith(".url") && !WEB_ADDRESS.matcher(value).matches()) {
            throw new BadRequestException("Le lien « " + value + " » doit commencer par https:// ou http://.");
        }
        if (!value.isEmpty() && key.endsWith(".email") && !EMAIL.matcher(value).matches()) {
            throw new BadRequestException("L'adresse e-mail « " + value + " » n'est pas valide.");
        }
    }

    public static String requireKey(String key) {
        if (key == null || key.length() > MAX_KEY_LENGTH || !KEY.matcher(key).matches()) {
            throw new BadRequestException("Identifiant de champ invalide.");
        }
        return key;
    }
}
