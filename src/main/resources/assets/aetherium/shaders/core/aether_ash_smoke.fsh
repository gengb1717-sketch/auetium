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
    float v = 0.0;
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.06 + vec2(3.1, 7.4);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Клубящийся вулканический дым с медленным восходящим течением
    vec2 smokeUv = vec2(uv.x * 3.8 + sin(uv.y * 4.5 + t * 0.9) * 0.35, uv.y * 4.2 - t * 1.15);
    float w1 = fbm(smokeUv);
    float smoke = fbm(smokeUv * 1.4 + vec2(w1 * 1.9, -t * 0.65));

    // Тлеющие раскалённые прожилки углей, просвечивающие сквозь тёмный пепел
    float emberVeins = smoothstep(0.66, 0.86, smoke) * (0.65 + 0.35 * sin(t * 4.2 + w1 * 9.0));

    // Летящие яркие искры-угольки внутри облака пепла
    vec2 sparkCell = floor(vec2(uv.x * 22.0, uv.y * 22.0 - t * 5.0));
    float spSeed = hash(sparkCell);
    float spark = step(0.955, spSeed) * (0.5 + 0.5 * sin(t * 11.0 + spSeed * 62.8));

    // Палитра: угольно-чёрный -> графитовый пепел -> тлеющий багрово-медный уголь -> золотая искра
    vec3 colCharcoal = vec3(0.08, 0.07, 0.08);
    vec3 colAshGrey  = vec3(0.32, 0.29, 0.31);
    vec3 colEmber    = vec3(0.96, 0.34, 0.08);
    vec3 colSpark    = vec3(1.00, 0.82, 0.38);

    vec3 rgb = mix(colCharcoal, colAshGrey, smoothstep(0.25, 0.72, smoke));
    rgb = mix(rgb, colEmber, clamp(emberVeins * 1.15, 0.0, 1.0));
    rgb += colSpark * spark * 0.95;

    // Лёгкая модуляция цветом вершины (позволяет делать и густой чёрный дым, и яркие угольные столбы)
    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.45, 0.35);

    float edgeFade = smoothstep(0.0, 0.20, uv.x) * smoothstep(1.0, 0.80, uv.x);
    float alpha = clamp((smoothstep(0.20, 0.68, smoke) * 0.82 + emberVeins * 0.45 + spark * 0.5)
                        * (0.45 + 0.55 * edgeFade) * vertexColor.a, 0.0, 0.95);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
