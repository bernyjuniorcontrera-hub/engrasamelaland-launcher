#version 150
// Efectos de pantalla de los artefactos: onda que deforma, separación de colores, desenfoque hacia el centro,
// ondulación de calor, destello cálido y viñeta.
uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Onda;    // radio de la onda (0..1.6); negativo = sin onda
uniform float Fuerza;  // cuánto deforma la onda
uniform float Croma;   // separación rojo/azul hacia los bordes
uniform float Zoom;    // desenfoque radial (velocidad)
uniform float Tinte;   // destello cálido
uniform float Vineta;  // bordes oscuros
uniform float Ondula;  // ondulación tipo calor
uniform float Reloj;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 d = texCoord - vec2(0.5);
    float aspect = InSize.x / InSize.y;
    float r = length(vec2(d.x * aspect, d.y));
    vec2 dir = length(d) > 0.0001 ? normalize(d) : vec2(0.0);
    vec2 uv = texCoord;
    if (Onda >= 0.0) {
        float x = (r - Onda) / 0.08;
        uv -= dir * exp(-x * x) * x * Fuerza * 0.035;
    }
    if (Ondula > 0.0) {
        uv += vec2(sin(uv.y * 40.0 + Reloj * 9.0), cos(uv.x * 34.0 + Reloj * 7.0)) * 0.004 * Ondula * (0.4 + r);
    }
    vec3 col = vec3(0.0);
    float total = 0.0;
    vec2 off = d * Croma * 0.03 * (0.4 + r);
    for (int i = 0; i < 8; i++) {
        float t = float(i) / 7.0;
        vec2 s = uv - d * Zoom * 0.14 * t;
        float k = 1.0 - t * 0.6;
        col.r += texture(DiffuseSampler, s + off).r * k;
        col.g += texture(DiffuseSampler, s).g * k;
        col.b += texture(DiffuseSampler, s - off).b * k;
        total += k;
    }
    col /= total;
    col = mix(col, col * vec3(1.25, 1.06, 0.82) + vec3(0.16, 0.07, 0.0), clamp(Tinte, 0.0, 1.0));
    col *= 1.0 - smoothstep(0.3, 0.95, r) * Vineta;
    fragColor = vec4(col, 1.0);
}
