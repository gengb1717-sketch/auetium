#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 41.3);
    return fract(p.x * p.y);
}

void main() {
    float t = GameTime * 1200.0;
    // texCoord0 передаётся в МИРОВЫХ координатах (x, z), чтобы сетка оставалась прибитой к пространству при ходьбе!
    vec2 w = texCoord0;

    // Основная крупная сетка плит Пустоты (шаг 2 блока) + тонкая подсетка (шаг 0.5)
    vec2 major = fract(w * 0.5);
    float majorLine = smoothstep(0.036, 0.0, min(major.x, 1.0 - major.x))
                    + smoothstep(0.036, 0.0, min(major.y, 1.0 - major.y));
    majorLine = clamp(majorLine, 0.0, 1.0);

    vec2 minor = fract(w * 2.0);
    float minorLine = smoothstep(0.045, 0.0, min(minor.x, 1.0 - minor.x))
                    + smoothstep(0.045, 0.0, min(minor.y, 1.0 - minor.y));
    minorLine = clamp(minorLine, 0.0, 1.0) * 0.25;

    // Перекрёстные звёздные узлы на пересечении линий
    vec2 nodeDist = min(major, 1.0 - major);
    float nodeGlow = exp(-dot(nodeDist, nodeDist) * 260.0);

    // Бегущая волна энергии по полу Пустоты
    float wave = 0.5 + 0.5 * sin(w.x * 0.55 + w.y * 0.45 - t * 2.2);
    float tileSeed = hash(floor(w * 0.5));
    float tileShimmer = step(0.84, tileSeed) * (0.35 + 0.65 * sin(t * 3.0 + tileSeed * 62.8)) * 0.18;

    // Отражение звёзд в зеркальной поверхности пола
    vec2 sId = floor(w * 2.5);
    vec2 sLoc = fract(w * 2.5) - 0.5;
    float sSeed = hash(sId + vec2(9.1, 3.7));
    float starRefl = step(0.90, sSeed) * exp(-dot(sLoc, sLoc) * 45.0) * (0.45 + 0.55 * sin(t * 5.0 + sSeed * 62.8));

    vec3 colMirror  = vec3(0.035, 0.012, 0.085);
    vec3 colMagenta = vec3(1.00, 0.18, 0.60);
    vec3 colCyan    = vec3(0.34, 0.96, 1.00);
    vec3 colWhite   = vec3(1.00, 0.96, 1.00);

    vec3 lineCol = mix(colMagenta, colCyan, wave);
    vec3 rgb = colMirror + mix(colMagenta, colCyan, tileSeed) * tileShimmer;
    rgb += lineCol * (majorLine * 0.85 + minorLine * 0.45);
    rgb += colWhite * (nodeGlow * 1.15 + starRefl * 0.95);

    float alpha = clamp((0.22 + majorLine * 0.56 + minorLine * 0.20 + nodeGlow * 0.65 + starRefl * 0.50 + tileShimmer) * vertexColor.a, 0.0, 0.88);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
