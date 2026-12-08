#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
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
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.04 + vec2(2.3, 5.1);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Вихревые полосы искажения пространства-времени + гравитационные волны
    vec2 flow = vec2(uv.x * 5.0 - t * 1.6, uv.y * 4.5 + sin(uv.x * 6.28318) * 0.45);
    float w1 = fbm(flow + vec2(t * 0.45, -t * 0.8));
    float w2 = fbm(flow * 1.5 + vec2(w1 * 2.4, t * 0.9));

    // Концентрические пульсирующие гравитационные ряби
    float ripple = 0.5 + 0.5 * sin(uv.y * 22.0 - t * 4.8 + w1 * 5.0);
    float edgeGlow = smoothstep(0.0, 0.22, uv.x) * smoothstep(1.0, 0.78, uv.x);

    // Мерцающая звёздная пыль внутри гравитационного поля
    vec2 starGrid = floor(uv * vec2(28.0, 28.0));
    float starSeed = hash(starGrid);
    float starSpark = step(0.965, starSeed) * (0.45 + 0.55 * sin(t * 9.0 + starSeed * 62.8));

    float energy = clamp(w2 * 1.15 + ripple * 0.35 + starSpark * 0.9, 0.0, 1.5);

    // Космическая палитра: бездна индиго -> королевский фиолет -> сияющая орхидея -> звёздно-золотой край
    vec3 colAbyss  = vec3(0.08, 0.03, 0.22);
    vec3 colViolet = vec3(0.46, 0.14, 0.96);
    vec3 colOrchid = vec3(0.84, 0.42, 1.00);
    vec3 colGold   = vec3(1.00, 0.90, 0.72);

    vec3 rgb = mix(colAbyss, colViolet, smoothstep(0.15, 0.50, energy));
    rgb = mix(rgb, colOrchid, smoothstep(0.48, 0.85, energy));
    rgb = mix(rgb, colGold, smoothstep(0.82, 1.25, energy));
    rgb += vec3(1.0, 0.94, 0.84) * starSpark * 0.75;

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.4, 0.42);
    float alpha = clamp((0.26 + w2 * 0.58 + ripple * 0.22 + starSpark * 0.4) * (0.40 + 0.60 * edgeGlow) * vertexColor.a, 0.0, 1.0);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
