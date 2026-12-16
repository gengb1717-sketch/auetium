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

    // 1. Восходящие призрачные потоки загробных душ и некро-пламени
    float n1 = vnoise(vec2(uv.x * 5.0 + sin(uv.y * 5.0 - t * 2.2) * 0.4, uv.y * 6.0 - t * 2.6));
    float n2 = vnoise(vec2(uv.x * 11.0 - t * 1.2, uv.y * 12.0 - t * 4.2));
    float wisp = clamp(n1 * 0.62 + n2 * 0.38, 0.0, 1.0);

    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeGlow = smoothstep(0.14, 0.0, edgeX);
    float pulse = 0.76 + 0.24 * sin(t * 4.2 + uv.y * 7.0);

    // 2. Палитра некромантии: мрачный пепельно-фиолетовый -> призрачный некро-изумруд -> костяно-белое сияние душ
    vec3 colCryptDark = vec3(0.06, 0.05, 0.11);
    vec3 colNecroJade = vec3(0.12, 0.86, 0.60);
    vec3 colSoulCyan  = vec3(0.32, 0.98, 0.84);
    vec3 colBoneWhite = vec3(0.92, 0.96, 0.90);

    vec3 rgb = mix(colCryptDark, colNecroJade, smoothstep(0.24, 0.66, wisp));
    rgb = mix(rgb, colSoulCyan, smoothstep(0.60, 0.88, wisp) * pulse);
    rgb = mix(rgb, colBoneWhite, clamp(edgeGlow * 0.68 + smoothstep(0.84, 0.98, wisp) * 0.75, 0.0, 0.95));

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.32, 0.45);
    float alpha = clamp((0.38 + wisp * 0.56 + edgeGlow * 0.34) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
