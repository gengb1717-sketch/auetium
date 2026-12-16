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

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.52;
    mat2 m = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * vnoise(p);
        p = m * p * 2.05 + vec2(2.3, 1.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Вязкое пульсирующее течение живой артериальной крови (с вихревым смещением)
    float flow1 = fbm(vec2(uv.x * 4.5, uv.y * 5.5 - t * 1.45));
    float flow2 = fbm(vec2(uv.x * 7.5 + flow1 * 1.4, uv.y * 8.5 - t * 2.2));
    float veins = smoothstep(0.46, 0.72, abs(sin((uv.x * 6.0 + flow1 * 3.8) * 3.14159)));

    // 2. Глянцевый влажный блик (мокрая кровь) + пульсация сердцебиения!
    float heartbeat = 0.78 + 0.22 * pow(max(0.0, sin(t * 3.6)), 4.0);
    float spec = pow(clamp(flow2 * 1.15 - 0.12, 0.0, 1.0), 5.0) * 0.95;
    float edgeX = min(uv.x, 1.0 - uv.x);
    float razorEdge = smoothstep(0.10, 0.0, edgeX);

    // 3. Богатая палитра: густой обсидианово-бордовый -> тёмный рубин -> живой алый -> глянцевый багрово-белый блик
    vec3 colAbyssRed  = vec3(0.14, 0.01, 0.03);
    vec3 colDarkRuby  = vec3(0.50, 0.02, 0.08);
    vec3 colScarlet   = vec3(0.96, 0.08, 0.18);
    vec3 colArterial  = vec3(1.00, 0.28, 0.34);
    vec3 colWetSpec   = vec3(1.00, 0.84, 0.88);

    float tone = clamp(flow1 * 0.55 + flow2 * 0.45, 0.0, 1.0);
    vec3 rgb = mix(colAbyssRed, colDarkRuby, smoothstep(0.12, 0.48, tone));
    rgb = mix(rgb, colScarlet, smoothstep(0.42, 0.78, tone) * heartbeat);
    rgb = mix(rgb, colArterial, clamp(veins * 0.55 + razorEdge * 0.65, 0.0, 0.90));
    rgb = mix(rgb, colWetSpec, clamp(spec * 0.75 + razorEdge * 0.28, 0.0, 0.85));

    // Сохраняем модуляцию цвета вершины (для кровавых клинков, тёмных жил или костяных деталей)
    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.35, 0.46);
    finalRgb += colArterial * (razorEdge * 0.25 + spec * 0.35);

    float alpha = clamp((0.82 + razorEdge * 0.16 + spec * 0.12) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
