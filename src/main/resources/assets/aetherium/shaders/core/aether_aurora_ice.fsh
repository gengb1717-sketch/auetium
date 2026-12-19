#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Внутренние кристаллические грани и трещины древнего вечного льда
    float facet1 = vnoise(uv * vec2(8.0, 12.0));
    float facet2 = vnoise(uv * vec2(18.0, 22.0) + vec2(3.1, 1.7));
    float cracks = smoothstep(0.46, 0.50, abs(facet1 - 0.5) * 4.5);
    float edgeX = min(uv.x, 1.0 - uv.x);
    float rimSoft = smoothstep(0.18, 0.01, edgeX);
    float razor = smoothstep(0.055, 0.0, edgeX);

    // 2. Тонкий перелив северного сияния внутри кристалла (бирюза -> ледяной индиго)
    float auroraWave = 0.5 + 0.5 * sin(uv.x * 5.0 + uv.y * 7.0 - t * 1.4 + facet1 * 2.4);
    float heightGrad = clamp(uv.y, 0.0, 1.0);

    vec3 colAbyssBlue  = vec3(0.05, 0.14, 0.34);
    vec3 colGlacier    = vec3(0.16, 0.58, 0.88);
    vec3 colAuroraCyan = vec3(0.38, 0.94, 0.98);
    vec3 colAuroraMint = vec3(0.56, 0.86, 1.00);
    vec3 colFrostWhite = vec3(0.94, 0.99, 1.00);

    float tone = clamp(facet1 * 0.52 + facet2 * 0.28 + heightGrad * 0.32, 0.0, 1.0);
    vec3 rgb = mix(colAbyssBlue, colGlacier, smoothstep(0.10, 0.55, tone));
    rgb = mix(rgb, mix(colAuroraCyan, colAuroraMint, auroraWave), smoothstep(0.48, 0.88, tone + auroraWave * 0.22) * 0.82);
    rgb = mix(rgb, colFrostWhite, clamp(rimSoft * 0.55 + razor * 0.90 + (1.0 - cracks) * 0.16, 0.0, 0.96));

    // Уважаем модуляцию vertexColor (например, тёмно-синие стволы vs белые остриё и лепестки инея)
    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.45);
    float alpha = clamp((0.84 + rimSoft * 0.14) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
