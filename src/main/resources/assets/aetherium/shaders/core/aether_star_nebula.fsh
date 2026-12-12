#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 39.17);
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
        p = rot * p * 2.04 + vec2(4.3, 2.1);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Многослойная космическая туманность (эффект «Столпов Творения» / туманности Карины)
    vec2 p1 = vec2(uv.x * 3.8 + t * 0.28, uv.y * 3.4 - t * 0.18);
    float w1 = fbm(p1);
    float gasA = fbm(p1 * 1.4 + vec2(w1 * 1.85, -w1 * 1.15 + t * 0.16));
    float gasB = fbm(p1 * 1.8 - vec2(w1 * 1.4, gasA * 1.3 - t * 0.22));

    // Яркие ионизированные кромки газовых облаков
    float ridge = pow(clamp(1.0 - abs(gasA * 2.0 - 1.0), 0.0, 1.0), 2.8);

    // Два слоя новорождённых мерцающих звёзд внутри туманности!
    vec2 sUv = uv * vec2(15.0, 12.0) + vec2(t * 0.10, -t * 0.07);
    vec2 sId = floor(sUv);
    vec2 sLoc = fract(sUv) - 0.5;
    float sSeed = hash(sId + vec2(19.7, 8.3));
    float sMask = step(0.80, sSeed);
    float tw = 0.45 + 0.55 * sin(t * 6.0 + sSeed * 62.83);
    float crossStar = exp(-abs(sLoc.x) * 26.0) * exp(-abs(sLoc.y) * 7.5)
                    + exp(-abs(sLoc.y) * 26.0) * exp(-abs(sLoc.x) * 7.5);
    float starCore = exp(-dot(sLoc, sLoc) * 58.0);
    float stars = sMask * tw * clamp(crossStar * 0.95 + starCore * 1.35, 0.0, 1.7);

    // Богатая астрономическая палитра: глубокий индиго -> ионизированный циан -> розовая туманность -> золотая звёздная пыль!
    vec3 colDeep   = vec3(0.05, 0.07, 0.26);
    vec3 colCyan   = vec3(0.18, 0.86, 1.00);
    vec3 colRose   = vec3(1.00, 0.34, 0.72);
    vec3 colGold   = vec3(1.00, 0.84, 0.36);
    vec3 colWhite  = vec3(1.00, 0.98, 0.94);

    vec3 rgb = mix(colDeep, colCyan, smoothstep(0.24, 0.72, gasA));
    rgb = mix(rgb, colRose, smoothstep(0.42, 0.84, gasB) * 0.68);
    rgb = mix(rgb, colGold, clamp(ridge * 0.85, 0.0, 0.88));
    vec3 starCol = mix(colGold, mix(colCyan, colWhite, 0.65), step(0.89, sSeed));
    rgb += starCol * stars * 1.45;

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.25);

    float edgeV = smoothstep(0.0, 0.14, uv.y) * smoothstep(1.0, 0.86, uv.y);
    float density = smoothstep(0.18, 0.70, gasA * 0.65 + gasB * 0.45);
    float alpha = clamp((density * 0.72 + ridge * 0.34 + stars * 0.75) * (0.48 + 0.52 * edgeV) * vertexColor.a, 0.0, 0.94);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
