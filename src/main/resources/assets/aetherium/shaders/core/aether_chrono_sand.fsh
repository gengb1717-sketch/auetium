#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
        mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = p * 2.05 + vec2(13.1, 7.7);
        a *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float bankDist = min(uv.x, 1.0 - uv.x);
    float bankMask = smoothstep(0.0, 0.16, bankDist);
    float bankRim = smoothstep(0.14, 0.05, bankDist) * smoothstep(0.0, 0.05, bankDist);

    // uv.y is scrolled on CPU so reversing the river smoothly reverses current direction!
    float warp = fbm(vec2(uv.x * 3.5, uv.y * 0.65 - t * 0.20)) * 0.40;
    float streamA = fbm(vec2((uv.x + warp * 0.35) * 6.0, uv.y * 1.8));
    float streamB = fbm(vec2((uv.x - warp * 0.28) * 10.0 + 4.2, uv.y * 2.9));

    float ribbon = smoothstep(0.52, 0.70, streamA * 0.65 + streamB * 0.35);
    float sparkle = pow(vnoise(vec2(uv.x * 28.0, uv.y * 14.0)), 6.0) * 1.4;
    float chevron = smoothstep(0.09, 0.0, abs(fract(uv.y * 0.75 + abs(uv.x - 0.5) * 1.1) - 0.5)) * bankMask;

    vec3 deepSlate = vec3(0.06, 0.17, 0.24);
    vec3 tealCurrent = vec3(0.18, 0.68, 0.70);
    vec3 warmBronze = vec3(0.86, 0.65, 0.28);
    vec3 brightGold = vec3(1.00, 0.90, 0.56);

    vec3 col = mix(deepSlate, tealCurrent, streamA * 0.85);
    col = mix(col, warmBronze, ribbon * 0.85 + bankRim * 0.95);
    col = mix(col, brightGold, clamp(chevron * 0.58 + sparkle * 0.85 + bankRim * 0.5, 0.0, 1.0));
    col *= (0.45 + 0.55 * vertexColor.rgb);

    float alpha = clamp((0.56 + ribbon * 0.32 + bankRim * 0.42 + chevron * 0.24) * (bankMask + bankRim * 0.75), 0.0, 0.95);
    alpha *= vertexColor.a;
    if (alpha < 0.02) discard;

    fragColor = vec4(col, alpha) * ColorModulator;
}
