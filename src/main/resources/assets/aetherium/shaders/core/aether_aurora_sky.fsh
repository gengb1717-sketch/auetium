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
    vec2 uv = texCoord0; // uv.x = along curtain (0..1), uv.y = bottom (0) to top (1)

    // 1. Вертикальные шёлковые лучи-складки настоящего северного сияния
    float waveShift = sin(uv.x * 12.0 + t * 0.55) * 0.04 + cos(uv.x * 23.0 - t * 0.35) * 0.02;
    float y = clamp(uv.y + waveShift, 0.0, 1.0);

    float nFold = vnoise(vec2(uv.x * 9.0 + t * 0.18, y * 1.4));
    float raysA = pow(0.5 + 0.5 * sin(uv.x * 46.0 + nFold * 6.5 - t * 1.15), 2.2);
    float raysB = pow(0.5 + 0.5 * sin(uv.x * 84.0 - nFold * 4.2 + t * 0.85), 3.0);
    float shimmer = vnoise(vec2(uv.x * 32.0, y * 5.0 - t * 1.4));
    float intensity = 0.42 + raysA * 0.58 + raysB * 0.36 + shimmer * 0.20;

    // 2. Плавное затухание по вертикали: чёткая яркая нижняя кромка и длинный тающий верх!
    float botFade = smoothstep(0.0, 0.16, y);
    float topFade = pow(1.0 - smoothstep(0.20, 1.0, y), 1.45);
    float edgeXFade = smoothstep(0.0, 0.14, uv.x) * smoothstep(1.0, 0.86, uv.x);
    float mask = botFade * topFade * edgeXFade;

    // 3. Богатая палитра северного сияния: изумрудно-мятный низ -> сияющий аква -> фиолетовый -> нежно-розовый верх!
    vec3 colMint   = vec3(0.22, 1.00, 0.72);
    vec3 colAqua   = vec3(0.28, 0.92, 1.00);
    vec3 colViolet = vec3(0.64, 0.46, 1.00);
    vec3 colRose   = vec3(1.00, 0.78, 0.96);

    vec3 rgb = mix(colMint, colAqua, smoothstep(0.08, 0.38, y));
    rgb = mix(rgb, colViolet, smoothstep(0.36, 0.72, y));
    rgb = mix(rgb, colRose, smoothstep(0.68, 0.98, y) * 0.75);

    // Ослепительно-светлая нижняя кайма занавеса
    float brightRim = smoothstep(0.24, 0.08, y) * botFade;
    rgb += vec3(0.45, 0.98, 0.92) * brightRim * 0.55;
    rgb *= mix(vec3(1.0), vertexColor.rgb, 0.35);

    float alpha = clamp(mask * intensity * vertexColor.a * 0.92, 0.0, 0.94);
    if (alpha < 0.008) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
