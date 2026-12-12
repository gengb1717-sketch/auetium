#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 41.37);
    return fract(p.x * p.y);
}

float runeStroke(vec2 loc, float seed) {
    float stem = smoothstep(0.08, 0.02, abs(loc.x - 0.5)) * step(0.14, loc.y) * step(loc.y, 0.86);
    float diag1 = smoothstep(0.075, 0.018, abs((loc.y - 0.55) - (loc.x - 0.5) * 1.15))
                * step(0.50, loc.x) * step(loc.x, 0.84) * step(0.25, seed);
    float diag2 = smoothstep(0.075, 0.018, abs((loc.y - 0.35) + (loc.x - 0.5) * 1.15))
                * step(0.16, loc.x) * step(loc.x, 0.50) * step(0.45, fract(seed * 3.7));
    float bar   = smoothstep(0.07, 0.018, abs(loc.y - 0.50)) * step(0.22, loc.x) * step(loc.x, 0.78)
                * step(0.55, fract(seed * 7.3));
    return clamp(stem + diag1 + diag2 + bar, 0.0, 1.0);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    vec2 grid = vec2(uv.x * 5.0, uv.y * 5.0 - t * 0.55);
    vec2 cell = floor(grid);
    vec2 loc = fract(grid);
    float seed = hash(cell + vec2(3.1, 11.7));
    float glyph = runeStroke(loc, seed);

    float border = smoothstep(0.09, 0.02, min(uv.x, 1.0 - uv.x))
                 + smoothstep(0.09, 0.02, min(uv.y, 1.0 - uv.y));
    border = clamp(border, 0.0, 1.0);
    float pulse = 0.68 + 0.32 * sin(t * 3.8 + cell.y * 1.5 + seed * 6.28);

    vec3 colSlate = vec3(0.04, 0.12, 0.11);
    vec3 colJade  = vec3(0.12, 0.92, 0.64);
    vec3 colGold  = vec3(1.00, 0.86, 0.34);
    vec3 colWhite = vec3(0.94, 1.00, 0.96);

    vec3 glyphCol = mix(colJade, colGold, step(0.65, seed));
    vec3 rgb = mix(colSlate, glyphCol, clamp(glyph * 0.95 + border * 0.85, 0.0, 1.0));
    rgb += colWhite * clamp(glyph * pulse * 0.65 + border * 0.35, 0.0, 1.0);
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.35);

    float alpha = clamp((0.36 + glyph * 0.62 + border * 0.55) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
