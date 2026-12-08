#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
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

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.04 + vec2(3.1, 6.7);
        amp *= 0.5;
    }
    return v;
}

float starLayer(vec2 p, float scale, float speed, float t) {
    vec2 st = p * scale;
    vec2 id = floor(st);
    vec2 loc = fract(st) - 0.5;
    float seed = hash(id);
    float mask = step(0.85, seed);
    float tw = 0.45 + 0.55 * sin(t * speed + seed * 62.83);
    float cross = exp(-abs(loc.x) * 26.0) * exp(-abs(loc.y) * 8.0)
                + exp(-abs(loc.y) * 26.0) * exp(-abs(loc.x) * 8.0);
    float dotC = exp(-dot(loc, loc) * 58.0);
    return mask * tw * clamp(cross * 0.75 + dotC * 1.2, 0.0, 1.4);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;

    float r = length(p);
    float ang = atan(p.y, p.x);

    // Органически рваная хрустальная кромка разлома
    float jag = (noise(vec2(ang * 4.2 + t * 1.1, r * 4.5 - t * 1.6)) - 0.5) * 0.16
              + (noise(vec2(ang * 9.0 - t * 2.1, 4.1)) - 0.5) * 0.07;
    float shapedR = r + jag;
    if (shapedR > 1.0) discard;

    // 1. ПАРАЛЛАКС-ТУННЕЛЬ БЕСКОНЕЧНОЙ ПУСТОТЫ ВНУТРИ ПОРТАЛА!
    float swirlAng = ang + (1.35 / (r + 0.30)) - t * 0.85;
    vec2 swirlUv = vec2(cos(swirlAng), sin(swirlAng)) * log(r + 0.14);
    float nebulaA = fbm(swirlUv * 2.4 + vec2(t * 0.35, -t * 0.28));
    float nebulaB = fbm(swirlUv * 3.8 - vec2(t * 0.48, t * 0.22) + vec2(nebulaA * 1.4));

    // Два вращающихся слоя звёзд разной глубины внутри измерения
    float ca = cos(t * 0.30), sa = sin(t * 0.30);
    vec2 pRot1 = mat2(ca, -sa, sa, ca) * p;
    vec2 pRot2 = mat2(ca, sa, -sa, ca) * (p * 1.45);
    float starsFar  = starLayer(pRot1, 9.5, 4.5, t);
    float starsNear = starLayer(pRot2, 6.0, 6.2, t);

    // 2. Зоны портала: глубокий звёздный космос внутри + сияющий рунический обод + рваные лепестки энергии снаружи
    float insideMask = smoothstep(0.74, 0.50, shapedR);
    float rimMain    = exp(-pow((shapedR - 0.74) * 9.5, 2.0));
    float rimInner   = exp(-pow((shapedR - 0.62) * 14.0, 2.0)) * 0.65;
    float crownRays  = pow(max(0.0, sin(ang * 12.0 - t * 3.6 + nebulaA * 5.0)), 3.2) * smoothstep(0.55, 0.90, shapedR);
    // Тонкий вертикальный зрачок-разрез в самом центре портала
    float coreSlit   = exp(-abs(p.x) * 18.0) * smoothstep(0.45, 0.0, abs(p.y)) * (0.55 + 0.45 * sin(t * 5.5));

    // Богатство цвета: бархатная бездна -> глубокий фиолет -> сияющая фуксия -> электрик-циан -> жемчужно-белый край
    vec3 colDeepVoid = vec3(0.015, 0.004, 0.045);
    vec3 colRoyal    = vec3(0.42, 0.10, 0.92);
    vec3 colMagenta  = vec3(1.00, 0.16, 0.58);
    vec3 colCyan     = vec3(0.32, 0.96, 1.00);
    vec3 colWhite    = vec3(1.00, 0.97, 1.00);

    // Внутренняя туманность и звёзды Пустоты
    vec3 innerSpace = mix(colDeepVoid, colRoyal, smoothstep(0.32, 0.78, nebulaA) * 0.72);
    innerSpace = mix(innerSpace, colMagenta, smoothstep(0.56, 0.90, nebulaB) * 0.58);
    innerSpace += mix(colCyan, colWhite, 0.55) * starsFar * 0.95;
    innerSpace += mix(colMagenta, colWhite, 0.65) * starsNear * 1.15;

    // Внешний призматический ореол
    float rimShift = 0.5 + 0.5 * sin(ang * 3.0 + t * 2.4);
    vec3 rimCol = mix(colMagenta, colCyan, clamp(rimShift * 0.62 + crownRays * 0.55, 0.0, 1.0));
    rimCol = mix(rimCol, rimCol * vertexColor.rgb * 1.25, 0.28);

    vec3 rgb = innerSpace * insideMask;
    rgb += rimCol * (rimMain * 1.25 + rimInner * 0.75 + crownRays * 0.95);
    rgb += colWhite * clamp(pow(rimMain, 2.5) * 1.15 + coreSlit * 0.95, 0.0, 1.35);

    float outerFade = smoothstep(1.0, 0.85, shapedR);
    float alpha = clamp((insideMask * 0.96 + rimMain * 0.98 + crownRays * 0.72 + rimInner * 0.55) * outerFade * vertexColor.a, 0.0, 0.99);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
