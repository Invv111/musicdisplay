package com.haloclient.client.compat;

import org.joml.Matrix3x2f;

public interface VertexConsumer {

    VertexConsumer addVertexWith2DPose(Matrix3x2f pose, float x, float y);

    VertexConsumer setColor(int argb);

    VertexConsumer setUv(float u, float v);

    VertexConsumer setCustomData(float x, float y, float z, float w);

    VertexConsumer setColor2(int argb);

    VertexConsumer setShadowProps(float x, float y, float z, float w);
}
