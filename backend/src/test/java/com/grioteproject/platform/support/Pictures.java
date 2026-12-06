package com.grioteproject.platform.support;

/** Bytes that start like a real picture, which is all the platform looks at before keeping one. */
public final class Pictures {

    private Pictures() {
    }

    /** A PNG header followed by one byte, so two pictures with different seeds differ. */
    public static byte[] png(int seed) {
        return new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, (byte) seed};
    }

    public static byte[] webp() {
        return new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 1};
    }
}
