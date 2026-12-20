#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in vec4 CustomData;  // [rectWidth, rectHeight, radius, unused]
layout(location = 4) in vec4 Color2;      // unused
layout(location = 5) in vec4 ShadowProps; // [uMin, vMin, uMax, vMax]

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 texCoord;     // Lokalne współrzędne quada (0..1) dla SDF
layout(location = 2) out vec2 rectSize;     // Wymiary prostokąta w pikselach
layout(location = 3) out float radius;      // Promień zaokrąglenia
layout(location = 4) out vec4 uvBounds;     // [uMin, vMin, uMax, vMax] zakres UV dla croppowania

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color * ColorModulator;
    texCoord = UV0;
    rectSize = CustomData.xy;
    radius = CustomData.z;
    uvBounds = ShadowProps;
}
