#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float ring(float r, float c, float w) {
    return smoothstep(w, w * 0.25, abs(r - c));
}

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float ang = atan(p.y, p.x);

    float outerBand = smoothstep(0.99, 0.96, r) * smoothstep(0.80, 0.83, r);
    float outerRim = ring(r, 0.965, 0.026) + ring(r, 0.82, 0.020);
    float midRim = ring(r, 0.62, 0.015) + ring(r, 0.28, 0.016);
    float centerHub = smoothstep(0.10, 0.075, r);

    float a12 = mod(ang + 3.14159265 + 0.261799, 0.5235987) - 0.261799;
    float majorTick = smoothstep(0.042, 0.018, abs(a12)) * smoothstep(0.81, 0.83, r) * smoothstep(0.955, 0.935, r);
    float a4 = mod(ang + 3.14159265 + 0.785398, 1.5707963) - 0.785398;
    float cardinalTick = smoothstep(0.068, 0.028, abs(a4)) * smoothstep(0.76, 0.79, r) * smoothstep(0.96, 0.93, r);

    float a60 = mod(ang + 3.14159265, 0.1047197) - 0.0523598;
    float minorTick = smoothstep(0.016, 0.006, abs(a60)) * smoothstep(0.88, 0.895, r) * smoothstep(0.95, 0.935, r);

    float spokeAng = ang - t * 0.45;
    float s6 = mod(spokeAng + 3.14159265, 1.0471975) - 0.5235987;
    float spokes = smoothstep(0.040, 0.018, abs(s6)) * smoothstep(0.28, 0.30, r) * smoothstep(0.62, 0.60, r);

    float sweepAng = mod(-t * 2.2, 6.2831853) - 3.14159265;
    float dSweep = mod(ang - sweepAng + 9.4247779, 6.2831853);
    float sweepGlow = exp(-dSweep * 2.8) * smoothstep(0.95, 0.30, r) * 0.38;

    float metal = clamp(outerRim + midRim + majorTick * 1.15 + cardinalTick * 1.25 + minorTick * 0.7 + spokes * 0.85 + centerHub, 0.0, 1.0);
    float darkBack = outerBand * 0.62 + smoothstep(0.82, 0.28, r) * 0.22;

    vec3 obsidian = vec3(0.06, 0.08, 0.12);
    vec3 bronze = vec3(0.78, 0.58, 0.24) * (0.5 + 0.5 * vertexColor.rgb);
    vec3 gold = vec3(0.99, 0.88, 0.54);
    vec3 teal = vec3(0.32, 0.90, 0.86);

    vec3 col = mix(obsidian, bronze, metal);
    col = mix(col, gold, clamp(cardinalTick * 0.85 + outerRim * 0.55 + centerHub * 0.9, 0.0, 1.0));
    col += teal * (sweepGlow + minorTick * 0.25);

    float alpha = clamp(darkBack + metal * 0.94 + sweepGlow * 0.45, 0.0, 0.96);
    alpha *= smoothstep(1.0, 0.97, r) * vertexColor.a;
    if (alpha < 0.02) discard;

    fragColor = vec4(col, alpha) * ColorModulator;
}
