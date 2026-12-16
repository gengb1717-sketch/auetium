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
        p = m * p * 2.06 + vec2(1.9, 2.7);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Чёрно-рубиновое пламя Предначертанной Смерти (Elden Ring style): смоляное чёрное ядро + тонкая бритвенная багровая кромка!
    float swirl = fbm(vec2(uv.x * 5.0, uv.y * 6.5 - t * 2.1));
    float wisp  = fbm(vec2(uv.x * 9.5 + swirl * 1.4, uv.y * 10.0 - t * 3.2));

    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeY = min(uv.y, 1.0 - uv.y);
    float rimThin = smoothstep(0.16, 0.01, edgeX);
    float razor   = smoothstep(0.055, 0.0, edgeX);
    float vein    = smoothstep(0.62, 0.86, swirl * 0.6 + wisp * 0.4);

    vec3 colObsidian  = vec3(0.03, 0.01, 0.025);
    vec3 colWineDark  = vec3(0.32, 0.015, 0.055);
    vec3 colCrimson   = vec3(0.86, 0.06, 0.14);
    vec3 colBoneGlow  = vec3(0.96, 0.86, 0.84);

    // Чёрное плотное тело -> тёмный бархатный рубин -> острая алая кромка!
    vec3 rgb = mix(colObsidian, colWineDark, smoothstep(0.28, 0.68, swirl));
    rgb = mix(rgb, colCrimson, clamp(rimThin * 0.85 + vein * 0.72, 0.0, 1.0));
    rgb = mix(rgb, colBoneGlow, clamp(razor * 0.65, 0.0, 0.85));

    // Если вершина окрашена в светлую кость (r,g,b близки и светлые), сохраняем цвет выбеленной кости!
    float isBone = smoothstep(0.55, 0.80, min(vertexColor.r, min(vertexColor.g, vertexColor.b)));
    vec3 boneShaded = vertexColor.rgb * (0.72 + 0.32 * swirl);
    rgb = mix(rgb, boneShaded, isBone * 0.85);

    // Чёткий силуэт с плавным дымным растворением на краях
    float alpha = clamp((0.86 + rimThin * 0.14) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
