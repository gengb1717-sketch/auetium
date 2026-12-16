#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.52;
    mat2 m = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * vnoise(p);
        p = m * p * 2.06 + vec2(1.9, 2.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Чёрное пламя Смерти (Dark Souls Black Flame / Solo Leveling Shadow):
    // плотное смоляно-чёрное ядро + холодная бритвенная призрачно-пепельная кромка!
    float swirl = fbm(vec2(uv.x * 5.0, uv.y * 6.5 - t * 2.2));
    float wisp  = fbm(vec2(uv.x * 10.0 + swirl * 1.3, uv.y * 10.5 - t * 3.4));

    float edgeX = min(uv.x, 1.0 - uv.x);
    float rimSoft = smoothstep(0.22, 0.015, edgeX);
    float razor   = smoothstep(0.065, 0.0, edgeX);
    float streak  = smoothstep(0.64, 0.88, swirl * 0.58 + wisp * 0.42);

    vec3 colAbyssBlack = vec3(0.025, 0.028, 0.042);
    vec3 colColdAsh    = vec3(0.22, 0.26, 0.34);
    vec3 colMistSilver = vec3(0.72, 0.80, 0.90);
    vec3 colGhostWhite = vec3(0.95, 0.98, 1.00);

    vec3 rgb = mix(colAbyssBlack, colColdAsh, smoothstep(0.32, 0.74, swirl));
    rgb = mix(rgb, colMistSilver, clamp(rimSoft * 0.72 + streak * 0.68, 0.0, 0.95));
    rgb = mix(rgb, colGhostWhite, clamp(razor * 0.92, 0.0, 1.0));

    // Аккуратно уважаем яркость vertexColor (тёмные полосы vs бледно-серебряные дуги)
    float vcLum = dot(vertexColor.rgb, vec3(0.30, 0.59, 0.11));
    rgb = mix(rgb * 0.78, rgb * (0.65 + 0.55 * vcLum), 0.55);

    float alpha = clamp((0.88 + rimSoft * 0.12) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
