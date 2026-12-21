#version 150

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 vViewPos;
in vec3 vLocalPos;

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
        p = p * 2.1 + vec2(5.3, 1.9);
        a *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    vec3 crossN = cross(dFdx(vViewPos), dFdy(vViewPos));
    float lenN = length(crossN);
    vec3 N = (lenN > 1e-5) ? (crossN / lenN) : vec3(0.0, 1.0, 0.0);
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 1.8);

    // Convective boiling granules
    vec2 p = vec2(uv.x * 8.0 + t * 0.45, uv.y * 4.5 - t * 0.30);
    float w = fbm(p);
    float gran = fbm(p * 1.9 + vec2(w * 2.2, -w * 1.6));
    float flare = smoothstep(0.58, 0.84, gran);

    vec3 darkSpot = vertexColor.rgb * 0.24;
    vec3 midPlasma = vertexColor.rgb * 1.05;
    vec3 hotCore = mix(vertexColor.rgb, vec3(1.0, 0.98, 0.94), 0.78);

    vec3 col = mix(darkSpot, midPlasma, gran);
    col = mix(col, hotCore, flare * 0.85 + fresnel * 0.65);

    float alpha = clamp(vertexColor.a * (0.90 + fresnel * 0.10), 0.0, 1.0);
    if (alpha < 0.02) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
