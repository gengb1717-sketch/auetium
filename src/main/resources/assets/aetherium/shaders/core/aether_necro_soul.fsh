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

    // Клубящийся смоляно-чёрный пепел + холодный призрачно-серебряный дым душ
    float smoke = fbm(vec2(uv.x * 4.2 + sin(uv.y * 4.5 - t * 1.9) * 0.35, uv.y * 5.2 - t * 2.5));
    float wisp  = vnoise(vec2(uv.x * 11.0 - t * 1.2, uv.y * 12.0 - t * 3.8));

    float edgeX = min(uv.x, 1.0 - uv.x);
    float rim   = smoothstep(0.20, 0.015, edgeX);
    float razor = smoothstep(0.055, 0.0, edgeX);
    float fadeY = smoothstep(0.0, 0.14, uv.y) * smoothstep(1.0, 0.78, uv.y);

    vec3 colInkBlack  = vec3(0.02, 0.025, 0.038);
    vec3 colSlateAsh  = vec3(0.24, 0.29, 0.38);
    vec3 colFrostMist = vec3(0.68, 0.78, 0.90);
    vec3 colSoulPale  = vec3(0.92, 0.96, 1.00);

    vec3 rgb = mix(colInkBlack, colSlateAsh, smoothstep(0.30, 0.76, smoke));
    rgb = mix(rgb, colFrostMist, clamp(rim * 0.75 + smoothstep(0.68, 0.92, smoke * 0.65 + wisp * 0.35) * 0.72, 0.0, 0.95));
    rgb = mix(rgb, colSoulPale, clamp(razor * 0.85, 0.0, 0.95));

    float alpha = clamp((0.68 + smoke * 0.28 + rim * 0.20) * (0.45 + 0.55 * fadeY) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
