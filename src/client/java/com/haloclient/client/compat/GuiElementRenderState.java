package com.haloclient.client.compat;

import org.jetbrains.annotations.Nullable;

/** Stand-in for the 1.21.6+ interface: one shape on the screen. Drawn by {@link GlGui}. */
public interface GuiElementRenderState {

    void buildVertices(VertexConsumer vertexConsumer);

    RenderPipeline pipeline();

    TextureSetup textureSetup();

    @Nullable
    ScreenRectangle scissorArea();

    @Nullable
    ScreenRectangle bounds();
}
