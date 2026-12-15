#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

vec2 hash2(vec2 p) {
    p = vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)));
    return fract(sin(p) * 43758.5453);
}

float hash1(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash1(i), hash1(i + vec2(1.0, 0.0)), f.x),
        mix(hash1(i + vec2(0.0, 1.0)), hash1(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.04 + vec2(3.7, 1.9);
        amp *= 0.5;
    }
    return v;
}

float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float md1 = 8.0;
    float md2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = hash2(n + g);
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

    // 1. Благородная слоистая скальная порода (тёмный базальт + тёплый гранит + песчаник)
    float grain  = fbm(uv * vec2(7.0, 9.0));
    float micro  = noise(uv * 28.0);
    float strata = 0.5 + 0.5 * sin(uv.y * 22.0 + grain * 4.5);

    // 2. Тонкие, редкие природные трещины в породе (БЕЗ вырвиглазной жёлтой сетки на пол-экрана!)
    float vDist = voronoiEdge(uv * vec2(2.6, 3.2) + vec2(grain * 0.55, -grain * 0.40));
    float darkCrevice = smoothstep(0.065, 0.008, vDist);
    // Деликатный тёплый янтарный отблеск только в самой глубине редких трещин у основания
    float rootGlowMask = smoothstep(0.55, 0.0, uv.y);
    float emberSeam = smoothstep(0.028, 0.0, vDist) * rootGlowMask;
    float pulse = 0.72 + 0.28 * sin(t * 2.4 + uv.y * 6.0);

    // 3. Природный мох на верхних уступах скалы + светлый скол на рёбрах граней
    float mossMask = smoothstep(0.62, 0.84, uv.y + (grain - 0.5) * 0.28)
                   * smoothstep(0.45, 0.72, noise(uv * 8.0 + vec2(2.3, 5.1)));
    float edgeBevel = smoothstep(0.08, 0.0, min(uv.x, 1.0 - uv.x)) * 0.24;

    vec3 colBasalt    = vec3(0.18, 0.17, 0.17);
    vec3 colGranite   = vec3(0.38, 0.34, 0.30);
    vec3 colSandstone = vec3(0.56, 0.46, 0.34);
    vec3 colMoss      = vec3(0.25, 0.42, 0.20);
    vec3 colAmber     = vec3(0.92, 0.54, 0.16);

    float rockTone = clamp(grain * 0.68 + strata * 0.20 + micro * 0.16, 0.0, 1.0);
    vec3 rockRgb = mix(colBasalt, colGranite, smoothstep(0.18, 0.68, rockTone));
    rockRgb = mix(rockRgb, colSandstone, smoothstep(0.64, 0.95, rockTone) * 0.65);

    // Затемняем сколы трещин для настоящего 3D-рельефа камня
    rockRgb = mix(rockRgb, colBasalt * 0.65, darkCrevice * 0.75);
    // Добавляем приглушённый лесной мох на верхушках камней
    rockRgb = mix(rockRgb, colMoss, mossMask * 0.72);
    // Лёгкий светлый скол по рёбрам граней
    rockRgb += vec3(0.22, 0.20, 0.18) * edgeBevel;

    // Учитываем светотень граней из vertexColor без пересвета
    vec3 finalRgb = rockRgb * mix(vec3(0.78, 0.76, 0.74), vertexColor.rgb * 1.12, 0.58);
    // Деликатный янтарный жар только в самых глубоких разломах у земли
    finalRgb += colAmber * emberSeam * pulse * 0.65;

    float alpha = clamp(0.96 * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
