#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float d2 = dot(p, p);
    if (d2 > 1.0) discard;

    float core = exp(-d2 * 8.5);
    float halo = exp(-d2 * 2.6) * 0.65;
    float flicker = 0.85 + 0.15 * sin(t * 16.0 + p.x * 5.0);

    float intensity = (core + halo) * flicker;
    vec3 rgb = mix(vertexColor.rgb, vec3(1.0, 0.98, 0.88), clamp(core * 1.2, 0.0, 1.0));
    float alpha = clamp(intensity * vertexColor.a, 0.0, 1.0);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
