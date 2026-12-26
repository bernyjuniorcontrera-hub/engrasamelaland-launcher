#version 150

#moj_import <fog.glsl>

// Igual que rendertype_entity_cutout_no_cull de Minecraft 1.21.1, pero la luz se corta en 3 bandas duras (cel shade).

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;

// dos tonos duros, como dibujo animado: luz plena o sombra fría (tira a morado, como se sombrea en las skins)
vec3 bandas(float l) {
    if (l > 0.72) return vec3(1.0);
    return vec3(0.66, 0.62, 0.82);
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    vertexDistance = fog_distance(Position, FogShape);
    float l0 = max(0.0, dot(Light0_Direction, Normal));
    float l1 = max(0.0, dot(Light1_Direction, Normal));
    float luz = min(1.0, (l0 + l1) * 0.6 + 0.4);
    vertexColor = vec4(Color.rgb * bandas(luz), Color.a);
    lightMapColor = texelFetch(Sampler2, UV2 / 16, 0);
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = UV0;
}
