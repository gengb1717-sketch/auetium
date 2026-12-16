#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(234.34, 435.345));
    p += dot(p, p + 34.23);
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

void main() {
    vec2 uv = texCoord0;

    // Статичная текстура выветренной древней кости + тёмный обсидиановый корень у основания (НЕ течёт как вихрь!)
    float grain  = vnoise(uv * vec2(10.0, 16.0)) * 0.55 + vnoise(uv * vec2(24.0, 32.0)) * 0.45;
    float flute  = 0.5 + 0.5 * sin(uv.x * 18.8495);
    float edgeX  = min(uv.x, 1.0 - uv.x);
    float rim    = smoothstep(0.11, 0.0, edgeX);

    float boneGrad = smoothstep(0.08, 0.72, uv.y);

    vec3 colRootBlack = vec3(0.04, 0.045, 0.065);
    vec3 colSlate     = vec3(0.24, 0.28, 0.35);
    vec3 colPaleBone  = vec3(0.76, 0.80, 0.86);
    vec3 colGhostTip  = vec3(0.94, 0.97, 1.00);

    vec3 rgb = mix(colRootBlack, colSlate, smoothstep(0.05, 0.45, boneGrad + grain * 0.18));
    rgb = mix(rgb, colPaleBone, smoothstep(0.35, 0.85, boneGrad + flute * 0.14));
    rgb = mix(rgb, colGhostTip, clamp(smoothstep(0.78, 1.0, uv.y) * 0.72 + rim * 0.45, 0.0, 0.92));

    vec3 shaded = rgb * mix(vec3(0.68, 0.72, 0.78), vertexColor.rgb * 1.15, 0.65);

    float alpha = clamp(0.96 * vertexColor.a, 0.0, 0.98);
    if (alpha < 0.01) discard;
    fragColor = vec4(shaded, alpha) * ColorModulator;
}
