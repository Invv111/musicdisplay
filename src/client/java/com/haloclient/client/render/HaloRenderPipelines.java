package com.haloclient.client.render;

import com.haloclient.client.compat.RenderPipeline;

/** The shader programs in assets/halo/shaders/core. */
public final class HaloRenderPipelines {

    public static final RenderPipeline ROUNDED_RECT = new RenderPipeline("rounded_rect", "rounded_rect");
    public static final RenderPipeline ROUNDED_BLUR = new RenderPipeline("rounded_blur", "rounded_blur");
    public static final RenderPipeline LIQUID_GLASS = new RenderPipeline("rounded_blur", "liquid_glass");
    public static final RenderPipeline MSDF_FONT = new RenderPipeline("msdf_font", "msdf_font");
    public static final RenderPipeline IMAGE = new RenderPipeline("image", "image");
    public static final RenderPipeline SPINNER = new RenderPipeline("rounded_rect", "spinner");

    private HaloRenderPipelines() {
    }
}
