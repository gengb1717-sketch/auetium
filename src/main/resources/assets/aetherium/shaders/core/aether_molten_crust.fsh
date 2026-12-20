#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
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
    vec2 p = (uv - 0.5) * 2.0;
    float r = length(p);
    float ang = atan(p.y, p.x);

    // 1. Рваный вулканический край (идеально круглый, без квадратной рамки!)
    float rimNoise = vnoise(vec2(ang * 3.5, 1.7)) * 0.18 + vnoise(uv * 8.0) * 0.08;
    float edgeMask = 1.0 - smoothstep(0.76 - rimNoise, 1.02 - rimNoise, r);
    if (edgeMask < 0.01) discard;

    // 2. Сеть острых светящихся магмовых трещин (пересечение двух шумовых хребтов + радиальные разломы!)
    float n1 = vnoise(uv * 7.5 + vec2(sin(t * 0.2) * 0.08, cos(t * 0.2) * 0.08));
    float n2 = vnoise(uv * 15.0 - vec2(2.3, 4.1));
    float ridge1 = 1.0 - abs(n1 - 0.5) * 2.0;
    float ridge2 = 1.0 - abs(n2 - 0.5) * 2.0;
    float radialCrack = pow(abs(sin(ang * 3.0 + n1 * 2.8)), 10.0) * (1.0 - r * 0.65);

    float pulse = 0.85 + 0.20 * sin(t * 2.4 - r * 5.0 + n1 * 4.0);
    float crack = smoothstep(0.74, 0.96, ridge1) * 0.95
                + smoothstep(0.80, 0.97, ridge2) * 0.55
                + radialCrack * 0.85;
    // Раскалённый центр кальдеры
    crack += smoothstep(0.45, 0.0, r) * 0.85;
    crack = clamp(crack * pulse, 0.0, 1.0);

    vec3 colBasalt = vec3(0.11, 0.06, 0.06);
    vec3 colChar   = vec3(0.24, 0.07, 0.05);
    vec3 colMagma  = vec3(1.00, 0.28, 0.02);
    vec3 colGold   = vec3(1.00, 0.78, 0.18);
    vec3 colWhite  = vec3(1.00, 0.97, 0.82);

    vec3 rgb = mix(colBasalt, colChar, n2);
    rgb = mix(rgb, colMagma, smoothstep(0.12, 0.48, crack));
    rgb = mix(rgb, colGold, smoothstep(0.46, 0.80, crack));
    rgb = mix(rgb, colWhite, smoothstep(0.78, 0.99, crack));
    rgb *= mix(vec3(1.0), vertexColor.rgb, 0.30);

    float alpha = clamp((0.68 + crack * 0.30) * edgeMask * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
