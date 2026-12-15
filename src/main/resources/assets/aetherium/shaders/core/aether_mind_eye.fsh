#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float ang = atan(p.y, p.x);

    // 1. Миндалевидный контур Психического Всевидящего Ока Иллюзий
    float eyeShape = length(vec2(p.x * 0.92, p.y * 1.65));
    float scleraMask = smoothstep(0.92, 0.76, eyeShape);
    float eyeRim = smoothstep(0.11, 0.015, abs(eyeShape - 0.82));

    // 2. Гипнотическая вращающаяся радужка-спираль (3-рукавный вихрь гипноза!)
    float spiral = 0.5 + 0.5 * sin(ang * 3.0 - r * 14.0 + t * 5.5);
    float ripples = 0.5 + 0.5 * sin(r * 24.0 - t * 7.2);
    float irisMask = smoothstep(0.54, 0.42, r);
    float irisRing = smoothstep(0.06, 0.01, abs(r - 0.48));

    // 3. Вертикальный пульсирующий зрачок-щель
    float pupilPulse = 0.16 + 0.04 * sin(t * 4.5);
    float pupilDist = length(vec2(p.x / pupilPulse, p.y / 0.40));
    float pupilMask = smoothstep(1.0, 0.72, pupilDist);
    float pupilHalo = smoothstep(1.38, 0.90, pupilDist) * (1.0 - pupilMask);

    // 4. Внешняя гипнотическая волна за пределами ока
    float outerWave = smoothstep(0.14, 0.0, abs(fract(r * 2.5 - t * 0.9) - 0.5)) * smoothstep(1.0, 0.55, r) * 0.55;

    vec3 colDeepViolet = vec3(0.14, 0.04, 0.30);
    vec3 colOrchid     = vec3(0.94, 0.34, 1.00);
    vec3 colAqua       = vec3(0.36, 0.95, 1.00);
    vec3 colPearl      = vec3(1.00, 0.94, 1.00);

    vec3 irisCol = mix(colOrchid, colAqua, spiral * 0.65 + ripples * 0.35);
    vec3 rgb = mix(colDeepViolet, irisCol * 0.68, scleraMask * 0.65);
    rgb = mix(rgb, irisCol * 1.25, irisMask);
    rgb = mix(rgb, colPearl, clamp(irisRing * 0.90 + eyeRim * 0.85 + pupilHalo * 0.95, 0.0, 1.0));
    // Внутри самого зрачка — глубокая гипнотическая чернота с искрой в центре
    rgb = mix(rgb, vec3(0.04, 0.01, 0.08), pupilMask * 0.92);
    rgb += colPearl * exp(-dot(p - vec2(0.08, 0.10), p - vec2(0.08, 0.10)) * 90.0) * 0.95;
    rgb += mix(colOrchid, colAqua, 0.5 + 0.5 * sin(ang + t * 2.0)) * outerWave;

    vec3 tinted = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.35);
    float alpha = clamp((scleraMask * 0.72 + eyeRim * 0.95 + irisMask * 0.35 + outerWave) * smoothstep(1.0, 0.88, r) * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(tinted, alpha) * ColorModulator;
}
