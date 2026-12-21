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
    p += dot(p, p + 34.23);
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
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = rot * p * 2.04 + vec2(3.1, 5.7);
        a *= 0.5;
    }
    return v;
}

float stars(vec2 uv, float scale, float thresh, float speed, float t) {
    vec2 g = uv * scale;
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    float s = hash21(id + scale * 0.17);
    if (s < thresh) return 0.0;
    vec2 off = vec2(hash21(id + 1.3), hash21(id + 7.9)) - 0.5;
    f -= off * 0.55;
    float tw = 0.50 + 0.50 * sin(t * speed + s * 62.8318);
    float d2 = dot(f, f);
    float core = exp(-d2 * 85.0);
    float spike = exp(-abs(f.x) * 34.0) * exp(-abs(f.y) * 8.0)
                + exp(-abs(f.y) * 34.0) * exp(-abs(f.x) * 8.0);
    return tw * (core * 1.45 + spike * 0.65);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // View-direction spherical mapping for true deep-space window parallax!
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    vec2 skyUv = vec2(atan(V.z, V.x) / 6.2831853 + 0.5, asin(clamp(V.y, -1.0, 1.0)) / 3.14159265 + 0.5);
    vec2 pUv = mix(uv, skyUv * 1.6, 0.72);

    vec3 crossN = cross(dFdx(vViewPos), dFdy(vViewPos));
    float lenN = length(crossN);
    vec3 N = (lenN > 1e-5) ? (crossN / lenN) : vec3(0.0, 1.0, 0.0);
    float ndotv = clamp(abs(dot(N, -V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 2.0);

    // Milky Way diagonal band + swirling cosmic nebulae
    float band = exp(-pow((pUv.y - 0.78 + sin(pUv.x * 4.2 + t * 0.08) * 0.16) * 4.2, 2.0));
    float w = fbm(pUv * 3.8 + vec2(t * 0.05, -t * 0.03));
    float neb1 = fbm(pUv * 5.2 + vec2(w * 1.6, t * 0.06));
    float neb2 = fbm(pUv * 7.4 - vec2(t * 0.04, w * 1.4));

    vec3 voidBlack = vec3(0.015, 0.008, 0.045);
    vec3 deepIndigo = vec3(0.10, 0.05, 0.28);
    vec3 nebulaViolet = vec3(0.56, 0.20, 0.94);
    vec3 nebulaMagenta = vec3(0.90, 0.18, 0.58);
    vec3 nebulaCyan = vec3(0.18, 0.78, 0.96);
    vec3 starGold = vec3(1.00, 0.90, 0.58);

    vec3 col = mix(voidBlack, deepIndigo, neb1 * 0.75 + band * 0.35);
    col += nebulaViolet * smoothstep(0.42, 0.80, neb1) * 0.65;
    col += nebulaMagenta * smoothstep(0.48, 0.82, neb2) * (0.45 + band * 0.55);
    col += nebulaCyan * smoothstep(0.54, 0.86, neb1 * neb2 * 1.9) * 0.58;
    col += starGold * band * smoothstep(0.40, 0.80, w) * 0.28;

    // 3 parallax star layers
    float s1 = stars(pUv + vec2(t * 0.004, 0.0), 34.0, 0.962, 3.2, t);
    float s2 = stars(pUv * 1.35 - vec2(t * 0.008, t * 0.003), 56.0, 0.976, 4.6, t);
    float s3 = stars(pUv * 0.78 + vec2(0.0, t * 0.006), 19.0, 0.968, 2.2, t);
    col += vec3(0.92, 0.96, 1.00) * s1;
    col += vec3(0.56, 0.90, 1.00) * s2 * 0.9;
    col += vec3(1.00, 0.88, 0.56) * s3 * 1.25;

    // Glowing violet-gold rim for silhouette readability in bright daylight
    vec3 rimCol = mix(vec3(0.76, 0.42, 1.00), starGold, fresnel * 0.55);
    col = mix(col, rimCol, fresnel * 0.78);
    col *= (0.35 + 0.65 * vertexColor.rgb);

    // Rich dark translucent alpha so stars are vividly visible over daytime sky
    float alpha = clamp(vertexColor.a * (0.72 + fresnel * 0.28 + (s1 + s2 + s3) * 0.2), 0.0, 0.98);
    if (alpha < 0.02) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
