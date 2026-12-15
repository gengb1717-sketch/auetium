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
    vec2 uv = texCoord0;

    float grain = noise(uv * 16.0) * 0.48 + noise(uv * 32.0) * 0.24;
    float mossMask = smoothstep(0.54, 0.76, noise(uv * 6.5 + vec2(3.1, 2.4))) * smoothstep(0.28, 0.88, uv.y);
    float runePulse = 0.65 + 0.35 * sin(t * 3.2 + uv.y * 5.0);

    vec3 colSlate    = vec3(0.22, 0.25, 0.26);
    vec3 colGranite  = vec3(0.44, 0.47, 0.46);
    vec3 colMoss     = vec3(0.24, 0.48, 0.20);
    vec3 colTealRune = vec3(0.14, 0.92, 0.72);

    vec3 stone = mix(colSlate, colGranite, smoothstep(0.18, 0.74, grain));
    stone = mix(stone, colMoss, mossMask * 0.82);
    stone = mix(stone, stone * vertexColor.rgb * 1.15, 0.40);

    float isCrystal = smoothstep(0.18, 0.48, vertexColor.g - vertexColor.r);
    vec3 rgb = mix(stone, colTealRune * 1.15, clamp(isCrystal * 0.88, 0.0, 1.0));
    rgb += vec3(0.75, 1.00, 0.94) * isCrystal * runePulse * 0.32;

    float alpha = clamp(0.95 * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
