#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

void main() {
    float sampledAlpha = texture(Sampler0, texCoord).r;
    
    // Antialiasing / Sharpening using derivatives
    // This creates a sharp edge that is still smooth at the pixel level
    float edge = 0.5;
    float width = fwidth(sampledAlpha);
    float alpha = smoothstep(edge - width, edge + width, sampledAlpha);
    
    fragColor = vec4(vertexColor.rgb, vertexColor.a * alpha);
    if (fragColor.a < 0.001) discard;
}
