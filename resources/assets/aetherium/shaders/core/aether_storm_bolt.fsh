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

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    float seg = floor(uv.y * 18.0 - t * 28.0);
    float jitter = (hash(vec2(seg, floor(t * 24.0))) - 0.5) * 0.28;
    float dist = abs((uv.x - 0.5) * 2.0 + jitter);

    float core = exp(-dist * dist * 16.0);
    float aura = exp(-dist * dist * 3.2);
    float pulse = 0.72 + 0.28 * sin(uv.y * 26.0 - t * 32.0);
    float flicker = 0.80 + 0.20 * hash(vec2(floor(t * 40.0), 3.1));

    vec3 colOuter = mix(vec3(0.28, 0.62, 1.00), vec3(0.62, 0.48, 1.00), 0.35 + 0.35 * sin(uv.y * 12.0 + t * 8.0));
    vec3 colCore  = vec3(0.96, 0.99, 1.00);

    vec3 rgb = mix(colOuter * vertexColor.rgb * 1.3, colCore, clamp(core * 1.15, 0.0, 1.0));
    float alpha = clamp((aura * 0.75 + core * 1.15) * pulse * flicker * vertexColor.a, 0.0, 1.0);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
