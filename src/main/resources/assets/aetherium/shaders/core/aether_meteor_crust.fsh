#version 150

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 vViewPos;
in vec3 vLocalPos;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

vec2 hash22(vec2 p) {
    float n = sin(dot(p, vec2(41.0, 289.0)));
    return fract(vec2(262144.0, 32768.0) * n);
}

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

float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float d1 = 8.0, d2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = hash22(n + g);
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < d1) { d2 = d1; d1 = d; }
            else if (d < d2) { d2 = d; }
        }
    }
    return sqrt(d2) - sqrt(d1);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 3D triplanar-like coordinates from local sphere space (no ugly poles/seams!)
    vec3 lp = vLocalPos * 1.15;
    float ve = voronoiEdge(lp.xz + lp.y * 0.45);
    float ve2 = voronoiEdge(lp.xy * 1.7 - lp.z * 0.6);
    float crack = smoothstep(0.11, 0.015, min(ve, ve2 * 1.15));
    float crackCore = smoothstep(0.04, 0.005, min(ve, ve2 * 1.15));

    float rockGrain = vnoise(lp.xz * 4.5 + lp.y * 3.0) * 0.6 + vnoise(lp.xy * 9.0) * 0.4;

    // Lighting
    vec3 N = normalize(cross(dFdx(vViewPos), dFdy(vViewPos)) + vec3(0.0, 0.0001, 0.0));
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    vec3 Nf = (dot(N, V) < 0.0) ? -N : N;
    vec3 L = normalize(vec3(0.4, 0.7, 0.5));
    float diff = 0.35 + 0.65 * max(dot(Nf, L), 0.0);
    float fresnel = pow(1.0 - clamp(dot(Nf, V), 0.0, 1.0), 2.2);

    // Leading-edge reentry heat (bottom of the falling meteor)
    float bottomHeat = smoothstep(0.45, -0.55, normalize(vLocalPos + vec3(0.0, 0.0001, 0.0)).y);

    vec3 obsidian = vec3(0.06, 0.045, 0.095) * (0.65 + 0.55 * rockGrain) * diff;
    vec3 magmaViolet = vec3(0.88, 0.16, 0.72);
    vec3 magmaOrange = vec3(1.00, 0.48, 0.08);
    vec3 whiteHot = vec3(1.00, 0.94, 0.76);

    float pulse = 0.80 + 0.20 * sin(t * 5.0 + lp.y * 3.0);
    vec3 lavaCol = mix(magmaViolet, magmaOrange, clamp(bottomHeat * 0.85 + crackCore * 0.5, 0.0, 1.0));

    vec3 col = mix(obsidian, lavaCol * pulse, crack * 0.95);
    col = mix(col, whiteHot, crackCore * 0.75 * pulse);
    col += mix(magmaViolet, magmaOrange, bottomHeat) * fresnel * (0.55 + bottomHeat * 0.75);
    col += magmaOrange * bottomHeat * bottomHeat * 0.35;

    fragColor = vec4(col, 1.0) * ColorModulator;
}
