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

float crispStars(vec2 uv, float scale, float thresh, float speed, float t, float spikeAmt) {
    vec2 g = uv * scale;
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    float s = hash21(id + scale * 0.17);
    if (s < thresh) return 0.0;
    vec2 off = vec2(hash21(id + 1.3), hash21(id + 7.9)) - 0.5;
    f -= off * 0.62;
    float tw = 0.55 + 0.45 * sin(t * speed + s * 62.8318);
    float d2 = dot(f, f);
    float core = exp(-d2 * 165.0);
    float spike = (exp(-abs(f.x) * 48.0) * exp(-abs(f.y) * 9.0)
                 + exp(-abs(f.y) * 48.0) * exp(-abs(f.x) * 9.0)) * spikeAmt;
    return tw * (core * 1.65 + spike);
}

void main() {
    float t = GameTime * 1200.0;

    // View-direction spherical coordinates for true seamless deep-space parallax (no UV seam!)
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    vec2 skyUv = vec2(atan(V.z, V.x) / 6.2831853 + 0.5, asin(clamp(V.y, -1.0, 1.0)) / 3.14159265 + 0.5);
    vec2 pUv = skyUv * vec2(2.4, 1.2);

    // Smooth normal: when poseStack is translated to sphere center, vLocalPos is smooth radial vector!
    // Fallback to dFdx/dFdy if vLocalPos is tiny.
    float lenL = length(vLocalPos);
    vec3 worldN = (lenL > 1e-4) ? (vLocalPos / lenL) : vec3(0.0, 1.0, 0.0);
    vec3 viewN = normalize(cross(dFdx(vViewPos), dFdy(vViewPos)) + vec3(0.0, 0.0001, 0.0));
    float ndotv = clamp(abs(dot(viewN, -V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 3.0);

    // Subtle deep-space Milky Way band (sapphire, indigo, dark violet — NOT neon pink!)
    float band = exp(-pow((pUv.y - 0.62 + sin(pUv.x * 3.1 + 0.8) * 0.14) * 5.2, 2.0));
    float w = fbm(pUv * 4.2 + vec2(t * 0.015, -t * 0.01));
    float neb1 = fbm(pUv * 6.0 + vec2(w * 1.4, t * 0.02));
    float neb2 = fbm(pUv * 9.0 - vec2(t * 0.015, w * 1.2));

    vec3 pitchSpace = vec3(0.006, 0.004, 0.018);
    vec3 deepSapphire = vec3(0.035, 0.065, 0.19);
    vec3 deepIndigo = vec3(0.11, 0.045, 0.28);
    vec3 faintTeal = vec3(0.08, 0.36, 0.52);
    vec3 faintGold = vec3(0.85, 0.68, 0.36);

    vec3 col = mix(pitchSpace, deepSapphire, neb1 * 0.55 * band + neb1 * 0.15);
    col += deepIndigo * smoothstep(0.46, 0.82, neb1) * 0.42;
    col += faintTeal * smoothstep(0.56, 0.86, neb1 * neb2 * 1.85) * band * 0.38;
    col += faintGold * band * smoothstep(0.52, 0.86, w) * 0.16;

    // 4 layers of razor-sharp pinpoint stars
    float s1 = crispStars(pUv + vec2(t * 0.001, 0.0), 42.0, 0.958, 2.6, t, 0.0);
    float s2 = crispStars(pUv * 1.45 - vec2(t * 0.002, 0.001), 78.0, 0.968, 3.8, t, 0.0);
    float s3 = crispStars(pUv * 0.82 + vec2(0.0, t * 0.0015), 24.0, 0.972, 2.0, t, 0.55);
    float s4 = crispStars(pUv * 0.55 + vec2(2.1, -1.3), 14.0, 0.978, 1.5, t, 0.85);

    col += vec3(0.92, 0.96, 1.00) * s1;
    col += vec3(0.62, 0.86, 1.00) * s2 * 0.85;
    col += vec3(1.00, 0.90, 0.64) * s3 * 1.25;
    col += vec3(0.82, 0.72, 1.00) * s4 * 1.35;

    // Subtle crisp violet-gold Fresnel rim ONLY at the grazing silhouette
    vec3 rimCol = mix(vec3(0.48, 0.24, 0.92), vec3(1.00, 0.88, 0.56), fresnel * 0.45);
    col = mix(col, rimCol, fresnel * 0.68);
    col *= (0.45 + 0.55 * vertexColor.rgb);

    // High dark opacity so it truly looks like a window into deep night cosmos in broad daylight!
    float alpha = clamp(vertexColor.a * (0.90 + fresnel * 0.10), 0.0, 0.98);
    if (alpha < 0.02) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
