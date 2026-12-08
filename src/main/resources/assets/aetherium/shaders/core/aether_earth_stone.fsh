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
    float a = hash1(i);
    float b = hash1(i + vec2(1.0, 0.0));
    float c = hash1(i + vec2(0.0, 1.0));
    float d = hash1(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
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

// Voronoi edge distance для натуральных каменных плит и глубоких тектонических трещин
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

    // Рельефная гранитно-базальтовая порода со слоистыми сколами
    float grain = fbm(uv * vec2(7.5, 6.5));
    float micro = noise(uv * 26.0);
    float strata = 0.5 + 0.5 * sin(uv.y * 18.0 + grain * 5.2);

    // Глубокие трещины Voronoi, сквозь которые светится янтарно-золотая гео-энергия
    float vDist = voronoiEdge(uv * vec2(4.5, 4.5) + vec2(grain * 0.65, -grain * 0.45));
    float veinCore = smoothstep(0.11, 0.015, vDist);
    float veinHalo = smoothstep(0.24, 0.03, vDist);
    float pulse = 0.72 + 0.28 * sin(t * 2.8 + uv.y * 8.0 + grain * 4.0);

    // Минеральная палитра: тёмный сланцевый базальт -> тёплая терракота/охра -> янтарно-золотая рунная жила
    vec3 colBasalt = vec3(0.16, 0.14, 0.13);
    vec3 colRock   = vec3(0.42, 0.33, 0.24);
    vec3 colOchre  = vec3(0.76, 0.54, 0.25);
    vec3 colVein   = vec3(1.00, 0.80, 0.28);
    vec3 colHot    = vec3(1.00, 0.96, 0.76);

    float rockShade = clamp(grain * 0.72 + strata * 0.22 + micro * 0.18, 0.0, 1.0);
    vec3 rockRgb = mix(colBasalt, colRock, smoothstep(0.20, 0.72, rockShade));
    rockRgb = mix(rockRgb, colOchre, smoothstep(0.68, 0.96, rockShade) * 0.55);

    // Мягкая модуляция цветом вершины (позволяет делать и тёмный базальт, и золотые рунические монолиты)
    vec3 finalRgb = mix(rockRgb, rockRgb * vertexColor.rgb * 1.45, 0.52);

    // Добавляем светящиеся тектонические жилы
    finalRgb = mix(finalRgb, colVein, clamp(veinHalo * 0.55 * pulse, 0.0, 0.75));
    finalRgb += mix(colVein, colHot, veinCore) * veinCore * pulse * 1.15;

    // Краевой блик камня для чёткого 3D-силуэта
    float rim = smoothstep(0.0, 0.12, uv.y) * smoothstep(1.0, 0.88, uv.y);
    float alpha = clamp((0.88 + veinCore * 0.12) * (0.75 + 0.25 * rim) * vertexColor.a, 0.0, 0.98);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
