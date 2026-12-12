#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 43.17);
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
        p = rot * p * 2.05 + vec2(3.7, 5.2);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    vec2 uv = texCoord0;

    // Небесные потоки звёздной плазмы и тонкие золотые нити созвездий
    vec2 flow = vec2(uv.x * 4.5 + t * 0.55, uv.y * 4.2 - t * 0.85);
    float w1 = fbm(flow);
    float nebula = fbm(flow * 1.4 + vec2(w1 * 1.8, -t * 0.45));
    float filament = pow(clamp(1.0 - abs(nebula * 2.0 - 1.0), 0.0, 1.0), 3.4);

    // Мерцающие 4-лучевые звёздочки внутри астрального поля
    vec2 sUv = uv * vec2(14.0, 14.0) + vec2(t * 0.16, -t * 0.28);
    vec2 sId = floor(sUv);
    vec2 sLoc = fract(sUv) - 0.5;
    float sSeed = hash(sId + vec2(13.1, 7.3));
    float sMask = step(0.83, sSeed);
    float tw = 0.45 + 0.55 * sin(t * 6.4 + sSeed * 62.83);
    float crossStar = exp(-abs(sLoc.x) * 26.0) * exp(-abs(sLoc.y) * 7.5)
                    + exp(-abs(sLoc.y) * 26.0) * exp(-abs(sLoc.x) * 7.5);
    float starCore = exp(-dot(sLoc, sLoc) * 60.0);
    float stars = sMask * tw * clamp(crossStar * 0.95 + starCore * 1.25, 0.0, 1.6);

    float edgeFade = smoothstep(0.0, 0.16, uv.x) * smoothstep(1.0, 0.84, uv.x);
    float pulse = 0.78 + 0.22 * sin(uv.y * 16.0 - t * 4.2 + w1 * 4.0);

    // Палитра Школы Звёзд: ночной сапфир -> небесный астрал -> сияющее звёздное золото -> алмазный белый
    vec3 colNight    = vec3(0.06, 0.12, 0.36);
    vec3 colSapphire = vec3(0.24, 0.62, 1.00);
    vec3 colStarGold = vec3(1.00, 0.84, 0.34);
    vec3 colWhite    = vec3(1.00, 0.98, 0.90);

    float energy = clamp(nebula * 0.85 + filament * 0.85 + stars * 0.65, 0.0, 1.6);
    vec3 rgb = mix(colNight, colSapphire, smoothstep(0.16, 0.56, energy));
    rgb = mix(rgb, colStarGold, smoothstep(0.52, 0.94, energy));
    rgb = mix(rgb, colWhite, smoothstep(0.92, 1.32, energy));
    rgb += mix(colStarGold, colWhite, step(0.91, sSeed)) * stars * 1.15;

    vec3 finalRgb = mix(rgb, rgb * vertexColor.rgb * 1.32, 0.42);
    float alpha = clamp((0.28 + nebula * 0.46 + filament * 0.42 + stars * 0.72) * pulse * (0.48 + 0.52 * edgeFade) * vertexColor.a, 0.0, 0.98);

    if (alpha < 0.01) discard;
    fragColor = vec4(finalRgb, alpha) * ColorModulator;
}
