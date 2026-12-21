package com.haloclient.client.compat;

import java.io.IOException;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

/** A linear-filtered RGBA texture. Every call leaves Minecraft's texture binding and unpack state as it was. */
public final class GlTexture {

    private final int width;
    private final int height;
    private int id;

    private GlTexture(int id, int width, int height) {
        this.id = id;
        this.width = width;
        this.height = height;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public TextureSetup setup() {
        return new TextureSetup(id);
    }

    public void close() {
        if (id != 0) {
            GL33C.glDeleteTextures(id);
            id = 0;
        }
    }

    /** Decodes a PNG/JPG and uploads it. */
    public static GlTexture decode(byte[] file, boolean mipmaps, int minSize) throws IOException {
        ByteBuffer in = MemoryUtil.memAlloc(file.length);
        ByteBuffer pixels = null;
        try {
            in.put(file).flip();
            int[] w = new int[1], h = new int[1], channels = new int[1];
            pixels = STBImage.stbi_load_from_memory(in, w, h, channels, 4);
            if (pixels == null) {
                throw new IOException("cannot decode image: " + STBImage.stbi_failure_reason());
            }
            if (w[0] < minSize || h[0] < minSize) {
                throw new IOException("image too small: " + w[0] + "x" + h[0]);
            }
            return upload(pixels, w[0], h[0], mipmaps);
        } finally {
            if (pixels != null) {
                STBImage.stbi_image_free(pixels);
            }
            MemoryUtil.memFree(in);
        }
    }

    private static final int[] UNPACK = {GL33C.GL_UNPACK_ALIGNMENT, GL33C.GL_UNPACK_ROW_LENGTH, GL33C.GL_UNPACK_SKIP_PIXELS,
            GL33C.GL_UNPACK_SKIP_ROWS, GL33C.GL_UNPACK_IMAGE_HEIGHT, GL33C.GL_UNPACK_SKIP_IMAGES};

    private static GlTexture upload(ByteBuffer pixels, int w, int h, boolean mipmaps) {
        int oldTexture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
        int oldBuffer = GL33C.glGetInteger(GL33C.GL_PIXEL_UNPACK_BUFFER_BINDING);
        int[] old = new int[UNPACK.length];
        for (int i = 0; i < old.length; i++) {
            old[i] = GL33C.glGetInteger(UNPACK[i]);
            GL33C.glPixelStorei(UNPACK[i], i == 0 ? 4 : 0);
        }
        GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, 0);
        int id = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, id);
        GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA8, w, h, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, pixels);
        if (mipmaps) {
            GL33C.glGenerateMipmap(GL33C.GL_TEXTURE_2D);
        }
        linear(mipmaps);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, oldTexture);
        GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, oldBuffer);
        for (int i = 0; i < old.length; i++) {
            GL33C.glPixelStorei(UNPACK[i], old[i]);
        }
        return new GlTexture(id, w, h);
    }

    /** Copies the color of a framebuffer into this texture (or a new one if the size changed). */
    public static GlTexture copyFramebuffer(GlTexture target, int framebuffer, int w, int h) {
        int oldTexture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
        int oldRead = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
        if (target == null || target.id == 0 || target.width != w || target.height != h) {
            if (target != null) {
                target.close();
            }
            target = new GlTexture(GL33C.glGenTextures(), w, h);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, target.id);
            GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_RGBA8, w, h, 0, GL33C.GL_RGBA, GL33C.GL_UNSIGNED_BYTE, 0L);
            linear(false);
        } else {
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, target.id);
        }
        GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, framebuffer);
        GL33C.glCopyTexSubImage2D(GL33C.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, oldRead);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, oldTexture);
        return target;
    }

    private static void linear(boolean mipmaps) {
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, mipmaps ? GL33C.GL_LINEAR_MIPMAP_LINEAR : GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_S, GL33C.GL_CLAMP_TO_EDGE);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_WRAP_T, GL33C.GL_CLAMP_TO_EDGE);
        if (!mipmaps) {
            GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAX_LEVEL, 0);
        }
    }
}
