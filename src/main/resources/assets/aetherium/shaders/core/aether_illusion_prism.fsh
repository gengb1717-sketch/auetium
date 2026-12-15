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

// Трещины зеркального калейдоскопа (Voronoi) + фасетки преломления
vec2 voronoiMirror(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float md1 = 8.0;
    float md2 = 8.0;
    float cellId = 0.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = vec2(hash(n + g), hash(n + g + vec2(19.7, 43.1)));
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < md1) {
                md2 = md1;
                md1 = d;
                cellId = o.x;
            } else if (d < md2) {
                md2 = d;
            }
        }
    }
    return vec2(sqrt(md2) - sqrt(md1), cellId);
}

// Перламутровая радужная дисперсия призмы (орхидея -> аметист -> бирюза -> жемчуг)
vec3 opalIridescence(float phase) {
    vec3 c1 = vec3(0.92, 0.36, 1.00); // Орхидея-маджента
    vec3 c2 = vec3(0.52, 0.34, 1.00); // Гипнотический фиолет
    vec3 c3 = vec3(0.32, 0.94, 1.00); // Зеркальный аква-циан
    vec3 c4 = vec3(1.00, 0.78, 0.98); // Жемчужный блик
    float s = fract(phase);
    if (s < 0.33) return mix(c1, c2, s * 3.0);
    if (s < 0.66) return mix(c2, c3, (s - 0.33) * 3.0);
    return mix(c3, mix(c4, c1, 0.5), (s - 0.66) * 3.0);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Осколки зеркального стекла (крупные фасетки + тонкая призматическая паутина)
    vec2 vBig  = voronoiMirror(uv * vec2(4.2, 5.2));
    vec2 vFine = voronoiMirror(uv * vec2(9.5, 11.0) + vec2(1.7, -2.3));
    float shardEdge = smoothstep(0.085, 0.0, vBig.x) * 0.92 + smoothstep(0.06, 0.0, vFine.x) * 0.35;

    // 2. Хроматическая дисперсия и жидкое зеркальное отражение, скользящее по граням
    float wave = sin(uv.x * 8.0 - uv.y * 6.0 + t * 2.2 + vBig.y * 6.283);
    float sheen = pow(0.5 + 0.5 * sin(uv.x * 11.0 + uv.y * 9.0 - t * 2.8), 6.0);
    float rimX = min(uv.x, 1.0 - uv.x);
    float rimY = min(uv.y, 1.0 - uv.y);
    float rimGlow = smoothstep(0.14, 0.0, min(rimX, rimY));
    float razorEdge = smoothstep(0.038, 0.0, min(rimX, rimY));

    // 3. Перламутровые звёздочки-блики на изломах зеркала
    vec2 gUv = uv * vec2(10.0, 12.0);
    vec2 gCell = floor(gUv);
    vec2 gLoc = fract(gUv) - 0.5;
    float gSeed = hash(gCell + vec2(7.3, 31.1));
    float gTwinkle = step(0.86, gSeed) * pow(max(0.0, sin(t * 5.2 + gSeed * 62.83)), 3.0);
    float glint = gTwinkle * clamp(exp(-abs(gLoc.x) * 28.0) * exp(-abs(gLoc.y) * 8.0)
                                 + exp(-abs(gLoc.y) * 28.0) * exp(-abs(gLoc.x) * 8.0), 0.0, 1.4);

    // 4. Сборка призматического цвета
    float iriPhase = vBig.y * 0.85 + uv.y * 0.55 + uv.x * 0.35 - t * 0.32 + wave * 0.08;
    vec3 basePrism = opalIridescence(iriPhase);
    vec3 edgePrism = opalIridescence(iriPhase + 0.38);
    vec3 colWhite  = vec3(0.98, 0.96, 1.00);

    vec3 rgb = mix(basePrism * 0.72, basePrism * 1.15, 0.5 + 0.5 * wave);
    rgb = mix(rgb, edgePrism * 1.25, clamp(shardEdge * 0.75 + sheen * 0.45, 0.0, 0.92));
    rgb = mix(rgb, colWhite, clamp(razorEdge * 0.85 + rimGlow * 0.35 + glint * 0.95, 0.0, 1.0));

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.42);
    finalRgb += colWhite * (razorEdge * 0.30 + glint * 0.65);

    // Полупрозрачное живое зеркальное стекло + ослепительные грани и трещины!
    float alpha = clamp((0.36 + shardEdge * 0.38 + rimGlow * 0.36 + sheen * 0.22 + glint * 0.45) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
