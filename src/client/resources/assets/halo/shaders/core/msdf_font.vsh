#version 330 core

uniform mat4 ProjModelViewMat;

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec4 CustomData;
in vec4 Color2;
in vec4 ShadowProps;

out vec4 vertexColor;
out vec2 texCoord;
out float pxRange;

void main() {
    gl_Position = ProjModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    texCoord = UV0;
    pxRange = CustomData.x; // Per-glyph pixel range for MSDF
}
