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

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float ang = atan(p.y, p.x);

    // Pure pitch-black event horizon
    float core = smoothstep(0.42, 0.36, r);

    // Razor-sharp inner photon ring
    float photon = exp(-pow((r - 0.415) * 26.0, 2.0));
    float swirl = 0.76 + 0.24 * sin(ang * 5.0 - t * 6.5 + r * 10.0);

    // Secondary outer gravitational lensing ring
    float lensRing = exp(-pow((r - 0.54) * 11.0, 2.0)) * 0.82 * swirl;

    // Gargantua top & bottom warped accretion halo arches
    float archMask = exp(-pow((r - 0.62) * 8.5, 2.0)) * pow(abs(sin(ang)), 1.6) * (0.72 + 0.28 * sin(ang * 8.0 + t * 5.0));

    // Subtle dark outer space ring so the black hole pops against bright blue sky
    float darkHalo = exp(-pow((r - 0.74) * 5.5, 2.0)) * 0.58;

    // Horizontal relativistic beaming streak
    float streak = exp(-abs(p.y) * 16.0) * smoothstep(0.98, 0.36, abs(p.x)) * (0.65 + 0.35 * sin(p.x * 12.0 - t * 8.0));

    vec3 blackCol = vec3(0.008, 0.002, 0.02);
    vec3 goldWhite = vec3(1.00, 0.94, 0.76);
    vec3 warmGold = vec3(1.00, 0.74, 0.28);
    vec3 violet = vec3(0.68, 0.26, 1.00);
    vec3 magenta = vec3(0.94, 0.20, 0.62);

    vec3 col = blackCol * (core + darkHalo);
    col += goldWhite * (photon * 1.55 * swirl + streak * 0.95);
    col += warmGold * (archMask * 1.05 + streak * 0.65);
    col += violet * (lensRing * 1.15 + darkHalo * 0.55);
    col += magenta * (exp(-pow((r - 0.48) * 18.0, 2.0)) * 0.65);
    col *= (0.45 + 0.55 * vertexColor.rgb);

    float alpha = clamp(max(core * 0.99, photon * 1.25 + lensRing * 0.92 + archMask * 0.85 + streak * 0.82 + darkHalo * 0.70), 0.0, 0.99);
    alpha *= smoothstep(1.0, 0.90, r) * vertexColor.a;
    if (alpha < 0.02) discard;

    fragColor = vec4(col, alpha) * ColorModulator;
}
