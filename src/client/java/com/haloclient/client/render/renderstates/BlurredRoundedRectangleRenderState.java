package com.haloclient.client.render.renderstates;

import com.haloclient.client.compat.RenderPipeline;
import com.haloclient.client.compat.VertexConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import com.haloclient.client.compat.ScreenRectangle;
import com.haloclient.client.compat.TextureSetup;
import com.haloclient.client.compat.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.jetbrains.annotations.Nullable;

/**
 * Wariant RoundedRectangle, który zamiast koloru używa tekstury z przechwyconym tłem
 * i w shaderze wykonuje gaussian blur. shadowProps.x niesie blurStrength, shadowProps.y bloom.
 */
@Environment(EnvType.CLIENT)
public record BlurredRoundedRectangleRenderState(
    RenderPipeline pipeline,
    TextureSetup textureSetup,
    Matrix3x2f pose,
    float x, float y, float width, float height,
    int color, int color2,
    float radius, float borderThickness,
    float blurStrength, float bloom,
    float gradientAngle,
    float cornerMask,
    @Nullable ScreenRectangle scissorArea,
    @Nullable ScreenRectangle bounds
) implements GuiElementRenderState {

    // Konstruktor dla unikalnego koloru (wsteczna kompatybilność)
    public BlurredRoundedRectangleRenderState(
        final RenderPipeline pipeline,
        final TextureSetup textureSetup,
        final Matrix3x2f pose,
        final float x, final float y, final float width, final float height,
        final int color,
        final float radius,
        final float blurStrength,
        final float bloom,
        @Nullable final ScreenRectangle scissorArea
    ) {
        this(pipeline, textureSetup, pose, x, y, width, height,
            color, color,
            radius, 0.0f,
            blurStrength, bloom, 0.0f, 0.0f,
            scissorArea,
            getBounds(x, y, width, height, pose, scissorArea));
    }

    // Konstruktor dla gradientu
    public BlurredRoundedRectangleRenderState(
        final RenderPipeline pipeline,
        final TextureSetup textureSetup,
        final Matrix3x2f pose,
        final float x, final float y, final float width, final float height,
        final int color, final int color2,
        final float radius,
        final float blurStrength,
        final float bloom,
        final float gradientAngle,
        @Nullable final ScreenRectangle scissorArea
    ) {
        this(pipeline, textureSetup, pose, x, y, width, height,
            color, color2,
            radius, 0.0f,
            blurStrength, bloom, gradientAngle, 0.0f,
            scissorArea,
            getBounds(x, y, width, height, pose, scissorArea));
    }

    // Konstruktor dla custom cornerMask (np. bez zaokrąglenia z prawej = 1.0f)
    public BlurredRoundedRectangleRenderState(
        final RenderPipeline pipeline,
        final TextureSetup textureSetup,
        final Matrix3x2f pose,
        final float x, final float y, final float width, final float height,
        final int color, final int color2,
        final float radius,
        final float blurStrength,
        final float bloom,
        final float gradientAngle,
        final float cornerMask,
        @Nullable final ScreenRectangle scissorArea
    ) {
        this(pipeline, textureSetup, pose, x, y, width, height,
            color, color2,
            radius, 0.0f,
            blurStrength, bloom, gradientAngle, cornerMask,
            scissorArea,
            getBounds(x, y, width, height, pose, scissorArea));
    }

    @Override
    public void buildVertices(final VertexConsumer vertexConsumer) {
        // Powiększamy geometrię o promień blooma (rozmycia cienia), by móc wyrenderować go poza granicami prostokąta.
        float renderX = x - bloom;
        float renderY = y - bloom;
        float renderX1 = x + width + bloom;
        float renderY1 = y + height + bloom;

        addVertex(vertexConsumer, renderX, renderY, 0.0f, 0.0f); // TL
        addVertex(vertexConsumer, renderX, renderY1, 0.0f, 1.0f); // BL
        addVertex(vertexConsumer, renderX1, renderY1, 1.0f, 1.0f); // BR
        addVertex(vertexConsumer, renderX1, renderY, 1.0f, 0.0f); // TR
    }

    private void addVertex(VertexConsumer v, float vx, float vy, float u, float vCoord) {
        // Kolor ustawiamy na biały (shadery pobierają barwę z tekstury i miksują z FragColor)
        v.addVertexWith2DPose(pose, vx, vy).setColor(color).setUv(u, vCoord);
        // CustomData: [width, height, radius, borderThickness]
        v.setCustomData(width, height, radius, borderThickness);
        v.setColor2(color2);
        // ShadowProps: [blurStrength, bloom, gradientAngle, cornerMask]
        v.setShadowProps(blurStrength, bloom, gradientAngle, cornerMask);
    }

    @Nullable
    private static ScreenRectangle getBounds(final float x, final float y, final float width, final float height, final Matrix3x2f pose, @Nullable final ScreenRectangle scissorArea) {
        ScreenRectangle bounds = (new ScreenRectangle((int)x, (int)y, (int)width, (int)height)).transformMaxBounds(pose);
        return scissorArea != null ? scissorArea.intersection(bounds) : bounds;
    }

    @Override public RenderPipeline pipeline() { return pipeline; }
    @Override public TextureSetup textureSetup() { return textureSetup; }
    
    @Nullable @Override public ScreenRectangle scissorArea() { return scissorArea; }
    @Nullable @Override public ScreenRectangle bounds() { return bounds; }
}
