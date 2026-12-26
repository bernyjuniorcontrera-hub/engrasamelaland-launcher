#version 150

#moj_import <fog.glsl>

// Contorno (inverted hull): el modelo un poco inflado hacia fuera; se dibujan solo sus caras de atrás,
// así solo asoma por el borde de la silueta como una línea oscura.

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float Grosor;

out float vertexDistance;
out vec4 lightMapColor;
out vec2 texCoord0;

void main() {
    vec3 p = Position + normalize(Normal) * Grosor;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
    vertexDistance = fog_distance(p, FogShape);
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
