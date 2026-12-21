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

vec2 hash22(vec2 p) {
    float n = sin(dot(p, vec2(41.0, 289.0)));
    return fract(vec2(262144.0, 32768.0) * n);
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

    vec3 crossN = cross(dFdx(vViewPos), dFdy(vViewPos));
    float lenN = length(crossN);
    vec3 N = (lenN > 1e-5) ? (crossN / lenN) : vec3(0.0, 1.0, 0.0);
    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);
    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 1.65);

    // Spiraling shockwave ribs + Voronoi reality cracks
    vec2 wp = vec2(uv.x * 10.0 + uv.y * 4.0 - t * 1.4, uv.y * 6.0 - t * 0.9);
    float ve = voronoiEdge(wp * 0.85);
    float crack = smoothstep(0.085, 0.008, ve);

    // Jagged crimson-black Haki-style lightning veins
    float bolt = smoothstep(0.045, 0.004, abs(sin(uv.x * 18.8495 + sin(uv.y * 16.0 - t * 12.0) * 1.4)));
    float rings = smoothstep(0.12, 0.0, abs(fract(uv.y * 5.0 - t * 2.2) - 0.5));

    // Tiny stars trapped inside the dome
    vec2 sg = floor(uv * vec2(72.0, 36.0));
    float st = step(0.972, hash21(sg)) * (0.5 + 0.5 * sin(t * 7.0 + hash21(sg) * 50.0));

    vec3 pitchVoid = vec3(0.02, 0.005, 0.055);
    vec3 crimson = vec3(0.95, 0.10, 0.42);
    vec3 violet = vec3(0.72, 0.28, 1.00);
    vec3 whiteGold = vec3(1.00, 0.92, 0.72);

    vec3 col = pitchVoid;
    col = mix(col, violet, fresnel * 0.75 + rings * 0.45);
    col = mix(col, crimson, clamp(bolt * 0.95 + crack * 0.75, 0.0, 1.0));
    col = mix(col, whiteGold, clamp(crack * bolt * 1.4 + fresnel * rings * 0.9 + st, 0.0, 1.0));
    col *= (0.40 + 0.60 * vertexColor.rgb);

    // Fade softly near base/top pole if needed, keep dramatic dark contrast
    float alpha = clamp((0.52 + fresnel * 0.44 + crack * 0.55 + bolt * 0.55 + rings * 0.25) * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.02) discard;
    fragColor = vec4(col, alpha) * ColorModulator;
}
