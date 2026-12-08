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
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float val = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        val += amp * noise(p);
        p = rot * p * 2.05 + vec2(1.7, 9.2);
        amp *= 0.5;
    }
    return val;
}

void main() {
    float t = GameTime * 1200.0;

    // Потоковые координаты с искажением (domain warping) для эффекта кипящей плазмы
    vec2 uv = texCoord0;
    vec2 flow = vec2(uv.x * 4.0, uv.y * 5.0 - t * 3.4);
    float warp1 = fbm(flow + vec2(t * 0.6, -t * 1.1));
    float warp2 = fbm(flow * 1.35 + vec2(warp1 * 2.2, -t * 1.8));

    // Мягкие края по ширине ленты / оболочки
    float edgeMask = smoothstep(0.0, 0.25, uv.x) * smoothstep(1.0, 0.75, uv.x);
    float coreEnergy = clamp(warp2 * 1.35 + (1.0 - abs(uv.x - 0.5) * 1.8) * 0.45, 0.0, 1.0);

    // Физический температурный градиент: багровый -> огненно-оранжевый -> золотой -> ослепительно-белый
    vec3 colCrimson = vec3(0.75, 0.06, 0.02);
    vec3 colAmber   = vec3(1.00, 0.42, 0.04);
    vec3 colGold    = vec3(1.00, 0.86, 0.28);
    vec3 colWhite   = vec3(1.00, 0.99, 0.92);

    vec3 plasma = mix(colCrimson, colAmber, smoothstep(0.15, 0.48, coreEnergy));
    plasma = mix(plasma, colGold, smoothstep(0.45, 0.76, coreEnergy));
    plasma = mix(plasma, colWhite, smoothstep(0.74, 0.96, coreEnergy));

    // Тонкая привязка к цвету вершины (чтобы поддерживать и другие оттенки пламени)
    vec3 finalRgb = mix(plasma, plasma * vertexColor.rgb * 1.45, 0.45);
    float alpha = smoothstep(0.18, 0.72, coreEnergy) * (0.45 + 0.55 * edgeMask) * vertexColor.a;

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
