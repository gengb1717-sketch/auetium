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

    // Чистый чёрный клинок тени + острая призрачно-серебряная кромка (БЕЗ вихрей и мыла!)
    float grain = vnoise(vec2(uv.x * 12.0, uv.y * 8.0 - t * 2.4)) * 0.55
                + vnoise(vec2(uv.x * 24.0, uv.y * 16.0 - t * 3.8)) * 0.45;

    float edgeX = min(uv.x, 1.0 - uv.x);
    float bladeCore = smoothstep(0.0, 0.28, edgeX);
    float silverRim = smoothstep(0.20, 0.02, edgeX);
    float razorEdge = smoothstep(0.06, 0.0, edgeX);

    vec3 colObsidian = vec3(0.02, 0.024, 0.036);
    vec3 colAshSlate = vec3(0.18, 0.22, 0.29);
    vec3 colSilver   = vec3(0.76, 0.84, 0.94);
    vec3 colGhost    = vec3(0.96, 0.99, 1.00);

    vec3 rgb = mix(colObsidian, colAshSlate, grain * 0.65 * bladeCore);
    rgb = mix(rgb, colSilver, clamp(silverRim * 0.82 + smoothstep(0.72, 0.94, grain) * 0.45, 0.0, 0.95));
    rgb = mix(rgb, colGhost, clamp(razorEdge * 0.95, 0.0, 1.0));

    float vcLum = dot(vertexColor.rgb, vec3(0.30, 0.59, 0.11));
    rgb *= (0.70 + 0.42 * vcLum);

    float alpha = clamp((0.88 + silverRim * 0.12) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
