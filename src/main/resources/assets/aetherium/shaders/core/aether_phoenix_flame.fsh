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
    for (int i = 0; i < 4; i++) {
        v += amp * vnoise(p);
        p = p * 2.04 + vec2(2.7, 1.9);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Быстрые шёлковые языки живого пламени, текущие вдоль uv.y и слегка колеблющиеся по uv.x
    float swirl = fbm(vec2(uv.x * 4.5 + sin(uv.y * 5.0 - t * 2.2) * 0.28, uv.y * 5.5 - t * 3.8));
    float wisps = vnoise(vec2(uv.x * 12.0 - t * 1.6, uv.y * 10.0 - t * 5.4));
    float flame = clamp(swirl * 0.68 + wisps * 0.32, 0.0, 1.0);

    // 2. Мягкое затухание по краям ленты/пера + яркое раскалённое ядро в центре
    float edgeX = min(uv.x, 1.0 - uv.x) * 2.0; // 0 на краю, 1 в центре
    float coreMask = smoothstep(0.0, 0.65, edgeX);
    float tipFade = smoothstep(1.0, 0.72, uv.y) * 0.85 + 0.15;
    float heat = clamp(coreMask * 0.65 + flame * 0.55 - (1.0 - edgeX) * 0.25, 0.0, 1.0);

    // 3. Богатая палитра первородного огня (глубокий алый -> огненно-оранжевый -> золотой -> ослепительно-белый!)
    vec3 colCrimson = vec3(0.76, 0.06, 0.04);
    vec3 colOrange  = vec3(1.00, 0.34, 0.04);
    vec3 colGold    = vec3(1.00, 0.78, 0.16);
    vec3 colWhite   = vec3(1.00, 0.98, 0.88);

    vec3 rgb = mix(colCrimson, colOrange, smoothstep(0.10, 0.42, heat));
    rgb = mix(rgb, colGold, smoothstep(0.40, 0.74, heat));
    rgb = mix(rgb, colWhite, smoothstep(0.72, 0.98, heat));

    // Мягкая модуляция цветом вершины (позволяет делать золотые перья, алые хвосты лисы, белое ядро солнца!)
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.18, 0.45);

    float alpha = smoothstep(0.06, 0.45, edgeX + flame * 0.38 - 0.18) * tipFade * vertexColor.a;
    alpha = clamp(alpha, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
