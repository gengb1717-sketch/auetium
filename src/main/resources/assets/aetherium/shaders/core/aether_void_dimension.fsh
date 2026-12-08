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

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Потоковые авроры измерения Пустоты (перетекающие шёлковые ленты фиолета, малины и бирюзы)
    vec2 flow = vec2(uv.x * 6.0 + t * 0.22, uv.y * 4.0 - t * 0.14);
    float w1 = fbm(flow);
    float aurora = fbm(flow * 1.45 + vec2(w1 * 1.9, -t * 0.25));
    float ribbon = pow(clamp(1.0 - abs(aurora * 2.0 - 1.0), 0.0, 1.0), 2.8);

    // 2. Тонкая мерцающая геометрическая решётка ткани пространства-времени
    vec2 gridUv = fract(uv * vec2(18.0, 10.0) + vec2(t * 0.05, 0.0));
    float gLine = smoothstep(0.045, 0.0, min(gridUv.x, 1.0 - gridUv.x))
                + smoothstep(0.045, 0.0, min(gridUv.y, 1.0 - gridUv.y));
    float lattice = clamp(gLine, 0.0, 1.0) * (0.18 + 0.28 * ribbon);

    // 3. Звёзды и далёкие галактические искры Измерения Пустоты
    vec2 sUv = uv * vec2(26.0, 16.0) + vec2(t * 0.04, 0.0);
    vec2 sId = floor(sUv);
    vec2 sLoc = fract(sUv) - 0.5;
    float sSeed = hash(sId);
    float star = step(0.87, sSeed)
               * (0.45 + 0.55 * sin(t * 5.0 + sSeed * 62.83))
               * (exp(-dot(sLoc, sLoc) * 52.0) + exp(-abs(sLoc.x) * 28.0) * exp(-abs(sLoc.y) * 9.0) * 0.65);

    vec3 colCosmos  = vec3(0.025, 0.008, 0.075);
    vec3 colViolet  = vec3(0.45, 0.12, 0.95);
    vec3 colMagenta = vec3(1.00, 0.18, 0.58);
    vec3 colCyan    = vec3(0.32, 0.96, 1.00);
    vec3 colStar    = mix(vec3(1.00, 0.95, 1.00), colCyan, step(0.93, sSeed));

    vec3 rgb = mix(colCosmos, colViolet, smoothstep(0.24, 0.72, aurora) * 0.78);
    rgb = mix(rgb, colMagenta, clamp(ribbon * 0.82, 0.0, 0.85));
    rgb += colCyan * lattice * 0.85;
    rgb += colStar * star * 1.35;

    // Мягкий вертикальный градиент, чтобы горизонт сиял ярче и читалось окружение
    float horizonBoost = 0.55 + 0.45 * sin(uv.y * 3.14159);
    float alpha = clamp((0.38 + ribbon * 0.34 + lattice * 0.35 + star * 0.65) * horizonBoost * vertexColor.a, 0.0, 0.92);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
