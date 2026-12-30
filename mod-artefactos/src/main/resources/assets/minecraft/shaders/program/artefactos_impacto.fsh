#version 150
// Efectos de pantalla de los artefactos (referencia: DEDsafío 4): onda que deforma, colores separados,
// desenfoque radial, túnel de velocidad con rayas de color, destello blanco con halo, tinte y saturación.
uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Onda, Fuerza, Croma, Zoom, Tinte, Vineta, Ondula, Reloj;
uniform float ColorR, ColorG, ColorB, Destello, Tunel, Satura;
in vec2 texCoord;
out vec4 fragColor;

float hash(float n) { return fract(sin(n) * 43758.5453); }

void main() {
    vec2 d = texCoord - vec2(0.5);
    float aspect = InSize.x / InSize.y;
    float r = length(vec2(d.x * aspect, d.y));
    vec2 dir = length(d) > 0.0001 ? normalize(d) : vec2(0.0);
    vec2 uv = texCoord;
    if (Onda >= 0.0) {
        float x = (r - Onda) / 0.09;
        uv -= dir * exp(-x * x) * x * Fuerza * 0.05;
    }
    if (Ondula > 0.0)
        uv += vec2(sin(uv.y * 40.0 + Reloj * 9.0), cos(uv.x * 34.0 + Reloj * 7.0)) * 0.005 * Ondula * (0.4 + r);
    vec3 col = vec3(0.0);
    float total = 0.0;
    vec2 off = d * Croma * 0.04 * (0.4 + r);
    for (int i = 0; i < 10; i++) {
        float t = float(i) / 9.0;
        vec2 s = uv - d * Zoom * 0.18 * t;
        float k = 1.0 - t * 0.6;
        col.r += texture(DiffuseSampler, s + off).r * k;
        col.g += texture(DiffuseSampler, s).g * k;
        col.b += texture(DiffuseSampler, s - off).b * k;
        total += k;
    }
    col /= total;
    // túnel: rayas radiales rosas y azules que salen del centro (como el salto del cubo en DEDsafío)
    if (Tunel > 0.0) {
        float ang = atan(d.y, d.x);
        float sector = floor((ang + 3.14159) * 40.0);
        float raya = step(0.55, hash(sector)) * smoothstep(0.08, 0.6, r);
        float mov = fract(r * 3.0 - Reloj * 4.0 + hash(sector + 7.0));
        vec3 tono = mix(vec3(1.0, 0.35, 0.75), vec3(0.35, 0.65, 1.0), hash(sector + 3.0));
        col += tono * raya * smoothstep(0.0, 0.25, mov) * (1.0 - mov) * Tunel * 1.4;
    }
    // saturación y tinte de color
    float gris = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(vec3(gris), col, Satura);
    vec3 tinte = vec3(ColorR, ColorG, ColorB);
    col = mix(col, col * tinte * 1.35 + tinte * 0.12, clamp(Tinte, 0.0, 1.0));
    // destello blanco con halo de colores en los bordes
    col += Destello * (vec3(1.0) * (1.0 - r * 0.6) + vec3(0.6, 0.2, 0.8) * smoothstep(0.4, 0.9, r));
    col *= 1.0 - smoothstep(0.3, 0.95, r) * Vineta;
    fragColor = vec4(col, 1.0);
}
