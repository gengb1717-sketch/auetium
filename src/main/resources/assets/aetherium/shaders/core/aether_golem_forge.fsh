#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float brushed = noise(vec2(uv.x * 24.0, uv.y * 6.0)) * 0.25 + noise(uv * 10.0) * 0.35;
    vec2 plate = fract(uv * vec2(3.0, 3.0));
    float seamX = smoothstep(0.075, 0.015, min(plate.x, 1.0 - plate.x));
    float seamY = smoothstep(0.075, 0.015, min(plate.y, 1.0 - plate.y));
    float seam = clamp(seamX + seamY, 0.0, 1.0);

    float corePulse = 0.62 + 0.38 * sin(t * 4.2 + uv.y * 8.0);
    float reactorGlow = seam * corePulse;

    vec2 rDist = abs(plate - vec2(0.5)) - vec2(0.34);
    float rivet = smoothstep(0.06, 0.02, length(rDist));

    vec3 colIron   = vec3(0.18, 0.16, 0.17);
    vec3 colBronze = vec3(0.68, 0.44, 0.22);
    vec3 colGold   = vec3(0.96, 0.76, 0.38);
    vec3 colCore   = vec3(0.26, 0.92, 1.00);

    vec3 metal = mix(colIron, colBronze, smoothstep(0.15, 0.65, brushed + 0.22));
    metal = mix(metal, colGold, rivet * 0.85);
    metal = mix(metal, metal * vertexColor.rgb * 1.38, 0.55);

    float isCore = smoothstep(0.12, 0.35, vertexColor.b - vertexColor.r);
    vec3 rgb = mix(metal, colCore * 1.15, clamp(reactorGlow * 0.68 + isCore * 0.95, 0.0, 1.0));
    rgb += vec3(0.85, 0.98, 1.00) * isCore * corePulse * 0.35;

    float alpha = clamp((0.92 + reactorGlow * 0.08) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
