package com.haloclient.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

/**
 * Draws the mod's shapes on Minecraft 1.20 - 1.21.4, which have no GuiRenderState. Shapes are collected with
 * {@link #submit} and drawn in that order by {@link #flush}, with plain OpenGL. All state that is touched is put back,
 * so Minecraft's (and Sodium's / Iris') cached state stays right.
 */
public final class GlGui {

    private static final int STRIDE = 60; // position 3f, color 4ub, uv 2f, custom 4f, color2 4ub, shadow 4f
    private static final List<GuiElementRenderState> QUEUE = new ArrayList<>();
    private static final Vertices VERTICES = new Vertices();
    private static int vao;
    private static int vbo;
    private static int ebo;
    private static int indexedQuads;
    private static boolean broken;

    private GlGui() {
    }

    public static void submit(GuiGraphics graphics, GuiElementRenderState element) {
        if (element.bounds() != null) { // null = completely clipped
            QUEUE.add(element);
        }
    }

    /** The 2D part of the current pose. */
    public static Matrix3x2f pose(GuiGraphics graphics) {
        Matrix4f m = graphics.pose().last().pose();
        return new Matrix3x2f(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
    }

    public static void flush(GuiGraphics graphics) {
        if (QUEUE.isEmpty()) {
            return;
        }
        if (broken) {
            QUEUE.clear();
            return;
        }
        graphics.flush(); // what Minecraft drew so far belongs below
        State state = new State();
        try {
            draw();
        } catch (RuntimeException e) {
            broken = true; // for example a shader the driver refuses: don't spam the log every frame
            System.err.println("[MusicDisplay] Drawing is turned off: " + e);
            e.printStackTrace();
        } finally {
            QUEUE.clear();
            state.restore();
        }
    }

    private record Batch(RenderPipeline pipeline, int texture, @Nullable ScreenRectangle scissor, int firstQuad, int quads) {
    }

    private static void draw() {
        List<Batch> batches = new ArrayList<>();
        VERTICES.reset();
        for (GuiElementRenderState e : QUEUE) {
            int first = VERTICES.quads();
            e.buildVertices(VERTICES);
            int added = VERTICES.quads() - first;
            if (added == 0) {
                continue;
            }
            Batch last = batches.isEmpty() ? null : batches.get(batches.size() - 1);
            if (last != null && last.pipeline == e.pipeline() && last.texture == e.textureSetup().id()
                    && java.util.Objects.equals(last.scissor, e.scissorArea())) {
                batches.set(batches.size() - 1, new Batch(last.pipeline, last.texture, last.scissor, last.firstQuad, last.quads + added));
            } else {
                batches.add(new Batch(e.pipeline(), e.textureSetup().id(), e.scissorArea(), first, added));
            }
        }
        if (batches.isEmpty()) {
            return;
        }

        bindBuffers();
        GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, VERTICES.data(), GL33C.GL_STREAM_DRAW);
        ensureIndices(VERTICES.quads());

        GL33C.glEnable(GL33C.GL_BLEND);
        GL33C.glBlendEquation(GL33C.GL_FUNC_ADD);
        GL33C.glBlendFuncSeparate(GL33C.GL_SRC_ALPHA, GL33C.GL_ONE_MINUS_SRC_ALPHA, GL33C.GL_ONE, GL33C.GL_ONE_MINUS_SRC_ALPHA);
        GL33C.glDisable(GL33C.GL_DEPTH_TEST);
        GL33C.glDisable(GL33C.GL_CULL_FACE);
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
        GL33C.glBindSampler(0, 0);

        Matrix4f matrix = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix());
        for (Batch b : batches) {
            b.pipeline.use(matrix);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, b.texture);
            scissor(b.scissor);
            GL33C.glDrawElements(GL33C.GL_TRIANGLES, b.quads * 6, GL33C.GL_UNSIGNED_INT, b.firstQuad * 24L);
        }
    }

    private static void scissor(@Nullable ScreenRectangle r) {
        if (r == null) {
            GL33C.glDisable(GL33C.GL_SCISSOR_TEST);
            return;
        }
        var window = Minecraft.getInstance().getWindow();
        double scale = window.getGuiScale();
        GL33C.glEnable(GL33C.GL_SCISSOR_TEST);
        GL33C.glScissor((int) (r.left() * scale), (int) (window.getHeight() - r.bottom() * scale),
                Math.max(0, (int) (r.width() * scale)), Math.max(0, (int) (r.height() * scale)));
    }

    private static void bindBuffers() {
        if (vao != 0) {
            GL33C.glBindVertexArray(vao);
            GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vbo);
            return;
        }
        vao = GL33C.glGenVertexArrays();
        vbo = GL33C.glGenBuffers();
        ebo = GL33C.glGenBuffers();
        GL33C.glBindVertexArray(vao);
        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vbo);
        GL33C.glBindBuffer(GL33C.GL_ELEMENT_ARRAY_BUFFER, ebo);
        attribute(0, 3, GL33C.GL_FLOAT, 0);
        attribute(1, 4, GL33C.GL_UNSIGNED_BYTE, 12);
        attribute(2, 2, GL33C.GL_FLOAT, 16);
        attribute(3, 4, GL33C.GL_FLOAT, 24);
        attribute(4, 4, GL33C.GL_UNSIGNED_BYTE, 40);
        attribute(5, 4, GL33C.GL_FLOAT, 44);
    }

    private static void attribute(int index, int size, int type, long offset) {
        GL33C.glEnableVertexAttribArray(index);
        GL33C.glVertexAttribPointer(index, size, type, type == GL33C.GL_UNSIGNED_BYTE, STRIDE, offset);
    }

    private static void ensureIndices(int quads) {
        if (quads <= indexedQuads) {
            return;
        }
        int n = Math.max(quads, 512);
        ByteBuffer indices = MemoryUtil.memAlloc(n * 24);
        for (int q = 0; q < n; q++) {
            int v = q * 4;
            indices.putInt(v).putInt(v + 1).putInt(v + 2).putInt(v + 2).putInt(v + 3).putInt(v);
        }
        indices.flip();
        GL33C.glBufferData(GL33C.GL_ELEMENT_ARRAY_BUFFER, indices, GL33C.GL_STATIC_DRAW);
        MemoryUtil.memFree(indices);
        indexedQuads = n;
    }

    /** Four vertices per quad, in the order the render states emit them. */
    private static final class Vertices implements VertexConsumer {
        private ByteBuffer buffer = MemoryUtil.memAlloc(STRIDE * 4 * 256);
        private int vertices;
        private int at;

        void reset() {
            vertices = 0;
        }

        int quads() {
            return vertices / 4;
        }

        ByteBuffer data() {
            return buffer.position(0).limit(vertices * STRIDE);
        }

        @Override
        public VertexConsumer addVertexWith2DPose(Matrix3x2f pose, float x, float y) {
            at = vertices++ * STRIDE;
            buffer.clear();
            if (at + STRIDE > buffer.capacity()) {
                buffer = MemoryUtil.memRealloc(buffer, buffer.capacity() * 2);
            }
            buffer.putFloat(at, pose.m00() * x + pose.m10() * y + pose.m20());
            buffer.putFloat(at + 4, pose.m01() * x + pose.m11() * y + pose.m21());
            buffer.putFloat(at + 8, 0.0F);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            return color(at + 12, argb);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            buffer.putFloat(at + 16, u).putFloat(at + 20, v);
            return this;
        }

        @Override
        public VertexConsumer setCustomData(float x, float y, float z, float w) {
            return four(at + 24, x, y, z, w);
        }

        @Override
        public VertexConsumer setColor2(int argb) {
            return color(at + 40, argb);
        }

        @Override
        public VertexConsumer setShadowProps(float x, float y, float z, float w) {
            return four(at + 44, x, y, z, w);
        }

        private VertexConsumer color(int i, int argb) {
            buffer.put(i, (byte) (argb >> 16)).put(i + 1, (byte) (argb >> 8)).put(i + 2, (byte) argb).put(i + 3, (byte) (argb >>> 24));
            return this;
        }

        private VertexConsumer four(int i, float x, float y, float z, float w) {
            buffer.putFloat(i, x).putFloat(i + 4, y).putFloat(i + 8, z).putFloat(i + 12, w);
            return this;
        }
    }

    /** Everything {@link #draw} changes. */
    private static final class State {
        private final int activeTexture = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
        private final int texture;
        private final int sampler;
        private final int program = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        private final int vertexArray = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
        private final int arrayBuffer = GL33C.glGetInteger(GL33C.GL_ARRAY_BUFFER_BINDING);
        private final int srcRgb = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_RGB);
        private final int dstRgb = GL33C.glGetInteger(GL33C.GL_BLEND_DST_RGB);
        private final int srcAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_ALPHA);
        private final int dstAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_DST_ALPHA);
        private final int equationRgb = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_RGB);
        private final int equationAlpha = GL33C.glGetInteger(GL33C.GL_BLEND_EQUATION_ALPHA);
        private final boolean blend = GL33C.glIsEnabled(GL33C.GL_BLEND);
        private final boolean depth = GL33C.glIsEnabled(GL33C.GL_DEPTH_TEST);
        private final boolean cull = GL33C.glIsEnabled(GL33C.GL_CULL_FACE);
        private final boolean scissor = GL33C.glIsEnabled(GL33C.GL_SCISSOR_TEST);
        private final int[] scissorBox = new int[4];

        State() {
            GL33C.glGetIntegerv(GL33C.GL_SCISSOR_BOX, scissorBox);
            GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
            texture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
            sampler = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
        }

        void restore() {
            GL33C.glUseProgram(program);
            GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
            GL33C.glBindSampler(0, sampler);
            GL33C.glActiveTexture(activeTexture);
            GL33C.glBindVertexArray(vertexArray);
            GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, arrayBuffer);
            GL33C.glBlendEquationSeparate(equationRgb, equationAlpha);
            GL33C.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            toggle(GL33C.GL_BLEND, blend);
            toggle(GL33C.GL_DEPTH_TEST, depth);
            toggle(GL33C.GL_CULL_FACE, cull);
            toggle(GL33C.GL_SCISSOR_TEST, scissor);
            GL33C.glScissor(scissorBox[0], scissorBox[1], scissorBox[2], scissorBox[3]);
        }

        private static void toggle(int capability, boolean on) {
            if (on) {
                GL33C.glEnable(capability);
            } else {
                GL33C.glDisable(capability);
            }
        }
    }
}
