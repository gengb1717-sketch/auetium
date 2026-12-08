#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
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

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;

    // Заострённая форма пространственного разлома / ока Бездны
    float ang = atan(p.y, p.x);
    float r = length(p);
    float jag = (noise(vec2(ang * 3.8 + t * 1.4, r * 5.0 - t * 2.2)) - 0.5) * 0.24
              + (noise(vec2(ang * 8.0 - t * 2.6, 2.7)) - 0.5) * 0.11;
    float shapedR = r + jag;
    if (shapedR > 1.0) discard;

    // Внутренний абсолютный вакуум Ничто (r < 0.56) + яркий рваный фронт разлома (0.56..0.94)
    float abyssCore = smoothstep(0.64, 0.42, shapedR);
    float riftRing  = exp(-pow((shapedR - 0.72) * 8.2, 2.0));
    float innerSlit = exp(-abs(p.x) * 14.0) * smoothstep(0.62, 0.0, abs(p.y)) * (0.6 + 0.4 * sin(t * 7.0));
    float spikes    = pow(max(0.0, sin(ang * 10.0 - t * 4.2 + jag * 8.0)), 4.0) * smoothstep(0.50, 0.88, shapedR);

    // Слабое глитч-мерцание в абсолютной черноте внутри портала
    vec2 cell = floor(p * 14.0 + vec2(t * 0.8, -t * 1.2));
    float glitchDot = step(0.95, hash(cell)) * abyssCore * (0.4 + 0.6 * sin(t * 15.0 + cell.x));

    vec3 colAbyss   = vec3(0.01, 0.002, 0.02);
    vec3 colMagenta = vec3(1.00, 0.14, 0.54);
    vec3 colCyan    = vec3(0.32, 0.96, 1.00);
    vec3 colWhite   = vec3(1.00, 0.96, 1.00);

    vec3 rimCol = mix(colMagenta, colCyan, clamp(spikes * 0.75 + 0.20 * sin(ang * 4.0 + t * 3.0), 0.0, 1.0));
    rimCol = mix(rimCol, rimCol * vertexColor.rgb * 1.3, 0.35);

    vec3 rgb = mix(rimCol, colAbyss, abyssCore);
    rgb += rimCol * (riftRing * 1.15 + spikes * 0.85);
    rgb += colWhite * clamp(pow(riftRing, 2.6) * 0.95 + innerSlit * 0.75 + glitchDot * 0.9, 0.0, 1.2);

    float outerFade = smoothstep(1.0, 0.84, shapedR);
    float alpha = clamp((abyssCore * 0.96 + riftRing * 0.98 + spikes * 0.75 + innerSlit * 0.6) * outerFade * vertexColor.a, 0.0, 0.99);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
