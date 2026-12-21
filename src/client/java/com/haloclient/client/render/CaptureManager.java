package com.haloclient.client.render;

import com.haloclient.client.compat.GlTexture;
import com.haloclient.client.compat.TextureSetup;
import net.minecraft.client.Minecraft;

/** Copy of the finished world picture, taken before the GUI is drawn: the source for blur and glass. */
public final class CaptureManager {

    private static GlTexture capture;

    private CaptureManager() {
    }

    public static TextureSetup getCaptureTextureSetup() {
        return capture != null ? capture.setup() : TextureSetup.noTexture();
    }

    public static void updateCapture(Minecraft mc) {
        var target = mc.getMainRenderTarget();
        if (target != null && target.width > 0 && target.height > 0) {
            capture = GlTexture.copyFramebuffer(capture, target.frameBufferId, target.width, target.height);
        }
    }
}
