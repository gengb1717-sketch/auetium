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

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 4; i++) {
        v += amp * vnoise(p);
        p = p * 2.08 + vec2(1.7, 3.1);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Клубящийся смоляно-чёрный теневой дым + призрачная бирюзово-пепельная окантовка душ!
    float smoke = fbm(vec2(uv.x * 4.5 + sin(uv.y * 4.0 - t * 1.8) * 0.35, uv.y * 5.5 - t * 2.4));
    float detail = vnoise(vec2(uv.x * 12.0 - t * 1.0, uv.y * 12.0 - t * 3.8));

    float edgeX = min(uv.x, 1.0 - uv.x);
    float rim = smoothstep(0.18, 0.015, edgeX);
    float razor = smoothstep(0.055, 0.0, edgeX);

    vec3 colPitchBlack = vec3(0.03, 0.035, 0.055);
    vec3 colAshSlate   = vec3(0.16, 0.22, 0.26);
    vec3 colSoulTeal   = vec3(0.18, 0.88, 0.78);
    vec3 colPaleBone   = vec3(0.88, 0.92, 0.90);

    vec3 rgb = mix(colPitchBlack, colAshSlate, smoothstep(0.28, 0.74, smoke));
    rgb = mix(rgb, colSoulTeal, clamp(rim * 0.78 + smoothstep(0.68, 0.92, smoke * 0.65 + detail * 0.35) * 0.75, 0.0, 1.0));
    rgb = mix(rgb, colPaleBone, clamp(razor * 0.75, 0.0, 0.90));

    // Если вершина окрашена в тёплую кость или алые глаза — уважаем vertexColor!
    float isBone = smoothstep(0.60, 0.82, min(vertexColor.r, min(vertexColor.g, vertexColor.b)));
    float isCrimsonEye = smoothstep(0.45, 0.75, vertexColor.r - vertexColor.g);
    rgb = mix(rgb, vertexColor.rgb * (0.76 + 0.28 * smoke), isBone * 0.85);
    rgb = mix(rgb, vec3(0.98, 0.14, 0.24), isCrimsonEye * 0.92);

    float alpha = clamp((0.82 + rim * 0.16) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
