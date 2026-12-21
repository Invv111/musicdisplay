package com.haloclient.client.render.font;

import com.haloclient.client.render.HaloRenderPipelines;
import com.haloclient.client.compat.RenderPipeline;
import com.haloclient.client.compat.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.haloclient.client.compat.ScreenRectangle;
import com.haloclient.client.compat.TextureSetup;
import com.haloclient.client.compat.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public record HaloFontRenderState(
    RenderPipeline pipeline,
    TextureSetup textureSetup,
    MsdfFont msdfFont,
    String text,
    Matrix3x2f pose,
    float x, float y,
    float size,
    int color,
    @Nullable ScreenRectangle scissorArea,
    @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {

    /**
     * Constructor for MSDF font — crisp text at any scale.
     */
    public HaloFontRenderState(MsdfFont msdfFont, String text, Matrix3x2f pose, float x, float y, float size, int color, @Nullable ScreenRectangle scissorArea) {
        this(HaloRenderPipelines.MSDF_FONT, msdfFont.getTextureSetup(), msdfFont, text, pose, x, y, size, color, scissorArea, getBoundsMsdf(x, y, text, msdfFont, size, pose, scissorArea));
    }

    @Override
    public void buildVertices(final VertexConsumer vertexConsumer) {
        msdfFont.drawString(vertexConsumer, pose, text, x, y, size, color);
    }

    @Nullable
    private static ScreenRectangle getBoundsMsdf(float x, float y, String text, MsdfFont msdfFont, float size, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea) {
        float width = msdfFont.getWidth(text, size);
        float height = msdfFont.getHeight(size);
        ScreenRectangle bounds = (new ScreenRectangle((int)x, (int)y, (int)width, (int)height)).transformMaxBounds(pose);
        return scissorArea != null ? scissorArea.intersection(bounds) : bounds;
    }

    @Override public RenderPipeline pipeline() { return pipeline; }
    @Override public TextureSetup textureSetup() { return textureSetup; }
    
    @Nullable @Override public ScreenRectangle scissorArea() { return scissorArea; }
    @Nullable @Override public ScreenRectangle bounds() { return bounds; }
}
