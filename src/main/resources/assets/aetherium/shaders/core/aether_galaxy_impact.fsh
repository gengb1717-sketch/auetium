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
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += a * vnoise(p);
        p = rot * p * 2.06 + vec2(4.3, 1.7);
        a *= 0.5;
    }
    return v;
}

float pinpointStar(vec2 uv, float scale, float thresh, float t) {
    vec2 g = uv * scale;
    vec2 id = floor(g);
    vec2 f = fract(g) - 0.5;
    float s = hash21(id + scale * 0.19);
    if (s < thresh) return 0.0;
    vec2 off = vec2(hash21(id + 2.7), hash21(id + 9.1)) - 0.5;
    f -= off * 0.55;
    float tw = 0.55 + 0.45 * sin(t * 5.0 + s * 62.8318);
    return tw * exp(-dot(f, f) * 190.0);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    vec3 N = normalize(cross(dFdx(vViewPos), dFdy(vViewPos)) + vec3(0.0, 0.0001, 0.0));
    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);

    // Smooth razor-sharp Fresnel gravitational lensing rim (transparent center, blazing shell edge)
    float fresnel = pow(1.0 - ndotv, 2.35);
    float tightRim = pow(1.0 - ndotv, 5.2);

    // Seamless spherical view-space coordinates so filaments never look blocky or stretched
    vec3 vd = -V;
    vec2 sph = vec2(atan(vd.z, vd.x) / 6.2831853 + 0.5, asin(clamp(vd.y, -1.0, 1.0)) / 3.14159265 + 0.5);

    // Smooth swirling shockwave wisps & compression ripples (NO Voronoi wireframe grid!)
    vec2 flow = vec2(uv.x * 6.0 - t * 0.55, uv.y * 4.0 - t * 0.95);
    float w = fbm(flow);
    float wisps = smoothstep(0.46, 0.82, fbm(flow * 1.65 + vec2(w * 1.8, -w * 1.2)));
    float ripple = pow(0.5 + 0.5 * sin(uv.y * 18.8495 - t * 4.2 + w * 2.6), 4.0) * 0.65;

    // Fine round pinpoint sparks (NEVER flat square rectangles!)
    float st = pinpointStar(sph * vec2(2.4, 1.2), 48.0, 0.968, t);

    // Color palette driven cleanly by vertexColor.rgb so every ability has its own distinct mood
    vec3 accent = clamp(vertexColor.rgb, 0.05, 1.0);
    vec3 darkCore = accent * vec3(0.05, 0.04, 0.12) + vec3(0.01, 0.006, 0.025);
    vec3 midGlow = mix(accent, vec3(0.52, 0.24, 0.96), 0.28);
    vec3 hotEdge = mix(accent, vec3(1.00, 0.94, 0.78), 0.78);

    vec3 col = darkCore;
    col = mix(col, midGlow, clamp(fresnel * 0.78 + wisps * 0.34 + ripple * 0.28, 0.0, 1.0));
    col = mix(col, hotEdge, clamp(tightRim * 1.15 + wisps * ripple * 0.85, 0.0, 1.0));
    col += hotEdge * st * 1.35;

    // Soft transparent center darkening + strong crisp shockwave rim (reads sharply in bright daylight!)
    float alpha = (0.14 + fresnel * 0.72 + tightRim * 0.30 + wisps * 0.18 + ripple * 0.14) * vertexColor.a;
    alpha = clamp(alpha, 0.0, 0.94);
    if (alpha < 0.015) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
