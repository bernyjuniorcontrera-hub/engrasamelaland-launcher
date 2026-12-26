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
    // grosor según la distancia (la línea mide lo mismo en pantalla) y empujado un poco hacia atrás, para que
    // solo asome en la silueta y no entre piezas pegadas (eso eran las rayas sueltas)
    float dist = length(Position);
    vec3 p = Position + normalize(Normal) * clamp(dist * 0.0045, 0.008, 0.08) + normalize(Position) * 0.07;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
    vertexDistance = fog_distance(p, FogShape);
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
