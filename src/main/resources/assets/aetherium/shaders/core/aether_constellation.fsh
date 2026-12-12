#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Острая световая нить по центру (uv.x = 0.5)
    float dist = abs((uv.x - 0.5) * 2.0);
    float core = exp(-dist * dist * 18.0);
    float aura = exp(-dist * dist * 3.2);

    // Бегущие золотые бусины-импульсы вдоль линии созвездия!
    float bead1 = pow(0.5 + 0.5 * sin(uv.y * 18.8495 - t * 5.2), 6.0);
    float bead2 = pow(0.5 + 0.5 * sin(uv.y * 12.5663 + t * 3.4), 5.0);
    float endGlow = smoothstep(0.0, 0.08, uv.y) * smoothstep(1.0, 0.92, uv.y);

    vec3 colSapphire = vec3(0.32, 0.74, 1.00);
    vec3 colGold     = vec3(1.00, 0.86, 0.38);
    vec3 colWhite    = vec3(1.00, 0.99, 0.92);

    vec3 rgb = mix(colSapphire, colGold, clamp(core * 0.75 + bead1 * 0.65, 0.0, 1.0));
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.35);
    rgb += colWhite * clamp(core * 0.85 + (bead1 + bead2 * 0.6) * core * 1.25, 0.0, 1.4);

    float alpha = clamp((aura * 0.52 + core * 1.05 + bead1 * aura * 0.65) * (0.45 + 0.55 * endGlow) * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
