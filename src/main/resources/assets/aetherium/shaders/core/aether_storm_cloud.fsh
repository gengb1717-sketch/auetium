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

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.52;
    for (int i = 0; i < 4; i++) {
        v += amp * vnoise(p);
        p = p * 2.06 + vec2(3.1, 1.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float billow = fbm(vec2(uv.x * 4.5 + t * 0.45, uv.y * 4.5 - t * 0.35));
    float detail = vnoise(vec2(uv.x * 11.0 - t * 0.9, uv.y * 11.0 + t * 0.7));
    float heightGrad = clamp(1.0 - uv.y, 0.0, 1.0);

    float flashNoise = vnoise(vec2(uv.x * 3.5 + floor(t * 2.5) * 1.7, uv.y * 3.5));
    float flashPulse = pow(max(0.0, sin(t * 5.8 + uv.x * 6.0)), 10.0) * smoothstep(0.45, 0.82, flashNoise);
    float vein = smoothstep(0.76, 0.94, abs(sin((uv.x * 9.0 + billow * 4.0) * 3.14159))) * flashPulse;

    vec3 colStormDeep = vec3(0.07, 0.09, 0.17);
    vec3 colStormMid  = vec3(0.18, 0.24, 0.38);
    vec3 colSilverRim = vec3(0.78, 0.88, 0.98);
    vec3 colSunGold   = vec3(1.00, 0.88, 0.48);
    vec3 colArcCyan   = vec3(0.56, 0.94, 1.00);

    float shade = clamp(billow * 0.58 + detail * 0.22 + heightGrad * 0.35, 0.0, 1.0);
    vec3 rgb = mix(colStormDeep, colStormMid, smoothstep(0.18, 0.62, shade));
    rgb = mix(rgb, colSilverRim, smoothstep(0.62, 0.94, shade) * 0.85);
    rgb = mix(rgb, colSunGold, smoothstep(0.78, 1.0, heightGrad * billow * 1.35) * 0.65);

    rgb += colArcCyan * (flashPulse * 0.55 + vein * 0.95) + colSunGold * (vein * 0.45);
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.42);

    float alpha = clamp((0.84 + billow * 0.16) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
