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

    // 1. Идеально чёрная сингулярность (горизонт событий) внутри r < 0.58
    float voidMask = smoothstep(0.60, 0.50, r);

    // 2. Ослепительное фотонное кольцо Эйнштейна (эффект гравитационного линзирования) на r = 0.62
    float photonRing = exp(-pow((r - 0.62) * 14.0, 2.0));
    float swirl = 0.78 + 0.22 * sin(ang * 4.0 - t * 5.5 + r * 8.0);
    float outerLens = exp(-pow((r - 0.74) * 6.5, 2.0)) * 0.72 * swirl;

    // 3. Цвета: абсолютная бездна в центре -> ослепительно золотисто-белое кольцо -> фиолетовый ореол линзирования
    vec3 colVoid   = vec3(0.01, 0.00, 0.03);
    vec3 colPhoton = vec3(1.00, 0.91, 0.76);
    vec3 colLens   = vec3(0.66, 0.25, 1.00);

    vec3 rgb = colVoid * voidMask
             + colPhoton * photonRing * 1.45 * swirl
             + colLens * outerLens;

    float alpha = clamp(max(voidMask * 0.98, photonRing * 1.1 + outerLens), 0.0, 1.0)
                  * smoothstep(1.0, 0.92, r) * vertexColor.a;

    if (alpha < 0.01) discard;
    fragColor = vec4(rgb, alpha) * ColorModulator;
}
