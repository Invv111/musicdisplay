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

layout(location = 0) out vec2 FragCoord;
layout(location = 1) out vec2 TexCoord;
layout(location = 2) out vec4 FragColor;
layout(location = 3) out vec4 vCustomData;
layout(location = 4) out vec4 vColor2;
layout(location = 5) out vec4 vShadowProps;

void main() {
    // Obliczamy finalną pozycję na ekranie we współrzędnych NDC (-1 do 1)
    gl_Position = ProjMat * ModelViewMat * vec4(Position + ModelOffset, 1.0);

    // FragCoord to lokalne UV prostokata dla zaokrągleń (0..1)
    FragCoord = UV0;
    
    // TexCoord to pozycja na ekranie wyliczona bezpośrednio z pozycji wierzchołka.
    // To GWARANTUJE, że prostokąt patrzy dokładnie na to, co jest pod nim,
    // niezależnie od rozdzielczości okna czy GUI Scale.
    TexCoord = gl_Position.xy * 0.5 + 0.5;
    
    FragColor = Color * ColorModulator;
    vCustomData = CustomData;
    vColor2 = Color2;
    vShadowProps = ShadowProps;
}
