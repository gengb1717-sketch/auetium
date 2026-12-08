#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.03 + vec2(4.1, 2.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Мягкие клубящиеся слои кучевых облаков (billowy domain-warped FBM)
    vec2 drift1 = vec2(uv.x * 3.6 + t * 0.42, uv.y * 3.0 - t * 0.24);
    float w1 = fbm(drift1);
    float billow = fbm(drift1 * 1.45 + vec2(w1 * 1.55, -w1 * 0.9 + t * 0.18));

    // Объёмное освещение: сияющий перламутровый верх и бархатная тень снизу
    float topLight = clamp(1.0 - uv.y * 0.82, 0.0, 1.0);
    float puffShape = smoothstep(0.22, 0.80, billow * 0.85 + topLight * 0.35);
    float rimGlow = smoothstep(0.55, 0.92, billow + topLight * 0.28) * 0.45;

    // Автоматический режим из vertexColor:
    // - Тёмные свинцовые -> грозовые тучи с внутренними зарницами
    // - Лавандово-ночные -> сонные облака со звёздочками
    // - Золотисто-белые -> солнечные и плотные кучевые облака
    float lum = dot(vertexColor.rgb, vec3(0.299, 0.587, 0.114));
    float stormFactor = smoothstep(0.56, 0.24, lum);
    float sleepyFactor = smoothstep(0.07, 0.26, vertexColor.b - vertexColor.g * 0.72) * (1.0 - stormFactor * 0.60);
    float sunRimFactor = smoothstep(0.08, 0.24, vertexColor.r - vertexColor.b * 0.88);

    // 1. Внутренние зарницы внутри тёмных грозовых туч
    float flashCell = floor(t * 2.6 + floor(uv.x * 3.0) * 1.7);
    float flashRand = hash(vec2(flashCell, 9.3));
    float flashPulse = step(0.74, flashRand) * pow(max(0.0, sin(fract(t * 2.6) * 3.14159)), 3.0);
    float internalArc = smoothstep(0.56, 0.84, billow) * flashPulse * stormFactor;

    // 2. Мерцающие 4-лучевые звёздочки внутри сонных облаков!
    vec2 starUv = uv * vec2(12.0, 10.0) + vec2(t * 0.12, -t * 0.08);
    vec2 sCell = floor(starUv);
    vec2 sLocal = fract(starUv) - 0.5;
    float sSeed = hash(sCell + vec2(17.3, 5.1));
    float starMask = step(0.82, sSeed);
    float twinkle = 0.45 + 0.55 * sin(t * 5.4 + sSeed * 62.83);
    float crossStar = exp(-abs(sLocal.x) * 26.0) * exp(-abs(sLocal.y) * 7.5)
                    + exp(-abs(sLocal.y) * 26.0) * exp(-abs(sLocal.x) * 7.5);
    float starCore = exp(-dot(sLocal, sLocal) * 65.0);
    float sleepyStars = starMask * twinkle * clamp(crossStar * 0.95 + starCore * 1.25, 0.0, 1.6) * sleepyFactor;

    vec3 shadowCol = vertexColor.rgb * mix(vec3(0.56, 0.62, 0.78), vec3(0.30, 0.34, 0.50), stormFactor);
    vec3 bodyCol   = vertexColor.rgb * 1.07;
    vec3 rimCol    = mix(vec3(1.00, 0.99, 0.97), vec3(0.95, 0.90, 1.00), sleepyFactor);
    rimCol         = mix(rimCol, vec3(1.00, 0.92, 0.58), sunRimFactor * 0.85);
    rimCol         = mix(rimCol, vec3(0.66, 0.82, 1.00), stormFactor * 0.65);

    vec3 rgb = mix(shadowCol, bodyCol, puffShape);
    rgb = mix(rgb, rimCol, clamp(rimGlow, 0.0, 0.76));
    rgb += vec3(0.60, 0.86, 1.00) * internalArc * 1.40;
    vec3 starTint = mix(vec3(1.00, 0.94, 0.66), vec3(0.84, 0.95, 1.00), step(0.91, sSeed));
    rgb += starTint * sleepyStars * 1.35;

    float edgeV = smoothstep(0.0, 0.14, uv.y) * smoothstep(1.0, 0.86, uv.y);
    float density = smoothstep(0.18, 0.64, billow * 0.82 + 0.24);
    float alpha = clamp((density * 0.78 + rimGlow * 0.25 + sleepyStars * 0.70 + internalArc * 0.55)
                        * (0.55 + 0.45 * edgeV) * vertexColor.a, 0.0, 0.96);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
