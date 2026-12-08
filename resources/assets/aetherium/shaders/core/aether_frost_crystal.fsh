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

// Процедурный кристаллический Voronoi для граней льда и морозных прожилок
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

    // Кристаллические фасетки + скользящий ледяной блеск
    float cellDist = voronoiEdge(uv * vec2(5.5, 6.5) + vec2(0.0, -t * 0.45));
    float frostVein = smoothstep(0.18, 0.0, cellDist);
    float shimmer = 0.5 + 0.5 * sin(uv.x * 16.0 + uv.y * 12.0 - t * 3.8);
    float sparkle = pow(shimmer, 6.0) * smoothstep(0.30, 0.0, cellDist);

    // Острая подсветка граней кристалла
    float edgeHighlight = smoothstep(0.14, 0.0, min(uv.x, 1.0 - uv.x)) * 0.65;
    float energy = clamp(0.32 + frostVein * 0.68 + edgeHighlight + sparkle * 0.55, 0.0, 1.4);

    // Ледяная палитра: глубокий сапфир -> ледниковый циан -> морозный голубой -> бриллиантовый белый
    vec3 colDeepIce  = vec3(0.06, 0.28, 0.68);
    vec3 colGlacier  = vec3(0.18, 0.76, 0.98);
    vec3 colFrost    = vec3(0.68, 0.95, 1.00);
    vec3 colDiamond  = vec3(0.96, 0.99, 1.00);

    vec3 rgb = mix(colDeepIce, colGlacier, smoothstep(0.20, 0.58, energy));
    rgb = mix(rgb, colFrost, smoothstep(0.55, 0.88, energy));
    rgb = mix(rgb, colDiamond, smoothstep(0.86, 1.20, energy));

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.35, 0.38);
    float alpha = clamp((0.36 + frostVein * 0.46 + edgeHighlight * 0.45 + sparkle * 0.35) * vertexColor.a, 0.0, 1.0);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
