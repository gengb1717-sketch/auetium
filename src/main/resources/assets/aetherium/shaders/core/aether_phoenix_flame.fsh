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
        p = p * 2.08 + vec2(3.1, 1.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0; // uv.x = across (0..1 or wrapped), uv.y = along base->tip (0..1)

    // 1. Быстрые рваные языки живого первородного пламени (НИКАКОЙ белой каши днём!)
    float warp = sin(uv.y * 7.5 - t * 3.4) * 0.18 + cos(uv.y * 13.0 + t * 2.1) * 0.08;
    float nMain = fbm(vec2(uv.x * 5.2 + warp, uv.y * 5.8 - t * 4.4));
    float nFine = vnoise(vec2(uv.x * 14.0 - t * 2.0, uv.y * 12.0 - t * 6.8));
    float flame = clamp(nMain * 0.66 + nFine * 0.34, 0.0, 1.0);

    // 2. Рваный контур краёв и кончика (uv.y = 0 плотное горячее основание, uv.y = 1 острые языки!)
    float ax = fract(uv.x);
    float edgeX = min(ax, 1.0 - ax) * 2.0; // 0 на краю, 1 в центре
    float tipCool = clamp(1.0 - uv.y * 0.82, 0.0, 1.0);

    // Температура пламени: жёстко контролируемый спектр, чтобы ослепительно-жёлтый был ТОЛЬКО в самом ядре!
    float heat = clamp(tipCool * 0.54 + edgeX * 0.24 + flame * 0.44 - 0.16, 0.0, 1.0);

    // 3. Богатая насыщенная палитра (работает с beginTranslucent даже на фоне яркого дневного неба!)
    vec3 colDeep    = vec3(0.26, 0.01, 0.02); // тёмно-багровый уголь (контрастный край!)
    vec3 colScarlet = vec3(0.86, 0.07, 0.02); // сочный алый
    vec3 colOrange  = vec3(1.00, 0.36, 0.02); // раскалённый оранжевый
    vec3 colGold    = vec3(1.00, 0.76, 0.08); // яркое солнечное золото
    vec3 colCore    = vec3(1.00, 0.96, 0.68); // крошечное горячее кремовое ядро

    vec3 rgb = mix(colDeep, colScarlet, smoothstep(0.10, 0.36, heat));
    rgb = mix(rgb, colOrange, smoothstep(0.34, 0.62, heat));
    rgb = mix(rgb, colGold, smoothstep(0.60, 0.85, heat));
    rgb = mix(rgb, colCore, smoothstep(0.86, 1.00, heat));

    // Лёгкая окраска цветом вершины (без пересвета в белый!)
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.10, 0.38);

    // 4. Резкий живой вырез языков пламени на концах и по краям (эффект настоящего огня!)
    float cutField = tipCool * 0.68 + edgeX * 0.30 + flame * 0.56;
    float alpha = smoothstep(0.46, 0.72, cutField) * vertexColor.a;
    // База (uv.y < 0.15) остаётся плотной, чтобы не было дыр у корня перьев и хвостов
    alpha = max(alpha, smoothstep(0.20, 0.0, uv.y) * smoothstep(0.05, 0.35, edgeX) * 0.88 * vertexColor.a);
    alpha = clamp(alpha, 0.0, 0.97);
    if (alpha < 0.02) discard;

    fragColor = vec4(rgb, alpha) * ColorModulator;
}
