#version 150

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 vViewPos;
in vec3 vLocalPos;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.5);
    return fract(p.x * p.y);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
        mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x),
        f.y
    );
}

float triNoise(vec3 p) {
    return (vnoise(p.xy) + vnoise(p.yz + 13.7) + vnoise(p.zx - 7.3)) * 0.3333;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // 1. Точная геометрическая нормаль грани в пространстве камеры (чёткие хрустальные грани!)
    vec3 crossN = cross(dFdx(vViewPos), dFdy(vViewPos));
    float lenN = length(crossN);
    vec3 N = (lenN > 1e-5) ? (crossN / lenN) : vec3(0.0, 1.0, 0.0);

    float lenV = length(vViewPos);
    vec3 V = (lenV > 1e-5) ? (-vViewPos / lenV) : vec3(0.0, 0.0, 1.0);

    // 2. Френель настоящего прозрачного льда/кварца:
    //    - Центр грани (прямой взгляд) — КРИСТАЛЬНО ПРОЗРАЧНЫЙ (видно мир и врагов сквозь лёд!)
    //    - Скользящие края и рёбра — яркие, морозно-белые, светящиеся!
    float ndotv = clamp(abs(dot(N, V)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 2.1);

    // 3. Острые зеркальные блики солнца на плоских ледяных гранях (2 источника света)
    vec3 L1 = normalize(vec3(0.45, 0.82, 0.35));
    vec3 L2 = normalize(vec3(-0.62, 0.50, -0.60));
    vec3 Nf = (dot(N, V) < 0.0) ? -N : N;
    float spec1 = pow(max(dot(reflect(-L1, Nf), V), 0.0), 18.0);
    float spec2 = pow(max(dot(reflect(-L2, Nf), V), 0.0), 12.0);
    float diffuse = 0.5 + 0.5 * dot(Nf, L1);

    // 4. Внутренние ледяные микротрещины и иней (привязаны к мировым координатам -> не плывут при повороте камеры!)
    vec3 wp = vLocalPos * 0.72;
    float n1 = triNoise(wp);
    float n2 = triNoise(wp * 2.4 + vec3(4.1, -2.3, 1.9));
    float crackLine = smoothstep(0.055, 0.0, abs(n1 - 0.52)) * 0.85
                    + smoothstep(0.042, 0.0, abs(n2 - 0.48)) * 0.55;
    crackLine = clamp(crackLine, 0.0, 1.0);

    // Лёгкий иней на рёбрах и острие (uv.y -> 1)
    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeRim = smoothstep(0.10, 0.0, edgeX);
    float tipFrost = smoothstep(0.68, 1.0, uv.y) * 0.48;

    // 5. Палитра ЧИСТОГО СВЕТЛОГО ПРОЗРАЧНОГО ЛЬДА (НОЛЬ грязно-синего пластика!)
    vec3 colClearGlass = vec3(0.80, 0.96, 1.00); // почти прозрачный ледяной хрусталь
    vec3 colPaleAqua   = vec3(0.74, 0.95, 1.00); // нежный ледниковый оттенок
    vec3 colFrostWhite = vec3(0.93, 0.99, 1.00); // морозный белый иней
    vec3 colPureGlint  = vec3(1.00, 1.00, 1.00); // ослепительный блик

    // Нежнейший перламутровый перелив по краю Френеля
    float shimmer = 0.5 + 0.5 * sin(uv.y * 8.0 + n1 * 5.0 - t * 1.1);
    vec3 colPrismRim = mix(vec3(0.76, 1.00, 0.97), vec3(0.86, 0.93, 1.00), shimmer);

    vec3 rgb = mix(colPaleAqua, colClearGlass, clamp(diffuse * 0.65 + n2 * 0.35, 0.0, 1.0));
    rgb = mix(rgb, colPrismRim, fresnel * 0.35);
    rgb = mix(rgb, colFrostWhite, clamp(fresnel * 0.68 + crackLine * 0.72 + tipFrost + edgeRim * 0.32, 0.0, 0.96));
    rgb = mix(rgb, colPureGlint, clamp(spec1 * 0.92 + spec2 * 0.48 + crackLine * 0.25, 0.0, 1.0));

    // Мягкая модуляция vertexColor — НЕ позволяем затемнять лёд в тёмно-синий!
    vec3 safeTint = mix(vec3(0.84, 0.96, 1.00), vertexColor.rgb, 0.35);
    rgb *= safeTint;

    // 6. НАСТОЯЩАЯ ПРОЗРАЧНОСТЬ:
    //    центр грани ~0.22 (сквозь айсберг видно небо и мобов!),
    //    края Френеля, трещины, блики и иней на острие ~0.72..0.92!
    float baseAlpha = 0.15 + 0.08 * n2;
    float alpha = (baseAlpha + fresnel * 0.56 + crackLine * 0.44 + tipFrost * 0.42 + edgeRim * 0.20 + (spec1 + spec2) * 0.48) * vertexColor.a;
    alpha = clamp(alpha, 0.0, 0.92);
    if (alpha < 0.01) discard;

    fragColor = vec4(rgb, alpha) * ColorModulator;
}
