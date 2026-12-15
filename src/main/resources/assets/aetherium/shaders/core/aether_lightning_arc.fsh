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

    // 1. Двойная высокочастотная электрическая плазма + ломаная дуга высокого напряжения
    float stepT = floor(t * 28.0);
    float n1 = vnoise(vec2(uv.x * 6.0 + t * 5.0, uv.y * 14.0 - t * 18.0));
    float n2 = vnoise(vec2(uv.x * 16.0 - t * 10.0, uv.y * 28.0 - t * 30.0));
    float jagged = (n1 - 0.5) * 0.42 + (n2 - 0.5) * 0.22;

    float dMain = abs((uv.x - 0.5) * 2.0 + jagged);
    float dSub  = abs((uv.x - 0.5) * 2.0 - jagged * 1.35 + sin(uv.y * 18.0 - t * 24.0) * 0.18);

    float coreMain = exp(-dMain * dMain * 22.0);
    float coreSub  = exp(-dSub  * dSub  * 18.0) * 0.65;
    float plasmaAura = exp(-dMain * dMain * 2.6) * (0.65 + 0.35 * n2);

    // 2. Бегущие вдоль канала импульсы напряжения и высокочастотное мерцание тока
    float surge = 0.65 + 0.35 * sin(uv.y * 22.0 - t * 36.0);
    float strobe = 0.84 + 0.16 * hash(vec2(stepT, floor(uv.y * 6.0)));

    // 3. Высококонтрастная палитра: кобальт-индиго -> неоновый электро-циан -> сиреневый разряд -> ослепительно-белое ядро!
    vec3 colIndigo  = vec3(0.24, 0.26, 0.98);
    vec3 colCyan    = vec3(0.16, 0.88, 1.00);
    vec3 colViolet  = vec3(0.76, 0.58, 1.00);
    vec3 colWhite   = vec3(0.98, 1.00, 1.00);

    float hueWave = 0.5 + 0.5 * sin(uv.y * 10.0 + t * 9.0);
    vec3 electricOuter = mix(colCyan, mix(colIndigo, colViolet, hueWave), 0.38);
    vec3 tinted = mix(electricOuter, electricOuter * vertexColor.rgb * 1.35, 0.42);

    float hot = clamp((coreMain + coreSub) * 1.25, 0.0, 1.0);
    vec3 rgb = mix(tinted, colWhite, smoothstep(0.28, 0.92, hot));
    rgb += colWhite * coreMain * 0.45;

    float alpha = clamp((plasmaAura * 0.72 + coreMain * 1.25 + coreSub * 0.85) * surge * strobe * vertexColor.a, 0.0, 1.0);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
