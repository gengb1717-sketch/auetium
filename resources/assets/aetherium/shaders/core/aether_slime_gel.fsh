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

// Процедурные живые пузыри внутри полупрозрачного геля слизи
float slimeBubbles(vec2 uv, float t) {
    vec2 g = floor(uv);
    vec2 f = fract(uv);
    float best = 0.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 o = vec2(float(x), float(y));
            float h = hash(g + o);
            vec2 center = o + vec2(0.5 + 0.32 * sin(t * (1.2 + h) + h * 6.28),
                                   0.5 + 0.32 * cos(t * (1.1 + h) + h * 9.1));
            float r = 0.16 + 0.18 * fract(h * 17.3);
            float d = length(f - center);
            float ring = smoothstep(r + 0.06, r, d) * smoothstep(r * 0.45, r * 0.92, d);
            float core = smoothstep(r, 0.0, d) * 0.45;
            best = max(best, ring * 0.9 + core);
        }
    }
    return best;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Органическое вязкое течение поверхности геля
    vec2 wobble = vec2(sin(uv.y * 8.0 + t * 2.4) * 0.06, cos(uv.x * 7.0 - t * 2.0) * 0.06);
    vec2 flowUv = uv * vec2(4.2, 4.2) + wobble + vec2(0.0, -t * 0.65);

    float bubbles = slimeBubbles(flowUv, t * 1.3);
    float caustic = 0.5 + 0.5 * sin(flowUv.x * 3.1 + sin(flowUv.y * 2.7 + t * 2.2));
    float gloss = pow(clamp(caustic * 0.8 + bubbles * 0.6, 0.0, 1.0), 4.0);
    float edgeRim = smoothstep(0.18, 0.0, min(uv.x, 1.0 - uv.x)) * 0.55;

    // Глубокий изумрудный -> сочный лайм -> неоновый мятный -> влажный белый блик
    vec3 colDeep    = vec3(0.03, 0.32, 0.16);
    vec3 colEmerald = vec3(0.10, 0.80, 0.34);
    vec3 colLime    = vec3(0.48, 1.00, 0.38);
    vec3 colGloss   = vec3(0.88, 1.00, 0.92);

    float energy = clamp(0.28 + caustic * 0.38 + bubbles * 0.55 + edgeRim * 0.4, 0.0, 1.3);
    vec3 rgb = mix(colDeep, colEmerald, smoothstep(0.15, 0.52, energy));
    rgb = mix(rgb, colLime, smoothstep(0.50, 0.88, energy));
    rgb = mix(rgb, colGloss, clamp(gloss * 0.85, 0.0, 0.9));

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.35, 0.32);
    float alpha = clamp((0.46 + bubbles * 0.34 + edgeRim * 0.35 + gloss * 0.25) * vertexColor.a, 0.0, 0.96);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
