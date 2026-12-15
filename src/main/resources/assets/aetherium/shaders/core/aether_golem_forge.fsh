#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float md1 = 8.0;
    float md2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = vec2(hash(n + g), hash(n + g + vec2(19.1, 37.7)));
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < md1) {
                md2 = md1;
                md1 = d;
            } else if (d < md2) {
                md2 = d;
            }
        }
    }
    return sqrt(md2) - sqrt(md1);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Древний выветренный гранит и глубокие каменные трещины
    float grain = noise(uv * 16.0) * 0.45 + noise(uv * 32.0) * 0.25;
    float cracks = smoothstep(0.09, 0.0, voronoiEdge(uv * 4.5));
    float mossMask = smoothstep(0.56, 0.78, noise(uv * 6.5 + vec2(4.2, 1.8))) * smoothstep(0.25, 0.85, uv.y);

    // 2. Тёплое пульсирующее золотисто-янтарное свечение древних рун в трещинах камня!
    float runePulse = 0.62 + 0.38 * sin(t * 3.4 + uv.y * 5.0);
    float runeGlow = cracks * runePulse;

    vec3 colSlateDark  = vec3(0.20, 0.22, 0.25);
    vec3 colGranite    = vec3(0.42, 0.45, 0.49);
    vec3 colMoss       = vec3(0.24, 0.46, 0.22);
    vec3 colRuneGold   = vec3(1.00, 0.74, 0.22);
    vec3 colRuneCore   = vec3(1.00, 0.94, 0.62);

    vec3 stone = mix(colSlateDark, colGranite, smoothstep(0.18, 0.72, grain));
    stone = mix(stone, colMoss, mossMask * 0.75);
    stone = mix(stone, stone * vertexColor.rgb * 1.15, 0.38);

    // Если vertexColor ярко-золотой — это светящийся рунический кристалл-ядро
    float isCrystal = smoothstep(0.35, 0.75, vertexColor.r - vertexColor.b);
    vec3 rgb = mix(stone, colRuneGold * 1.15, clamp(runeGlow * 0.72 + isCrystal * 0.82, 0.0, 1.0));
    rgb += colRuneCore * clamp(runeGlow * 0.32 + isCrystal * runePulse * 0.45, 0.0, 0.9);

    float alpha = clamp((0.92 + runeGlow * 0.08) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
