package com.haloclient.client.compat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL33C;

/** One of the mod's shader programs, compiled on first use. */
public final class RenderPipeline {

    private static final String[] ATTRIBUTES = {"Position", "Color", "UV0", "CustomData", "Color2", "ShadowProps"};

    private final String vertex;
    private final String fragment;
    private final float[] matrix = new float[16];
    private int program;
    private int projection;

    public RenderPipeline(String vertex, String fragment) {
        this.vertex = vertex;
        this.fragment = fragment;
    }

    void use(Matrix4f projectionModelView) {
        if (program == 0) {
            program = link();
            projection = GL33C.glGetUniformLocation(program, "ProjModelViewMat");
            GL33C.glUseProgram(program);
            int sampler = GL33C.glGetUniformLocation(program, "Sampler0");
            if (sampler >= 0) {
                GL33C.glUniform1i(sampler, 0);
            }
        }
        GL33C.glUseProgram(program);
        GL33C.glUniformMatrix4fv(projection, false, projectionModelView.get(matrix));
    }

    private int link() {
        int v = compile(GL33C.GL_VERTEX_SHADER, vertex + ".vsh");
        int f = compile(GL33C.GL_FRAGMENT_SHADER, fragment + ".fsh");
        int p = GL33C.glCreateProgram();
        GL33C.glAttachShader(p, v);
        GL33C.glAttachShader(p, f);
        for (int i = 0; i < ATTRIBUTES.length; i++) {
            GL33C.glBindAttribLocation(p, i, ATTRIBUTES[i]);
        }
        GL33C.glLinkProgram(p);
        GL33C.glDeleteShader(v);
        GL33C.glDeleteShader(f);
        if (GL33C.glGetProgrami(p, GL33C.GL_LINK_STATUS) == GL33C.GL_FALSE) {
            throw new IllegalStateException("MusicDisplay shader " + fragment + " did not link: " + GL33C.glGetProgramInfoLog(p));
        }
        return p;
    }

    private static int compile(int type, String file) {
        String source;
        try (InputStream in = RenderPipeline.class.getResourceAsStream("/assets/halo/shaders/core/" + file)) {
            if (in == null) {
                throw new IOException("missing");
            }
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("MusicDisplay shader " + file + " cannot be read", e);
        }
        int shader = GL33C.glCreateShader(type);
        GL33C.glShaderSource(shader, source);
        GL33C.glCompileShader(shader);
        if (GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS) == GL33C.GL_FALSE) {
            throw new IllegalStateException("MusicDisplay shader " + file + " did not compile: " + GL33C.glGetShaderInfoLog(shader));
        }
        return shader;
    }
}
