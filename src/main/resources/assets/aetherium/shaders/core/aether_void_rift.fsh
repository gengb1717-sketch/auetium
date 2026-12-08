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
        p = rot * p * 2.06 + vec2(5.2, 2.9);
        amp *= 0.5;
    }
    return v;
}

float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float md1 = 8.0, md2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = hash2(n + g);
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < md1) { md2 = md1; md1 = d; }
            else if (d < md2) { md2 = d; }
        }
    }
    return sqrt(md2) - sqrt(md1);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Квантовый микро-глитч полос пространства
    float band = floor(uv.y * 20.0 - t * 3.8);
    float gSeed = hash(vec2(band, floor(t * 10.0)));
    float shift = step(0.89, gSeed) * (gSeed - 0.89) * 1.1;
    vec2 gUv = vec2(uv.x + shift, uv.y);

    // 1. Звёздная глубина Пустоты внутри разлома
    vec2 starUv = gUv * vec2(14.0, 18.0) + vec2(t * 0.18, -t * 0.65);
    vec2 sCell = floor(starUv);
    vec2 sLoc = fract(starUv) - 0.5;
    float sSeed = hash(sCell + vec2(11.3, 7.7));
    float star = step(0.86, sSeed) * exp(-dot(sLoc, sLoc) * 48.0)
               * (0.45 + 0.55 * sin(t * 6.5 + sSeed * 62.8));

    // 2. Острые грани расколотого стекла пространства (Voronoi facets + ridged plasma)
    float vEdge = voronoiEdge(gUv * vec2(4.2, 6.2) + vec2(0.0, -t * 0.75));
    float crystalCrack = smoothstep(0.11, 0.012, vEdge);

    float w1 = fbm(gUv * vec2(4.8, 5.2) + vec2(t * 0.65, -t * 1.25));
    float ridge = pow(clamp(1.0 - abs(w1 * 2.0 - 1.0), 0.0, 1.0), 3.6);

    // 3. Глянцевая призматическая кайма по краям разрыва и ослепительный шов в центре
    float distEdge = min(uv.x, 1.0 - uv.x);
    float edgeGlow = smoothstep(0.28, 0.02, distEdge);
    float edgeSharp = smoothstep(0.09, 0.008, distEdge);
    float seam = exp(-pow((uv.x - 0.5) * 9.5, 2.0)) * (0.45 + 0.55 * ridge);

    // Иридесцентная палитра: бархатный чёрно-индиговый вакуум -> королевский фиолет -> неоновая фуксия -> жемчужно-бирюзовый блик -> чистый белый свет
    vec3 colAbyss   = vec3(0.025, 0.006, 0.060);
    vec3 colViolet  = vec3(0.46, 0.12, 0.96);
    vec3 colMagenta = vec3(1.00, 0.18, 0.60);
    vec3 colCyan    = vec3(0.36, 0.96, 1.00);
    vec3 colPearl   = vec3(1.00, 0.96, 1.00);

    float iridescence = 0.5 + 0.5 * sin(uv.y * 9.0 - t * 3.0 + w1 * 5.0);
    vec3 prism = mix(colViolet, colMagenta, smoothstep(0.15, 0.75, iridescence));
    prism = mix(prism, colCyan, clamp(crystalCrack * 0.72 + step(0.93, gSeed) * 0.65, 0.0, 1.0));
    prism = mix(prism, prism * vertexColor.rgb * 1.32, 0.35);

    float energy = clamp(ridge * 0.85 + crystalCrack * 0.92 + edgeGlow * 0.95 + seam * 0.65, 0.0, 1.7);

    vec3 rgb = mix(colAbyss, prism, smoothstep(0.16, 0.80, energy));
    rgb += colPearl * clamp(edgeSharp * 0.95 + smoothstep(0.95, 1.50, energy) + star * 1.15, 0.0, 1.4);
    rgb += mix(colCyan, colMagenta, step(0.92, sSeed)) * star * 0.85;

    float endFade = smoothstep(0.0, 0.06, uv.y) * smoothstep(1.0, 0.94, uv.y);
    float alpha = clamp((0.88 + energy * 0.12) * endFade * vertexColor.a, 0.0, 0.98);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
