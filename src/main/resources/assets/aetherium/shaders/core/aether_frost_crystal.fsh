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

// Тонкие кристаллические грани и внутренние ледяные прожилки (Voronoi)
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

    // 1. Деликатные внутренние прожилки и кристаллическая огранка (неподвижные, как у настоящего горного хрусталя)
    float cellBig  = voronoiEdge(uv * vec2(3.6, 4.8));
    float cellFine = voronoiEdge(uv * vec2(8.5, 10.5) + vec2(2.7, 1.4));
    float frostVein = smoothstep(0.08, 0.0, cellBig) * 0.78 + smoothstep(0.06, 0.0, cellFine) * 0.34;
    float facetDepth = smoothstep(0.0, 0.60, cellBig);

    // 2. Свечение рёбер (Френель по краям каждой грани) и морозное остриё
    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeGlow  = smoothstep(0.16, 0.0, edgeX);
    float razorRim  = smoothstep(0.045, 0.0, edgeX);
    float tipFrost  = smoothstep(0.72, 1.0, uv.y) * 0.55;

    // 3. Мягкий перелив северного сияния и стеклянный блик на полированной поверхности
    float sheen = pow(0.5 + 0.5 * sin(uv.x * 7.5 + uv.y * 5.5 - t * 1.4), 6.0) * 0.65;
    float auroraWave = 0.5 + 0.5 * sin(uv.x * 4.5 - uv.y * 3.8 + t * 1.3);

    // 4. Яркие алмазные блёстки инея на гранях
    vec2 gUv = uv * vec2(11.0, 13.0);
    vec2 gCell = floor(gUv);
    vec2 gLoc = fract(gUv) - 0.5;
    float gSeed = hash(gCell + vec2(9.1, 23.7));
    float gMask = step(0.86, gSeed);
    float gTwinkle = pow(max(0.0, sin(t * 4.8 + gSeed * 62.83)), 3.0);
    float gCross = exp(-abs(gLoc.x) * 30.0) * exp(-abs(gLoc.y) * 8.5)
                 + exp(-abs(gLoc.y) * 30.0) * exp(-abs(gLoc.x) * 8.5);
    float diamondGlint = gMask * gTwinkle * clamp(gCross * 1.05 + exp(-dot(gLoc, gLoc) * 65.0), 0.0, 1.45);

    // 5. Прозрачная, светящаяся ледниковая палитра (голубой ледник -> ледяной циан -> северная мята -> бриллиантово-белый)
    vec3 colGlacierBlue  = vec3(0.12, 0.52, 0.94);
    vec3 colBrightCyan   = vec3(0.28, 0.88, 1.00);
    vec3 colAuroraMint   = vec3(0.52, 0.99, 0.96);
    vec3 colFrostWhite   = vec3(0.88, 0.98, 1.00);
    vec3 colDiamond      = vec3(1.00, 1.00, 1.00);

    float lightTone = clamp(0.28 + facetDepth * 0.30 + tipFrost * 0.30 + sheen * 0.35, 0.0, 1.0);
    vec3 rgb = mix(colGlacierBlue, colBrightCyan, smoothstep(0.10, 0.62, lightTone));
    rgb = mix(rgb, mix(colFrostWhite, colAuroraMint, auroraWave * 0.45), smoothstep(0.50, 0.92, lightTone));
    rgb = mix(rgb, colFrostWhite, clamp(frostVein * 0.72 + edgeGlow * 0.48, 0.0, 0.92));
    rgb = mix(rgb, colDiamond, clamp(razorRim * 0.90 + diamondGlint * 0.95, 0.0, 1.0));

    // Лёгкий светотеневой объём без затемнения в грязь
    vec3 finalRgb = rgb * mix(vec3(0.82, 0.92, 1.00), vertexColor.rgb * 1.15, 0.45);
    finalRgb += colDiamond * (razorRim * 0.30 + diamondGlint * 0.70);

    // Прозрачное хрустальное тело (0.32..0.46) + яркие непрозрачные рёбра, трещины и искры (до 0.95)!
    float alpha = clamp((0.32 + frostVein * 0.34 + edgeGlow * 0.36 + razorRim * 0.25 + sheen * 0.18 + diamondGlint * 0.45) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
