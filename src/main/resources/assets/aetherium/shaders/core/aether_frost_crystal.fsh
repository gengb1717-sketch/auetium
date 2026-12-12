#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(234.34, 435.345));
    p += dot(p, p + 34.23);
    return fract(p.x * p.y);
}

// Двухслойный кристаллический Voronoi для острых алмазных фасеток и внутренних трещин льда
float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float md1 = 8.0;
    float md2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = vec2(hash(n + g), hash(n + g + vec2(17.3, 41.9)));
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

    // Крупные и мелкие кристаллические фасетки с тонким преломлением
    float cellBig  = voronoiEdge(uv * vec2(5.2, 6.2) + vec2(0.0, -t * 0.36));
    float cellFine = voronoiEdge(uv * vec2(11.5, 13.0) + vec2(t * 0.14, -t * 0.52));
    float frostVein = smoothstep(0.16, 0.0, cellBig) * 0.85 + smoothstep(0.11, 0.0, cellFine) * 0.35;

    // Скользящий блик по граням + нежный перелив полярного сияния (циан -> мята -> морозный лавандовый)
    float sheen = 0.5 + 0.5 * sin(uv.x * 14.0 + uv.y * 11.0 - t * 3.4);
    float auroraWave = 0.5 + 0.5 * sin(uv.x * 6.5 - uv.y * 5.0 + t * 1.9);
    float facetGlint = pow(sheen, 5.0) * smoothstep(0.32, 0.0, cellBig);

    // Бриллиантовые искры-звёздочки инея прямо на гранях льда!
    vec2 glintUv = uv * vec2(16.0, 16.0) + vec2(0.0, -t * 0.20);
    vec2 gCell = floor(glintUv);
    vec2 gLoc = fract(glintUv) - 0.5;
    float gSeed = hash(gCell + vec2(9.1, 23.7));
    float gMask = step(0.87, gSeed);
    float gTwinkle = pow(max(0.0, sin(t * 5.8 + gSeed * 62.83)), 2.0);
    float gCross = exp(-abs(gLoc.x) * 28.0) * exp(-abs(gLoc.y) * 8.0)
                 + exp(-abs(gLoc.y) * 28.0) * exp(-abs(gLoc.x) * 8.0);
    float diamondGlint = gMask * gTwinkle * clamp(gCross * 0.95 + exp(-dot(gLoc, gLoc) * 60.0), 0.0, 1.5);

    // Острая ледяная подсветка кромки
    float edgeHighlight = smoothstep(0.15, 0.0, min(uv.x, 1.0 - uv.x)) * 0.72;
    float energy = clamp(0.30 + frostVein * 0.62 + edgeHighlight + facetGlint * 0.65, 0.0, 1.45);

    // Богатая сапфирово-бриллиантовая палитра + деликатный отблеск северного сияния
    vec3 colDeepSapphire = vec3(0.05, 0.24, 0.68);
    vec3 colGlacierCyan  = vec3(0.16, 0.78, 1.00);
    vec3 colAuroraMint   = vec3(0.38, 0.96, 0.94);
    vec3 colAuroraLilac  = vec3(0.68, 0.78, 1.00);
    vec3 colFrostWhite   = vec3(0.80, 0.97, 1.00);
    vec3 colDiamond      = vec3(0.98, 1.00, 1.00);

    vec3 auroraTint = mix(colAuroraMint, colAuroraLilac, auroraWave);
    vec3 rgb = mix(colDeepSapphire, colGlacierCyan, smoothstep(0.18, 0.55, energy));
    rgb = mix(rgb, mix(colFrostWhite, auroraTint, 0.34), smoothstep(0.52, 0.88, energy));
    rgb = mix(rgb, colDiamond, smoothstep(0.86, 1.24, energy));
    rgb += colDiamond * diamondGlint * 1.15;

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.28, 0.32);
    float alpha = clamp((0.38 + frostVein * 0.44 + edgeHighlight * 0.48 + facetGlint * 0.35 + diamondGlint * 0.55) * vertexColor.a, 0.0, 1.0);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
