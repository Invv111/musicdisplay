#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

// Declared to match the vanilla pipeline's bindings; not sampled on purpose.
uniform sampler2D Sampler0;

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 texCoord0;

layout(location = 0) out vec4 fragColor;

void main() {
    // Ignorujemy teksturę gracza, rysujemy pełny, solidny kolor sylwetki
    // To gwarantuje, że środek postaci nie będzie pusty w entityOutlineTarget
    fragColor = vec4(ColorModulator.rgb * vertexColor.rgb, 1.0);
}
