package com.grioteproject.platform.seo.domain.model;

import java.util.regex.Pattern;

/** A short plain-text summary of a longer text that may carry markup. */
public final class Excerpts {

    private static final Pattern TAGS = Pattern.compile("<[^>]*>");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private Excerpts() {
    }

    /** The text without markup and extra spaces, cut on a word before {@code max} characters, with an ellipsis if cut. */
    public static String of(String text, int max) {
        if (text == null) return "";
        String plain = SPACES.matcher(TAGS.matcher(text).replaceAll(" ")
                .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'")).replaceAll(" ").trim();
        if (plain.length() <= max) return plain;
        int cut = plain.lastIndexOf(' ', max - 1);
        return plain.substring(0, cut > max / 2 ? cut : max - 1).stripTrailing() + "…";
    }
}
