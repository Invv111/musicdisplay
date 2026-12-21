package com.haloclient.client.render.font;

import com.haloclient.client.compat.GlTexture;
import com.haloclient.client.compat.TextureSetup;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages MSDF font instances with lazy loading and caching.
 * MSDF atlases are stored in assets/halo/fonts/msdf/ as pairs of .png (atlas) and .json (metrics).
 */
public class MsdfFontManager {
    private static final Map<String, MsdfFont> fonts = new HashMap<>();
    private static final Map<String, GlTexture> atlases = new HashMap<>();

    /**
     * Gets (or lazily loads) an MSDF font by name.
     *
     * @param name       font file basename without extension (e.g. "inter-bold")
     * @param renderSize the desired rendering size in pixels
     * @return the MsdfFont instance, or null if loading failed
     */
    public static MsdfFont getFont(String name, float renderSize) {
        String key = name + "_" + renderSize;
        if (fonts.containsKey(key)) {
            return fonts.get(key);
        }

        try {
            ResourceLocation imageId = ResourceLocation.tryBuild("halo", "fonts/msdf/" + name + ".png");
            ResourceLocation jsonId = ResourceLocation.tryBuild("halo", "fonts/msdf/" + name + ".json");

            InputStream jsonStream = Minecraft.getInstance().getResourceManager().open(jsonId);

            MsdfFont font = new MsdfFont(atlas(name, imageId), jsonStream, renderSize);
            fonts.put(key, font);

            jsonStream.close();

            System.out.println("[Halo/MSDF] Loaded MSDF font: " + name + " at size " + renderSize);
            return font;
        } catch (Exception e) {
            System.err.println("[Halo/MSDF] Failed to load MSDF font: " + name);
            e.printStackTrace();
            return null;
        }
    }

    /** One texture per font, shared by all sizes. */
    private static TextureSetup atlas(String name, ResourceLocation id) throws java.io.IOException {
        GlTexture texture = atlases.get(name);
        if (texture == null) {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(id)) {
                texture = GlTexture.decode(in.readAllBytes(), false, 1);
            }
            atlases.put(name, texture);
        }
        return texture.setup();
    }
}
