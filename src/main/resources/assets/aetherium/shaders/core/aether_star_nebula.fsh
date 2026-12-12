#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 39.17);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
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
    float amp = 0.5;
    mat2 rot = mat2(0.8, 0.6, -0.6, 0.8);
    for (int i = 0; i < 4; i++) {
        v += amp * noise(p);
        p = rot * p * 2.05 + vec2(3.7, 2.3);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Плавное гауссово затухание по краям uv.x (чтобы НЕ было никаких резких «облачных» или полигональных границ!)
    float softEdge = smoothstep(0.0, 0.24, uv.x) * smoothstep(1.0, 0.72, uv.x);
    float centerBand = exp(-pow((uv.x - 0.42) * 2.3, 2.0));

    // Спиральные потоки галактических рукавов (эффект живой вращающейся туманности)
    float spiralPhase = uv.y * 6.283185 + uv.x * 5.2 - t * 1.35;
    float spiralArms = pow(0.5 + 0.5 * sin(spiralPhase * 2.0), 2.2);

    vec2 p1 = vec2(uv.x * 3.5 - t * 0.45, uv.y * 4.2 - t * 0.72);
    float w1 = fbm(p1);
    float gasA = fbm(p1 * 1.45 + vec2(w1 * 1.8, -t * 0.35));
    float gasB = fbm(p1 * 1.9 - vec2(w1 * 1.3, gasA * 1.2 + t * 0.28));
    float filament = pow(clamp(1.0 - abs(gasA * 2.0 - 1.0), 0.0, 1.0), 2.8);

    // Два слоя чётких мерцающих 4-лучевых звёздочек внутри спиральных рукавов!
    vec2 sUv = vec2(uv.x * 12.0, uv.y * 16.0 - t * 0.35);
    vec2 sId = floor(sUv);
    vec2 sLoc = fract(sUv) - 0.5;
    float sSeed = hash(sId + vec2(17.1, 9.7));
    float sMask = step(0.81, sSeed);
    float tw = 0.45 + 0.55 * sin(t * 7.2 + sSeed * 62.83);
    float crossStar = exp(-abs(sLoc.x) * 28.0) * exp(-abs(sLoc.y) * 7.5)
                    + exp(-abs(sLoc.y) * 28.0) * exp(-abs(sLoc.x) * 7.5);
    float starCore = exp(-dot(sLoc, sLoc) * 62.0);
    float stars = sMask * tw * clamp(crossStar * 0.95 + starCore * 1.35, 0.0, 1.7);

    // Богатая сияющая астрономическая палитра: сапфир -> ионизированный циан -> космическая роза -> звёздное золото -> белый!
    vec3 colSapphire = vec3(0.10, 0.24, 0.78);
    vec3 colCyan     = vec3(0.22, 0.88, 1.00);
    vec3 colRose     = vec3(0.96, 0.32, 0.82);
    vec3 colGold     = vec3(1.00, 0.86, 0.38);
    vec3 colWhite    = vec3(1.00, 0.99, 0.94);

    float intensity = clamp(gasA * 0.55 + spiralArms * 0.55 + filament * 0.65, 0.0, 1.6);
    vec3 rgb = mix(colSapphire, colCyan, smoothstep(0.20, 0.68, gasA + spiralArms * 0.35));
    rgb = mix(rgb, colRose, smoothstep(0.45, 0.86, gasB) * 0.65);
    rgb = mix(rgb, colGold, clamp(filament * 0.82 + centerBand * spiralArms * 0.55, 0.0, 0.92));
    rgb += mix(colGold, mix(colCyan, colWhite, 0.6), step(0.89, sSeed)) * stars * 1.45;
    rgb = mix(rgb, rgb * vertexColor.rgb * 1.25, 0.28);

    float alpha = clamp((intensity * 0.48 + centerBand * 0.28 + stars * 0.78) * softEdge * vertexColor.a, 0.0, 0.96);
    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
