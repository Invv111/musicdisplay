#version 330 core

uniform mat4 ProjModelViewMat;

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec4 CustomData;  // [rectWidth, rectHeight, radius, unused]
in vec4 Color2;      // unused
in vec4 ShadowProps; // [uMin, vMin, uMax, vMax]

out vec4 vertexColor;
out vec2 texCoord;     // Lokalne współrzędne quada (0..1) dla SDF
out vec2 rectSize;     // Wymiary prostokąta w pikselach
out float radius;      // Promień zaokrąglenia
out vec4 uvBounds;     // [uMin, vMin, uMax, vMax] zakres UV dla croppowania

void main() {
    gl_Position = ProjModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    texCoord = UV0;
    rectSize = CustomData.xy;
    radius = CustomData.z;
    uvBounds = ShadowProps;
}
