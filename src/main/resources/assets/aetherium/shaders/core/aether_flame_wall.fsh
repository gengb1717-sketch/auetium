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
        p = p * 2.05 + vec2(4.3, 1.9);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0; // uv.x = along wall (0..N), uv.y = ground (0) -> jagged tips (1)

    // 1. Вертикальные поднимающиеся острые языки огня (без швов по uv.x!)
    float sway = sin(uv.y * 6.0 - t * 3.8 + uv.x * 2.0) * 0.22;
    float tongues = fbm(vec2(uv.x * 3.4 + sway, uv.y * 2.6 - t * 3.6));
    float spikes = vnoise(vec2(uv.x * 9.5 - sway * 1.4, uv.y * 4.8 - t * 5.8));
    float flame = tongues * 0.65 + spikes * 0.35;

    // 2. Плотное пылающее основание у земли -> рваные отдельные языки к верху!
    float heightMask = 1.0 - uv.y;
    float shape = heightMask + (flame - 0.36) * 0.92;
    float alpha = smoothstep(0.10, 0.34, shape) * smoothstep(0.0, 0.06, uv.y + 0.04) * vertexColor.a;
    if (alpha < 0.02) discard;

    // 3. Градиент: раскалённое золото у самой земли -> оранжевый -> сочный алый -> тёмно-багровые кончики!
    float heat = clamp(heightMask * 0.72 + flame * 0.42 - 0.12, 0.0, 1.0);
    vec3 colDeep    = vec3(0.28, 0.01, 0.02);
    vec3 colScarlet = vec3(0.88, 0.08, 0.02);
    vec3 colOrange  = vec3(1.00, 0.38, 0.02);
    vec3 colGold    = vec3(1.00, 0.80, 0.12);
    vec3 colCore    = vec3(1.00, 0.96, 0.72);

    vec3 rgb = mix(colDeep, colScarlet, smoothstep(0.08, 0.34, heat));
    rgb = mix(rgb, colOrange, smoothstep(0.32, 0.62, heat));
    rgb = mix(rgb, colGold, smoothstep(0.60, 0.86, heat));
    rgb = mix(rgb, colCore, smoothstep(0.88, 1.00, heat));
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.12, 0.32);

    fragColor = vec4(rgb, clamp(alpha, 0.0, 0.96)) * ColorModulator;
}
