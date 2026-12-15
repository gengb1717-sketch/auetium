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

// Статичный кристаллический Voronoi (жёсткие внутренние сколы и микротрещины твёрдого льда)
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

    // 1. Твёрдые НЕПОДВИЖНЫЕ внутренние трещины и кристаллические сколы (лёд не "течёт" как вода!)
    float cellBig  = voronoiEdge(uv * vec2(3.8, 5.4));
    float cellFine = voronoiEdge(uv * vec2(9.2, 11.8) + vec2(3.1, 1.7));
    float crackLine = smoothstep(0.085, 0.0, cellBig) * 0.88 + smoothstep(0.065, 0.0, cellFine) * 0.40;
    float facetDepth = smoothstep(0.0, 0.55, cellBig);

    // 2. Острая бриллиантовая подсветка 3D-рёбер каждой грани и заострённого кончика
    float edgeX = min(uv.x, 1.0 - uv.x);
    float ridgeBevel = smoothstep(0.11, 0.0, edgeX);
    float ridgeRazor = smoothstep(0.038, 0.0, edgeX);
    float tipFrost   = smoothstep(0.76, 1.0, uv.y) * 0.65;
    float baseShadow = smoothstep(0.0, 0.24, uv.y);

    // 3. Острый глянцевый спекулярный блик, плавно скользящий по полированной грани
    float diag = uv.x * 2.4 + uv.y * 1.8 - t * 0.55;
    float specBand = pow(max(0.0, sin(diag * 3.14159)), 12.0) * 0.72;
    float auroraShift = 0.5 + 0.5 * sin(uv.x * 4.0 - uv.y * 3.5 + t * 1.15);

    // 4. Редкие чёткие алмазные блёстки инея на гранях
    vec2 gUv = uv * vec2(12.0, 14.0);
    vec2 gCell = floor(gUv);
    vec2 gLoc = fract(gUv) - 0.5;
    float gSeed = hash(gCell + vec2(11.7, 29.3));
    float gMask = step(0.89, gSeed);
    float gTwinkle = pow(max(0.0, sin(t * 4.6 + gSeed * 62.83)), 4.0);
    float gStar = exp(-abs(gLoc.x) * 32.0) * exp(-abs(gLoc.y) * 9.0)
                + exp(-abs(gLoc.y) * 32.0) * exp(-abs(gLoc.x) * 9.0);
    float diamondSpark = gMask * gTwinkle * clamp(gStar * 1.1 + exp(-dot(gLoc, gLoc) * 70.0), 0.0, 1.4);

    // 5. Высококонтрастная глянцевая палитра (глубокий индиго-сапфир -> ледниковый циан -> морозный белый -> алмаз)
    vec3 colAbyssBlue   = vec3(0.03, 0.14, 0.44);
    vec3 colDeepSapph   = vec3(0.07, 0.34, 0.78);
    vec3 colGlacierCyan = vec3(0.24, 0.84, 1.00);
    vec3 colAuroraMint  = vec3(0.46, 0.98, 0.96);
    vec3 colIceWhite    = vec3(0.86, 0.98, 1.00);
    vec3 colDiamond     = vec3(1.00, 1.00, 1.00);

    // Контраст граней приходит через vertexColor.rgb (светлые и теневые грани кристалла!)
    float facetLight = dot(vertexColor.rgb, vec3(0.30, 0.55, 0.15));
    float bodyTone = clamp(0.18 + facetDepth * 0.28 + facetLight * 0.42 + tipFrost * 0.25, 0.0, 1.0);

    vec3 bodyRgb = mix(colAbyssBlue, colDeepSapph, smoothstep(0.05, 0.45, bodyTone * baseShadow + 0.15));
    bodyRgb = mix(bodyRgb, colGlacierCyan, smoothstep(0.38, 0.82, bodyTone));
    bodyRgb = mix(bodyRgb, mix(colGlacierCyan, colAuroraMint, auroraShift), 0.22);

    // Накладываем внутренние трещины, скользящий блик и острые белые рёбра граней!
    vec3 rgb = bodyRgb;
    rgb = mix(rgb, colIceWhite, clamp(crackLine * 0.72 + specBand * 0.55 + tipFrost * 0.42, 0.0, 0.92));
    rgb = mix(rgb, colDiamond, clamp(ridgeBevel * 0.48 + ridgeRazor * 0.92 + diamondSpark * 0.95, 0.0, 1.0));

    // Аккуратно сохраняем светотеневой контраст каждой 3D-грани из vertexColor
    vec3 shaded = rgb * mix(vec3(0.62, 0.76, 0.96), vertexColor.rgb * 1.18, 0.65);
    shaded += colDiamond * (ridgeRazor * 0.35 + diamondSpark * 0.65);

    // Плотный объёмный лёд: не выглядит как пустая плёнка!
    float alpha = clamp((0.68 + crackLine * 0.22 + ridgeBevel * 0.28 + specBand * 0.20 + diamondSpark * 0.35) * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.01) discard;
    fragColor = vec4(shaded, alpha) * ColorModulator;
}
