#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float ringLine(float r, float target, float width) {
    return smoothstep(width, 0.0, abs(r - target));
}

float starPolygon(vec2 p, float radius, float sides) {
    float a = atan(p.y, p.x);
    float seg = 6.2831853 / sides;
    float localA = mod(a + seg * 0.5, seg) - seg * 0.5;
    float d = cos(localA) * length(p);
    return smoothstep(0.022, 0.0, abs(d - radius));
}

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float ang = atan(p.y, p.x);

    // 1. Внешнее двойное сияющее кольцо
    float outerRing = ringLine(r, 0.92, 0.028) + ringLine(r, 0.82, 0.018);

    // 2. Пояс процедурных вращающихся рунических глифов между r=0.82 и r=0.92
    float runeAngle = ang + t * 0.85;
    float sector = floor((runeAngle + 3.1415926) / 0.261799); // 24 сектора
    float localTheta = fract((runeAngle + 3.1415926) / 0.261799);
    float runeSeed = fract(sin(sector * 91.7) * 43758.5453);
    float inRuneBand = smoothstep(0.81, 0.83, r) * smoothstep(0.93, 0.91, r);
    float glyphBar = step(0.22, localTheta) * step(localTheta, 0.78);
    float glyphCut = step(0.35, sin(localTheta * 12.0 + runeSeed * 6.28) * 0.5 + 0.5);
    float runes = inRuneBand * glyphBar * (0.45 + 0.55 * glyphCut);

    // 3. Вписанная двойная вращающаяся гексаграмма (2 треугольника)
    float ca = cos(t * 0.6), sa = sin(t * 0.6);
    vec2 p1 = mat2(ca, -sa, sa, ca) * p;
    vec2 p2 = mat2(-ca, sa, -sa, -ca) * p;
    float hexagram = (starPolygon(p1, 0.40, 3.0) + starPolygon(p2, 0.40, 3.0)) * step(r, 0.82);

    // 4. Внутреннее кольцо и энергетические лучи
    float innerRing = ringLine(r, 0.52, 0.020) + ringLine(r, 0.22, 0.016);
    float pulseWave = 0.65 + 0.35 * sin(ang * 6.0 - t * 4.5);
    float radialGlow = exp(-r * r * 5.2) * 0.55 + exp(-pow((r - 0.87) * 9.0, 2.0)) * 0.45;

    float pattern = (outerRing * 1.2 + runes * 0.95 + hexagram * 0.95 + innerRing * 0.9) * pulseWave;
    float intensity = clamp(pattern + radialGlow, 0.0, 1.5);

    vec3 hotCore = vec3(1.0, 0.96, 0.82);
    vec3 color = mix(vertexColor.rgb, hotCore, clamp(pattern * 0.65, 0.0, 1.0));
    float alpha = clamp(intensity * vertexColor.a, 0.0, 1.0) * smoothstep(1.0, 0.95, r);

    if (alpha < 0.01) discard;
    fragColor = vec4(color, alpha) * ColorModulator;
}
