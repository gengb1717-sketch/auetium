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
        p = rot * p * 2.03 + vec2(2.7, 5.4);
        amp *= 0.5;
    }
    return v;
}

float starField(vec2 uv, vec2 grid, float thresh, float speed, float t) {
    vec2 sUv = uv * grid;
    vec2 sId = floor(sUv);
    vec2 sLoc = fract(sUv) - 0.5;
    float seed = hash(sId + grid * 0.13);
    float mask = step(thresh, seed);
    float tw = 0.45 + 0.55 * sin(t * speed + seed * 62.83);
    float core = exp(-dot(sLoc, sLoc) * 58.0);
    float cross = exp(-abs(sLoc.x) * 30.0) * exp(-abs(sLoc.y) * 9.0)
                + exp(-abs(sLoc.y) * 30.0) * exp(-abs(sLoc.x) * 9.0);
    return mask * tw * (core * 1.15 + cross * 0.72);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Глубокая космическая туманность Пустоты (переливающийся индиго, фиолет, малина и циан)
    vec2 flow = vec2(uv.x * 5.5 + t * 0.14, uv.y * 3.6 - t * 0.09);
    float w1 = fbm(flow);
    float nebula = fbm(flow * 1.45 + vec2(w1 * 1.85, -t * 0.18));
    float ribbon = pow(clamp(1.0 - abs(nebula * 2.0 - 1.0), 0.0, 1.0), 3.0);

    // 2. Пояс Млечного Пути / галактической полосы Пустоты
    float bandY = abs(uv.y - 0.48 - 0.10 * sin(uv.x * 6.28318 + w1 * 2.0));
    float galaxyBand = exp(-bandY * bandY * 22.0) * (0.45 + 0.55 * nebula);

    // 3. Два слоя мерцающих звёзд и далёких созвездий
    float starsFar  = starField(uv + vec2(t * 0.008, 0.0), vec2(52.0, 30.0), 0.90, 3.8, t);
    float starsNear = starField(uv - vec2(t * 0.015, 0.0), vec2(26.0, 16.0), 0.91, 5.6, t);

    // 4. Нежная небесная решётка измерений на горизонте
    vec2 gUv = fract(uv * vec2(20.0, 12.0));
    float gLine = smoothstep(0.032, 0.0, min(gUv.x, 1.0 - gUv.x))
                + smoothstep(0.032, 0.0, min(gUv.y, 1.0 - gUv.y));
    float lattice = clamp(gLine, 0.0, 1.0) * ribbon * 0.28;

    vec3 colDeepSpace = vec3(0.012, 0.004, 0.036);
    vec3 colViolet    = vec3(0.32, 0.07, 0.72);
    vec3 colMagenta   = vec3(0.95, 0.15, 0.55);
    vec3 colCyan      = vec3(0.28, 0.92, 1.00);
    vec3 colStarWhite = vec3(0.98, 0.96, 1.00);

    vec3 rgb = mix(colDeepSpace, colViolet, smoothstep(0.28, 0.80, nebula) * 0.65);
    rgb += mix(colViolet, colMagenta, 0.55) * galaxyBand * 0.52;
    rgb = mix(rgb, colMagenta, clamp(ribbon * 0.55, 0.0, 0.60));
    rgb += colCyan * (lattice + galaxyBand * ribbon * 0.35);
    rgb += mix(colCyan, colStarWhite, 0.65) * starsFar * 1.10;
    rgb += mix(colMagenta, colStarWhite, 0.70) * starsNear * 1.45;

    // Если vertexColor.a >= 0.99 -> 100% НЕПРОЗРАЧНЫЙ КОСМОС (полностью скрывает обычный мир!)
    if (vertexColor.a >= 0.99) {
        fragColor = vec4(rgb, 1.0) * ColorModulator;
        return;
    }

    float horizonBoost = 0.55 + 0.45 * sin(uv.y * 3.14159);
    float alpha = clamp((0.40 + ribbon * 0.32 + lattice * 0.35 + (starsFar + starsNear) * 0.65) * horizonBoost * vertexColor.a, 0.0, 0.94);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
