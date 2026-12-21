package com.haloclient.client.compat;

/** 1.21.6-1.21.8 give each GUI element a depth in buildVertices(consumer, z); the vertex helpers read it here.
 *  GUI vertices are only built on the render thread. */
public final class GuiZ {
    public static float z;

    private GuiZ() {
    }
}
