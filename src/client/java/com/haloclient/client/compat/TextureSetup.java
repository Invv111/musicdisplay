package com.haloclient.client.compat;

/** The OpenGL texture an element samples (0 = none). */
public record TextureSetup(int id) {

    private static final TextureSetup NONE = new TextureSetup(0);

    public static TextureSetup noTexture() {
        return NONE;
    }
}
