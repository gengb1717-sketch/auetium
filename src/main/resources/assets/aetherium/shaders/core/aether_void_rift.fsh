#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 41.37);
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

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.08 + vec2(5.2, 2.9);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Резкие квантовые сдвиги-глитчи ткани пространства
    float glitchBand = floor(uv.y * 16.0 - t * 4.5);
    float glitchSeed = hash(vec2(glitchBand, floor(t * 14.0)));
    float glitchShift = (step(0.86, glitchSeed) * (glitchSeed - 0.86) * 1.4);
    vec2 gUv = vec2(uv.x + glitchShift, uv.y);

    // Острые изломы Пустоты (ridged FBM — даёт бритвенные трещины вместо мягкого тумана!)
    float n1 = fbm(gUv * vec2(5.2, 4.6) + vec2(t * 0.75, -t * 1.10));
    float ridge1 = 1.0 - abs(n1 * 2.0 - 1.0);
    ridge1 = pow(clamp(ridge1, 0.0, 1.0), 4.2);

    float n2 = fbm(gUv * vec2(8.4, 7.2) - vec2(t * 1.25, t * 0.85));
    float ridge2 = 1.0 - abs(n2 * 2.0 - 1.0);
    ridge2 = pow(clamp(ridge2, 0.0, 1.0), 5.5);

    // Блестящие кромки по краям разрыва UV.x
    float distEdge = min(uv.x, 1.0 - uv.x);
    float edgeRim = smoothstep(0.24, 0.03, distEdge);
    float edgeCore = smoothstep(0.09, 0.01, distEdge);

    // Хроматическая трещина: абсолютно чёрное Ничто внутри -> неоново-малиновый край -> ледяная белая искра разрыва!
    vec3 colNothing = vec3(0.015, 0.004, 0.028);
    vec3 colCrimson = vec3(1.00, 0.14, 0.52);
    vec3 colCyan    = vec3(0.32, 0.96, 1.00);
    vec3 colWhite   = vec3(1.00, 0.95, 0.99);

    float fracture = clamp(ridge1 * 0.95 + ridge2 * 1.15 + edgeRim * 0.88, 0.0, 1.6);
    vec3 accent = mix(colCrimson, colCyan, clamp(ridge2 * 0.85 + step(0.92, glitchSeed) * 0.75, 0.0, 1.0));
    accent = mix(accent, accent * vertexColor.rgb * 1.35, 0.42);

    vec3 rgb = mix(colNothing, accent, smoothstep(0.22, 0.78, fracture));
    rgb = mix(rgb, colWhite, clamp(edgeCore * 0.95 + smoothstep(0.88, 1.38, fracture), 0.0, 1.0));

    float endFade = smoothstep(0.0, 0.07, uv.y) * smoothstep(1.0, 0.93, uv.y);
    float alpha = clamp((0.86 + fracture * 0.14) * endFade * vertexColor.a, 0.0, 0.98);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
