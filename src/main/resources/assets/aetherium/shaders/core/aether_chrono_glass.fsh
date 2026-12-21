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

float voronoiEdge(vec2 x) {
    vec2 n = floor(x);
    vec2 f = fract(x);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int j = -1; j <= 1; j++) {
        for (int i = -1; i <= 1; i++) {
            vec2 g = vec2(float(i), float(j));
            vec2 o = hash22(n + g);
            vec2 r = g + o - f;
            float d = dot(r, r);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return sqrt(d2) - sqrt(d1);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    vec3 crossN = cross(dFdx(vViewPos), dFdy(vViewPos));
    float lenN = length(crossN);
    vec3 N = (lenN > 1e-5) ? (crossN / lenN) : vec3(0.0, 1.0, 0.0);
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    vec3 Nf = (dot(N, V) < 0.0) ? -N : N;

    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 1.85);

    vec3 L1 = normalize(vec3(0.50, 0.80, 0.32));
    vec3 L2 = normalize(vec3(-0.60, 0.45, -0.65));
    float spec = pow(max(dot(reflect(-L1, Nf), V), 0.0), 22.0) * 1.2
               + pow(max(dot(reflect(-L2, Nf), V), 0.0), 14.0) * 0.55;

    // vertexColor.r encodes Voronoi fracture crack intensity (0.1 -> subtle, 1.0 -> heavily cracked)
    float crackAmt = clamp(vertexColor.r, 0.0, 1.0);
    vec2 wp = vLocalPos.xz * 0.85 + vec2(vLocalPos.y * 0.65, -vLocalPos.y * 0.45);
    float ve = voronoiEdge(wp * 1.15);
    float veFine = voronoiEdge(wp * 2.4 + vec2(3.7, -1.9));
    float crackWidth = mix(0.015, 0.095, crackAmt);
    float crackMask = smoothstep(crackWidth, 0.004, ve) * crackAmt
                    + smoothstep(crackWidth * 0.65, 0.003, veFine) * max(0.0, crackAmt - 0.35) * 1.2;
    crackMask = clamp(crackMask, 0.0, 1.0);

    float latLine = smoothstep(0.032, 0.0, abs(fract(uv.y * 6.0 - t * 0.14) - 0.5));
    float edgeRim = smoothstep(0.075, 0.0, min(uv.x, 1.0 - uv.x));

    vec3 deepTeal = vec3(0.07, 0.34, 0.42);
    vec3 brightTeal = vec3(0.32, 0.90, 0.86);
    vec3 champagneGold = vec3(0.98, 0.84, 0.46);
    vec3 ivory = vec3(1.0, 0.97, 0.88);

    vec3 tint = vec3(0.65 + 0.35 * vertexColor.r, 0.5 + 0.5 * vertexColor.g, 0.5 + 0.5 * vertexColor.b);
    vec3 baseCol = mix(deepTeal, brightTeal, fresnel * 0.85 + 0.15) * tint;
    baseCol = mix(baseCol, champagneGold, clamp(crackMask * 0.92 + latLine * 0.32 + edgeRim * 0.45, 0.0, 1.0));
    baseCol = mix(baseCol, ivory, clamp(spec * 0.85 + crackMask * 0.45, 0.0, 1.0));

    float alpha = clamp(0.16 + fresnel * 0.62 + crackMask * 0.82 + spec * 0.38 + edgeRim * 0.30 + latLine * 0.14, 0.0, 0.96);
    alpha *= vertexColor.a;
    if (alpha < 0.02) discard;

    fragColor = vec4(baseCol, alpha) * ColorModulator;
}
