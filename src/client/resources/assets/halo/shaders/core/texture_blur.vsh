#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec4 CustomData;
layout(location = 4) in vec4 Color2;
layout(location = 5) in vec4 ShadowProps;

layout(location = 0) out vec2 TexCoord;
layout(location = 1) out vec4 FragColor;
layout(location = 2) out vec4 vCustomData;
layout(location = 3) out vec4 vColor2;
layout(location = 4) out vec4 vShadowProps;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position + ModelOffset, 1.0);
    TexCoord = UV0;
    FragColor = Color * ColorModulator;
    vCustomData = CustomData;
    vColor2 = Color2 * ColorModulator;
    vShadowProps = ShadowProps;
}
