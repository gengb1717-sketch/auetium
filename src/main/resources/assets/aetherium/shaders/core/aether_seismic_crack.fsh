#version 150

in vec2 texCoord0;
in vec4 vertexColor;

uniform vec4 ColorModulator;
uniform float GameTime;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.23);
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

void main() {
    float t = GameTime * 1200.0;
    vec2 p = texCoord0 * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float ang = atan(p.y, p.x);

    float jag1 = (noise(vec2(r * 9.0, ang * 2.0)) - 0.5) * 0.34;
    float jag2 = (noise(vec2(r * 16.0 + 4.2, ang * 4.0)) - 0.5) * 0.22;
    float rayA = abs(sin((ang + jag1) * 3.5));
    float rayB = abs(sin((ang * 6.0 + jag2 + 1.1)));

    float crackMain = smoothstep(0.11, 0.012, rayA) * smoothstep(1.0, 0.20, r);
    float crackSub  = smoothstep(0.08, 0.010, rayB) * smoothstep(0.92, 0.32, r) * smoothstep(0.15, 0.32, r);
    float ringWave  = smoothstep(0.07, 0.0, abs(r - 0.78 + jag1 * 0.14)) * 0.55;
    float centerCrater = exp(-r * r * 14.0) * 0.65;

    float crackMask = clamp(crackMain + crackSub * 0.72 + ringWave + centerCrater, 0.0, 1.2);
    float pulse = 0.78 + 0.22 * sin(t * 4.2 - r * 9.0);

    // Тёмный расколотый базальт по краям + тёплый янтарно-терракотовый жар внутри (не вырвиглазный!)
    vec3 colEdge   = vec3(0.14, 0.12, 0.11);
    vec3 colAmber  = vec3(0.84, 0.48, 0.16);
    vec3 colCore   = vec3(0.98, 0.78, 0.38);

    float edgeRim = smoothstep(0.24, 0.05, rayA) * smoothstep(1.0, 0.15, r);
    vec3 rgb = mix(colEdge, colAmber * vertexColor.rgb * 1.05, smoothstep(0.16, 0.68, crackMask));
    rgb = mix(rgb, colCore, smoothstep(0.68, 1.15, crackMask) * pulse);

    float outerFade = smoothstep(1.0, 0.80, r);
    float alpha = clamp((crackMask * 0.85 + edgeRim * 0.45) * outerFade * vertexColor.a, 0.0, 0.92);

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
