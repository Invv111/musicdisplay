package com.haloclient.client.compat;

/** net.minecraft.util.ARGB only exists since 1.21.2. */
public final class ARGB {

    private ARGB() {
    }

    public static int color(int alpha, int red, int green, int blue) {
        return (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255;
    }

    public static int color(int alpha, int rgb) {
        return alpha << 24 | rgb & 0xFFFFFF;
    }
}
