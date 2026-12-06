package com.grioteproject.platform.storage.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The pictures the platform accepts, told apart by their first bytes: the name and the type a
 * browser announces prove nothing. SVG is left out because it can carry scripts.
 */
public enum ImageFormat {

    JPEG("image/jpeg", ".jpg", 0, new int[]{0xFF, 0xD8, 0xFF}),
    PNG("image/png", ".png", 0, new int[]{0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}),
    GIF("image/gif", ".gif", 0, new int[]{'G', 'I', 'F', '8'}),
    WEBP("image/webp", ".webp", 8, new int[]{'W', 'E', 'B', 'P'});

    private final String contentType;
    private final String extension;
    private final int offset;
    private final int[] signature;

    ImageFormat(String contentType, String extension, int offset, int[] signature) {
        this.contentType = contentType;
        this.extension = extension;
        this.offset = offset;
        this.signature = signature;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    /** True for the types of a picture this platform accepts: nothing else is shown inline from our address. */
    public static boolean isPicture(String contentType) {
        return contentType != null && Arrays.stream(values()).anyMatch(format -> format.contentType.equalsIgnoreCase(contentType));
    }

    public static Optional<ImageFormat> detect(byte[] content) {
        return Arrays.stream(values()).filter(format -> format.matches(content)).findFirst();
    }

    private boolean matches(byte[] content) {
        if (content == null || content.length < offset + signature.length) return false;
        for (int i = 0; i < signature.length; i++) {
            if ((content[offset + i] & 0xFF) != signature[i]) return false;
        }
        return this != WEBP || (content[0] == 'R' && content[1] == 'I' && content[2] == 'F' && content[3] == 'F');
    }
}
