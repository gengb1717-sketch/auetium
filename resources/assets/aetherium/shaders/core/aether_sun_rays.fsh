#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 19.19);
    return fract(p.x * p.y);
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float rayA = 0.5 + 0.5 * sin(uv.x * 37.699 + t * 1.2);
    float rayB = 0.5 + 0.5 * sin(uv.x * 62.832 - t * 0.85 + 1.4);
    float rays = pow(rayA * 0.62 + rayB * 0.38, 1.55);

    float vFade = smoothstep(0.0, 0.14, uv.y) * smoothstep(1.0, 0.06, uv.y);

    vec2 dustUv = vec2(uv.x * 16.0, uv.y * 10.0 + t * 1.15);
    vec2 dCell = floor(dustUv);
    vec2 dLoc = fract(dustUv) - 0.5;
    float dSeed = hash(dCell);
    float dust = step(0.84, dSeed) * exp(-dot(dLoc, dLoc) * 26.0)
               * (0.5 + 0.5 * sin(t * 6.0 + dSeed * 62.8));

    vec3 colGold  = vec3(1.00, 0.84, 0.36);
    vec3 colWhite = vec3(1.00, 0.98, 0.88);
    vec3 baseCol  = mix(colGold, colWhite, clamp(rays * 0.65 + (1.0 - uv.y) * 0.35, 0.0, 1.0));
    vec3 rgb = mix(baseCol, baseCol * vertexColor.rgb * 1.15, 0.35) + colWhite * dust * 1.25;

    float alpha = clamp((0.22 + rays * 0.58 + dust * 0.68) * vFade * vertexColor.a, 0.0, 0.94);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
