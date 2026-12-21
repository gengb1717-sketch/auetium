package com.aetherium.arcana.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Потоковый процедурный генератор 3D-геометрии для кастомных GLSL-шейдеров:
 * рунические круги, плазменные сферы, потоковые 3D-ленты, вихревые конусы,
 * огненные колонны, клинки-полумесяцы, ударные купола, лучи плазмы,
 * 3D гранёные ледяные кристаллы-глыбы и кристаллические копья.
 */
public final class VfxMeshBuilder {

    public static void beginAdditive(ShaderInstance shader) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
    }

    public static void beginTranslucent(ShaderInstance shader) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
    }

    public static void endAdditive() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    public static void drawMagicRing(PoseStack poseStack, Vec3 center, Vec3 normal, float radius,
                                     float rollRadians, float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 upRef = Math.abs(n.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(upRef).normalize();
        Vec3 forward = right.cross(n).normalize();

        float cos = (float) Math.cos(rollRadians);
        float sin = (float) Math.sin(rollRadians);
        Vec3 uAxis = right.scale(cos).add(forward.scale(sin)).scale(radius);
        Vec3 vAxis = forward.scale(cos).subtract(right.scale(sin)).scale(radius);

        Vec3 p0 = center.subtract(uAxis).subtract(vAxis);
        Vec3 p1 = center.add(uAxis).subtract(vAxis);
        Vec3 p2 = center.add(uAxis).add(vAxis);
        Vec3 p3 = center.subtract(uAxis).add(vAxis);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1f, 1f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0f, 1f).setColor(r, g, b, a);
        flush(bb);
    }

    public static void drawPlasmaSphere(PoseStack poseStack, Vec3 center, float radius,
                                        int stacks, int slices, float uvScroll,
                                        float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);

            float y0 = (float) Math.cos(phi0) * radius;
            float y1 = (float) Math.cos(phi1) * radius;
            float r0 = (float) Math.sin(phi0) * radius;
            float r1 = (float) Math.sin(phi1) * radius;

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                float x00 = (float) (center.x + Math.cos(th0) * r0);
                float z00 = (float) (center.z + Math.sin(th0) * r0);
                float x10 = (float) (center.x + Math.cos(th1) * r0);
                float z10 = (float) (center.z + Math.sin(th1) * r0);

                float x01 = (float) (center.x + Math.cos(th0) * r1);
                float z01 = (float) (center.z + Math.sin(th0) * r1);
                float x11 = (float) (center.x + Math.cos(th1) * r1);
                float z11 = (float) (center.z + Math.sin(th1) * r1);

                bb.addVertex(mat, x00, (float) center.y + y0, z00).setUv(u0, v0 + uvScroll).setColor(r, g, b, a);
                bb.addVertex(mat, x10, (float) center.y + y0, z10).setUv(u1, v0 + uvScroll).setColor(r, g, b, a);
                bb.addVertex(mat, x11, (float) center.y + y1, z11).setUv(u1, v1 + uvScroll).setColor(r, g, b, a);
                bb.addVertex(mat, x01, (float) center.y + y1, z01).setUv(u0, v1 + uvScroll).setColor(r, g, b, a);
            }
        }
        flush(bb);
    }

    /**
     * Скульптурный 3D гранёный кристалл льда (v0.17.0):
     * - Двухслойный объём: плотное тёмно-сапфировое внутреннее ядро + внешняя асимметричная хрустальная оболочка
     * - Природный неравномерный профиль граней + скошенная вершина (больше никаких «пластиковых конусов»!)
     * - Резкий светотеневой контраст граней (0.44..1.05) для кристальной чёткости
     */
    public static void drawCrystalPrism(PoseStack poseStack, Vec3 base, float radiusBottom, float radiusMid,
                                        float height, int sides, float yawRad, float tiltX, float tiltZ,
                                        float r, float g, float b, float a) {
        if (height <= 0.02f || a <= 0.01f) return;
        int n = Math.max(5, sides);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        appendFacetedCrystal(bb, mat, base, radiusBottom * 0.48f, radiusMid * 0.44f, height * 0.78f,
                n, yawRad + 0.35f, tiltX, tiltZ,
                r * 0.36f, g * 0.68f, Math.min(1f, b * 0.95f), a * 0.55f, true);

        appendFacetedCrystal(bb, mat, base, radiusBottom, radiusMid, height,
                n, yawRad, tiltX, tiltZ, r, g, b, a, false);

        flush(bb);
    }

    private static void appendFacetedCrystal(BufferBuilder bb, Matrix4f mat, Vec3 base,
                                             float radiusBottom, float radiusMid, float height,
                                             int sides, float yawRad, float tiltX, float tiltZ,
                                             float r, float g, float b, float a, boolean isCore) {
        float apexSkewX = (float) Math.cos(yawRad * 1.7f) * radiusMid * 0.22f;
        float apexSkewZ = (float) Math.sin(yawRad * 1.7f) * radiusMid * 0.22f;
        Vec3 apex = base.add(tiltX * height + apexSkewX, height, tiltZ * height + apexSkewZ);

        float lightX = 0.62f;
        float lightZ = 0.78f;

        for (int i = 0; i < sides; i++) {
            float a0 = yawRad + (float) (2.0 * Math.PI * i / sides);
            float a1 = yawRad + (float) (2.0 * Math.PI * (i + 1) / sides);
            float midAng = (a0 + a1) * 0.5f;

            float asym0 = 0.84f + 0.28f * (float) Math.sin(i * 2.35 + yawRad * 1.3);
            float asym1 = 0.84f + 0.28f * (float) Math.sin(((i + 1) % sides) * 2.35 + yawRad * 1.3);
            float shoulder0 = height * (0.58f + 0.14f * (float) Math.cos(i * 1.9 + yawRad));
            float shoulder1 = height * (0.58f + 0.14f * (float) Math.cos(((i + 1) % sides) * 1.9 + yawRad));

            float nDotL = (float) (Math.cos(midAng) * lightX + Math.sin(midAng) * lightZ);
            float facetShade = isCore
                    ? (0.72f + 0.22f * (0.5f + 0.5f * nDotL))
                    : (0.70f + 0.36f * (0.5f + 0.5f * nDotL));
            if (!isCore && (i % 2 == 0)) facetShade = Math.min(1.08f, facetShade * 1.09f);

            float fr = Math.min(1f, r * facetShade);
            float fg = Math.min(1f, g * facetShade);
            float fb = Math.min(1f, b * Math.max(0.68f, facetShade));

            float rB0 = radiusBottom * asym0;
            float rB1 = radiusBottom * asym1;
            float rM0 = radiusMid * asym0;
            float rM1 = radiusMid * asym1;

            Vec3 b0 = base.add(Math.cos(a0) * rB0, 0, Math.sin(a0) * rB0);
            Vec3 b1 = base.add(Math.cos(a1) * rB1, 0, Math.sin(a1) * rB1);
            Vec3 m0 = base.add(tiltX * shoulder0 + Math.cos(a0) * rM0, shoulder0, tiltZ * shoulder0 + Math.sin(a0) * rM0);
            Vec3 m1 = base.add(tiltX * shoulder1 + Math.cos(a1) * rM1, shoulder1, tiltZ * shoulder1 + Math.sin(a1) * rM1);

            float baseShade = isCore ? 0.72f : 0.62f;
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(fr * baseShade, fg * baseShade, fb * 0.85f, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(fr * baseShade, fg * baseShade, fb * 0.85f, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.66f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.66f).setColor(fr, fg, fb, a);

            float tipR = isCore ? fr : Math.min(1f, fr * 0.45f + 0.58f);
            float tipG = isCore ? fg : Math.min(1f, fg * 0.45f + 0.62f);
            float tipB = isCore ? fb : 1.0f;
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.66f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.66f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(tipR, tipG, tipB, a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(tipR, tipG, tipB, a);
        }
    }

    /**
     * Природный асимметричный кластер из главного массивного кристалла + 2..5 побочных кристаллов
     * разной высоты, толщины и наклона (18°..38°).
     */
    public static void drawIceCluster(PoseStack poseStack, Vec3 base, float scale, float heightScale,
                                      float yawRad, float leanX, float leanZ, int subCount,
                                      float r, float g, float b, float a) {
        if (scale <= 0.02f || heightScale <= 0.02f || a <= 0.01f) return;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float mainH = 2.65f * heightScale;
        float mainRB = 0.56f * scale;
        float mainRM = 0.44f * scale;
        appendFacetedCrystal(bb, mat, base, mainRB * 0.48f, mainRM * 0.44f, mainH * 0.78f,
                6, yawRad + 0.35f, leanX, leanZ, r * 0.36f, g * 0.68f, Math.min(1f, b * 0.95f), a * 0.55f, true);
        appendFacetedCrystal(bb, mat, base, mainRB, mainRM, mainH,
                6, yawRad, leanX, leanZ, r, g, b, a, false);

        int subs = Math.max(2, Math.min(5, subCount));
        for (int i = 0; i < subs; i++) {
            float ang = yawRad + 0.45f + (float) (i * (Math.PI * 2.0 / subs)) + (i % 2 == 0 ? 0.24f : -0.18f);
            float hFrac = 0.36f + 0.24f * ((i * 3 + 1) % 4) / 3.0f;
            float rFrac = 0.44f + 0.16f * ((i + 1) % 3) / 2.0f;
            float spread = 0.34f * scale;
            float subTilt = 0.28f + 0.18f * (i % 3);

            Vec3 subBase = base.add(Math.cos(ang) * spread, -0.04, Math.sin(ang) * spread);
            float sx = leanX * 0.55f + (float) Math.cos(ang) * subTilt;
            float sz = leanZ * 0.55f + (float) Math.sin(ang) * subTilt;
            float sh = mainH * hFrac;
            float srb = mainRB * rFrac;
            float srm = mainRM * rFrac * 0.88f;

            appendFacetedCrystal(bb, mat, subBase, srb * 0.46f, srm * 0.42f, sh * 0.76f,
                    5, ang + 0.4f, sx, sz, r * 0.36f, g * 0.68f, Math.min(1f, b * 0.95f), a * 0.52f, true);
            appendFacetedCrystal(bb, mat, subBase, srb, srm, sh,
                    5, ang, sx, sz, Math.min(1f, r + 0.12f), Math.min(1f, g + 0.04f), b, a * 0.95f, false);
        }

        flush(bb);
    }

    /**
     * Парящая 3D-шестигранная хрустальная плита с толстым скошенным бортом и кристальным килем снизу.
     */
    public static void drawHexIceTile(PoseStack poseStack, Vec3 center, float radius, float thickness,
                                      float yawRad, float icicleLen, float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        int sides = 6;
        float topY = (float) center.y;
        float botY = topY - thickness;
        float rBot = radius * 0.82f;

        for (int i = 0; i < sides; i++) {
            float a0 = yawRad + (float) (2.0 * Math.PI * i / sides);
            float a1 = yawRad + (float) (2.0 * Math.PI * (i + 1) / sides);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            float t0x = (float) center.x + c0 * radius, t0z = (float) center.z + s0 * radius;
            float t1x = (float) center.x + c1 * radius, t1z = (float) center.z + s1 * radius;
            float b0x = (float) center.x + c0 * rBot,   b0z = (float) center.z + s0 * rBot;
            float b1x = (float) center.x + c1 * rBot,   b1z = (float) center.z + s1 * rBot;

            float topShade = 0.88f + 0.12f * (i % 2);
            bb.addVertex(mat, (float) center.x, topY, (float) center.z).setUv(0.5f, 0.5f).setColor(Math.min(1f, r * 1.15f), Math.min(1f, g * 1.05f), 1.0f, a);
            bb.addVertex(mat, t0x, topY, t0z).setUv(0f, 1f).setColor(r * topShade, g * topShade, b, a);
            bb.addVertex(mat, t1x, topY, t1z).setUv(1f, 1f).setColor(r * topShade, g * topShade, b, a);
            bb.addVertex(mat, (float) center.x, topY, (float) center.z).setUv(0.5f, 0.5f).setColor(Math.min(1f, r * 1.15f), Math.min(1f, g * 1.05f), 1.0f, a);

            float sideShade = 0.52f + 0.42f * (0.5f + 0.5f * (c0 * 0.65f + s0 * 0.75f));
            bb.addVertex(mat, b0x, botY, b0z).setUv(0f, 0f).setColor(r * sideShade * 0.55f, g * sideShade * 0.72f, b * 0.90f, a);
            bb.addVertex(mat, b1x, botY, b1z).setUv(1f, 0f).setColor(r * sideShade * 0.55f, g * sideShade * 0.72f, b * 0.90f, a);
            bb.addVertex(mat, t1x, topY, t1z).setUv(1f, 1f).setColor(r * sideShade, g * sideShade, b, a);
            bb.addVertex(mat, t0x, topY, t0z).setUv(0f, 1f).setColor(r * sideShade, g * sideShade, b, a);

            if (icicleLen > 0.05f) {
                float tipY = botY - icicleLen;
                bb.addVertex(mat, b0x, botY, b0z).setUv(0f, 0.35f).setColor(r * 0.40f, g * 0.62f, b * 0.92f, a * 0.92f);
                bb.addVertex(mat, b1x, botY, b1z).setUv(1f, 0.35f).setColor(r * 0.40f, g * 0.62f, b * 0.92f, a * 0.92f);
                bb.addVertex(mat, (float) center.x, tipY, (float) center.z).setUv(0.5f, 1.0f).setColor(0.82f, 0.97f, 1.0f, a);
                bb.addVertex(mat, (float) center.x, tipY, (float) center.z).setUv(0.5f, 1.0f).setColor(0.82f, 0.97f, 1.0f, a);
            }
        }
        flush(bb);
    }

    /**
     * Скульптурная гигантская 3D-Ледяная Секира / Алебарда для размаха «Хрустальной Секиры» на 180°.
     */
    public static void drawFrostHalberd(PoseStack poseStack, Vec3 pivot, Vec3 handleDir, Vec3 bladeSideDir,
                                        float length, float bladeScale, float r, float g, float b, float a) {
        Vec3 fwd = handleDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : handleDir.normalize();
        Vec3 side = bladeSideDir.lengthSqr() < 1e-6 ? fwd.cross(new Vec3(0, 1, 0)).normalize() : bladeSideDir.normalize();
        Vec3 up = side.cross(fwd).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 shaftStart = pivot.add(fwd.scale(0.35));
        Vec3 shaftEnd = pivot.add(fwd.scale(length));
        float shR = 0.085f * bladeScale;
        Vec3[] dirs = {side, up, side.scale(-1), up.scale(-1)};
        for (int i = 0; i < 4; i++) {
            Vec3 d0 = dirs[i].scale(shR);
            Vec3 d1 = dirs[(i + 1) % 4].scale(shR);
            float sh = (i % 2 == 0) ? 0.58f : 0.92f;
            Vec3 s0 = shaftStart.add(d0), s1 = shaftStart.add(d1);
            Vec3 e0 = shaftEnd.add(d0),   e1 = shaftEnd.add(d1);
            bb.addVertex(mat, (float) s0.x, (float) s0.y, (float) s0.z).setUv(0f, 0f).setColor(r * sh * 0.5f, g * sh * 0.7f, b, a);
            bb.addVertex(mat, (float) s1.x, (float) s1.y, (float) s1.z).setUv(1f, 0f).setColor(r * sh * 0.5f, g * sh * 0.7f, b, a);
            bb.addVertex(mat, (float) e1.x, (float) e1.y, (float) e1.z).setUv(1f, 1f).setColor(r * sh, g * sh, b, a);
            bb.addVertex(mat, (float) e0.x, (float) e0.y, (float) e0.z).setUv(0f, 1f).setColor(r * sh, g * sh, b, a);
        }

        Vec3 spearTip = shaftEnd.add(fwd.scale(1.15f * bladeScale));
        for (int i = 0; i < 4; i++) {
            Vec3 d0 = dirs[i].scale(shR * 1.65f);
            Vec3 d1 = dirs[(i + 1) % 4].scale(shR * 1.65f);
            Vec3 c0 = shaftEnd.add(d0), c1 = shaftEnd.add(d1);
            float sh = (i % 2 == 0) ? 0.65f : 1.0f;
            bb.addVertex(mat, (float) c0.x, (float) c0.y, (float) c0.z).setUv(0f, 0.3f).setColor(r * sh, g * sh, b, a);
            bb.addVertex(mat, (float) c1.x, (float) c1.y, (float) c1.z).setUv(1f, 0.3f).setColor(r * sh, g * sh, b, a);
            bb.addVertex(mat, (float) spearTip.x, (float) spearTip.y, (float) spearTip.z).setUv(0.5f, 1f).setColor(1f, 1f, 1f, a);
            bb.addVertex(mat, (float) spearTip.x, (float) spearTip.y, (float) spearTip.z).setUv(0.5f, 1f).setColor(1f, 1f, 1f, a);
        }

        Vec3 bladeAnchor = pivot.add(fwd.scale(length - 0.55f * bladeScale));
        int segs = 7;
        float bladeThick = 0.14f * bladeScale;
        for (int i = 0; i < segs; i++) {
            float u0 = (float) i / segs;
            float u1 = (float) (i + 1) / segs;
            float ang0 = (u0 - 0.5f) * 2.1f;
            float ang1 = (u1 - 0.5f) * 2.1f;

            float reach0 = (0.75f + 0.92f * (float) Math.sin(u0 * Math.PI)) * bladeScale;
            float reach1 = (0.75f + 0.92f * (float) Math.sin(u1 * Math.PI)) * bladeScale;
            float fwd0 = (float) Math.sin(ang0) * 1.15f * bladeScale;
            float fwd1 = (float) Math.sin(ang1) * 1.15f * bladeScale;

            Vec3 spine0 = bladeAnchor.add(fwd.scale(fwd0 * 0.55)).add(side.scale(0.18 * bladeScale));
            Vec3 spine1 = bladeAnchor.add(fwd.scale(fwd1 * 0.55)).add(side.scale(0.18 * bladeScale));
            Vec3 edge0  = bladeAnchor.add(fwd.scale(fwd0)).add(side.scale(reach0));
            Vec3 edge1  = bladeAnchor.add(fwd.scale(fwd1)).add(side.scale(reach1));

            Vec3 sp0Top = spine0.add(up.scale(bladeThick));
            Vec3 sp1Top = spine1.add(up.scale(bladeThick));
            Vec3 sp0Bot = spine0.subtract(up.scale(bladeThick));
            Vec3 sp1Bot = spine1.subtract(up.scale(bladeThick));

            bb.addVertex(mat, (float) sp0Top.x, (float) sp0Top.y, (float) sp0Top.z).setUv(0f, u0).setColor(r * 0.42f, g * 0.72f, b, a);
            bb.addVertex(mat, (float) edge0.x,  (float) edge0.y,  (float) edge0.z).setUv(1f, u0).setColor(0.92f, 0.99f, 1.0f, a);
            bb.addVertex(mat, (float) edge1.x,  (float) edge1.y,  (float) edge1.z).setUv(1f, u1).setColor(0.92f, 0.99f, 1.0f, a);
            bb.addVertex(mat, (float) sp1Top.x, (float) sp1Top.y, (float) sp1Top.z).setUv(0f, u1).setColor(r * 0.42f, g * 0.72f, b, a);

            bb.addVertex(mat, (float) sp0Bot.x, (float) sp0Bot.y, (float) sp0Bot.z).setUv(0f, u0).setColor(r * 0.25f, g * 0.50f, b * 0.92f, a);
            bb.addVertex(mat, (float) sp1Bot.x, (float) sp1Bot.y, (float) sp1Bot.z).setUv(0f, u1).setColor(r * 0.25f, g * 0.50f, b * 0.92f, a);
            bb.addVertex(mat, (float) edge1.x,  (float) edge1.y,  (float) edge1.z).setUv(1f, u1).setColor(0.86f, 0.98f, 1.0f, a);
            bb.addVertex(mat, (float) edge0.x,  (float) edge0.y,  (float) edge0.z).setUv(1f, u0).setColor(0.86f, 0.98f, 1.0f, a);
        }

        Vec3 backTip = bladeAnchor.subtract(side.scale(0.85f * bladeScale)).add(fwd.scale(0.18f * bladeScale));
        Vec3 bTop = bladeAnchor.add(up.scale(bladeThick));
        Vec3 bBot = bladeAnchor.subtract(up.scale(bladeThick));
        Vec3 bFwd = bladeAnchor.add(fwd.scale(0.24f * bladeScale));
        Vec3 bBack = bladeAnchor.subtract(fwd.scale(0.24f * bladeScale));
        Vec3[] bRing = {bTop, bFwd, bBot, bBack};
        for (int i = 0; i < 4; i++) {
            Vec3 p0 = bRing[i], p1 = bRing[(i + 1) % 4];
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.2f).setColor(r * 0.55f, g * 0.80f, b, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.2f).setColor(r * 0.55f, g * 0.80f, b, a);
            bb.addVertex(mat, (float) backTip.x, (float) backTip.y, (float) backTip.z).setUv(0.5f, 1f).setColor(1f, 1f, 1f, a);
            bb.addVertex(mat, (float) backTip.x, (float) backTip.y, (float) backTip.z).setUv(0.5f, 1f).setColor(1f, 1f, 1f, a);
        }

        flush(bb);
    }

    /**
     * Массивная гранёная 3D ледяная глыба-тюрьма для «Ледяного Боулинга».
     */
    public static void drawIceBoulderPrison(PoseStack poseStack, Vec3 center, float radius,
                                            float rotY, float rotX, float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float cosY = (float) Math.cos(rotY), sinY = (float) Math.sin(rotY);
        float cosX = (float) Math.cos(rotX), sinX = (float) Math.sin(rotX);

        int sides = 6;
        for (int layer = 0; layer < 2; layer++) {
            boolean isCore = (layer == 0);
            float rad = isCore ? radius * 0.62f : radius;
            float h = rad * 1.18f;
            float lr = isCore ? r * 0.22f : r;
            float lg = isCore ? g * 0.45f : g;
            float lb = isCore ? Math.min(1f, b * 0.88f) : b;
            float la = isCore ? Math.min(1f, a * 0.96f) : a * 0.86f;

            Vec3 top = center.add(rotateVec(new Vec3(0, h, 0), cosY, sinY, cosX, sinX));
            Vec3 bot = center.add(rotateVec(new Vec3(0, -h, 0), cosY, sinY, cosX, sinX));

            for (int i = 0; i < sides; i++) {
                double a0 = (2.0 * Math.PI * i) / sides + (isCore ? 0.4 : 0.0);
                double a1 = (2.0 * Math.PI * (i + 1)) / sides + (isCore ? 0.4 : 0.0);
                float asym0 = 0.86f + 0.26f * (float) Math.sin(i * 2.1);
                float asym1 = 0.86f + 0.26f * (float) Math.sin(((i + 1) % sides) * 2.1);

                Vec3 m0 = center.add(rotateVec(new Vec3(Math.cos(a0) * rad * asym0, 0.14 * rad * ((i % 2 == 0) ? 1 : -1), Math.sin(a0) * rad * asym0), cosY, sinY, cosX, sinX));
                Vec3 m1 = center.add(rotateVec(new Vec3(Math.cos(a1) * rad * asym1, 0.14 * rad * (((i + 1) % 2 == 0) ? 1 : -1), Math.sin(a1) * rad * asym1), cosY, sinY, cosX, sinX));

                float sh = isCore ? 0.72f : (0.52f + 0.48f * ((i % 2 == 0) ? 1.0f : 0.35f));
                bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.5f).setColor(lr * sh, lg * sh, lb, la);
                bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.5f).setColor(lr * sh, lg * sh, lb, la);
                bb.addVertex(mat, (float) top.x, (float) top.y, (float) top.z).setUv(0.5f, 1.0f).setColor(isCore ? lr : 0.94f, isCore ? lg : 0.99f, 1f, la);
                bb.addVertex(mat, (float) top.x, (float) top.y, (float) top.z).setUv(0.5f, 1.0f).setColor(isCore ? lr : 0.94f, isCore ? lg : 0.99f, 1f, la);

                bb.addVertex(mat, (float) bot.x, (float) bot.y, (float) bot.z).setUv(0.5f, 0.0f).setColor(lr * 0.45f, lg * 0.62f, lb, la);
                bb.addVertex(mat, (float) bot.x, (float) bot.y, (float) bot.z).setUv(0.5f, 0.0f).setColor(lr * 0.45f, lg * 0.62f, lb, la);
                bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.5f).setColor(lr * sh * 0.85f, lg * sh * 0.85f, lb, la);
                bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.5f).setColor(lr * sh * 0.85f, lg * sh * 0.85f, lb, la);
            }
        }
        flush(bb);
    }

    /**
     * Колоссальный 3D-Хрустальный Клинок для финала ульты «Абсолютный Ноль».
     */
    public static void drawGiantIceBlade(PoseStack poseStack, Vec3 tipPos, float totalHeight, float yawRad,
                                         float r, float g, float b, float a) {
        if (totalHeight <= 0.1f || a <= 0.01f) return;
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));

        float bladeLen = totalHeight * 0.74f;
        float guardY = bladeLen;
        float halfW = totalHeight * 0.095f;
        float halfThick = totalHeight * 0.042f;

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int layer = 0; layer < 2; layer++) {
            boolean isCore = (layer == 0);
            float lw = isCore ? halfW * 0.52f : halfW;
            float lt = isCore ? halfThick * 0.56f : halfThick;
            float yTip = isCore ? totalHeight * 0.06f : 0.0f;
            float yMid = bladeLen * 0.24f;

            float lr = isCore ? r * 0.36f : r;
            float lg = isCore ? g * 0.70f : g;
            float lb = isCore ? Math.min(1f, b * 0.96f) : b;
            float la = isCore ? a * 0.58f : a * 0.86f;

            Vec3 pTip = tipPos.add(0, yTip, 0);
            Vec3[] ringMid = {
                    tipPos.add(right.scale(lw * 0.86)).add(0, yMid, 0),
                    tipPos.add(fwd.scale(lt)).add(0, yMid, 0),
                    tipPos.add(right.scale(-lw * 0.86)).add(0, yMid, 0),
                    tipPos.add(fwd.scale(-lt)).add(0, yMid, 0)
            };
            Vec3[] ringTop = {
                    tipPos.add(right.scale(lw)).add(0, guardY, 0),
                    tipPos.add(fwd.scale(lt * 1.15)).add(0, guardY, 0),
                    tipPos.add(right.scale(-lw)).add(0, guardY, 0),
                    tipPos.add(fwd.scale(-lt * 1.15)).add(0, guardY, 0)
            };

            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                float sh = isCore ? 0.72f : ((i == 0 || i == 1) ? 1.02f : 0.52f);
                bb.addVertex(mat, (float) ringMid[i].x, (float) ringMid[i].y, (float) ringMid[i].z).setUv(0f, 0.25f).setColor(lr * sh, lg * sh, lb, la);
                bb.addVertex(mat, (float) ringMid[j].x, (float) ringMid[j].y, (float) ringMid[j].z).setUv(1f, 0.25f).setColor(lr * sh, lg * sh, lb, la);
                bb.addVertex(mat, (float) ringTop[j].x, (float) ringTop[j].y, (float) ringTop[j].z).setUv(1f, 0.95f).setColor(lr * sh * 0.88f, lg * sh * 0.92f, lb, la);
                bb.addVertex(mat, (float) ringTop[i].x, (float) ringTop[i].y, (float) ringTop[i].z).setUv(0f, 0.95f).setColor(lr * sh * 0.88f, lg * sh * 0.92f, lb, la);

                bb.addVertex(mat, (float) pTip.x, (float) pTip.y, (float) pTip.z).setUv(0.5f, 1.0f).setColor(isCore ? lr : 1f, isCore ? lg : 1f, 1f, la);
                bb.addVertex(mat, (float) pTip.x, (float) pTip.y, (float) pTip.z).setUv(0.5f, 1.0f).setColor(isCore ? lr : 1f, isCore ? lg : 1f, 1f, la);
                bb.addVertex(mat, (float) ringMid[j].x, (float) ringMid[j].y, (float) ringMid[j].z).setUv(1f, 0.25f).setColor(lr * sh, lg * sh, lb, la);
                bb.addVertex(mat, (float) ringMid[i].x, (float) ringMid[i].y, (float) ringMid[i].z).setUv(0f, 0.25f).setColor(lr * sh, lg * sh, lb, la);
            }
        }

        Vec3 guardCenter = tipPos.add(0, guardY, 0);
        float wingSpan = totalHeight * 0.28f;
        float wingH = totalHeight * 0.06f;
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 wTip = guardCenter.add(right.scale(sgn * wingSpan)).add(0, totalHeight * 0.055f, 0);
            Vec3 gTop = guardCenter.add(0, wingH, 0);
            Vec3 gBot = guardCenter.add(0, -wingH * 0.85, 0);
            Vec3 gF = guardCenter.add(fwd.scale(halfThick * 1.45));
            Vec3 gB = guardCenter.add(fwd.scale(-halfThick * 1.45));
            Vec3[] gr = {gTop, gF, gBot, gB};
            for (int i = 0; i < 4; i++) {
                Vec3 p0 = gr[i], p1 = gr[(i + 1) % 4];
                float sh = (i % 2 == 0) ? 0.98f : 0.56f;
                bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.2f).setColor(r * sh, g * sh, b, a);
                bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.2f).setColor(r * sh, g * sh, b, a);
                bb.addVertex(mat, (float) wTip.x, (float) wTip.y, (float) wTip.z).setUv(0.5f, 1.0f).setColor(0.95f, 0.99f, 1f, a);
                bb.addVertex(mat, (float) wTip.x, (float) wTip.y, (float) wTip.z).setUv(0.5f, 1.0f).setColor(0.95f, 0.99f, 1f, a);
            }
        }

        float hiltTopY = totalHeight * 0.93f;
        float hiltR = totalHeight * 0.028f;
        Vec3[] hAxes = {right, fwd, right.scale(-1), fwd.scale(-1)};
        for (int i = 0; i < 4; i++) {
            Vec3 d0 = hAxes[i].scale(hiltR), d1 = hAxes[(i + 1) % 4].scale(hiltR);
            Vec3 b0 = guardCenter.add(d0), b1 = guardCenter.add(d1);
            Vec3 t0 = tipPos.add(0, hiltTopY, 0).add(d0), t1 = tipPos.add(0, hiltTopY, 0).add(d1);
            float sh = (i % 2 == 0) ? 0.52f : 0.86f;
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(r * sh * 0.45f, g * sh * 0.65f, b, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(r * sh * 0.45f, g * sh * 0.65f, b, a);
            bb.addVertex(mat, (float) t1.x, (float) t1.y, (float) t1.z).setUv(1f, 1f).setColor(r * sh, g * sh, b, a);
            bb.addVertex(mat, (float) t0.x, (float) t0.y, (float) t0.z).setUv(0f, 1f).setColor(r * sh, g * sh, b, a);
        }
        appendFacetedCrystal(bb, mat, tipPos.add(0, hiltTopY - 0.1f, 0),
                hiltR * 2.2f, hiltR * 2.4f, totalHeight * 0.10f, 6, yawRad, 0, 0, 0.82f, 0.98f, 1.0f, a, false);

        flush(bb);
    }

    /**
     * Вытянутое гранёное 3D ледяное копьё с контрастными фасетками.
     */
    public static void drawIceLance(PoseStack poseStack, Vec3 center, Vec3 dir, float length, float radius,
                                    float rollRad, float r, float g, float b, float a) {
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = fwd.cross(ref).normalize();
        Vec3 vAxis = fwd.cross(uAxis).normalize();

        Vec3 tip = center.add(fwd.scale(length * 0.68));
        Vec3 tail = center.subtract(fwd.scale(length * 0.44));
        Vec3 collar = center.add(fwd.scale(length * 0.14));

        int sides = 5;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < sides; i++) {
            double a0 = rollRad + (2.0 * Math.PI * i) / sides;
            double a1 = rollRad + (2.0 * Math.PI * (i + 1)) / sides;
            float sh = (i % 2 == 0) ? 1.04f : 0.48f;
            float fr = Math.min(1f, r * sh), fg = Math.min(1f, g * sh), fb = Math.min(1f, b * Math.max(0.72f, sh));

            Vec3 p0 = collar.add(uAxis.scale(Math.cos(a0) * radius)).add(vAxis.scale(Math.sin(a0) * radius));
            Vec3 p1 = collar.add(uAxis.scale(Math.cos(a1) * radius)).add(vAxis.scale(Math.sin(a1) * radius));

            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.38f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.38f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 1.0f).setColor(1f, 1f, 1f, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 1.0f).setColor(1f, 1f, 1f, a);

            bb.addVertex(mat, (float) tail.x, (float) tail.y, (float) tail.z).setUv(0.5f, 0.0f).setColor(fr * 0.35f, fg * 0.58f, fb, a * 0.78f);
            bb.addVertex(mat, (float) tail.x, (float) tail.y, (float) tail.z).setUv(0.5f, 0.0f).setColor(fr * 0.35f, fg * 0.58f, fb, a * 0.78f);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.38f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.38f).setColor(fr, fg, fb, a);
        }
        flush(bb);
    }

    public static void drawShockwaveDome(PoseStack poseStack, Vec3 center, float radius, float heightScale,
                                         float uvScroll, float r, float g, float b, float a) {
        int stacks = 10;
        int slices = 24;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * 0.5 * v0);
            float phi1 = (float) (Math.PI * 0.5 * v1);

            float y0 = (float) Math.cos(phi0) * radius * heightScale;
            float y1 = (float) Math.cos(phi1) * radius * heightScale;
            float r0 = (float) Math.sin(phi0) * radius;
            float r1 = (float) Math.sin(phi1) * radius;

            float a0 = a * (0.35f + 0.65f * v0);
            float a1 = a * (0.35f + 0.65f * v1);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                bb.addVertex(mat, (float) (center.x + Math.cos(th0) * r0), (float) center.y + y0, (float) (center.z + Math.sin(th0) * r0))
                        .setUv(u0, v0 + uvScroll).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) (center.x + Math.cos(th1) * r0), (float) center.y + y0, (float) (center.z + Math.sin(th1) * r0))
                        .setUv(u1, v0 + uvScroll).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) (center.x + Math.cos(th1) * r1), (float) center.y + y1, (float) (center.z + Math.sin(th1) * r1))
                        .setUv(u1, v1 + uvScroll).setColor(r, g, b, a1);
                bb.addVertex(mat, (float) (center.x + Math.cos(th0) * r1), (float) center.y + y1, (float) (center.z + Math.sin(th0) * r1))
                        .setUv(u0, v1 + uvScroll).setColor(r, g, b, a1);
            }
        }
        flush(bb);
    }

    public static void drawRibbon(PoseStack poseStack, List<Vec3> points, Vec3 camPos,
                                  float maxHalfWidth, float r, float g, float b, float alpha) {
        if (points.size() < 2) return;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        int count = points.size();
        Vec3 prevL = null;
        Vec3 prevR = null;
        float prevV = 0f;
        float prevA = 0f;

        for (int i = 0; i < count; i++) {
            float t = (float) i / (count - 1);
            Vec3 p = points.get(i);
            Vec3 tangent;
            if (i == 0) {
                tangent = points.get(1).subtract(p);
            } else if (i == count - 1) {
                tangent = p.subtract(points.get(i - 1));
            } else {
                tangent = points.get(i + 1).subtract(points.get(i - 1));
            }
            if (tangent.lengthSqr() < 1e-8) tangent = new Vec3(0, 1, 0);
            else tangent = tangent.normalize();

            Vec3 toCam = camPos.subtract(p);
            if (toCam.lengthSqr() < 1e-8) toCam = new Vec3(0, 0, 1);
            Vec3 side = tangent.cross(toCam);
            if (side.lengthSqr() < 1e-8) side = new Vec3(1, 0, 0);
            else side = side.normalize();

            float profile = (float) Math.sin(Math.pow(t, 0.7) * Math.PI);
            float halfW = maxHalfWidth * Math.max(0.06f, profile);
            float segAlpha = alpha * (float) Math.pow(t, 0.85);

            Vec3 left = p.add(side.scale(halfW));
            Vec3 right = p.subtract(side.scale(halfW));

            if (prevL != null) {
                bb.addVertex(mat, (float) prevL.x, (float) prevL.y, (float) prevL.z).setUv(0f, prevV).setColor(r, g, b, prevA);
                bb.addVertex(mat, (float) prevR.x, (float) prevR.y, (float) prevR.z).setUv(1f, prevV).setColor(r, g, b, prevA);
                bb.addVertex(mat, (float) right.x, (float) right.y, (float) right.z).setUv(1f, t).setColor(r, g, b, segAlpha);
                bb.addVertex(mat, (float) left.x, (float) left.y, (float) left.z).setUv(0f, t).setColor(r, g, b, segAlpha);
            }

            prevL = left;
            prevR = right;
            prevV = t;
            prevA = segAlpha;
        }
        flush(bb);
    }

    public static void drawCrescentBlade(PoseStack poseStack, Vec3 tipPos, Vec3 forward, float span,
                                         float thickness, float r, float g, float b, float alpha) {
        Vec3 fwd = forward.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();

        int segs = 12;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 prevOuter = null;
        Vec3 prevInner = null;
        float prevU = 0f;
        float prevA = 0f;

        for (int i = 0; i <= segs; i++) {
            float u = (float) i / segs;
            float ang = (u - 0.5f) * 2.15f;
            float edgeFade = (float) Math.sin(u * Math.PI);

            double xOff = Math.sin(ang) * span;
            double fwdOff = (Math.cos(ang) - 1.0) * span * 0.72;
            Vec3 outer = tipPos.add(right.scale(xOff)).add(fwd.scale(fwdOff));
            Vec3 inner = outer.subtract(fwd.scale(thickness * (0.3f + 0.7f * edgeFade)));
            float a = alpha * edgeFade;

            if (prevOuter != null) {
                bb.addVertex(mat, (float) prevInner.x, (float) prevInner.y, (float) prevInner.z).setUv(0.05f, prevU).setColor(r, g, b, prevA * 0.4f);
                bb.addVertex(mat, (float) prevOuter.x, (float) prevOuter.y, (float) prevOuter.z).setUv(0.95f, prevU).setColor(r, g, b, prevA);
                bb.addVertex(mat, (float) outer.x, (float) outer.y, (float) outer.z).setUv(0.95f, u).setColor(r, g, b, a);
                bb.addVertex(mat, (float) inner.x, (float) inner.y, (float) inner.z).setUv(0.05f, u).setColor(r, g, b, a * 0.4f);
            }
            prevOuter = outer;
            prevInner = inner;
            prevU = u;
            prevA = a;
        }
        flush(bb);
    }

    public static void drawVortexFunnel(PoseStack poseStack, Vec3 base, float height,
                                        float bottomRadius, float topRadius, float timeSec,
                                        float r, float g, float b, float alpha) {
        int rings = 18;
        int segments = 24;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < rings; i++) {
            float v0 = (float) i / rings;
            float v1 = (float) (i + 1) / rings;

            float y0 = v0 * height;
            float y1 = v1 * height;
            float rad0 = bottomRadius + (topRadius - bottomRadius) * (v0 * v0);
            float rad1 = bottomRadius + (topRadius - bottomRadius) * (v1 * v1);

            float swayX0 = (float) Math.sin(timeSec * 3.2 + v0 * 3.5) * 0.35f * v0;
            float swayZ0 = (float) Math.cos(timeSec * 2.8 + v0 * 3.5) * 0.35f * v0;
            float swayX1 = (float) Math.sin(timeSec * 3.2 + v1 * 3.5) * 0.35f * v1;
            float swayZ1 = (float) Math.cos(timeSec * 2.8 + v1 * 3.5) * 0.35f * v1;

            float a0 = alpha * (float) Math.sin(v0 * Math.PI);
            float a1 = alpha * (float) Math.sin(v1 * Math.PI);

            float twist0 = timeSec * 4.5f + v0 * 5.0f;
            float twist1 = timeSec * 4.5f + v1 * 5.0f;

            for (int j = 0; j < segments; j++) {
                float u0 = (float) j / segments;
                float u1 = (float) (j + 1) / segments;
                float ang00 = (float) (2.0 * Math.PI * u0) + twist0;
                float ang10 = (float) (2.0 * Math.PI * u1) + twist0;
                float ang01 = (float) (2.0 * Math.PI * u0) + twist1;
                float ang11 = (float) (2.0 * Math.PI * u1) + twist1;

                float x00 = (float) base.x + swayX0 + (float) Math.cos(ang00) * rad0;
                float z00 = (float) base.z + swayZ0 + (float) Math.sin(ang00) * rad0;
                float x10 = (float) base.x + swayX0 + (float) Math.cos(ang10) * rad0;
                float z10 = (float) base.z + swayZ0 + (float) Math.sin(ang10) * rad0;

                float x01 = (float) base.x + swayX1 + (float) Math.cos(ang01) * rad1;
                float z01 = (float) base.z + swayZ1 + (float) Math.sin(ang01) * rad1;
                float x11 = (float) base.x + swayX1 + (float) Math.cos(ang11) * rad1;
                float z11 = (float) base.z + swayZ1 + (float) Math.sin(ang11) * rad1;

                bb.addVertex(mat, x00, (float) base.y + y0, z00).setUv(u0, v0).setColor(r, g, b, a0);
                bb.addVertex(mat, x10, (float) base.y + y0, z10).setUv(u1, v0).setColor(r, g, b, a0);
                bb.addVertex(mat, x11, (float) base.y + y1, z11).setUv(u1, v1).setColor(r, g, b, a1);
                bb.addVertex(mat, x01, (float) base.y + y1, z01).setUv(u0, v1).setColor(r, g, b, a1);
            }
        }
        flush(bb);
    }

    public static void drawPlasmaPillar(PoseStack poseStack, Vec3 base, float height, float radius,
                                        float timeSec, float r, float g, float b, float alpha) {
        int rings = 14;
        int segments = 20;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < rings; i++) {
            float v0 = (float) i / rings;
            float v1 = (float) (i + 1) / rings;

            float y0 = v0 * height;
            float y1 = v1 * height;
            float flare0 = 1.0f + 0.25f * (float) Math.sin(v0 * Math.PI * 2.0 - timeSec * 8.0) + (1.0f - v0) * 0.22f;
            float flare1 = 1.0f + 0.25f * (float) Math.sin(v1 * Math.PI * 2.0 - timeSec * 8.0) + (1.0f - v1) * 0.22f;
            float rad0 = radius * flare0;
            float rad1 = radius * flare1;

            float a0 = alpha * (1.0f - v0 * 0.72f);
            float a1 = alpha * (1.0f - v1 * 0.72f);
            float twist0 = timeSec * 5.0f + v0 * 3.5f;
            float twist1 = timeSec * 5.0f + v1 * 3.5f;

            for (int j = 0; j < segments; j++) {
                float u0 = (float) j / segments;
                float u1 = (float) (j + 1) / segments;
                float ang00 = (float) (2.0 * Math.PI * u0) + twist0;
                float ang10 = (float) (2.0 * Math.PI * u1) + twist0;
                float ang01 = (float) (2.0 * Math.PI * u0) + twist1;
                float ang11 = (float) (2.0 * Math.PI * u1) + twist1;

                bb.addVertex(mat, (float) base.x + (float) Math.cos(ang00) * rad0, (float) base.y + y0, (float) base.z + (float) Math.sin(ang00) * rad0)
                        .setUv(u0, v0).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) base.x + (float) Math.cos(ang10) * rad0, (float) base.y + y0, (float) base.z + (float) Math.sin(ang10) * rad0)
                        .setUv(u1, v0).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) base.x + (float) Math.cos(ang11) * rad1, (float) base.y + y1, (float) base.z + (float) Math.sin(ang11) * rad1)
                        .setUv(u1, v1).setColor(r, g, b, a1);
                bb.addVertex(mat, (float) base.x + (float) Math.cos(ang01) * rad1, (float) base.y + y1, (float) base.z + (float) Math.sin(ang01) * rad1)
                        .setUv(u0, v1).setColor(r, g, b, a1);
            }
        }
        flush(bb);
    }

    public static void drawBeam(PoseStack poseStack, Vec3 start, Vec3 end, float halfWidth,
                                float r, float g, float b, float alpha) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 1e-4) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 sideA = dir.cross(ref).normalize().scale(halfWidth);
        Vec3 sideB = dir.cross(sideA).normalize().scale(halfWidth);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float vLen = (float) Math.max(1.0, len * 0.5);
        addBeamQuad(bb, mat, start, end, sideA, vLen, r, g, b, alpha);
        addBeamQuad(bb, mat, start, end, sideB, vLen, r, g, b, alpha);
        flush(bb);
    }

    private static void addBeamQuad(BufferBuilder bb, Matrix4f mat, Vec3 start, Vec3 end, Vec3 side,
                                    float vLen, float r, float g, float b, float a) {
        Vec3 s0 = start.subtract(side);
        Vec3 s1 = start.add(side);
        Vec3 e1 = end.add(side);
        Vec3 e0 = end.subtract(side);

        bb.addVertex(mat, (float) s0.x, (float) s0.y, (float) s0.z).setUv(0f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) s1.x, (float) s1.y, (float) s1.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) e1.x, (float) e1.y, (float) e1.z).setUv(1f, vLen).setColor(r, g, b, a);
        bb.addVertex(mat, (float) e0.x, (float) e0.y, (float) e0.z).setUv(0f, vLen).setColor(r, g, b, a);
    }

    public static void addBillboardQuad(BufferBuilder bb, Matrix4f mat, Vec3 pos, Quaternionf camRot,
                                        float size, float r, float g, float b, float a) {
        Vector3f v0 = new Vector3f(-size, -size, 0).rotate(camRot);
        Vector3f v1 = new Vector3f(size, -size, 0).rotate(camRot);
        Vector3f v2 = new Vector3f(size, size, 0).rotate(camRot);
        Vector3f v3 = new Vector3f(-size, size, 0).rotate(camRot);

        float cx = (float) pos.x;
        float cy = (float) pos.y;
        float cz = (float) pos.z;

        bb.addVertex(mat, cx + v0.x, cy + v0.y, cz + v0.z).setUv(0f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, cx + v1.x, cy + v1.y, cz + v1.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, cx + v2.x, cy + v2.y, cz + v2.z).setUv(1f, 1f).setColor(r, g, b, a);
        bb.addVertex(mat, cx + v3.x, cy + v3.y, cz + v3.z).setUv(0f, 1f).setColor(r, g, b, a);
    }

    public static void flush(BufferBuilder bb) {
        MeshData mesh = bb.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
    }

    /**
     * Органическая пульсирующая 3D сфера живой слизи (желейное колыхание вершин в реальном времени!).
     */
    public static void drawWobbleSlimeBlob(PoseStack poseStack, Vec3 center, float radiusX, float radiusY,
                                           int stacks, int slices, float timeSec, float wobbleAmp,
                                           float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                Vec3 p00 = slimePoint(center, radiusX, radiusY, phi0, th0, timeSec, wobbleAmp);
                Vec3 p10 = slimePoint(center, radiusX, radiusY, phi0, th1, timeSec, wobbleAmp);
                Vec3 p11 = slimePoint(center, radiusX, radiusY, phi1, th1, timeSec, wobbleAmp);
                Vec3 p01 = slimePoint(center, radiusX, radiusY, phi1, th0, timeSec, wobbleAmp);

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(r, g, b, a);
            }
        }
        flush(bb);
    }

    private static Vec3 slimePoint(Vec3 c, float rx, float ry, float phi, float theta, float t, float amp) {
        float w = 1.0f + amp * (float) (Math.sin(phi * 3.0 + t * 4.5) * Math.cos(theta * 2.0 - t * 3.2)
                + 0.45 * Math.sin(theta * 4.0 + t * 5.2));
        float sinP = (float) Math.sin(phi);
        float cosP = (float) Math.cos(phi);
        return new Vec3(
                c.x + Math.cos(theta) * sinP * rx * w,
                c.y + cosP * ry * w,
                c.z + Math.sin(theta) * sinP * rx * w
        );
    }

    /**
     * Упругая 3D подушка-батут / вязкая лужа-диск слизи с колышущимся верхом.
     */
    public static void drawSlimePad(PoseStack poseStack, Vec3 base, float radius, float height,
                                    float timeSec, float r, float g, float b, float a) {
        int stacks = 6;
        int slices = 22;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * 0.5 * v0);
            float phi1 = (float) (Math.PI * 0.5 * v1);

            float y0 = (float) Math.cos(phi0) * height;
            float y1 = (float) Math.cos(phi1) * height;
            float rad0 = (float) Math.sin(phi0) * radius;
            float rad1 = (float) Math.sin(phi1) * radius;

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                float wob0 = 1.0f + 0.06f * (float) Math.sin(th0 * 5.0 + timeSec * 4.0);
                float wob1 = 1.0f + 0.06f * (float) Math.sin(th1 * 5.0 + timeSec * 4.0);

                bb.addVertex(mat, (float) (base.x + Math.cos(th0) * rad0 * wob0), (float) base.y + y0, (float) (base.z + Math.sin(th0) * rad0 * wob0))
                        .setUv(u0, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) (base.x + Math.cos(th1) * rad0 * wob1), (float) base.y + y0, (float) (base.z + Math.sin(th1) * rad0 * wob1))
                        .setUv(u1, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) (base.x + Math.cos(th1) * rad1 * wob1), (float) base.y + y1, (float) (base.z + Math.sin(th1) * rad1 * wob1))
                        .setUv(u1, v1).setColor(r, g, b, a);
                bb.addVertex(mat, (float) (base.x + Math.cos(th0) * rad1 * wob0), (float) base.y + y1, (float) (base.z + Math.sin(th0) * rad1 * wob0))
                        .setUv(u0, v1).setColor(r, g, b, a);
            }
        }
        flush(bb);
    }

    /**
     * Процедурный 3D аккреционный диск / планетное кольцо с произвольным наклоном (для Чёрной Дыры и Колец Сатурна).
     */
    public static void drawAccretionDisk(PoseStack poseStack, Vec3 center, Vec3 normal,
                                         float innerRadius, float outerRadius, float rollRadians,
                                         int segments, float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 upRef = Math.abs(n.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(upRef).normalize();
        Vec3 forward = right.cross(n).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < segments; i++) {
            float u0 = (float) i / segments;
            float u1 = (float) (i + 1) / segments;
            float a0 = rollRadians + (float) (2.0 * Math.PI * u0);
            float a1 = rollRadians + (float) (2.0 * Math.PI * u1);

            Vec3 dir0 = right.scale(Math.cos(a0)).add(forward.scale(Math.sin(a0)));
            Vec3 dir1 = right.scale(Math.cos(a1)).add(forward.scale(Math.sin(a1)));

            Vec3 in0 = center.add(dir0.scale(innerRadius));
            Vec3 out0 = center.add(dir0.scale(outerRadius));
            Vec3 out1 = center.add(dir1.scale(outerRadius));
            Vec3 in1 = center.add(dir1.scale(innerRadius));

            bb.addVertex(mat, (float) in0.x,  (float) in0.y,  (float) in0.z).setUv(0.08f, u0 * 2.0f).setColor(1.0f, 0.95f, 0.85f, a);
            bb.addVertex(mat, (float) out0.x, (float) out0.y, (float) out0.z).setUv(0.95f, u0 * 2.0f).setColor(r, g, b, a * 0.28f);
            bb.addVertex(mat, (float) out1.x, (float) out1.y, (float) out1.z).setUv(0.95f, u1 * 2.0f).setColor(r, g, b, a * 0.28f);
            bb.addVertex(mat, (float) in1.x,  (float) in1.y,  (float) in1.z).setUv(0.08f, u1 * 2.0f).setColor(1.0f, 0.95f, 0.85f, a);
        }
        flush(bb);
    }

    /**
     * Биллборд-диск, всегда обращённый к камере (идеально для Горизонта Событий Чёрной Дыры!).
     */
    public static void drawCameraBillboard(PoseStack poseStack, Vec3 center, Quaternionf camRot,
                                           float radius, float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        addBillboardQuad(bb, mat, center, camRot, radius, r, g, b, a);
        flush(bb);
    }

    // =========================================================================
    // CLOUD SCHOOL 3D GEOMETRY: ОБЪЁМНЫЕ ОБЛАКА, 3D-ЗВЁЗДЫ, МОЛНИИ И ЛУЧИ СОЛНЦА
    // =========================================================================

    private static void appendCloudLobe(BufferBuilder bb, Matrix4f mat, Vec3 center,
                                        float rx, float ry, float rz,
                                        int stacks, int slices, float timeSec, float seed,
                                        float r, float g, float b, float a) {
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                Vec3 p00 = cloudPoint(center, rx, ry, rz, phi0, th0, timeSec, seed);
                Vec3 p10 = cloudPoint(center, rx, ry, rz, phi0, th1, timeSec, seed);
                Vec3 p11 = cloudPoint(center, rx, ry, rz, phi1, th1, timeSec, seed);
                Vec3 p01 = cloudPoint(center, rx, ry, rz, phi1, th0, timeSec, seed);

                float shade0 = 1.0f - 0.16f * v0;
                float shade1 = 1.0f - 0.16f * v1;

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(r * shade0, g * shade0, b * shade0, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(r * shade0, g * shade0, b * shade0, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(r * shade1, g * shade1, b * shade1, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(r * shade1, g * shade1, b * shade1, a);
            }
        }
    }

    private static Vec3 cloudPoint(Vec3 c, float rx, float ry, float rz, float phi, float theta, float t, float seed) {
        float cosP = (float) Math.cos(phi);
        float sinP = (float) Math.sin(phi);
        float yFlat = cosP < 0.0f ? cosP * 0.62f : cosP;
        float puff = 1.0f + 0.11f * (float) (Math.sin(theta * 3.0 + seed + t * 1.1) * Math.sin(phi * 2.0 + seed)
                + 0.55 * Math.cos(theta * 5.0 - t * 0.8 + seed * 1.7));
        return new Vec3(
                c.x + Math.cos(theta) * sinP * rx * puff,
                c.y + yFlat * ry * puff,
                c.z + Math.sin(theta) * sinP * rz * puff
        );
    }

    public static void drawCloudPuff(PoseStack poseStack, Vec3 center, float rx, float ry, float rz,
                                     float timeSec, float seed, float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        appendCloudLobe(bb, mat, center, rx, ry, rz, 7, 12, timeSec, seed, r, g, b, a);
        flush(bb);
    }

    public static void drawCloudCluster(PoseStack poseStack, Vec3 center, float scaleX, float scaleY, float scaleZ,
                                        int ringPuffs, float timeSec, float seed,
                                        float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        appendCloudLobe(bb, mat, center.add(0, scaleY * 0.24, 0),
                scaleX * 0.66f, scaleY * 0.82f, scaleZ * 0.66f,
                7, 12, timeSec, seed, r, g, b, a);

        int puffs = Math.max(3, Math.min(8, ringPuffs));
        for (int i = 0; i < puffs; i++) {
            float ang = seed + (float) (i * Math.PI * 2.0 / puffs) + timeSec * 0.08f;
            float distFrac = 0.50f + 0.14f * (float) Math.sin(i * 2.3 + seed);
            float ox = (float) Math.cos(ang) * scaleX * distFrac;
            float oz = (float) Math.sin(ang) * scaleZ * distFrac;
            float oy = scaleY * (0.04f + 0.14f * (float) Math.cos(i * 1.9 + seed));
            float subScale = 0.52f + 0.12f * (float) Math.sin(i * 3.1 + seed);

            appendCloudLobe(bb, mat, center.add(ox, oy, oz),
                    scaleX * subScale, scaleY * (subScale * 0.88f), scaleZ * subScale,
                    6, 10, timeSec, seed + i * 1.9f, r, g, b, a * 0.94f);
        }
        flush(bb);
    }

    public static void drawStar3D(PoseStack poseStack, Vec3 center, float radius, float timeSec,
                                  float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float cosY = (float) Math.cos(timeSec * 1.6f);
        float sinY = (float) Math.sin(timeSec * 1.6f);
        float cosX = (float) Math.cos(timeSec * 0.9f);
        float sinX = (float) Math.sin(timeSec * 0.9f);

        Vec3 ax = rotateVec(new Vec3(1, 0, 0), cosY, sinY, cosX, sinX);
        Vec3 ay = rotateVec(new Vec3(0, 1, 0), cosY, sinY, cosX, sinX);
        Vec3 az = rotateVec(new Vec3(0, 0, 1), cosY, sinY, cosX, sinX);

        float w = radius * 0.24f;
        addDiamondSpike(bb, mat, center, ay, ax, az, radius * 1.25f, w, r, g, b, a);
        addDiamondSpike(bb, mat, center, ax, ay, az, radius, w, r, g, b, a);
        addDiamondSpike(bb, mat, center, az, ax, ay, radius, w, r, g, b, a);
        flush(bb);
    }

    private static Vec3 rotateVec(Vec3 v, float cosY, float sinY, float cosX, float sinX) {
        double x1 = v.x * cosY - v.z * sinY;
        double z1 = v.x * sinY + v.z * cosY;
        double y2 = v.y * cosX - z1 * sinX;
        double z2 = v.y * sinX + z1 * cosX;
        return new Vec3(x1, y2, z2);
    }

    private static void addDiamondSpike(BufferBuilder bb, Matrix4f mat, Vec3 c,
                                        Vec3 mainAxis, Vec3 sideA, Vec3 sideB,
                                        float len, float halfW,
                                        float r, float g, float b, float a) {
        Vec3 tipP = c.add(mainAxis.scale(len));
        Vec3 tipN = c.subtract(mainAxis.scale(len));
        Vec3 s0 = c.add(sideA.scale(halfW));
        Vec3 s1 = c.add(sideB.scale(halfW));
        Vec3 s2 = c.subtract(sideA.scale(halfW));
        Vec3 s3 = c.subtract(sideB.scale(halfW));

        Vec3[] ring = {s0, s1, s2, s3};
        for (int i = 0; i < 4; i++) {
            Vec3 pA = ring[i];
            Vec3 pB = ring[(i + 1) % 4];
            bb.addVertex(mat, (float) tipP.x, (float) tipP.y, (float) tipP.z).setUv(0.5f, 0f).setColor(1f, 0.99f, 0.92f, a);
            bb.addVertex(mat, (float) pA.x,   (float) pA.y,   (float) pA.z).setUv(0f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pB.x,   (float) pB.y,   (float) pB.z).setUv(1f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tipP.x, (float) tipP.y, (float) tipP.z).setUv(0.5f, 0f).setColor(1f, 0.99f, 0.92f, a);

            bb.addVertex(mat, (float) tipN.x, (float) tipN.y, (float) tipN.z).setUv(0.5f, 1f).setColor(1f, 0.99f, 0.92f, a);
            bb.addVertex(mat, (float) pB.x,   (float) pB.y,   (float) pB.z).setUv(1f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pA.x,   (float) pA.y,   (float) pA.z).setUv(0f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tipN.x, (float) tipN.y, (float) tipN.z).setUv(0.5f, 1f).setColor(1f, 0.99f, 0.92f, a);
        }
    }

    public static void drawLightningBolt(PoseStack poseStack, Vec3 start, Vec3 end, Vec3 camPos,
                                         float halfWidth, int segments, long seed,
                                         float r, float g, float b, float a) {
        Vec3 diff = end.subtract(start);
        double totalLen = diff.length();
        if (totalLen < 0.05) return;

        Vec3 dir = diff.scale(1.0 / totalLen);
        Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(ref).normalize();
        Vec3 fwd = right.cross(dir).normalize();

        Random rand = new Random(seed);
        int segs = Math.max(4, segments);
        double jitterAmp = Math.min(1.15, totalLen * 0.11);

        Vec3[] pts = new Vec3[segs + 1];
        pts[0] = start;
        pts[segs] = end;
        for (int i = 1; i < segs; i++) {
            double f = (double) i / segs;
            double env = Math.sin(f * Math.PI);
            double jx = (rand.nextDouble() * 2.0 - 1.0) * jitterAmp * env;
            double jz = (rand.nextDouble() * 2.0 - 1.0) * jitterAmp * env;
            pts[i] = start.lerp(end, f).add(right.scale(jx)).add(fwd.scale(jz));
        }

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        appendBoltPolyline(bb, mat, pts, camPos, halfWidth, r, g, b, a);

        for (int br = 0; br < 2; br++) {
            int idx = Math.max(1, Math.min(segs - 2, (br == 0 ? segs / 3 : (segs * 2) / 3)));
            Vec3 bStart = pts[idx];
            double bLen = totalLen * (0.24 + rand.nextDouble() * 0.14);
            Vec3 bDir = dir.add(right.scale((rand.nextDouble() * 2.0 - 1.0) * 0.85))
                           .add(fwd.scale((rand.nextDouble() * 2.0 - 1.0) * 0.85)).normalize();
            Vec3[] bPts = new Vec3[4];
            bPts[0] = bStart;
            for (int k = 1; k <= 3; k++) {
                double f = k / 3.0;
                bPts[k] = bStart.add(bDir.scale(bLen * f))
                        .add(right.scale((rand.nextDouble() - 0.5) * 0.45 * f))
                        .add(fwd.scale((rand.nextDouble() - 0.5) * 0.45 * f));
            }
            appendBoltPolyline(bb, mat, bPts, camPos, halfWidth * 0.55f, r, g, b, a * 0.78f);
        }

        flush(bb);
    }

    private static void appendBoltPolyline(BufferBuilder bb, Matrix4f mat, Vec3[] pts, Vec3 camPos,
                                           float halfWidth, float r, float g, float b, float a) {
        int n = pts.length;
        for (int i = 0; i < n - 1; i++) {
            Vec3 p0 = pts[i];
            Vec3 p1 = pts[i + 1];
            Vec3 segDir = p1.subtract(p0);
            if (segDir.lengthSqr() < 1e-6) continue;
            Vec3 mid = p0.add(p1).scale(0.5);
            Vec3 toCam = camPos.subtract(mid);
            Vec3 side = segDir.cross(toCam);
            if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
            else side = side.normalize();

            float v0 = (float) i / (n - 1);
            float v1 = (float) (i + 1) / (n - 1);
            float w0 = halfWidth * (1.0f - 0.25f * v0);
            float w1 = halfWidth * (1.0f - 0.25f * v1);

            Vec3 a0 = p0.subtract(side.scale(w0));
            Vec3 b0 = p0.add(side.scale(w0));
            Vec3 b1 = p1.add(side.scale(w1));
            Vec3 a1 = p1.subtract(side.scale(w1));

            bb.addVertex(mat, (float) a0.x, (float) a0.y, (float) a0.z).setUv(0f, v0).setColor(r, g, b, a);
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(1f, v0).setColor(r, g, b, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, v1).setColor(r, g, b, a);
            bb.addVertex(mat, (float) a1.x, (float) a1.y, (float) a1.z).setUv(0f, v1).setColor(r, g, b, a);
        }
    }

    public static void drawSunbeamCone(PoseStack poseStack, Vec3 topCenter, Vec3 bottomCenter,
                                       float topRadius, float bottomRadius, float spinRadians,
                                       float r, float g, float b, float a) {
        int slices = 24;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int j = 0; j < slices; j++) {
            float u0 = (float) j / slices;
            float u1 = (float) (j + 1) / slices;
            float th0 = spinRadians + (float) (2.0 * Math.PI * u0);
            float th1 = spinRadians + (float) (2.0 * Math.PI * u1);

            float c0 = (float) Math.cos(th0), s0 = (float) Math.sin(th0);
            float c1 = (float) Math.cos(th1), s1 = (float) Math.sin(th1);

            bb.addVertex(mat, (float) topCenter.x + c0 * topRadius, (float) topCenter.y, (float) topCenter.z + s0 * topRadius)
                    .setUv(u0, 0f).setColor(1f, 0.98f, 0.86f, a);
            bb.addVertex(mat, (float) topCenter.x + c1 * topRadius, (float) topCenter.y, (float) topCenter.z + s1 * topRadius)
                    .setUv(u1, 0f).setColor(1f, 0.98f, 0.86f, a);
            bb.addVertex(mat, (float) bottomCenter.x + c1 * bottomRadius, (float) bottomCenter.y, (float) bottomCenter.z + s1 * bottomRadius)
                    .setUv(u1, 1f).setColor(r, g, b, a * 0.45f);
            bb.addVertex(mat, (float) bottomCenter.x + c0 * bottomRadius, (float) bottomCenter.y, (float) bottomCenter.z + s0 * bottomRadius)
                    .setUv(u0, 1f).setColor(r, g, b, a * 0.45f);
        }
        flush(bb);
    }

    /**
     * Скульптурный 3D гигантский сжатый кулак из плотного облака, ориентированный строго по вектору удара!
     * Состоит из плотной ладони, 4 выраженных костяшек на ударной грани, большого пальца сбоку и облачного предплечья.
     */
    public static void drawCloudFist(PoseStack poseStack, Vec3 center, Vec3 punchDir, float scale,
                                     float timeSec, float seed, float r, float g, float b, float a) {
        Vec3 fwd = punchDir.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : punchDir.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(ref).normalize();
        Vec3 up = right.cross(fwd).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 1. Основной массивный корпус кулака (ладонь)
        appendOrientedCloudLobe(bb, mat, center, right, up, fwd,
                0.78f * scale, 0.56f * scale, 0.72f * scale, 6, 10, timeSec, seed, r, g, b, a);

        // 2. Четыре мощные костяшки пальцев на передней ударной грани!
        float[] knuckleOffsets = {-0.54f, -0.18f, 0.18f, 0.54f};
        for (int i = 0; i < 4; i++) {
            float kSize = (i == 1 || i == 2) ? 0.31f : 0.27f;
            Vec3 kPos = center
                    .add(fwd.scale(0.62 * scale))
                    .add(right.scale(knuckleOffsets[i] * scale))
                    .add(up.scale((i == 1 || i == 2 ? 0.10 : 0.04) * scale));
            appendOrientedCloudLobe(bb, mat, kPos, right, up, fwd,
                    kSize * scale, kSize * 0.92f * scale, kSize * 1.05f * scale,
                    5, 8, timeSec * 1.4f, seed + i * 1.3f,
                    Math.min(1f, r + 0.06f), Math.min(1f, g + 0.05f), Math.min(1f, b + 0.04f), a);
        }

        // 3. Подогнутый большой палец сбоку-спереди кулака
        Vec3 thumbPos = center
                .add(fwd.scale(0.28 * scale))
                .add(right.scale(0.68 * scale))
                .add(up.scale(-0.24 * scale));
        appendOrientedCloudLobe(bb, mat, thumbPos, right, up, fwd,
                0.28f * scale, 0.24f * scale, 0.42f * scale,
                5, 8, timeSec * 1.2f, seed + 6.7f, r, g, b, a * 0.96f);

        // 4. Облачный браслет-запястье / предплечье, тянущееся следом за кулаком
        Vec3 wristPos = center.subtract(fwd.scale(0.78 * scale));
        appendOrientedCloudLobe(bb, mat, wristPos, right, up, fwd,
                0.52f * scale, 0.44f * scale, 0.68f * scale,
                5, 8, timeSec * 1.6f, seed + 9.4f, r * 0.90f, g * 0.94f, Math.min(1f, b + 0.06f), a * 0.82f);

        flush(bb);
    }

    private static void appendOrientedCloudLobe(BufferBuilder bb, Matrix4f mat, Vec3 center,
                                                Vec3 axisR, Vec3 axisU, Vec3 axisF,
                                                float rx, float ry, float rz,
                                                int stacks, int slices, float timeSec, float seed,
                                                float r, float g, float b, float a) {
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                Vec3 p00 = orientedCloudPt(center, axisR, axisU, axisF, rx, ry, rz, phi0, th0, timeSec, seed);
                Vec3 p10 = orientedCloudPt(center, axisR, axisU, axisF, rx, ry, rz, phi0, th1, timeSec, seed);
                Vec3 p11 = orientedCloudPt(center, axisR, axisU, axisF, rx, ry, rz, phi1, th1, timeSec, seed);
                Vec3 p01 = orientedCloudPt(center, axisR, axisU, axisF, rx, ry, rz, phi1, th0, timeSec, seed);

                float shade0 = 1.0f - 0.14f * v0;
                float shade1 = 1.0f - 0.14f * v1;

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(r * shade0, g * shade0, b * shade0, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(r * shade0, g * shade0, b * shade0, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(r * shade1, g * shade1, b * shade1, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(r * shade1, g * shade1, b * shade1, a);
            }
        }
    }

    private static Vec3 orientedCloudPt(Vec3 c, Vec3 axisR, Vec3 axisU, Vec3 axisF,
                                        float rx, float ry, float rz,
                                        float phi, float theta, float t, float seed) {
        float cosP = (float) Math.cos(phi);
        float sinP = (float) Math.sin(phi);
        float puff = 1.0f + 0.08f * (float) (Math.sin(theta * 3.0 + seed + t * 1.6) * Math.sin(phi * 2.0 + seed));
        double lx = Math.cos(theta) * sinP * rx * puff;
        double ly = Math.sin(theta) * sinP * ry * puff;
        double lz = cosP * rz * puff;
        return c.add(axisR.scale(lx)).add(axisU.scale(ly)).add(axisF.scale(lz));
    }

    // =========================================================================
    // EARTH SCHOOL 3D GEOMETRY: ВАЛУНЫ, КЛЫКИ БАЗАЛЬТА, КАМЕННЫЕ ПЛИТЫ, РАЗЛОМЫ
    // =========================================================================

    /**
     * Угловатый гранёный 3D-валун / кусок скалы с вращением по 2 осям (низкополигональные сколы).
     */
    public static void drawRockBoulder(PoseStack poseStack, Vec3 center, float radius,
                                       float rotY, float rotX, float seed,
                                       float r, float g, float b, float a) {
        int stacks = 5;
        int slices = 7;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float cosY = (float) Math.cos(rotY), sinY = (float) Math.sin(rotY);
        float cosX = (float) Math.cos(rotX), sinX = (float) Math.sin(rotX);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                Vec3 p00 = rockPt(center, radius, phi0, th0, cosY, sinY, cosX, sinX, seed);
                Vec3 p10 = rockPt(center, radius, phi0, th1, cosY, sinY, cosX, sinX, seed);
                Vec3 p11 = rockPt(center, radius, phi1, th1, cosY, sinY, cosX, sinX, seed);
                Vec3 p01 = rockPt(center, radius, phi1, th0, cosY, sinY, cosX, sinX, seed);

                float sh0 = 1.0f - 0.18f * v0;
                float sh1 = 1.0f - 0.18f * v1;

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(r * sh0, g * sh0, b * sh0, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(r * sh0, g * sh0, b * sh0, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(r * sh1, g * sh1, b * sh1, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(r * sh1, g * sh1, b * sh1, a);
            }
        }
        flush(bb);
    }

    private static Vec3 rockPt(Vec3 c, float radius, float phi, float theta,
                               float cosY, float sinY, float cosX, float sinX, float seed) {
        // Угловатый каменный скол (не гладкий шар!)
        float crag = 0.84f + 0.24f * (float) Math.sin(theta * 3.0 + seed * 1.7) * (float) Math.sin(phi * 2.0 + seed)
                + 0.12f * (float) Math.cos(theta * 5.0 - phi * 3.0 + seed * 2.3);
        float sinP = (float) Math.sin(phi);
        float cosP = (float) Math.cos(phi);
        Vec3 local = new Vec3(Math.cos(theta) * sinP * radius * crag, cosP * radius * crag, Math.sin(theta) * sinP * radius * crag);
        return c.add(rotateVec(local, cosY, sinY, cosX, sinX));
    }

    /**
     * Остроконечный 5-гранный базальтовый клык/шип, вырывающийся вдоль произвольного направления axisDir!
     */
    public static void drawStoneSpike(PoseStack poseStack, Vec3 base, Vec3 axisDir,
                                      float length, float baseRadius, float rollRad,
                                      float r, float g, float b, float a) {
        Vec3 axis = axisDir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : axisDir.normalize();
        Vec3 ref = Math.abs(axis.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = axis.cross(ref).normalize();
        Vec3 fwd = right.cross(axis).normalize();

        int sides = 5;
        Vec3 midCenter = base.add(axis.scale(length * 0.42));
        Vec3 tip = base.add(axis.scale(length));

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < sides; i++) {
            float u0 = (float) i / sides;
            float u1 = (float) (i + 1) / sides;
            float a0 = rollRad + (float) (2.0 * Math.PI * u0);
            float a1 = rollRad + (float) (2.0 * Math.PI * u1);

            Vec3 d0 = right.scale(Math.cos(a0)).add(fwd.scale(Math.sin(a0)));
            Vec3 d1 = right.scale(Math.cos(a1)).add(fwd.scale(Math.sin(a1)));

            Vec3 b0 = base.add(d0.scale(baseRadius));
            Vec3 b1 = base.add(d1.scale(baseRadius));
            Vec3 m0 = midCenter.add(d0.scale(baseRadius * 0.62));
            Vec3 m1 = midCenter.add(d1.scale(baseRadius * 0.62));

            // Нижняя трапециевидная грань клыка
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(u0, 1.0f).setColor(r * 0.72f, g * 0.72f, b * 0.72f, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(u1, 1.0f).setColor(r * 0.72f, g * 0.72f, b * 0.72f, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(u1, 0.48f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(u0, 0.48f).setColor(r, g, b, a);

            // Острая верхняя грань к вершине
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(u0, 0.48f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(u1, 0.48f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 0.0f).setColor(Math.min(1f, r + 0.18f), Math.min(1f, g + 0.14f), b, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 0.0f).setColor(Math.min(1f, r + 0.18f), Math.min(1f, g + 0.14f), b, a);
        }
        flush(bb);
    }

    /**
     * Массивная ориентированная 3D каменная плита/блок/монолит (6 граней с лёгким затенением сторон).
     */
    public static void drawStoneSlab(PoseStack poseStack, Vec3 center, Vec3 forwardDir, Vec3 upRefDir,
                                     float halfW, float halfH, float halfD,
                                     float r, float g, float b, float a) {
        Vec3 fwd = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : forwardDir.normalize();
        Vec3 upRef = upRefDir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : upRefDir.normalize();
        Vec3 right = fwd.cross(upRef);
        if (right.lengthSqr() < 1e-6) right = fwd.cross(new Vec3(1, 0, 0));
        right = right.normalize();
        Vec3 up = right.cross(fwd).normalize();

        Vec3 rx = right.scale(halfW);
        Vec3 uy = up.scale(halfH);
        Vec3 fz = fwd.scale(halfD);

        Vec3 p000 = center.subtract(rx).subtract(uy).subtract(fz);
        Vec3 p100 = center.add(rx).subtract(uy).subtract(fz);
        Vec3 p110 = center.add(rx).add(uy).subtract(fz);
        Vec3 p010 = center.subtract(rx).add(uy).subtract(fz);

        Vec3 p001 = center.subtract(rx).subtract(uy).add(fz);
        Vec3 p101 = center.add(rx).subtract(uy).add(fz);
        Vec3 p111 = center.add(rx).add(uy).add(fz);
        Vec3 p011 = center.subtract(rx).add(uy).add(fz);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // Передняя и задняя грани
        addSlabQuad(bb, mat, p001, p101, p111, p011, r, g, b, a);
        addSlabQuad(bb, mat, p100, p000, p010, p110, r * 0.88f, g * 0.88f, b * 0.88f, a);
        // Левая и правая боковые грани
        addSlabQuad(bb, mat, p000, p001, p011, p010, r * 0.82f, g * 0.82f, b * 0.82f, a);
        addSlabQuad(bb, mat, p101, p100, p110, p111, r * 0.82f, g * 0.82f, b * 0.82f, a);
        // Верхняя (светлее) и нижняя (темнее) грани
        addSlabQuad(bb, mat, p011, p111, p110, p010, Math.min(1f, r * 1.12f), Math.min(1f, g * 1.12f), Math.min(1f, b * 1.10f), a);
        addSlabQuad(bb, mat, p000, p100, p101, p001, r * 0.68f, g * 0.68f, b * 0.68f, a);

        flush(bb);
    }

    private static void addSlabQuad(BufferBuilder bb, Matrix4f mat, Vec3 a0, Vec3 a1, Vec3 a2, Vec3 a3,
                                    float r, float g, float b, float a) {
        bb.addVertex(mat, (float) a0.x, (float) a0.y, (float) a0.z).setUv(0f, 1f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) a1.x, (float) a1.y, (float) a1.z).setUv(1f, 1f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) a2.x, (float) a2.y, (float) a2.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) a3.x, (float) a3.y, (float) a3.z).setUv(0f, 0f).setColor(r, g, b, a);
    }

    /**
     * Плоский тектонический диск разлома на земле (для шейдера aether_seismic_crack).
     */
    public static void drawSeismicDisc(PoseStack poseStack, Vec3 center, float radius, float yawRad,
                                       float r, float g, float b, float a) {
        drawMagicRing(poseStack, center, new Vec3(0, 1, 0), radius, yawRad, r, g, b, a);
    }

    // =========================================================================
    // MYTHIC VOID SCHOOL 3D GEOMETRY: РАЗРЕЗЫ ПРОСТРАНСТВА, ПОРТАЛЫ, ОСКОЛКИ
    // =========================================================================

    /**
     * Бритвенно-острый 3D-разрез ткани реальности от start до end с заострёнными концами и зигзагом!
     */
    public static void drawVoidRiftTear(PoseStack poseStack, Vec3 start, Vec3 end, Vec3 camPos,
                                        float maxHalfWidth, float openFraction, float seed,
                                        float r, float g, float b, float a) {
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.05 || openFraction <= 0.01f) return;

        Vec3 dir = diff.scale(1.0 / len);
        Vec3 mid = start.add(end).scale(0.5);
        Vec3 toCam = camPos.subtract(mid);
        Vec3 side = dir.cross(toCam);
        if (side.lengthSqr() < 1e-6) side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
        side = side.normalize();

        int segs = 12;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < segs; i++) {
            float v0 = (float) i / segs;
            float v1 = (float) (i + 1) / segs;

            // Заострённый веретенообразный профиль разреза (узкий на концах, широкий в середине)
            float w0 = (float) Math.pow(Math.sin(v0 * Math.PI), 0.75) * maxHalfWidth * openFraction;
            float w1 = (float) Math.pow(Math.sin(v1 * Math.PI), 0.75) * maxHalfWidth * openFraction;

            float jag0 = (float) Math.sin(v0 * 14.0 + seed) * maxHalfWidth * 0.28f * (float) Math.sin(v0 * Math.PI);
            float jag1 = (float) Math.sin(v1 * 14.0 + seed) * maxHalfWidth * 0.28f * (float) Math.sin(v1 * Math.PI);

            Vec3 c0 = start.lerp(end, v0).add(side.scale(jag0));
            Vec3 c1 = start.lerp(end, v1).add(side.scale(jag1));

            Vec3 l0 = c0.subtract(side.scale(w0));
            Vec3 r0 = c0.add(side.scale(w0));
            Vec3 r1 = c1.add(side.scale(w1));
            Vec3 l1 = c1.subtract(side.scale(w1));

            bb.addVertex(mat, (float) l0.x, (float) l0.y, (float) l0.z).setUv(0f, v0).setColor(r, g, b, a);
            bb.addVertex(mat, (float) r0.x, (float) r0.y, (float) r0.z).setUv(1f, v0).setColor(r, g, b, a);
            bb.addVertex(mat, (float) r1.x, (float) r1.y, (float) r1.z).setUv(1f, v1).setColor(r, g, b, a);
            bb.addVertex(mat, (float) l1.x, (float) l1.y, (float) l1.z).setUv(0f, v1).setColor(r, g, b, a);
        }
        flush(bb);
    }

    /**
     * Пространственный портал / Око Бездны (ориентированный 3D-эллипс для шейдера aether_void_tear).
     */
    public static void drawVoidPortalDisc(PoseStack poseStack, Vec3 center, Vec3 normal,
                                          float radiusX, float radiusY, float rollRad,
                                          float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : normal.normalize();
        Vec3 upRef = Math.abs(n.y) > 0.96 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(upRef).normalize();
        Vec3 up = right.cross(n).normalize();

        float cos = (float) Math.cos(rollRad);
        float sin = (float) Math.sin(rollRad);
        Vec3 uAxis = right.scale(cos).add(up.scale(sin)).scale(radiusX);
        Vec3 vAxis = up.scale(cos).subtract(right.scale(sin)).scale(radiusY);

        Vec3 p0 = center.subtract(uAxis).subtract(vAxis);
        Vec3 p1 = center.add(uAxis).subtract(vAxis);
        Vec3 p2 = center.add(uAxis).add(vAxis);
        Vec3 p3 = center.subtract(uAxis).add(vAxis);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1f, 1f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0f, 1f).setColor(r, g, b, a);
        flush(bb);
    }

    /**
     * Острый 3D-осколок Пустоты (вытянутый чёрный ромб-клинок для стаков Эрозии и снарядов Врат Бездны).
     */
    public static void drawVoidShard(PoseStack poseStack, Vec3 center, Vec3 axisDir,
                                     float halfLength, float halfWidth, float rollRad,
                                     float r, float g, float b, float a) {
        Vec3 axis = axisDir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : axisDir.normalize();
        Vec3 ref = Math.abs(axis.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = axis.cross(ref).normalize();
        Vec3 fwd = right.cross(axis).normalize();

        float cos = (float) Math.cos(rollRad), sin = (float) Math.sin(rollRad);
        Vec3 sA = right.scale(cos).add(fwd.scale(sin)).scale(halfWidth);
        Vec3 sB = fwd.scale(cos).subtract(right.scale(sin)).scale(halfWidth);

        Vec3 tipTop = center.add(axis.scale(halfLength));
        Vec3 tipBot = center.subtract(axis.scale(halfLength));
        Vec3[] ring = {
                center.add(sA),
                center.add(sB),
                center.subtract(sA),
                center.subtract(sB)
        };

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < 4; i++) {
            Vec3 pA = ring[i];
            Vec3 pB = ring[(i + 1) % 4];
            bb.addVertex(mat, (float) tipTop.x, (float) tipTop.y, (float) tipTop.z).setUv(0.5f, 0f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pA.x,     (float) pA.y,     (float) pA.z).setUv(0f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pB.x,     (float) pB.y,     (float) pB.z).setUv(1f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tipTop.x, (float) tipTop.y, (float) tipTop.z).setUv(0.5f, 0f).setColor(r, g, b, a);

            bb.addVertex(mat, (float) tipBot.x, (float) tipBot.y, (float) tipBot.z).setUv(0.5f, 1f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pB.x,     (float) pB.y,     (float) pB.z).setUv(1f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) pA.x,     (float) pA.y,     (float) pA.z).setUv(0f, 0.5f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tipBot.x, (float) tipBot.y, (float) tipBot.z).setUv(0.5f, 1f).setColor(r, g, b, a);
        }
        flush(bb);
    }

    // =========================================================================
    // VOID DIMENSION & TENTACLE 3D GEOMETRY (v0.12.0)
    // =========================================================================

    public static void beginOpaqueNoDepth(ShaderInstance shader) {
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
    }

    public static void beginTranslucentNoDepth(ShaderInstance shader) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
    }

    public static void endNoDepth() {
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * Бесконечный зеркальный космический пол Измерения Пустоты с привязкой к мировым координатам (world-space UV)
     * и плавным круговым затуханием в звёздную бездну по краям.
     */
    public static void drawVoidFloorPlane(PoseStack poseStack, double centerX, double floorY, double centerZ,
                                          float halfSize, int gridSteps, float alpha) {
        int n = Math.max(4, gridSteps);
        double step = (halfSize * 2.0) / n;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int ix = 0; ix < n; ix++) {
            double x0 = centerX - halfSize + ix * step;
            double x1 = x0 + step;
            for (int iz = 0; iz < n; iz++) {
                double z0 = centerZ - halfSize + iz * step;
                double z1 = z0 + step;

                float a00 = floorEdgeAlpha(x0 - centerX, z0 - centerZ, halfSize) * alpha;
                float a10 = floorEdgeAlpha(x1 - centerX, z0 - centerZ, halfSize) * alpha;
                float a11 = floorEdgeAlpha(x1 - centerX, z1 - centerZ, halfSize) * alpha;
                float a01 = floorEdgeAlpha(x0 - centerX, z1 - centerZ, halfSize) * alpha;
                if (a00 <= 0.005f && a10 <= 0.005f && a11 <= 0.005f && a01 <= 0.005f) continue;

                bb.addVertex(mat, (float) x0, (float) floorY, (float) z0).setUv((float) x0, (float) z0).setColor(1f, 1f, 1f, a00);
                bb.addVertex(mat, (float) x1, (float) floorY, (float) z0).setUv((float) x1, (float) z0).setColor(1f, 1f, 1f, a10);
                bb.addVertex(mat, (float) x1, (float) floorY, (float) z1).setUv((float) x1, (float) z1).setColor(1f, 1f, 1f, a11);
                bb.addVertex(mat, (float) x0, (float) floorY, (float) z1).setUv((float) x0, (float) z1).setColor(1f, 1f, 1f, a01);
            }
        }
        flush(bb);
    }

    private static float floorEdgeAlpha(double dx, double dz, float halfSize) {
        double dist = Math.hypot(dx, dz) / halfSize;
        if (dist >= 1.0) return 0.0f;
        if (dist <= 0.52) return 1.0f;
        float f = (float) ((1.0 - dist) / 0.48);
        return f * f * (3.0f - 2.0f * f);
    }

    /**
     * Живое объёмное 3D-щупальце Пустоты (настоящая 6-гранная сужающаяся 3D-трубка вдоль извивающейся кривой Безье!).
     */
    public static void drawVoidTentacle(PoseStack poseStack, Vec3 base, Vec3 target,
                                        float baseRadius, float extendFrac, float timeSec, float seed,
                                        float r, float g, float b, float a) {
        if (extendFrac <= 0.02f) return;
        Vec3 diff = target.subtract(base);
        double dist = Math.max(0.5, diff.length());
        Vec3 horiz = new Vec3(diff.x, 0, diff.z);
        Vec3 side = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize().cross(new Vec3(0, 1, 0)).normalize();

        // Две динамичные контрольные точки Безье — щупальце вырывается вверх дугой и извивается к цели!
        double arcH = Math.max(2.2, dist * 0.55);
        double sway1 = Math.sin(timeSec * 5.2 + seed) * (0.65 + dist * 0.12);
        double sway2 = Math.cos(timeSec * 6.4 + seed * 1.7) * (0.55 + dist * 0.10);

        Vec3 p0 = base;
        Vec3 p1 = base.add(diff.x * 0.25, arcH, diff.z * 0.25).add(side.scale(sway1));
        Vec3 p2 = base.add(diff.x * 0.78, Math.max(diff.y + 1.4, arcH * 0.72), diff.z * 0.78).add(side.scale(sway2));
        Vec3 p3 = target;

        int segs = 14;
        int sides = 6;
        Vec3[] spine = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            double t = ((double) i / segs) * Math.min(1.0, extendFrac);
            double mt = 1.0 - t;
            Vec3 pt = p0.scale(mt * mt * mt)
                    .add(p1.scale(3.0 * mt * mt * t))
                    .add(p2.scale(3.0 * mt * t * t))
                    .add(p3.scale(t * t * t));
            // Живая мышечная волна вдоль тела щупальца
            double wiggle = Math.sin(t * 10.0 - timeSec * 9.0 + seed) * 0.18 * Math.sin(t * Math.PI);
            spine[i] = pt.add(side.scale(wiggle));
        }

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < segs; i++) {
            float v0 = (float) i / segs;
            float v1 = (float) (i + 1) / segs;

            Vec3 c0 = spine[i];
            Vec3 c1 = spine[i + 1];
            Vec3 tan0 = (i == 0 ? spine[1].subtract(spine[0]) : spine[i + 1].subtract(spine[i - 1]));
            Vec3 tan1 = (i + 1 == segs ? spine[segs].subtract(spine[segs - 1]) : spine[i + 2].subtract(spine[i]));
            tan0 = tan0.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : tan0.normalize();
            tan1 = tan1.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : tan1.normalize();

            Vec3 ref0 = Math.abs(tan0.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 rA0 = tan0.cross(ref0).normalize();
            Vec3 rB0 = rA0.cross(tan0).normalize();

            Vec3 ref1 = Math.abs(tan1.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 rA1 = tan1.cross(ref1).normalize();
            Vec3 rB1 = rA1.cross(tan1).normalize();

            // Плавное сужение к острому кончику + лёгкие ребристые утолщения-присоски!
            float rad0 = baseRadius * (1.0f - v0 * 0.86f) * (1.0f + 0.12f * (float) Math.sin(v0 * 24.0));
            float rad1 = baseRadius * (1.0f - v1 * 0.86f) * (1.0f + 0.12f * (float) Math.sin(v1 * 24.0));

            for (int j = 0; j < sides; j++) {
                float u0 = (float) j / sides;
                float u1 = (float) (j + 1) / sides;
                double a0 = 2.0 * Math.PI * u0;
                double a1 = 2.0 * Math.PI * u1;

                Vec3 q00 = c0.add(rA0.scale(Math.cos(a0) * rad0)).add(rB0.scale(Math.sin(a0) * rad0));
                Vec3 q10 = c0.add(rA0.scale(Math.cos(a1) * rad0)).add(rB0.scale(Math.sin(a1) * rad0));
                Vec3 q11 = c1.add(rA1.scale(Math.cos(a1) * rad1)).add(rB1.scale(Math.sin(a1) * rad1));
                Vec3 q01 = c1.add(rA1.scale(Math.cos(a0) * rad1)).add(rB1.scale(Math.sin(a0) * rad1));

                bb.addVertex(mat, (float) q00.x, (float) q00.y, (float) q00.z).setUv(u0, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) q10.x, (float) q10.y, (float) q10.z).setUv(u1, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) q11.x, (float) q11.y, (float) q11.z).setUv(u1, v1).setColor(r, g, b, a);
                bb.addVertex(mat, (float) q01.x, (float) q01.y, (float) q01.z).setUv(u0, v1).setColor(r, g, b, a);
            }
        }
        flush(bb);
    }

    // =========================================================================
    // STAR SCHOOL & FROST UPGRADE 3D GEOMETRY (v0.14.0)
    // =========================================================================

    /**
     * Светящаяся линия Созвездия между двумя 3D-точками (billboard-лента с UV вдоль длины для aether_constellation).
     */
    public static void drawConstellationLine(PoseStack poseStack, Vec3 start, Vec3 end, Vec3 camPos,
                                             float halfWidth, float r, float g, float b, float a) {
        Vec3 dir = end.subtract(start);
        double len = dir.length();
        if (len < 0.05) return;

        Vec3 mid = start.add(end).scale(0.5);
        Vec3 toCam = camPos.subtract(mid);
        Vec3 side = dir.cross(toCam);
        if (side.lengthSqr() < 1e-6) side = dir.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1e-6) side = new Vec3(1, 0, 0);
        side = side.normalize().scale(halfWidth);

        float vLen = (float) Math.max(1.0, len * 0.45);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 a0 = start.subtract(side);
        Vec3 b0 = start.add(side);
        Vec3 b1 = end.add(side);
        Vec3 a1 = end.subtract(side);

        bb.addVertex(mat, (float) a0.x, (float) a0.y, (float) a0.z).setUv(0f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(1f, 0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, vLen).setColor(r, g, b, a);
        bb.addVertex(mat, (float) a1.x, (float) a1.y, (float) a1.z).setUv(0f, vLen).setColor(r, g, b, a);
        flush(bb);
    }

    /**
     * Трёхкольцевая золотая 3D-астролябия / Армиллярная сфера, вращающаяся по 3 осям!
     */
    public static void drawArmillarySphere(PoseStack poseStack, Vec3 center, float radius, float timeSec,
                                           float r, float g, float b, float a) {
        Vec3 n1 = new Vec3(Math.sin(timeSec * 0.7) * 0.42, 1.0, Math.cos(timeSec * 0.7) * 0.42).normalize();
        Vec3 n2 = new Vec3(Math.cos(timeSec * 0.9), 0.38, Math.sin(timeSec * 0.9)).normalize();
        Vec3 n3 = new Vec3(-Math.sin(timeSec * 1.1) * 0.85, 0.55, Math.cos(timeSec * 1.1) * 0.85).normalize();

        drawAccretionDisk(poseStack, center, n1, radius * 0.88f, radius, timeSec * 1.4f, 28, r, g, b, a);
        drawAccretionDisk(poseStack, center, n2, radius * 0.74f, radius * 0.85f, -timeSec * 1.9f, 24, 0.36f, 0.78f, 1.00f, a * 0.88f);
        drawAccretionDisk(poseStack, center, n3, radius * 0.58f, radius * 0.68f, timeSec * 2.4f, 22, r, g, b, a * 0.82f);
    }

    /**
     * Изящная 6-лучевая хрустальная 3D-снежинка с разветвлёнными кристаллическими лепестками (для апгрейда Школы Льда!).
     */
    public static void drawFrostSnowflake(PoseStack poseStack, Vec3 center, Vec3 normal,
                                          float radius, float rollRad,
                                          float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 ref = Math.abs(n.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(ref).normalize();
        Vec3 fwd = right.cross(n).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < 6; i++) {
            float ang = rollRad + (float) (i * Math.PI / 3.0);
            Vec3 ray = right.scale(Math.cos(ang)).add(fwd.scale(Math.sin(ang)));
            Vec3 perp = right.scale(-Math.sin(ang)).add(fwd.scale(Math.cos(ang)));

            // Главный заострённый хрустальный луч
            Vec3 base = center.add(ray.scale(radius * 0.14));
            Vec3 mid = center.add(ray.scale(radius * 0.62));
            Vec3 tip = center.add(ray.scale(radius));
            float wBase = radius * 0.085f;

            addSnowDiamond(bb, mat, base, mid, tip, perp, wBase, r, g, b, a);

            // Два боковых кристаллических ответвления на луче снежинки (под ±45°)
            for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                float bAng = ang + sideSign * 0.82f;
                Vec3 bDir = right.scale(Math.cos(bAng)).add(fwd.scale(Math.sin(bAng)));
                Vec3 bPerp = right.scale(-Math.sin(bAng)).add(fwd.scale(Math.cos(bAng)));
                Vec3 bRoot = center.add(ray.scale(radius * 0.56));
                Vec3 bMid = bRoot.add(bDir.scale(radius * 0.22));
                Vec3 bTip = bRoot.add(bDir.scale(radius * 0.38));
                addSnowDiamond(bb, mat, bRoot, bMid, bTip, bPerp, radius * 0.052f,
                        Math.min(1f, r + 0.18f), Math.min(1f, g + 0.06f), 1.0f, a * 0.92f);
            }
        }
        flush(bb);
    }

    private static void addSnowDiamond(BufferBuilder bb, Matrix4f mat, Vec3 base, Vec3 mid, Vec3 tip,
                                       Vec3 perp, float halfW, float r, float g, float b, float a) {
        Vec3 mL = mid.subtract(perp.scale(halfW));
        Vec3 mR = mid.add(perp.scale(halfW));
        bb.addVertex(mat, (float) base.x, (float) base.y, (float) base.z).setUv(0.5f, 1.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) mR.x,   (float) mR.y,   (float) mR.z).setUv(1.0f, 0.45f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) tip.x,  (float) tip.y,  (float) tip.z).setUv(0.5f, 0.0f).setColor(1f, 1f, 1f, a);
        bb.addVertex(mat, (float) mL.x,   (float) mL.y,   (float) mL.z).setUv(0.0f, 0.45f).setColor(r, g, b, a);
    }

    // =========================================================================
    // CELESTIAL BOW, SPIRAL GALAXY & COMET 3D GEOMETRY (v0.14.2)
    // =========================================================================

    /**
     * Скульптурный 3D-Лук Созвездия Стрельца с вибрирующей тетивой после выстрела и звёздной стрелой!
     */
    public static void drawCelestialBow(PoseStack poseStack, Vec3 center, Vec3 aimDir, Vec3 camPos,
                                        float drawAmount, float recoilVib, float scale, float timeSec,
                                        float r, float g, float b, float a) {
        Vec3 fwd = aimDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : aimDir.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        double tilt = 0.28;
        Vec3 bowUp = up.scale(Math.cos(tilt)).add(right.scale(Math.sin(tilt))).normalize();

        int segs = 14;
        Vec3[] arcPts = new Vec3[segs + 1];
        Vec3[] innerArcPts = new Vec3[segs + 1];
        float bowHalfH = 1.32f * scale;
        float bowCurve = (0.50f + drawAmount * 0.24f) * scale;

        for (int i = 0; i <= segs; i++) {
            float u = (float) i / segs;
            float s = u * 2.0f - 1.0f;
            float backCurve = (s * s) * bowCurve - (float) Math.pow(Math.abs(s), 5.0) * 0.16f * scale;
            arcPts[i] = center.add(bowUp.scale(s * bowHalfH)).add(fwd.scale(0.36f * scale - backCurve));
            innerArcPts[i] = center.add(bowUp.scale(s * bowHalfH * 0.88f)).add(fwd.scale(0.24f * scale - backCurve * 0.85f));
        }

        // 1. Внешняя золотая и внутренняя сапфировая дуги рекурсивного лука!
        drawRibbon(poseStack, java.util.Arrays.asList(arcPts), camPos, 0.13f * scale, r, g, b, a);
        drawRibbon(poseStack, java.util.Arrays.asList(innerArcPts), camPos, 0.06f * scale, 0.36f, 0.86f, 1.00f, a * 0.90f);

        // 2. Звёздная рукоять-щиток по центру лука
        Vec3 gripCenter = center.add(fwd.scale(0.42f * scale));
        drawStar3D(poseStack, gripCenter, 0.24f * scale, timeSec * 2.2f, 0.44f, 0.88f, 1.00f, a);

        // 3. Звёздные рога-навершия на концах лука
        Vec3 tipBot = arcPts[0];
        Vec3 tipTop = arcPts[segs];
        drawStar3D(poseStack, tipTop, 0.21f * scale, timeSec * 3.5f, 1.00f, 0.94f, 0.62f, a);
        drawStar3D(poseStack, tipBot, 0.21f * scale, -timeSec * 3.5f, 1.00f, 0.94f, 0.62f, a);

        // 4. Живая натянутая или вибрирующая после отпускания тетива!
        float stringBack = (0.10f + drawAmount * 0.92f) * scale + recoilVib * 0.16f * scale;
        Vec3 nockPos = center.subtract(fwd.scale(stringBack));
        drawConstellationLine(poseStack, tipTop, nockPos, camPos, 0.048f * scale, 0.56f, 0.94f, 1.00f, a);
        drawConstellationLine(poseStack, tipBot, nockPos, camPos, 0.048f * scale, 0.56f, 0.94f, 1.00f, a);

        // 5. Сияющая звёздная стрела (с оперением и наконечником-звездой!)
        if (drawAmount > 0.06f) {
            float arrowAlpha = Math.min(1.0f, drawAmount * 2.4f) * a;
            Vec3 arrowTip = nockPos.add(fwd.scale(1.55f * scale));
            drawBeam(poseStack, nockPos, arrowTip, 0.065f * scale, 1.00f, 0.96f, 0.74f, arrowAlpha);
            drawStar3D(poseStack, arrowTip, (0.20f + drawAmount * 0.16f) * scale, timeSec * 7.0f,
                    1.00f, 0.95f, 0.60f, arrowAlpha);
        }
    }

    /**
     * Живые вращающиеся 3D-рукава Спиральной Галактики (3 изогнутые ленты + мягкие галактические диски, ZERO облачных комков!).
     */
    public static void drawSpiralGalaxyArms(PoseStack poseStack, Vec3 center, Vec3 normal, Vec3 camPos,
                                            float radius, float spinRad, float timeSec,
                                            float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 ref = Math.abs(n.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(ref).normalize();
        Vec3 fwd = right.cross(n).normalize();

        // 1. Два мягких переливающихся диска туманности (внешний + внутренний со встречным вращением)
        drawAccretionDisk(poseStack, center, n, radius * 0.10f, radius * 1.05f, spinRad, 32, r, g, b, a * 0.78f);
        drawAccretionDisk(poseStack, center.add(n.scale(0.06)), n, radius * 0.08f, radius * 0.72f, -spinRad * 1.35f, 28,
                0.36f, 0.88f, 1.00f, a * 0.62f);

        // 2. Три плавно вьющихся 3D-рукава спиральной галактики (живые волны в пространстве!)
        for (int arm = 0; arm < 3; arm++) {
            double baseAng = spinRad + arm * (Math.PI * 2.0 / 3.0);
            List<Vec3> pts = new ArrayList<>(18);
            for (int s = 0; s <= 16; s++) {
                float f = s / 16.0f;
                double ang = baseAng + f * 3.15;
                double rad = radius * (0.12 + 0.92 * f);
                double waveY = Math.sin(f * Math.PI * 2.0 - timeSec * 3.5 + arm * 2.1) * (0.28 * radius * 0.25) * f;
                Vec3 p = center
                        .add(right.scale(Math.cos(ang) * rad))
                        .add(fwd.scale(Math.sin(ang) * rad))
                        .add(n.scale(waveY));
                pts.add(p);
            }
            float ar = arm == 0 ? 0.30f : (arm == 1 ? 1.00f : 0.96f);
            float ag = arm == 0 ? 0.88f : (arm == 1 ? 0.86f : 0.38f);
            float ab = arm == 0 ? 1.00f : (arm == 1 ? 0.42f : 0.84f);
            drawRibbon(poseStack, pts, camPos, radius * 0.22f, ar, ag, ab, a * 0.86f);
        }
    }

    /**
     * Обтекаемый сияющий конус-кома кометы, вытянутый строго назад от её головы вдоль вектора полёта!
     */
    public static void drawCometComa(PoseStack poseStack, Vec3 head, Vec3 flightDir,
                                     float length, float maxRadius, float timeSec,
                                     float r, float g, float b, float a) {
        Vec3 dir = flightDir.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : flightDir.normalize();
        Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(ref).normalize();
        Vec3 up = right.cross(dir).normalize();

        Vec3 tailEnd = head.subtract(dir.scale(length));
        int slices = 14;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int j = 0; j < slices; j++) {
            float u0 = (float) j / slices;
            float u1 = (float) (j + 1) / slices;
            double a0 = 2.0 * Math.PI * u0 + timeSec * 3.5;
            double a1 = 2.0 * Math.PI * u1 + timeSec * 3.5;

            Vec3 ring0 = right.scale(Math.cos(a0)).add(up.scale(Math.sin(a0)));
            Vec3 ring1 = right.scale(Math.cos(a1)).add(up.scale(Math.sin(a1)));

            Vec3 h0 = head.add(ring0.scale(maxRadius * 0.18));
            Vec3 h1 = head.add(ring1.scale(maxRadius * 0.18));
            Vec3 m0 = head.subtract(dir.scale(length * 0.28)).add(ring0.scale(maxRadius));
            Vec3 m1 = head.subtract(dir.scale(length * 0.28)).add(ring1.scale(maxRadius));
            Vec3 t0 = tailEnd.add(ring0.scale(maxRadius * 0.12));
            Vec3 t1 = tailEnd.add(ring1.scale(maxRadius * 0.12));

            // Передняя яркая корона кометы
            bb.addVertex(mat, (float) h0.x, (float) h0.y, (float) h0.z).setUv(u0, 0.0f).setColor(1f, 0.99f, 0.92f, a);
            bb.addVertex(mat, (float) h1.x, (float) h1.y, (float) h1.z).setUv(u1, 0.0f).setColor(1f, 0.99f, 0.92f, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(u1, 0.35f).setColor(r, g, b, a * 0.85f);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(u0, 0.35f).setColor(r, g, b, a * 0.85f);

            // Плавный сужающийся газовый шлейф
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(u0, 0.35f).setColor(r, g, b, a * 0.85f);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(u1, 0.35f).setColor(r, g, b, a * 0.85f);
            bb.addVertex(mat, (float) t1.x, (float) t1.y, (float) t1.z).setUv(u1, 1.0f).setColor(0.28f, 0.78f, 1.00f, 0.0f);
            bb.addVertex(mat, (float) t0.x, (float) t0.y, (float) t0.z).setUv(u0, 1.0f).setColor(0.28f, 0.78f, 1.00f, 0.0f);
        }
        flush(bb);
    }

    // =========================================================================
    // SECRET SCHOOLS 3D GEOMETRY: РУНИЧЕСКИЕ СКРИЖАЛИ, ШЕСТЕРНИ И 3D-ГОЛЕМЫ!
    // =========================================================================

    /**
     * Парящая резная 3D Руническая Скрижаль (ориентированная тонкая плита для шейдера aether_rune_glyph).
     */
    public static void drawRuneTablet(PoseStack poseStack, Vec3 center, Vec3 forwardDir,
                                      float halfW, float halfH, float halfD,
                                      float r, float g, float b, float a) {
        drawStoneSlab(poseStack, center, forwardDir, new Vec3(0, 1, 0), halfW, halfH, halfD, r, g, b, a);
    }

    /**
     * Вращающаяся 3D механическая шестерёнка конструкта (кольцо + 8 выступающих зубцов!).
     */
    public static void drawGearRing(PoseStack poseStack, Vec3 center, Vec3 normal,
                                    float radius, float rollRad,
                                    float r, float g, float b, float a) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
        Vec3 ref = Math.abs(n.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = n.cross(ref).normalize();
        Vec3 fwd = right.cross(n).normalize();

        drawAccretionDisk(poseStack, center, n, radius * 0.62f, radius * 0.88f, rollRad, 16, r, g, b, a);

        // 8 выступающих зубцов шестерни
        for (int i = 0; i < 8; i++) {
            float ang = rollRad + (float) (i * Math.PI * 0.25);
            Vec3 toothDir = right.scale(Math.cos(ang)).add(fwd.scale(Math.sin(ang)));
            Vec3 toothPos = center.add(toothDir.scale(radius * 0.96f));
            drawStoneSlab(poseStack, toothPos, toothDir, n, radius * 0.14f, radius * 0.08f, radius * 0.14f, r, g, b, a);
        }
    }

    /**
     * Полноценный анимированный 3D-Голем из кованой бронзы и цианового реактора!
     * kind: 0=Боец, 1=Артиллерист (турель), 2=Страж (башенный щит), 3=Камикадзе (мини), 4=Колосс (4.5м гигант!)
     */
    public static void drawGolemConstruct(PoseStack poseStack, Vec3 basePos, float yawRad, int kind,
                                          float walkPhase, float swingPhase, boolean overdriven, float env) {
        float sc = switch (kind) {
            case 4 -> 1.85f * env;  // Колосс!
            case 3 -> 0.56f * env;  // Мини-камикадзе
            case 2 -> 1.15f * env;  // Страж
            default -> 0.95f * env;
        };
        if (sc <= 0.05f) return;

        Vec3 fwd = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 right = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 up = new Vec3(0, 1, 0);

        float mr = overdriven ? 1.00f : 0.90f;
        float mg = overdriven ? 0.72f : 0.62f;
        float mb = overdriven ? 0.34f : 0.36f;

        if (kind == 1) {
            // 3D ГОЛЕМ-АРТИЛЛЕРИСТ (бронированный треножник + вращающаяся башня-пушка с реактором!)
            drawStoneSlab(poseStack, basePos.add(0, 0.32 * sc, 0), fwd, up, 0.68f * sc, 0.32f * sc, 0.68f * sc, mr * 0.75f, mg * 0.75f, mb * 0.8f, 0.96f);
            drawStoneSlab(poseStack, basePos.add(0, 0.95 * sc, 0), fwd, up, 0.42f * sc, 0.45f * sc, 0.42f * sc, mr, mg, mb, 0.96f);
            // Вращающаяся башня + длинный ствол пушки
            Vec3 turret = basePos.add(0, 1.55 * sc, 0);
            drawStoneSlab(poseStack, turret, fwd, up, 0.56f * sc, 0.38f * sc, 0.64f * sc, mr, mg, mb, 0.98f);
            float recoil = (float) Math.sin(swingPhase * Math.PI) * 0.25f * sc;
            drawStoneSlab(poseStack, turret.add(fwd.scale(0.85 * sc - recoil)), fwd, up, 0.22f * sc, 0.22f * sc, 0.75f * sc, 0.55f, 0.52f, 0.56f, 0.98f);
            // Светящееся циановое ядро-глаз пушки
            drawStoneSlab(poseStack, turret.add(fwd.scale(1.55 * sc - recoil)), fwd, up, 0.16f * sc, 0.16f * sc, 0.10f * sc, 0.15f, 0.92f, 1.00f, 1.0f);
            return;
        }

        // Ноги (шагающая анимация!)
        double legSwing = Math.sin(walkPhase) * 0.24 * sc;
        Vec3 leftLeg = basePos.add(right.scale(-0.36 * sc)).add(fwd.scale(legSwing)).add(0, 0.48 * sc, 0);
        Vec3 rightLeg = basePos.add(right.scale(0.36 * sc)).add(fwd.scale(-legSwing)).add(0, 0.48 * sc, 0);
        drawStoneSlab(poseStack, leftLeg, fwd, up, 0.24f * sc, 0.48f * sc, 0.26f * sc, mr * 0.78f, mg * 0.78f, mb * 0.80f, 0.96f);
        drawStoneSlab(poseStack, rightLeg, fwd, up, 0.24f * sc, 0.48f * sc, 0.26f * sc, mr * 0.78f, mg * 0.78f, mb * 0.80f, 0.96f);

        // Массивный бронированный торс + наплечники!
        Vec3 torso = basePos.add(0, 1.42 * sc, 0);
        drawStoneSlab(poseStack, torso, fwd, up, 0.72f * sc, 0.56f * sc, 0.44f * sc, mr, mg, mb, 0.98f);
        drawStoneSlab(poseStack, torso.add(right.scale(-0.82 * sc)).add(0, 0.34 * sc, 0), fwd, up, 0.34f * sc, 0.28f * sc, 0.42f * sc, mr * 1.1f, mg * 1.05f, mb, 0.98f);
        drawStoneSlab(poseStack, torso.add(right.scale(0.82 * sc)).add(0, 0.34 * sc, 0), fwd, up, 0.34f * sc, 0.28f * sc, 0.42f * sc, mr * 1.1f, mg * 1.05f, mb, 0.98f);

        // Пылающий циановый реактор в груди голема (blue >> red включает режим свечения в aether_golem_forge!)
        drawStoneSlab(poseStack, torso.add(fwd.scale(0.45 * sc)), fwd, up, 0.24f * sc, 0.24f * sc, 0.08f * sc, 0.14f, 0.92f, 1.00f, 1.0f);

        // Голова конструкта + сияющий визор-глаза!
        Vec3 head = torso.add(0, 0.80 * sc, 0);
        drawStoneSlab(poseStack, head, fwd, up, 0.34f * sc, 0.30f * sc, 0.34f * sc, mr * 0.92f, mg * 0.90f, mb * 0.92f, 0.98f);
        drawStoneSlab(poseStack, head.add(fwd.scale(0.35 * sc)).add(0, 0.04 * sc, 0), fwd, up, 0.24f * sc, 0.08f * sc, 0.05f * sc, 0.14f, 0.94f, 1.00f, 1.0f);

        // Мощные руки-молоты (взмах вверх-вперёд при ударе!)
        float punchLift = (float) Math.sin(swingPhase * Math.PI) * 0.85f * sc;
        float punchFwd = (float) Math.sin(swingPhase * Math.PI) * 0.65f * sc;
        Vec3 armL = torso.add(right.scale(-0.98 * sc)).add(fwd.scale(punchFwd + legSwing * 0.5)).add(0, -0.18 * sc + punchLift, 0);
        Vec3 armR = torso.add(right.scale(0.98 * sc)).add(fwd.scale(punchFwd - legSwing * 0.5)).add(0, -0.18 * sc + punchLift, 0);
        drawStoneSlab(poseStack, armL, fwd, up, 0.28f * sc, 0.64f * sc, 0.30f * sc, mr * 0.88f, mg * 0.86f, mb * 0.88f, 0.98f);
        drawStoneSlab(poseStack, armR, fwd, up, 0.28f * sc, 0.64f * sc, 0.30f * sc, mr * 0.88f, mg * 0.86f, mb * 0.88f, 0.98f);

        // Если это Голем-Страж — массивный 3D башенный щит перед ним!
        if (kind == 2) {
            Vec3 shieldPos = torso.add(fwd.scale(0.88 * sc)).add(0, -0.15 * sc, 0);
            drawStoneSlab(poseStack, shieldPos, fwd, up, 0.95f * sc, 1.05f * sc, 0.14f * sc, 0.96f, 0.72f, 0.32f, 0.98f);
            drawStoneSlab(poseStack, shieldPos.add(fwd.scale(0.15 * sc)), fwd, up, 0.28f * sc, 0.52f * sc, 0.05f * sc, 0.16f, 0.92f, 1.00f, 1.0f);
        }
    }

    // =========================================================================
    // LIGHTNING SCHOOL 3D GEOMETRY (v0.19.0):
    // 3D-КОПЬЁ МОЛНИИ, КАТУШКА ТЕСЛЫ И ПРОЦЕДУРНЫЙ 3D-ГРОЗОВОЙ ДРАКОН!
    // =========================================================================

    /**
     * Острое гранёное 3D-Копьё Молнии с раздвоенными крыльями-электродами у острия.
     */
    public static void drawThunderJavelin(PoseStack poseStack, Vec3 center, Vec3 dir,
                                          float length, float radius, float rollRad,
                                          float r, float g, float b, float a) {
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = fwd.cross(ref).normalize();
        Vec3 vAxis = fwd.cross(uAxis).normalize();

        // Центральный стержень-копьё (используем гранёную геометрию копья)
        drawIceLance(poseStack, center, fwd, length, radius, rollRad, r, g, b, a);

        // Два заострённых электро-крыла гарды, выгнутых вперёд вдоль копья!
        Vec3 guardBase = center.add(fwd.scale(length * 0.16));
        Vec3 wingL = guardBase.add(uAxis.scale(radius * 3.8)).add(fwd.scale(length * 0.28));
        Vec3 wingR = guardBase.subtract(uAxis.scale(radius * 3.8)).add(fwd.scale(length * 0.28));
        drawBeam(poseStack, guardBase, wingL, radius * 0.45f, 0.78f, 0.62f, 1.00f, a);
        drawBeam(poseStack, guardBase, wingR, radius * 0.45f, 0.78f, 0.62f, 1.00f, a);
    }

    /**
     * Колоссальный процедурный 3D-Грозовой Дракон из чистой молнии для ульты «Гнев Грозового Дракона»!
     * Состоит из извивающегося сегментированного 3D-тела (сужающаяся 6-гранная трубка-хребет),
     * скульптурной рогатой головы-дракона, сияющих глаз, двух длинных молниеносных усов и спинных гребней!
     */
    public static void drawLightningDragon(PoseStack poseStack, List<Vec3> spine, Vec3 camPos,
                                           float headRadius, float timeSec,
                                           float r, float g, float b, float a) {
        if (spine.size() < 4 || a <= 0.01f) return;

        int n = spine.size();
        int sides = 6;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 1. Сужающееся от мощной груди к острому хвосту 3D-тело дракона (spine[0] = хвост, spine[n-1] = голова!)
        for (int i = 0; i < n - 1; i++) {
            float f0 = (float) i / (n - 1);
            float f1 = (float) (i + 1) / (n - 1);

            Vec3 p0 = spine.get(i);
            Vec3 p1 = spine.get(i + 1);
            Vec3 tan0 = (i == 0 ? spine.get(1).subtract(p0) : spine.get(i + 1).subtract(spine.get(i - 1)));
            Vec3 tan1 = (i + 1 == n - 1 ? p1.subtract(p0) : spine.get(i + 2).subtract(p0));
            tan0 = tan0.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : tan0.normalize();
            tan1 = tan1.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : tan1.normalize();

            Vec3 ref0 = Math.abs(tan0.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 rA0 = tan0.cross(ref0).normalize();
            Vec3 rB0 = rA0.cross(tan0).normalize();

            Vec3 ref1 = Math.abs(tan1.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 rA1 = tan1.cross(ref1).normalize();
            Vec3 rB1 = rA1.cross(tan1).normalize();

            // Профиль тела дракона: острый хвост -> широкая грудь (f ~ 0.82) -> шея -> голова!
            float rad0 = headRadius * (0.14f + 0.86f * (float) Math.sin(Math.pow(f0, 0.72) * Math.PI * 0.88));
            float rad1 = headRadius * (0.14f + 0.86f * (float) Math.sin(Math.pow(f1, 0.72) * Math.PI * 0.88));

            for (int j = 0; j < sides; j++) {
                float u0 = (float) j / sides;
                float u1 = (float) (j + 1) / sides;
                double a0 = 2.0 * Math.PI * u0 + timeSec * 1.4;
                double a1 = 2.0 * Math.PI * u1 + timeSec * 1.4;

                Vec3 q00 = p0.add(rA0.scale(Math.cos(a0) * rad0)).add(rB0.scale(Math.sin(a0) * rad0));
                Vec3 q10 = p0.add(rA0.scale(Math.cos(a1) * rad0)).add(rB0.scale(Math.sin(a1) * rad0));
                Vec3 q11 = p1.add(rA1.scale(Math.cos(a1) * rad1)).add(rB1.scale(Math.sin(a1) * rad1));
                Vec3 q01 = p1.add(rA1.scale(Math.cos(a0) * rad1)).add(rB1.scale(Math.sin(a0) * rad1));

                bb.addVertex(mat, (float) q00.x, (float) q00.y, (float) q00.z).setUv(u0, f0 * 4.0f).setColor(r, g, b, a * (0.35f + 0.65f * f0));
                bb.addVertex(mat, (float) q10.x, (float) q10.y, (float) q10.z).setUv(u1, f0 * 4.0f).setColor(r, g, b, a * (0.35f + 0.65f * f0));
                bb.addVertex(mat, (float) q11.x, (float) q11.y, (float) q11.z).setUv(u1, f1 * 4.0f).setColor(r, g, b, a * (0.35f + 0.65f * f1));
                bb.addVertex(mat, (float) q01.x, (float) q01.y, (float) q01.z).setUv(u0, f1 * 4.0f).setColor(r, g, b, a * (0.35f + 0.65f * f1));
            }
        }
        flush(bb);

        // 2. Скульптурная Рогатая Голова Грозового Дракона + длинные искрящиеся рога и усы!
        Vec3 headPos = spine.get(n - 1);
        Vec3 neckPos = spine.get(n - 2);
        Vec3 fwd = headPos.subtract(neckPos);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : fwd.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(ref).normalize();
        Vec3 up = right.cross(fwd).normalize();

        // Вытянутая заострённая морда + нижняя пасть дракона
        drawIceLance(poseStack, headPos.add(fwd.scale(headRadius * 0.85)), fwd,
                headRadius * 2.8f, headRadius * 0.82f, 0.4f, 0.82f, 0.96f, 1.00f, a);
        drawIceLance(poseStack, headPos.add(fwd.scale(headRadius * 0.55)).subtract(up.scale(headRadius * 0.48)),
                fwd.subtract(up.scale(0.24)).normalize(),
                headRadius * 2.1f, headRadius * 0.52f, 0.0f, 0.42f, 0.86f, 1.00f, a * 0.92f);

        // Два огромных ветвящихся рога дракона назад и вверх!
        Vec3 hornDirL = fwd.scale(-0.75).add(up.scale(0.62)).add(right.scale(-0.46)).normalize();
        Vec3 hornDirR = fwd.scale(-0.75).add(up.scale(0.62)).add(right.scale(0.46)).normalize();
        drawIceLance(poseStack, headPos.add(up.scale(headRadius * 0.55)).add(right.scale(-headRadius * 0.45)),
                hornDirL, headRadius * 3.1f, headRadius * 0.28f, 0.2f, 0.86f, 0.72f, 1.00f, a);
        drawIceLance(poseStack, headPos.add(up.scale(headRadius * 0.55)).add(right.scale(headRadius * 0.45)),
                hornDirR, headRadius * 3.1f, headRadius * 0.28f, -0.2f, 0.86f, 0.72f, 1.00f, a);

        // Длинные вьющиеся электрические усы-молнии, развевающиеся от морды!
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 wStart = headPos.add(fwd.scale(headRadius * 1.15)).add(right.scale(sgn * headRadius * 0.55));
            Vec3 wEnd = headPos.subtract(fwd.scale(headRadius * 3.4)).add(right.scale(sgn * headRadius * 2.8))
                    .add(up.scale(Math.sin(timeSec * 12.0 + sgn) * headRadius * 0.8));
            drawLightningBolt(poseStack, wStart, wEnd, camPos, headRadius * 0.18f, 6, (long) (timeSec * 18) + sgn * 17L,
                    0.50f, 0.94f, 1.00f, a * 0.95f);
        }

        // 3. Два гигантских разрядных крыла-дуги на груди дракона + спинные электрические гребни!
        int chestIdx = Math.max(1, (int) (n * 0.72));
        Vec3 chestPos = spine.get(chestIdx);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            double flap = Math.sin(timeSec * 11.0) * headRadius * 1.1;
            Vec3 wingTip = chestPos
                    .add(right.scale(sgn * headRadius * 4.8))
                    .add(up.scale(headRadius * 1.5 + flap))
                    .subtract(fwd.scale(headRadius * 1.8));
            Vec3 wingMid = chestPos
                    .add(right.scale(sgn * headRadius * 2.5))
                    .add(up.scale(headRadius * 1.2 + flap * 0.5))
                    .subtract(fwd.scale(headRadius * 0.4));
            drawLightningBolt(poseStack, chestPos, wingMid, camPos, headRadius * 0.34f, 5, (long) (timeSec * 20) + sgn * 31L,
                    0.34f, 0.88f, 1.00f, a * 0.96f);
            drawLightningBolt(poseStack, wingMid, wingTip, camPos, headRadius * 0.24f, 5, (long) (timeSec * 20) + sgn * 53L,
                    0.82f, 0.68f, 1.00f, a * 0.92f);
            // Вторая нижняя дуга пера крыла
            Vec3 featherEnd = chestPos.add(right.scale(sgn * headRadius * 3.5)).subtract(fwd.scale(headRadius * 3.2)).add(up.scale(flap * 0.6));
            drawLightningBolt(poseStack, wingMid, featherEnd, camPos, headRadius * 0.16f, 4, (long) (timeSec * 22) + sgn * 71L,
                    0.55f, 0.95f, 1.00f, a * 0.82f);
        }
    }

    // =========================================================================
    // SCULPTED EARTH CRAG MONOLITHS & JAGGED ROCK CLUSTERS (v0.20.0)
    // =========================================================================

    /**
     * Скульптурный 5-гранный скальный монолит со скошенной пирамидальной вершиной,
     * природной асимметрией граней и резкой светотенью (заменяет скучные прямоугольные коробки!).
     */
    public static void drawCragMonolith(PoseStack poseStack, Vec3 base, float radiusBottom, float radiusTop,
                                        float height, float yawRad, float tiltX, float tiltZ,
                                        float r, float g, float b, float a) {
        if (height <= 0.04f || a <= 0.01f) return;
        int sides = 5;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float shoulderH = height * 0.76f;
        float skewX = (float) Math.cos(yawRad * 1.4f) * radiusTop * 0.25f;
        float skewZ = (float) Math.sin(yawRad * 1.4f) * radiusTop * 0.25f;
        Vec3 apex = base.add(tiltX * height + skewX, height, tiltZ * height + skewZ);

        for (int i = 0; i < sides; i++) {
            float a0 = yawRad + (float) (2.0 * Math.PI * i / sides);
            float a1 = yawRad + (float) (2.0 * Math.PI * (i + 1) / sides);
            float midAng = (a0 + a1) * 0.5f;

            float asym0 = 0.84f + 0.26f * (float) Math.sin(i * 2.4 + yawRad);
            float asym1 = 0.84f + 0.26f * (float) Math.sin(((i + 1) % sides) * 2.4 + yawRad);
            float sh0 = shoulderH * (0.90f + 0.16f * (float) Math.cos(i * 1.8 + yawRad));
            float sh1 = shoulderH * (0.90f + 0.16f * (float) Math.cos(((i + 1) % sides) * 1.8 + yawRad));

            float nDotL = (float) (Math.cos(midAng) * 0.62 + Math.sin(midAng) * 0.78);
            float shade = 0.52f + 0.54f * (0.5f + 0.5f * nDotL);
            if (i % 2 == 0) shade = Math.min(1.06f, shade * 1.07f);

            float fr = Math.min(1f, r * shade);
            float fg = Math.min(1f, g * shade);
            float fb = Math.min(1f, b * shade);

            Vec3 b0 = base.add(Math.cos(a0) * radiusBottom * asym0, 0, Math.sin(a0) * radiusBottom * asym0);
            Vec3 b1 = base.add(Math.cos(a1) * radiusBottom * asym1, 0, Math.sin(a1) * radiusBottom * asym1);
            Vec3 m0 = base.add(tiltX * sh0 + Math.cos(a0) * radiusTop * asym0, sh0, tiltZ * sh0 + Math.sin(a0) * radiusTop * asym0);
            Vec3 m1 = base.add(tiltX * sh1 + Math.cos(a1) * radiusTop * asym1, sh1, tiltZ * sh1 + Math.sin(a1) * radiusTop * asym1);

            // Основное тело скалы (темнее у корня в земле)
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(fr * 0.68f, fg * 0.68f, fb * 0.68f, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(fr * 0.68f, fg * 0.68f, fb * 0.68f, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.75f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.75f).setColor(fr, fg, fb, a);

            // Заострённая скошенная вершина утеса
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.75f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.75f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(Math.min(1f, fr * 1.12f), Math.min(1f, fg * 1.14f), Math.min(1f, fb * 1.08f), a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(Math.min(1f, fr * 1.12f), Math.min(1f, fg * 1.14f), Math.min(1f, fb * 1.08f), a);
        }
        flush(bb);
    }

    // =========================================================================
    // RUNE SCHOOL v0.21.0 3D GEOMETRY: КРУТЯЩИЙСЯ ДВУСТОРОННИЙ 3D-РУННЫЙ ТОПОР!
    // =========================================================================

    /**
     * Скульптурный крутящийся двусторонний 3D-Рунный Топор (древко + два широких изогнутых
     * полумесяца-лезвия + наконечник-шип), вращающийся вокруг поперечной оси по мере полёта!
     */
    public static void drawSpinningRuneAxe(PoseStack poseStack, Vec3 center, Vec3 flightDir,
                                           float spinRad, float scale,
                                           float r, float g, float b, float a) {
        Vec3 fwd = flightDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flightDir.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = fwd.cross(upRef).normalize();
        Vec3 up = side.cross(fwd).normalize();

        // Вращаем локальные оси топора в вертикальной плоскости полёта (fwd / up) на угол spinRad!
        double c = Math.cos(spinRad), s = Math.sin(spinRad);
        Vec3 shaftDir = up.scale(c).add(fwd.scale(s)).normalize();
        Vec3 bladeDir = fwd.scale(c).subtract(up.scale(s)).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 1. 4-гранное руническое древко топора
        Vec3 hBot = center.subtract(shaftDir.scale(0.95 * scale));
        Vec3 hTop = center.add(shaftDir.scale(1.10 * scale));
        float shR = 0.08f * scale;
        Vec3[] dirs = {bladeDir, side, bladeDir.scale(-1), side.scale(-1)};
        for (int i = 0; i < 4; i++) {
            Vec3 d0 = dirs[i].scale(shR), d1 = dirs[(i + 1) % 4].scale(shR);
            float sh = (i % 2 == 0) ? 0.55f : 0.85f;
            Vec3 b0 = hBot.add(d0), b1 = hBot.add(d1);
            Vec3 t0 = hTop.add(d0), t1 = hTop.add(d1);
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(r * sh * 0.45f, g * sh * 0.45f, b * sh * 0.45f, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(r * sh * 0.45f, g * sh * 0.45f, b * sh * 0.45f, a);
            bb.addVertex(mat, (float) t1.x, (float) t1.y, (float) t1.z).setUv(1f, 1f).setColor(r * sh * 0.72f, g * sh * 0.72f, b * sh * 0.72f, a);
            bb.addVertex(mat, (float) t0.x, (float) t0.y, (float) t0.z).setUv(0f, 1f).setColor(r * sh * 0.72f, g * sh * 0.72f, b * sh * 0.72f, a);
        }

        // 2. ДВА СИММЕТРИЧНЫХ ШИРОКИХ ИЗОГНУТЫХ ЛЕЗВИЯ СЕКИРЫ (спереди и сзади обуха!)
        Vec3 headAnchor = center.add(shaftDir.scale(0.55 * scale));
        int segs = 6;
        float thick = 0.10f * scale;
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 outDir = bladeDir.scale(sgn);
            for (int i = 0; i < segs; i++) {
                float u0 = (float) i / segs;
                float u1 = (float) (i + 1) / segs;
                float ang0 = (u0 - 0.5f) * 2.15f;
                float ang1 = (u1 - 0.5f) * 2.15f;

                float reach0 = (0.45f + 0.56f * (float) Math.sin(u0 * Math.PI)) * scale;
                float reach1 = (0.45f + 0.56f * (float) Math.sin(u1 * Math.PI)) * scale;
                float hOff0 = (float) Math.sin(ang0) * 0.74f * scale;
                float hOff1 = (float) Math.sin(ang1) * 0.74f * scale;

                Vec3 sp0 = headAnchor.add(shaftDir.scale(hOff0 * 0.42)).add(outDir.scale(0.10 * scale));
                Vec3 sp1 = headAnchor.add(shaftDir.scale(hOff1 * 0.42)).add(outDir.scale(0.10 * scale));
                Vec3 ed0 = headAnchor.add(shaftDir.scale(hOff0)).add(outDir.scale(reach0));
                Vec3 ed1 = headAnchor.add(shaftDir.scale(hOff1)).add(outDir.scale(reach1));

                Vec3 sp0A = sp0.add(side.scale(thick)), sp1A = sp1.add(side.scale(thick));
                Vec3 sp0B = sp0.subtract(side.scale(thick)), sp1B = sp1.subtract(side.scale(thick));

                // Правая грань лезвия (сверкающая режущая кромка!)
                bb.addVertex(mat, (float) sp0A.x, (float) sp0A.y, (float) sp0A.z).setUv(0f, u0).setColor(r * 0.72f, g * 0.72f, b * 0.72f, a);
                bb.addVertex(mat, (float) ed0.x,  (float) ed0.y,  (float) ed0.z).setUv(1f, u0).setColor(1.0f, 0.98f, 0.96f, a);
                bb.addVertex(mat, (float) ed1.x,  (float) ed1.y,  (float) ed1.z).setUv(1f, u1).setColor(1.0f, 0.98f, 0.96f, a);
                bb.addVertex(mat, (float) sp1A.x, (float) sp1A.y, (float) sp1A.z).setUv(0f, u1).setColor(r * 0.72f, g * 0.72f, b * 0.72f, a);

                // Левая грань лезвия
                bb.addVertex(mat, (float) sp0B.x, (float) sp0B.y, (float) sp0B.z).setUv(0f, u0).setColor(r * 0.55f, g * 0.55f, b * 0.55f, a);
                bb.addVertex(mat, (float) sp1B.x, (float) sp1B.y, (float) sp1B.z).setUv(0f, u1).setColor(r * 0.55f, g * 0.55f, b * 0.55f, a);
                bb.addVertex(mat, (float) ed1.x,  (float) ed1.y,  (float) ed1.z).setUv(1f, u1).setColor(Math.min(1f, r + 0.35f), Math.min(1f, g + 0.35f), Math.min(1f, b + 0.35f), a);
                bb.addVertex(mat, (float) ed0.x,  (float) ed0.y,  (float) ed0.z).setUv(1f, u0).setColor(Math.min(1f, r + 0.35f), Math.min(1f, g + 0.35f), Math.min(1f, b + 0.35f), a);
            }
        }
        flush(bb);
    }

    // =========================================================================
    // EPIC ILLUSION SCHOOL 3D GEOMETRY (v0.22.0):
    // ЗЕРКАЛЬНЫЕ ПАНЕЛИ, 3D-ПРИЗРАЧНЫЕ КЛОНЫ, ВСЕВИДЯЩЕЕ ОКО И ПСИ-КЛИНКИ!
    // =========================================================================

    /**
     * Скульптурная 6-гранная скошенная 3D-панель зеркального стекла (заострённый кристальный силуэт)
     * для Психических Клеток, Раскола Сознания и Зеркального Лабиринта!
     */
    public static void drawMirrorGlassPane(PoseStack poseStack, Vec3 center, Vec3 facingNormal,
                                           float halfW, float halfH, float thick,
                                           float r, float g, float b, float a) {
        if (halfW <= 0.02f || halfH <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = facingNormal.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : facingNormal.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 6-точечный кристальный силуэт зеркала: заострённая вершина, широкие плечи, заострённый низ!
        float midH = halfH * 0.66f;
        Vec3[] contour = {
                center.add(up.scale(halfH)),
                center.add(right.scale(halfW)).add(up.scale(midH)),
                center.add(right.scale(halfW)).subtract(up.scale(midH)),
                center.subtract(up.scale(halfH)),
                center.subtract(right.scale(halfW)).subtract(up.scale(midH)),
                center.subtract(right.scale(halfW)).add(up.scale(midH))
        };

        // Передняя и задняя зеркальные грани (веером из 4 квадов + фаска!)
        for (int face = -1; face <= 1; face += 2) {
            Vec3 off = fwd.scale(face * thick * 0.5f);
            float sh = face > 0 ? 1.0f : 0.84f;
            Vec3 p0 = contour[0].add(off), p1 = contour[1].add(off), p2 = contour[2].add(off);
            Vec3 p3 = contour[3].add(off), p4 = contour[4].add(off), p5 = contour[5].add(off);

            // Центральное прямоугольное полотно зеркала
            bb.addVertex(mat, (float) p5.x, (float) p5.y, (float) p5.z).setUv(0f, 0.82f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p4.x, (float) p4.y, (float) p4.z).setUv(0f, 0.18f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1f, 0.18f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.82f).setColor(r * sh, g * sh, b * sh, a);

            // Верхний кристальный фронтон зеркала
            bb.addVertex(mat, (float) p5.x, (float) p5.y, (float) p5.z).setUv(0f, 0.82f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.82f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0.5f, 1.0f).setColor(1f, 0.96f, 1f, a);
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0.5f, 1.0f).setColor(1f, 0.96f, 1f, a);

            // Нижний кристальный острый край
            bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0.5f, 0.0f).setColor(1f, 0.96f, 1f, a);
            bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0.5f, 0.0f).setColor(1f, 0.96f, 1f, a);
            bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1f, 0.18f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) p4.x, (float) p4.y, (float) p4.z).setUv(0f, 0.18f).setColor(r * sh, g * sh, b * sh, a);
        }

        // Светящаяся боковая фаска-оправа по периметру зеркала
        Vec3 offF = fwd.scale(thick * 0.5f);
        Vec3 offB = fwd.scale(-thick * 0.5f);
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            Vec3 f0 = contour[i].add(offF), f1 = contour[j].add(offF);
            Vec3 b0 = contour[i].add(offB), b1 = contour[j].add(offB);
            bb.addVertex(mat, (float) f0.x, (float) f0.y, (float) f0.z).setUv(0f, 0f).setColor(0.95f, 0.90f, 1.0f, a);
            bb.addVertex(mat, (float) f1.x, (float) f1.y, (float) f1.z).setUv(1f, 0f).setColor(0.95f, 0.90f, 1.0f, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 1f).setColor(0.55f, 0.94f, 1.0f, a);
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 1f).setColor(0.55f, 0.94f, 1.0f, a);
        }
        flush(bb);
    }

    /**
     * Изящный 3D-Призрачный Фантом в развевающейся мантии (заменил угловатого "человечка" из кирпичей!):
     * - Плавная коническая мантия-силуэт с волнистым подолом из преломляющегося стекла
     * - Скульптурная зеркальная маска-капюшон с сияющим ореолом
     * - 2 плавных призрачных рукава-шлейфа и парящая диадема-искра!
     */
    public static void drawPhantomClone(PoseStack poseStack, Vec3 feetPos, float yawRad, float walkPhase,
                                        float scale, float r, float g, float b, float a) {
        if (scale <= 0.05f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        float hover = (0.14f + (float) Math.sin(walkPhase * 0.9f) * 0.07f) * scale;
        Vec3 base = feetPos.add(0, hover, 0);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 1. Плавная 8-гранная струящаяся мантия фантома (широкий волнистый подол -> узкие плечи -> капюшон!)
        int sides = 8;
        float[] ringY   = {0.00f, 0.58f, 1.18f, 1.56f, 1.98f};
        float[] ringRad = {0.48f, 0.34f, 0.28f, 0.23f, 0.03f};
        float[] ringAlp = {0.18f, 0.72f, 0.94f, 0.96f, 0.85f};
        float[] ringLag = {-0.26f, -0.10f, 0.00f, 0.04f, -0.05f}; // подол чуть отстаёт в полёте!

        for (int s = 0; s < ringY.length - 1; s++) {
            float y0 = ringY[s] * scale, y1 = ringY[s + 1] * scale;
            float r0 = ringRad[s] * scale, r1 = ringRad[s + 1] * scale;
            float a0 = ringAlp[s] * a, a1 = ringAlp[s + 1] * a;
            Vec3 lag0 = fwd.scale(ringLag[s] * scale);
            Vec3 lag1 = fwd.scale(ringLag[s + 1] * scale);

            for (int i = 0; i < sides; i++) {
                float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
                double ang0 = yawRad + 2.0 * Math.PI * u0;
                double ang1 = yawRad + 2.0 * Math.PI * u1;

                // Лёгкая призрачная рябь на подоле мантии
                float w0 = (s == 0 ? (float) Math.sin(walkPhase * 1.6 + i * 1.4) * 0.08f * scale : 0f);
                float w1 = (s == 0 ? (float) Math.sin(walkPhase * 1.6 + (i + 1) * 1.4) * 0.08f * scale : 0f);

                Vec3 p00 = base.add(lag0).add(Math.cos(ang0) * (r0 + w0), y0, Math.sin(ang0) * (r0 + w0));
                Vec3 p10 = base.add(lag0).add(Math.cos(ang1) * (r0 + w1), y0, Math.sin(ang1) * (r0 + w1));
                Vec3 p11 = base.add(lag1).add(Math.cos(ang1) * r1, y1, Math.sin(ang1) * r1);
                Vec3 p01 = base.add(lag1).add(Math.cos(ang0) * r1, y1, Math.sin(ang0) * r1);

                float sh = 0.78f + 0.24f * (float) Math.cos(ang0 - yawRad);
                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, ringY[s] * 0.5f).setColor(r * sh, g * sh, b, a0);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, ringY[s] * 0.5f).setColor(r * sh, g * sh, b, a0);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, ringY[s + 1] * 0.5f).setColor(r * sh, g * sh, b, a1);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, ringY[s + 1] * 0.5f).setColor(r * sh, g * sh, b, a1);
            }
        }
        flush(bb);

        // 2. Скульптурная зеркальная маска-визор на лице фантома + два изящных кристальных крыла-рукава!
        Vec3 maskPos = base.add(fwd.scale(0.24 * scale)).add(0, 1.56 * scale, 0);
        drawMirrorGlassPane(poseStack, maskPos, fwd, 0.16f * scale, 0.22f * scale, 0.03f * scale,
                1.00f, 0.96f, 1.00f, a * 0.96f);

        for (int sgn = -1; sgn <= 1; sgn += 2) {
            float sway = (float) Math.sin(walkPhase + sgn * 1.2f) * 0.14f;
            Vec3 wingPos = base.add(right.scale(sgn * 0.42 * scale)).add(fwd.scale((0.06 + sway) * scale)).add(0, 1.12 * scale, 0);
            Vec3 wingNorm = right.scale(sgn * 0.72).add(fwd.scale(0.68)).normalize();
            drawMirrorGlassPane(poseStack, wingPos, wingNorm, 0.14f * scale, 0.48f * scale, 0.025f * scale,
                    sgn > 0 ? 0.42f : 0.94f, sgn > 0 ? 0.96f : 0.44f, 1.00f, a * 0.85f);
        }
    }

    /**
     * Замысловатая 4D-зрительная иллюзия «КУБ БЕЗ ГРАНЕЙ» (Настоящий 4-мерный Тессеракт)!
     * - 16 вершин и 32 ребра гиперкуба в 4D (x,y,z,w), непрерывно вращающиеся в плоскостях XW, YW, ZW
     *   и проецируемые в 3D: внутренний куб плавно выворачивается наизнанку сквозь внешний!
     * - НОЛЬ сплошных граней — только парящие сияющие грани-рёбра, оптические перекрестья и узлы-искры!
     */
    public static void drawImpossibleTesseract(PoseStack poseStack, Vec3 center, float radius,
                                               float timeSec, float r1, float g1, float b1,
                                               float r2, float g2, float b2, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;

        // 1. Генерируем 16 вершин 4D гиперкуба {-1, +1}^4 и вращаем их сразу в 4 плоскостях!
        Vec3[] v3 = new Vec3[16];
        float[] wDepth = new float[16];
        double aXW = timeSec * 0.92;
        double aYW = timeSec * 0.64;
        double aXZ = timeSec * 0.55;
        double aZW = timeSec * 0.42;

        double cXW = Math.cos(aXW), sXW = Math.sin(aXW);
        double cYW = Math.cos(aYW), sYW = Math.sin(aYW);
        double cXZ = Math.cos(aXZ), sXZ = Math.sin(aXZ);
        double cZW = Math.cos(aZW), sZW = Math.sin(aZW);

        for (int i = 0; i < 16; i++) {
            double x = ((i & 1) == 0) ? -1.0 : 1.0;
            double y = ((i & 2) == 0) ? -1.0 : 1.0;
            double z = ((i & 4) == 0) ? -1.0 : 1.0;
            double w = ((i & 8) == 0) ? -1.0 : 1.0;

            // Вращение в 4D-плоскости XW (выворачивает внутренний куб сквозь внешний!)
            double nx = x * cXW - w * sXW;
            double nw = x * sXW + w * cXW;
            x = nx; w = nw;

            // Вращение в 4D-плоскости YW
            double ny = y * cYW - w * sYW;
            nw = y * sYW + w * cYW;
            y = ny; w = nw;

            // Вращение в 4D-плоскости ZW
            double nz = z * cZW - w * sZW;
            nw = z * sZW + w * cZW;
            z = nz; w = nw;

            // Классическое 3D-вращение в XZ
            nx = x * cXZ - z * sXZ;
            nz = x * sXZ + z * cXZ;
            x = nx; z = nz;

            // Стереографическая проекция 4D -> 3D (расстояние наблюдателя по 4-й оси = 2.65)
            double proj = 1.65 / (2.65 - w);
            v3[i] = center.add(x * proj * radius, y * proj * radius, z * proj * radius);
            wDepth[i] = (float) ((w + 1.5) / 3.0); // 0..1 для перелива цвета!
        }

        // 2. Рисуем все 32 ребра гиперкуба (пары вершин, отличающиеся ровно на 1 бит!) — БЕЗ СПЛОШНЫХ ГРАНЕЙ!
        for (int i = 0; i < 16; i++) {
            for (int bit = 0; bit < 4; bit++) {
                int j = i | (1 << bit);
                if (j <= i) continue;

                boolean is4DEdge = (bit == 3); // Соединительные рёбра между "внутренним" и "внешним" кубами
                float mixT = Math.max(0f, Math.min(1f, (wDepth[i] + wDepth[j]) * 0.5f));
                float cr = is4DEdge ? 0.98f : (r1 * (1f - mixT) + r2 * mixT);
                float cg = is4DEdge ? 0.94f : (g1 * (1f - mixT) + g2 * mixT);
                float cb = is4DEdge ? 1.00f : (b1 * (1f - mixT) + b2 * mixT);
                float thick = (is4DEdge ? 0.048f : 0.072f) * Math.max(0.65f, radius * 0.55f);

                drawBeam(poseStack, v3[i], v3[j], thick, cr, cg, cb, a * (is4DEdge ? 0.88f : 0.96f));
            }
        }

        // 3. Вложенный контр-вращающийся невозможный каркасный октаэдр внутри центра Тессеракта!
        float innerR = radius * 0.42f;
        Vec3[] oct = new Vec3[6];
        double oa = -timeSec * 1.45;
        double co = Math.cos(oa), so = Math.sin(oa);
        oct[0] = center.add(0, innerR, 0);
        oct[1] = center.add(0, -innerR, 0);
        oct[2] = center.add(co * innerR, 0, so * innerR);
        oct[3] = center.add(-so * innerR, 0, co * innerR);
        oct[4] = center.add(-co * innerR, 0, -so * innerR);
        oct[5] = center.add(so * innerR, 0, -co * innerR);
        for (int k = 2; k < 6; k++) {
            int nxt = (k == 5) ? 2 : (k + 1);
            drawBeam(poseStack, oct[0], oct[k], 0.036f * radius, 1.00f, 0.94f, 1.00f, a * 0.92f);
            drawBeam(poseStack, oct[1], oct[k], 0.036f * radius, 1.00f, 0.94f, 1.00f, a * 0.92f);
            drawBeam(poseStack, oct[k], oct[nxt], 0.042f * radius, r2, g2, b2, a * 0.92f);
        }
    }

    /**
     * Парящее 3D Всевидящее Гипнотическое Око (для шейдера ModShaders.MIND_EYE).
     */
    public static void drawHypnoticEye3D(PoseStack poseStack, Vec3 center, Vec3 normal, float radius,
                                         float spinRad, float r, float g, float b, float a) {
        drawMagicRing(poseStack, center, normal, radius, spinRad, r, g, b, a);
    }

    /**
     * Изящный 3D-Психический Клинок из преломлённого зеркального стекла (острое копьё + 2 плавника-призмы).
     */
    public static void drawPsychicBlade(PoseStack poseStack, Vec3 center, Vec3 dir, float length, float radius,
                                        float rollRad, float r, float g, float b, float a) {
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = fwd.cross(ref).normalize();
        Vec3 vAxis = fwd.cross(uAxis).normalize();

        drawIceLance(poseStack, center, fwd, length, radius, rollRad, r, g, b, a);
        // Две тонкие призматические кромки-лезвия сбоку
        Vec3 back = center.subtract(fwd.scale(length * 0.18));
        Vec3 finA = center.add(uAxis.scale(radius * 3.4)).subtract(fwd.scale(length * 0.36));
        Vec3 finB = center.subtract(uAxis.scale(radius * 3.4)).subtract(fwd.scale(length * 0.36));
        drawBeam(poseStack, back, finA, radius * 0.36f, 0.44f, 0.96f, 1.00f, a * 0.92f);
        drawBeam(poseStack, back, finB, radius * 0.36f, 0.96f, 0.42f, 1.00f, a * 0.92f);
    }

    // =========================================================================
    // MYTHIC DEATH SCHOOL 3D GEOMETRY (v0.23.0):
    // 3D КРОВАВАЯ КОСА, ИЗОГНУТЫЕ КОСТЯНЫЕ РЁБРА, КРОВАВЫЕ НИТИ И МОНОЛИТ ЧЕРЕПА!
    // =========================================================================

    /**
     * Скульптурная 3D Боевая Коса Смерти (длинное костяно-обсидиановое древко + изогнутый
     * серповидный багрово-костяной клинок + острый шип-противовес!).
     */
    public static void drawDeathScythe(PoseStack poseStack, Vec3 pivot, Vec3 handleDir, Vec3 bladeSideDir,
                                       float length, float bladeScale, float r, float g, float b, float a) {
        Vec3 fwd = handleDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : handleDir.normalize();
        Vec3 side = bladeSideDir.lengthSqr() < 1e-6 ? fwd.cross(new Vec3(0, 1, 0)).normalize() : bladeSideDir.normalize();
        Vec3 up = side.cross(fwd).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 1. Тёмно-костяное древко косы
        Vec3 sStart = pivot.add(fwd.scale(0.30));
        Vec3 sEnd = pivot.add(fwd.scale(length));
        float shR = 0.085f * bladeScale;
        Vec3[] dirs = {side, up, side.scale(-1), up.scale(-1)};
        for (int i = 0; i < 4; i++) {
            Vec3 d0 = dirs[i].scale(shR), d1 = dirs[(i + 1) % 4].scale(shR);
            float sh = (i % 2 == 0) ? 0.55f : 0.88f;
            Vec3 p0 = sStart.add(d0), p1 = sStart.add(d1);
            Vec3 q0 = sEnd.add(d0),   q1 = sEnd.add(d1);
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0f).setColor(0.28f * sh, 0.24f * sh, 0.24f * sh, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0f).setColor(0.28f * sh, 0.24f * sh, 0.24f * sh, a);
            bb.addVertex(mat, (float) q1.x, (float) q1.y, (float) q1.z).setUv(1f, 1f).setColor(0.86f * sh, 0.80f * sh, 0.72f * sh, a);
            bb.addVertex(mat, (float) q0.x, (float) q0.y, (float) q0.z).setUv(0f, 1f).setColor(0.86f * sh, 0.80f * sh, 0.72f * sh, a);
        }

        // 2. Длинный изогнутый серповидный КЛИНОК КОСЫ (8 сегментов с бритвенной внутренней кромкой!)
        Vec3 neck = pivot.add(fwd.scale(length - 0.12f * bladeScale));
        int segs = 8;
        float thick = 0.10f * bladeScale;
        for (int i = 0; i < segs; i++) {
            float u0 = (float) i / segs;
            float u1 = (float) (i + 1) / segs;

            // Внешний обух серпа выгибается вперёд, затем загибается острым крюком назад!
            float reach0 = (u0 * 2.55f) * bladeScale;
            float reach1 = (u1 * 2.55f) * bladeScale;
            float curve0 = ((float) Math.sin(u0 * Math.PI * 0.82) * 0.62f - u0 * u0 * 1.15f) * bladeScale;
            float curve1 = ((float) Math.sin(u1 * Math.PI * 0.82) * 0.62f - u1 * u1 * 1.15f) * bladeScale;
            float w0 = (0.58f * (1.0f - u0 * 0.88f)) * bladeScale;
            float w1 = (0.58f * (1.0f - u1 * 0.88f)) * bladeScale;

            Vec3 spine0 = neck.add(side.scale(reach0)).add(fwd.scale(curve0 + w0));
            Vec3 spine1 = neck.add(side.scale(reach1)).add(fwd.scale(curve1 + w1));
            Vec3 edge0  = neck.add(side.scale(reach0)).add(fwd.scale(curve0));
            Vec3 edge1  = neck.add(side.scale(reach1)).add(fwd.scale(curve1));

            Vec3 sp0T = spine0.add(up.scale(thick * (1f - u0 * 0.6f)));
            Vec3 sp1T = spine1.add(up.scale(thick * (1f - u1 * 0.6f)));
            Vec3 sp0B = spine0.subtract(up.scale(thick * (1f - u0 * 0.6f)));
            Vec3 sp1B = spine1.subtract(up.scale(thick * (1f - u1 * 0.6f)));

            // Верхняя плоскость клинка (тёмный обух -> яркая алая/некро кромка!)
            bb.addVertex(mat, (float) sp0T.x, (float) sp0T.y, (float) sp0T.z).setUv(0f, u0).setColor(r * 0.35f, g * 0.35f, b * 0.35f, a);
            bb.addVertex(mat, (float) edge0.x, (float) edge0.y, (float) edge0.z).setUv(1f, u0).setColor(Math.min(1f, r * 1.25f), Math.min(1f, g * 1.35f), Math.min(1f, b * 1.35f), a);
            bb.addVertex(mat, (float) edge1.x, (float) edge1.y, (float) edge1.z).setUv(1f, u1).setColor(Math.min(1f, r * 1.25f), Math.min(1f, g * 1.35f), Math.min(1f, b * 1.35f), a);
            bb.addVertex(mat, (float) sp1T.x, (float) sp1T.y, (float) sp1T.z).setUv(0f, u1).setColor(r * 0.35f, g * 0.35f, b * 0.35f, a);

            // Нижняя плоскость клинка
            bb.addVertex(mat, (float) sp0B.x, (float) sp0B.y, (float) sp0B.z).setUv(0f, u0).setColor(r * 0.24f, g * 0.24f, b * 0.24f, a);
            bb.addVertex(mat, (float) sp1B.x, (float) sp1B.y, (float) sp1B.z).setUv(0f, u1).setColor(r * 0.24f, g * 0.24f, b * 0.24f, a);
            bb.addVertex(mat, (float) edge1.x, (float) edge1.y, (float) edge1.z).setUv(1f, u1).setColor(r, g, b, a);
            bb.addVertex(mat, (float) edge0.x, (float) edge0.y, (float) edge0.z).setUv(1f, u0).setColor(r, g, b, a);
        }
        flush(bb);
    }

    /**
     * Изогнутое гигантское костяное ребро-дуга (для готической «Костяной Клетки» из 10 рёбер!).
     */
    public static void drawCurvedBoneRib(PoseStack poseStack, Vec3 base, Vec3 inwardDir,
                                         float height, float archInward, float radius,
                                         float r, float g, float b, float a) {
        if (height <= 0.05f || a <= 0.01f) return;
        Vec3 in = new Vec3(inwardDir.x, 0, inwardDir.z);
        in = in.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : in.normalize();
        Vec3 side = in.cross(new Vec3(0, 1, 0)).normalize();

        int segs = 6;
        int sides = 4;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3[] pts = new Vec3[segs + 1];
        for (int i = 0; i <= segs; i++) {
            float f = (float) i / segs;
            // Сначала слегка выгибается наружу (как настоящее ребро), потом резко загибается внутрь острым клыком!
            double outBulge = Math.sin(f * Math.PI) * 0.45 - f * f * archInward;
            double y = Math.pow(f, 0.82) * height;
            pts[i] = base.subtract(in.scale(outBulge)).add(0, y, 0);
        }

        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs, f1 = (float) (i + 1) / segs;
            float r0 = radius * (1.0f - f0 * 0.85f);
            float r1 = radius * (1.0f - f1 * 0.85f);
            Vec3 tan = pts[i + 1].subtract(pts[i]);
            tan = tan.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : tan.normalize();
            Vec3 norm = side.cross(tan).normalize();

            Vec3[] ax = {side, norm, side.scale(-1), norm.scale(-1)};
            for (int j = 0; j < sides; j++) {
                Vec3 a0 = ax[j], a1 = ax[(j + 1) % sides];
                float sh = (j % 2 == 0) ? 0.96f : 0.62f;
                Vec3 p00 = pts[i].add(a0.scale(r0)), p10 = pts[i].add(a1.scale(r0));
                Vec3 p11 = pts[i + 1].add(a1.scale(r1)), p01 = pts[i + 1].add(a0.scale(r1));
                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(0f, f0).setColor(r * sh, g * sh, b * sh, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(1f, f0).setColor(r * sh, g * sh, b * sh, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(1f, f1).setColor(r * sh, g * sh, b * sh, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(0f, f1).setColor(r * sh, g * sh, b * sh, a);
            }
        }
        flush(bb);
    }

    /**
     * Живая изогнутая 3D-нить артериальной крови между жертвой и магом (для вампиризма и Власти Крови!).
     */
    public static void drawCurvedBloodTendril(PoseStack poseStack, Vec3 start, Vec3 end, Vec3 camPos,
                                              float arcHeight, float width, float timeSec,
                                              float r, float g, float b, float a) {
        Vec3 diff = end.subtract(start);
        Vec3 side = diff.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();

        List<Vec3> pts = new ArrayList<>(13);
        for (int i = 0; i <= 12; i++) {
            float f = i / 12.0f;
            double lift = Math.sin(f * Math.PI) * arcHeight;
            double wriggle = Math.sin(f * Math.PI * 3.0 - timeSec * 12.0) * 0.22 * Math.sin(f * Math.PI);
            pts.add(start.lerp(end, f).add(side.scale(wriggle)).add(0, lift, 0));
        }
        drawRibbon(poseStack, pts, camPos, width, r, g, b, a);
    }

    /**
     * Монументальный парящий 3D-Монолит Черепа с сияющими глазницами и рогатой короной
     * для ульты «Повелитель Мёртвых»!
     */
    public static void drawDeathSkullMonolith(PoseStack poseStack, Vec3 center, float yawRad,
                                              float scale, float timeSec, float a) {
        if (scale <= 0.05f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 up = new Vec3(0, 1, 0);

        // 1. Черепная коробка (слоновая кость / обсидиан) + скулы + нижняя челюсть
        drawStoneSlab(poseStack, center.add(0, 0.55 * scale, 0), fwd, up,
                0.88f * scale, 0.72f * scale, 0.82f * scale, 0.90f, 0.86f, 0.78f, a * 0.95f);
        drawStoneSlab(poseStack, center.add(0, -0.35 * scale, 0).add(fwd.scale(0.18 * scale)), fwd, up,
                0.56f * scale, 0.36f * scale, 0.52f * scale, 0.84f, 0.78f, 0.70f, a * 0.95f);

        // 2. Две сияющие ало-изумрудные глазницы спереди черепа!
        float eyePulse = 0.82f + 0.18f * (float) Math.sin(timeSec * 6.0);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 eyePos = center.add(fwd.scale(0.86 * scale)).add(right.scale(sgn * 0.38 * scale)).add(0, 0.42 * scale, 0);
            drawPlasmaSphere(poseStack, eyePos, 0.24f * scale * eyePulse, 6, 8, timeSec * 4f,
                    1.00f, 0.16f, 0.28f, a);
        }

        // 3. Зубчатая рогатая корона Владыки Мёртвых поверх черепа (3 изогнутых рога!)
        drawCrystalPrism(poseStack, center.add(0, 1.15 * scale, 0), 0.32f * scale, 0.18f * scale, 1.45f * scale,
                5, yawRad, 0, 0, 0.96f, 0.18f, 0.30f, a * 0.95f);
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 hornBase = center.add(right.scale(sgn * 0.68 * scale)).add(0, 1.05 * scale, 0);
            drawCrystalPrism(poseStack, hornBase, 0.26f * scale, 0.14f * scale, 1.65f * scale,
                    5, yawRad, (float) (right.x * sgn * 0.38), (float) (right.z * sgn * 0.38),
                    0.22f, 0.94f, 0.68f, a * 0.94f);
        }
    }

    // =========================================================================
    // MYTHIC DEATH SCHOOL v0.24.0 3D GEOMETRY:
    // 3D ПУЛЬСИРУЮЩЕЕ СЕРДЦЕ, 3D КУКЛА ВУДУ С ИГЛАМИ, КРОВАВАЯ ЛУНА ЗАТМЕНИЯ!
    // =========================================================================

    /**
     * Скульптурное 3D Пульсирующее Сердце (для «Разрыва Сердца»):
     * - Два объёмных переплетённых желудочка с заострённым нижним остриём
     * - Две изогнутые артериальные аорты сверху
     * - Реалистичный двойной ритм сердцебиения (thump-THUMP!), ускоряющийся до самого разрыва!
     */
    public static void drawBeatingHeart3D(PoseStack poseStack, Vec3 center, float scale,
                                          float yawRad, float beatPulse, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        float s = scale * (1.0f + beatPulse * 0.28f);
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));

        // 1. Правый и левый пульсирующие желудочки сердца (объёмные сферы-камеры!)
        drawPlasmaSphere(poseStack, center.add(right.scale(-0.26 * s)).add(0, 0.24 * s, 0),
                0.38f * s, 9, 12, beatPulse * 2.0f, 0.96f, 0.08f, 0.18f, a * 0.98f);
        drawPlasmaSphere(poseStack, center.add(right.scale(0.26 * s)).add(0, 0.24 * s, 0),
                0.38f * s, 9, 12, beatPulse * 2.0f + 1.0f, 0.92f, 0.06f, 0.16f, a * 0.98f);

        // 2. Центральная сужающаяся нижняя камера-остриё сердца (перевёрнутый гранёный кристалл-конус!)
        drawIceLance(poseStack, center.add(0, -0.08 * s, 0), new Vec3(0, -1, 0),
                1.08f * s, 0.44f * s, yawRad, 0.98f, 0.10f, 0.20f, a * 0.96f);

        // 3. Две выступающие верхние коронарные аорты-сосуды на макушке сердца!
        Vec3 aortaDir1 = new Vec3(right.x * 0.35 + fwd.x * 0.15, 0.92, right.z * 0.35 + fwd.z * 0.15).normalize();
        Vec3 aortaDir2 = new Vec3(-right.x * 0.38 - fwd.x * 0.12, 0.90, -right.z * 0.38 - fwd.z * 0.12).normalize();
        drawIceLance(poseStack, center.add(right.scale(0.14 * s)).add(0, 0.56 * s, 0), aortaDir1,
                0.68f * s, 0.15f * s, yawRad, 0.78f, 0.05f, 0.14f, a * 0.94f);
        drawIceLance(poseStack, center.add(right.scale(-0.18 * s)).add(0, 0.54 * s, 0), aortaDir2,
                0.62f * s, 0.13f * s, yawRad + 0.8f, 0.78f, 0.05f, 0.14f, a * 0.94f);
    }

    /**
     * Парящая 3D Кукла Вуду / Проклятый Тотем Душ (для «Проклятия Вуду»):
     * костяная фигурка, пронзённая насквозь 3 сияющими багровыми иглами проклятия!
     */
    public static void drawVoodooEffigy3D(PoseStack poseStack, Vec3 center, float yawRad,
                                          float scale, float timeSec, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 up = new Vec3(0, 1, 0);

        // Костяное туловище, голова и раскинутые в крест руки куклы
        drawStoneSlab(poseStack, center, fwd, up, 0.24f * scale, 0.42f * scale, 0.16f * scale,
                0.82f, 0.76f, 0.68f, a * 0.95f);
        drawStoneSlab(poseStack, center.add(0, 0.62 * scale, 0), fwd, up, 0.24f * scale, 0.24f * scale, 0.24f * scale,
                0.88f, 0.82f, 0.74f, a * 0.96f);
        drawStoneSlab(poseStack, center.add(0, 0.20 * scale, 0), fwd, up, 0.66f * scale, 0.11f * scale, 0.11f * scale,
                0.78f, 0.72f, 0.64f, a * 0.94f);

        // 3 длинные багрово-изумрудные ИГЛЫ ВУДУ, пронзающие куклу насквозь под разными углами!
        Vec3 n1 = right.scale(0.82).add(up.scale(0.45)).add(fwd.scale(0.35)).normalize();
        Vec3 n2 = right.scale(-0.78).add(up.scale(-0.35)).add(fwd.scale(0.52)).normalize();
        Vec3 n3 = fwd.scale(0.88).add(up.scale(0.35)).add(right.scale(0.32)).normalize();
        drawIceLance(poseStack, center.add(0, 0.10 * scale, 0), n1, 1.85f * scale, 0.06f * scale, timeSec * 4f, 0.98f, 0.12f, 0.26f, a);
        drawIceLance(poseStack, center.add(0, -0.05 * scale, 0), n2, 1.75f * scale, 0.06f * scale, -timeSec * 4f, 0.18f, 0.94f, 0.66f, a);
        drawIceLance(poseStack, center.add(0, 0.58 * scale, 0), n3, 1.55f * scale, 0.055f * scale, timeSec * 5f, 0.98f, 0.16f, 0.28f, a);
    }

    /**
     * Колоссальная 3D Кровавая Луна Затмения в небе (для ульты «Кровавое Затмение»):
     * чёрное ядро затмения + пылающая алая корона + 2 наклонных кольца крови!
     */
    public static void drawBloodEclipseMoon(PoseStack poseStack, Vec3 center, float radius,
                                            float timeSec, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        // Внешняя пульсирующая корона живой крови
        drawPlasmaSphere(poseStack, center, radius * 1.18f, 12, 18, timeSec * 1.6f,
                0.98f, 0.08f, 0.18f, 0.72f * a);
        // Чёрное обсидианово-кровавое ядро лунного затмения внутри!
        drawPlasmaSphere(poseStack, center, radius * 0.88f, 12, 16, -timeSec * 0.8f,
                0.08f, 0.01f, 0.03f, 0.98f * a);
    }

    // =========================================================================
    // MYTHIC DEATH SCHOOL v0.25.0 3D GEOMETRY:
    // ЛЕТЯЩИЙ 3D-ЧЕРЕП, КОСТЯНЫЕ РУКИ ИЗ ЗЕМЛИ, 3D-НАДГРОБИЯ, КРЕСТ КУКЛОВОДА,
    // ПРИЗРАК ЖНЕЦА С КОСОЙ И 7-МЕТРОВЫЕ ГОТИЧЕСКИЕ ВРАТА СМЕРТИ!
    // =========================================================================

    /**
     * Летящий 3D-Череп-Пожиратель с оскаленной челюстью и горящими глазницами (вид чёткий даже днём!).
     */
    public static void drawFlyingSkull3D(PoseStack poseStack, Vec3 center, Vec3 dir,
                                         float scale, float timeSec, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        // Черепная коробка (выбеленная кость)
        drawStoneSlab(poseStack, center.add(up.scale(0.16 * scale)), fwd, up,
                0.34f * scale, 0.28f * scale, 0.34f * scale, 0.90f, 0.88f, 0.82f, a);
        // Оскаленная челюсть (слегка приоткрывается и клацает в полёте!)
        float jawOpen = 0.06f + 0.06f * (float) Math.abs(Math.sin(timeSec * 12.0));
        drawStoneSlab(poseStack, center.subtract(up.scale((0.20 + jawOpen) * scale)).add(fwd.scale(0.08 * scale)), fwd, up,
                0.24f * scale, 0.12f * scale, 0.24f * scale, 0.82f, 0.78f, 0.72f, a);
        // Два тёмно-алых горящих глаза в глубоких глазницах
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 eyeP = center.add(fwd.scale(0.35 * scale)).add(right.scale(sgn * 0.14 * scale)).add(up.scale(0.14 * scale));
            drawPlasmaSphere(poseStack, eyeP, 0.09f * scale, 5, 7, timeSec * 5f,
                    0.98f, 0.10f, 0.20f, a);
        }
    }

    /**
     * Настоящая 3D-Костяная Рука Мертвеца, вырывающаяся из земли (запястье + ладонь + 5 согнутых пальцев!).
     */
    public static void drawSkeletalHand3D(PoseStack poseStack, Vec3 base, float yawRad,
                                          float scale, float curlFrac, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 up = new Vec3(0, 1, 0);

        // 1. Две кости предплечья (лучевая и локтевая!) + костяная ладонь
        drawStoneSlab(poseStack, base.add(right.scale(-0.08 * scale)).add(0, 0.42 * scale, 0), fwd, up,
                0.06f * scale, 0.44f * scale, 0.07f * scale, 0.84f, 0.80f, 0.74f, a);
        drawStoneSlab(poseStack, base.add(right.scale(0.08 * scale)).add(0, 0.42 * scale, 0), fwd, up,
                0.06f * scale, 0.44f * scale, 0.07f * scale, 0.84f, 0.80f, 0.74f, a);
        Vec3 palm = base.add(0, 0.96 * scale, 0);
        drawStoneSlab(poseStack, palm, fwd, up,
                0.24f * scale, 0.18f * scale, 0.10f * scale, 0.88f, 0.84f, 0.78f, a);

        // 2. 5 сочленённых костлявых пальцев (каждый из 2 фаланг, сжимающихся в хватку!)
        float curl = 0.25f + curlFrac * 0.65f;
        for (int f = 0; f < 5; f++) {
            boolean isThumb = (f == 0);
            float xOff = isThumb ? -0.26f : (-0.18f + (f - 1) * 0.12f);
            float yOff = isThumb ? 0.02f : 0.18f;
            float len1 = (isThumb ? 0.24f : (f == 2 || f == 3 ? 0.34f : 0.28f)) * scale;
            float len2 = len1 * 0.82f;

            Vec3 knuckle = palm.add(right.scale(xOff * scale)).add(0, yOff * scale, 0);
            Vec3 spread = isThumb ? right.scale(-0.55) : right.scale((f - 2.5f) * 0.14f);
            Vec3 dir1 = up.add(fwd.scale(curl * 0.55)).add(spread).normalize();
            Vec3 mid = knuckle.add(dir1.scale(len1));
            Vec3 dir2 = up.scale(1.0 - curl * 0.65).add(fwd.scale(curl * 1.15)).add(spread.scale(0.4)).normalize();

            drawStoneSlab(poseStack, knuckle.add(dir1.scale(len1 * 0.5)), fwd, dir1,
                    0.042f * scale, len1 * 0.52f, 0.042f * scale, 0.90f, 0.86f, 0.80f, a);
            drawStoneSlab(poseStack, mid.add(dir2.scale(len2 * 0.5)), fwd, dir2,
                    0.032f * scale, len2 * 0.52f, 0.032f * scale, 0.86f, 0.82f, 0.76f, a);
        }
    }

    /**
     * Готическое 3D-Надгробие с каменным постаментом и светящейся руной-крестом (для «Зова Могил»!).
     */
    public static void drawTombstone3D(PoseStack poseStack, Vec3 base, Vec3 facingDir, float scale, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(facingDir.x, 0, facingDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : fwd.normalize();
        Vec3 up = new Vec3(0, 1, 0);

        // Тёмный обсидианово-гранитный цоколь + основная плита + арочная вершина
        drawStoneSlab(poseStack, base.add(0, 0.14 * scale, 0), fwd, up,
                0.56f * scale, 0.15f * scale, 0.30f * scale, 0.14f, 0.14f, 0.16f, a);
        drawStoneSlab(poseStack, base.add(0, 0.88 * scale, 0), fwd, up,
                0.46f * scale, 0.64f * scale, 0.18f * scale, 0.24f, 0.25f, 0.28f, a);
        drawStoneSlab(poseStack, base.add(0, 1.58 * scale, 0), fwd, up,
                0.34f * scale, 0.16f * scale, 0.16f * scale, 0.20f, 0.21f, 0.24f, a);

        // Светящийся некро-крест на лицевой стороне надгробия
        Vec3 front = base.add(fwd.scale(0.19 * scale)).add(0, 0.96 * scale, 0);
        drawStoneSlab(poseStack, front, fwd, up, 0.055f * scale, 0.34f * scale, 0.03f * scale, 0.22f, 0.92f, 0.82f, a);
        drawStoneSlab(poseStack, front.add(0, 0.12 * scale, 0), fwd, up, 0.22f * scale, 0.055f * scale, 0.03f * scale, 0.22f, 0.92f, 0.82f, a);
    }

    /**
     * Парящий 3D-Крест Кукловода из чёрной кости над головой марионетки (для «Танца Марионетки»!).
     */
    public static void drawPuppetCross3D(PoseStack poseStack, Vec3 center, float yawRad, float scale, float a) {
        if (scale <= 0.03f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 up = new Vec3(0, 1, 0);

        drawStoneSlab(poseStack, center, fwd, up, 0.72f * scale, 0.07f * scale, 0.09f * scale, 0.86f, 0.82f, 0.76f, a);
        drawStoneSlab(poseStack, center, right, up, 0.72f * scale, 0.07f * scale, 0.09f * scale, 0.86f, 0.82f, 0.76f, a);
        drawPlasmaSphere(poseStack, center, 0.14f * scale, 6, 8, yawRad * 2f, 0.96f, 0.10f, 0.20f, a);
    }

    /**
     * Исполинский 3D-Призрак Жнеца в рваном обсидиановом капюшоне с черепом в тени и гигантской Косой
     * (для казни «Приговор Жнеца»!).
     */
    public static void drawGrimReaper3D(PoseStack poseStack, Vec3 feetPos, Vec3 facingDir,
                                        float scale, float swingProgress, float timeSec, float a) {
        if (scale <= 0.05f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(facingDir.x, 0, facingDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
        float yawRad = (float) Math.atan2(-fwd.x, fwd.z);

        // 1. Рваная чёрно-дымная мантия Жнеца (сужающийся 8-гранный конус от подола к широким плечам и острому капюшону!)
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int sides = 8;
        float[] ringY   = {0.15f, 1.15f, 2.25f, 2.85f, 3.55f};
        float[] ringRad = {0.88f, 0.62f, 0.58f, 0.44f, 0.05f};
        float[] ringAlp = {0.20f, 0.88f, 0.96f, 0.96f, 0.88f};

        for (int s = 0; s < ringY.length - 1; s++) {
            float y0 = ringY[s] * scale, y1 = ringY[s + 1] * scale;
            float r0 = ringRad[s] * scale, r1 = ringRad[s + 1] * scale;
            float a0 = ringAlp[s] * a, a1 = ringAlp[s + 1] * a;
            for (int i = 0; i < sides; i++) {
                float u0 = (float) i / sides, u1 = (float) (i + 1) / sides;
                double ang0 = yawRad + 2.0 * Math.PI * u0;
                double ang1 = yawRad + 2.0 * Math.PI * u1;
                float rag0 = (s == 0 ? (float) Math.sin(timeSec * 5.0 + i * 1.9) * 0.14f * scale : 0f);
                float rag1 = (s == 0 ? (float) Math.sin(timeSec * 5.0 + (i + 1) * 1.9) * 0.14f * scale : 0f);
                Vec3 p00 = feetPos.add(Math.cos(ang0) * (r0 + rag0), y0, Math.sin(ang0) * (r0 + rag0));
                Vec3 p10 = feetPos.add(Math.cos(ang1) * (r0 + rag1), y0, Math.sin(ang1) * (r0 + rag1));
                Vec3 p11 = feetPos.add(Math.cos(ang1) * r1, y1, Math.sin(ang1) * r1);
                Vec3 p01 = feetPos.add(Math.cos(ang0) * r1, y1, Math.sin(ang0) * r1);
                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, ringY[s] * 0.3f).setColor(0.08f, 0.06f, 0.09f, a0);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, ringY[s] * 0.3f).setColor(0.08f, 0.06f, 0.09f, a0);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, ringY[s + 1] * 0.3f).setColor(0.10f, 0.08f, 0.12f, a1);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, ringY[s + 1] * 0.3f).setColor(0.10f, 0.08f, 0.12f, a1);
            }
        }
        flush(bb);

        // 2. Череп внутри тени капюшона с двумя алыми глазами!
        drawFlyingSkull3D(poseStack, feetPos.add(fwd.scale(0.16 * scale)).add(0, 2.75 * scale, 0),
                fwd, 0.92f * scale, timeSec, a);

        // 3. Гигантская анимированная Коса Жнеца (замах вправо-вверх -> стремительный рубящий разрез слева-вниз!)
        double ang = -1.35 + swingProgress * 2.85;
        Vec3 hDir = fwd.scale(Math.cos(ang) * 0.85).add(right.scale(Math.sin(ang))).add(0, 0.45 - swingProgress * 0.95, 0).normalize();
        Vec3 bSide = fwd.scale(-Math.sin(ang)).add(right.scale(Math.cos(ang))).normalize();
        Vec3 gripPos = feetPos.add(0, 1.95 * scale, 0).add(right.scale(0.35 * scale));
        drawDeathScythe(poseStack, gripPos, hDir, bSide, 3.6f * scale, 1.35f * scale, 0.96f, 0.08f, 0.18f, a);
    }

    /**
     * Монументальные 7-метровые Готические 3D-Врата Смерти (для ульты «Марш Короля Мёртвых»):
     * две изогнутые чёрно-костяные колонны-рога, гигантский Череп-замок на вершине и смоляной портал душ!
     */
    public static void drawDeathGate3D(PoseStack poseStack, Vec3 base, Vec3 facingDir,
                                       float scale, float openFrac, float timeSec, float a) {
        if (scale <= 0.05f || openFrac <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(facingDir.x, 0, facingDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
        float yawRad = (float) Math.atan2(-fwd.x, fwd.z);

        float halfW = 2.85f * scale * openFrac;
        float h = 6.6f * scale * openFrac;

        // 1. Две гигантские изогнутые костяно-обсидиановые колонны-арки по бокам врат!
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 pillarBase = base.add(right.scale(sgn * halfW)).add(0, -0.2, 0);
            drawCurvedBoneRib(poseStack, pillarBase, right.scale(-sgn),
                    h, halfW * 0.72f, 0.48f * scale, 0.86f, 0.82f, 0.76f, a);
            // Дополнительный внешний костяной контрфорс-рог
            drawCurvedBoneRib(poseStack, base.add(right.scale(sgn * (halfW + 0.65f * scale))).add(0, -0.2, 0),
                    right.scale(-sgn), h * 0.62f, halfW * 0.25f, 0.32f * scale, 0.24f, 0.22f, 0.26f, a);
        }

        // 2. Монументальный Череп-ключ на самом своде Врат Смерти!
        drawDeathSkullMonolith(poseStack, base.add(0, h * 0.92f, 0), yawRad, 1.35f * scale * openFrac, timeSec, a);

        // 3. Чёрная дымная завеса портала душ внутри арки (строго внутри проёма Врат — НЕ закрывает экран!)
        drawMirrorGlassPane(poseStack, base.add(0, h * 0.46f, 0), fwd,
                halfW * 0.78f, h * 0.46f, 0.14f, 0.06f, 0.08f, 0.12f, a * 0.92f);
    }

    /**
     * Изящная 3D «Облачная Рыба» (небесный карп кои / облачный дух для ульты «Гнев Бога Солнца» v0.36.0):
     * - Обтекаемое 8-гранное тело из 9 плавных колец, волнообразно изгибающееся при плавании (голова устойчива, хвост плавно виляет!)
     * - Грациозный раздвоенный развевающийся хвостовой плавник (2 полупрозрачные лопасти)
     * - Два широких крыловидных грудных плавника с мягким взмахом
     * - Тонкий спинной гребень вдоль хребта, повторяющий волну тела!
     */
    public static void drawCloudFish3D(PoseStack poseStack, Vec3 center, Vec3 forwardDir,
                                       float length, float swimPhase,
                                       float r, float g, float b, float a) {
        if (length <= 0.05f || a <= 0.01f) return;

        Vec3 fwd = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : forwardDir.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        int rings = 8; // 9 сечений: от носа (i=0) до основания хвоста (i=8)
        int sides = 8;
        Vec3[] spinePts = new Vec3[rings + 1];
        float[] ringRx = new float[rings + 1];
        float[] ringRy = new float[rings + 1];

        for (int i = 0; i <= rings; i++) {
            float t = (float) i / rings; // 0 = нос, 1 = основание хвоста
            double along = (0.48 - t * 0.96) * length;
            double sway = Math.sin(swimPhase - t * 4.2) * (0.03 + 0.16 * t * t) * length;
            double bobY = Math.cos(swimPhase * 0.7 - t * 2.2) * 0.025 * length;
            spinePts[i] = center.add(fwd.scale(along)).add(right.scale(sway)).add(up.scale(bobY));

            // Каплевидный профиль тела небесного карпа кои
            float profW = (float) Math.sin(Math.pow(Math.max(0.02, Math.min(0.985, t)), 0.56) * Math.PI);
            float profH = (float) Math.sin(Math.pow(Math.max(0.02, Math.min(0.985, t)), 0.52) * Math.PI);
            ringRx[i] = Math.max(0.015f, profW * 0.21f * length);
            ringRy[i] = Math.max(0.018f, profH * 0.28f * length);
        }

        // 1. Обтекаемое 8-гранное туловище рыбы (мягкая светотень: спина светлее/золотистее, брюшко нежное!)
        for (int i = 0; i < rings; i++) {
            float v0 = (float) i / rings;
            float v1 = (float) (i + 1) / rings;
            float a0 = a * (0.94f - v0 * 0.22f);
            float a1 = a * (0.94f - v1 * 0.22f);

            for (int s = 0; s < sides; s++) {
                float u0 = (float) s / sides;
                float u1 = (float) (s + 1) / sides;
                double ang0 = 2.0 * Math.PI * u0;
                double ang1 = 2.0 * Math.PI * u1;

                float c0 = (float) Math.cos(ang0), s0 = (float) Math.sin(ang0);
                float c1 = (float) Math.cos(ang1), s1 = (float) Math.sin(ang1);

                Vec3 p00 = spinePts[i].add(right.scale(c0 * ringRx[i])).add(up.scale(s0 * ringRy[i]));
                Vec3 p10 = spinePts[i].add(right.scale(c1 * ringRx[i])).add(up.scale(s1 * ringRy[i]));
                Vec3 p11 = spinePts[i + 1].add(right.scale(c1 * ringRx[i + 1])).add(up.scale(s1 * ringRy[i + 1]));
                Vec3 p01 = spinePts[i + 1].add(right.scale(c0 * ringRx[i + 1])).add(up.scale(s0 * ringRy[i + 1]));

                float topLight = 0.80f + 0.22f * s0;
                float r0 = Math.min(1f, r * topLight);
                float g0 = Math.min(1f, g * topLight);
                float b0 = Math.min(1f, b * (0.86f + 0.16f * s0));

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(r0, g0, b0, a0);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(r0, g0, b0, a0);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(r0, g0, b0, a1);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(r0, g0, b0, a1);
            }
        }

        // 2. Грациозный раздвоенный хвостовой плавник (2 летящие лопасти с запаздывающим изгибом!)
        Vec3 tailBase = spinePts[rings];
        double tailSway = Math.sin(swimPhase - 5.4) * 0.30 * length;
        Vec3 tailMid = tailBase.subtract(fwd.scale(0.28 * length)).add(right.scale(tailSway * 0.55));
        Vec3 tailTipUp = tailBase.subtract(fwd.scale(0.58 * length)).add(right.scale(tailSway)).add(up.scale(0.34 * length));
        Vec3 tailTipDn = tailBase.subtract(fwd.scale(0.54 * length)).add(right.scale(tailSway)).subtract(up.scale(0.28 * length));
        Vec3 tailFork = tailBase.subtract(fwd.scale(0.36 * length)).add(right.scale(tailSway * 0.72));

        float fr = Math.min(1f, r * 1.08f + 0.08f);
        float fg = Math.min(1f, g * 1.08f + 0.08f);
        float fb = Math.min(1f, b * 1.06f + 0.08f);
        float finA0 = a * 0.86f;
        float finA1 = a * 0.30f;

        // Верхняя лопасть хвоста
        Vec3 tbU = tailBase.add(up.scale(0.06 * length));
        Vec3 tbD = tailBase.subtract(up.scale(0.06 * length));
        bb.addVertex(mat, (float) tbU.x, (float) tbU.y, (float) tbU.z).setUv(0f, 0f).setColor(fr, fg, fb, finA0);
        bb.addVertex(mat, (float) tailBase.x, (float) tailBase.y, (float) tailBase.z).setUv(0.2f, 0.5f).setColor(fr, fg, fb, finA0);
        bb.addVertex(mat, (float) tailFork.x, (float) tailFork.y, (float) tailFork.z).setUv(0.7f, 0.5f).setColor(fr, fg, fb, finA1 * 1.3f);
        bb.addVertex(mat, (float) tailTipUp.x, (float) tailTipUp.y, (float) tailTipUp.z).setUv(1f, 0f).setColor(fr, fg, fb, finA1);

        // Нижняя лопасть хвоста
        bb.addVertex(mat, (float) tailBase.x, (float) tailBase.y, (float) tailBase.z).setUv(0.2f, 0.5f).setColor(fr, fg, fb, finA0);
        bb.addVertex(mat, (float) tbD.x, (float) tbD.y, (float) tbD.z).setUv(0f, 1f).setColor(fr, fg, fb, finA0);
        bb.addVertex(mat, (float) tailTipDn.x, (float) tailTipDn.y, (float) tailTipDn.z).setUv(1f, 1f).setColor(fr, fg, fb, finA1);
        bb.addVertex(mat, (float) tailFork.x, (float) tailFork.y, (float) tailFork.z).setUv(0.7f, 0.5f).setColor(fr, fg, fb, finA1 * 1.3f);

        // 3. Два широких крыловидных грудных плавника с мягким взмахом!
        Vec3 shF = spinePts[2];
        Vec3 shB = spinePts[4];
        double flap = Math.sin(swimPhase * 0.85) * 0.14 * length;
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            Vec3 rootF = shF.add(right.scale(sgn * ringRx[2] * 0.85)).subtract(up.scale(ringRy[2] * 0.25));
            Vec3 rootB = shB.add(right.scale(sgn * ringRx[4] * 0.85)).subtract(up.scale(ringRy[4] * 0.30));
            Vec3 tipF = rootF.add(right.scale(sgn * 0.42 * length)).subtract(fwd.scale(0.18 * length)).add(up.scale(-0.08 * length + flap));
            Vec3 tipB = rootB.add(right.scale(sgn * 0.36 * length)).subtract(fwd.scale(0.26 * length)).add(up.scale(-0.14 * length + flap * 1.2));

            bb.addVertex(mat, (float) rootF.x, (float) rootF.y, (float) rootF.z).setUv(0f, 0f).setColor(fr, fg, fb, finA0);
            bb.addVertex(mat, (float) rootB.x, (float) rootB.y, (float) rootB.z).setUv(0f, 1f).setColor(fr, fg, fb, finA0 * 0.85f);
            bb.addVertex(mat, (float) tipB.x, (float) tipB.y, (float) tipB.z).setUv(1f, 1f).setColor(fr, fg, fb, finA1);
            bb.addVertex(mat, (float) tipF.x, (float) tipF.y, (float) tipF.z).setUv(1f, 0f).setColor(fr, fg, fb, finA1 * 1.15f);
        }

        // 4. Нежный спинной гребень-плавник вдоль хребта (повторяет изгиб тела!)
        for (int i = 2; i < 6; i++) {
            float u0 = (float) (i - 2) / 4f;
            float u1 = (float) (i - 1) / 4f;
            float h0 = (float) Math.sin(u0 * Math.PI) * 0.24f * length + 0.04f * length;
            float h1 = (float) Math.sin(u1 * Math.PI) * 0.24f * length + 0.04f * length;
            Vec3 bPt0 = spinePts[i].add(up.scale(ringRy[i] * 0.88));
            Vec3 bPt1 = spinePts[i + 1].add(up.scale(ringRy[i + 1] * 0.88));
            Vec3 tPt0 = bPt0.add(up.scale(h0)).subtract(fwd.scale(0.06 * length));
            Vec3 tPt1 = bPt1.add(up.scale(h1)).subtract(fwd.scale(0.08 * length));

            bb.addVertex(mat, (float) bPt0.x, (float) bPt0.y, (float) bPt0.z).setUv(u0, 0f).setColor(fr, fg, fb, finA0 * 0.9f);
            bb.addVertex(mat, (float) bPt1.x, (float) bPt1.y, (float) bPt1.z).setUv(u1, 0f).setColor(fr, fg, fb, finA0 * 0.75f);
            bb.addVertex(mat, (float) tPt1.x, (float) tPt1.y, (float) tPt1.z).setUv(u1, 1f).setColor(fr, fg, fb, finA1);
            bb.addVertex(mat, (float) tPt0.x, (float) tPt0.y, (float) tPt0.z).setUv(u0, 1f).setColor(fr, fg, fb, finA1 * 1.1f);
        }

        flush(bb);
    }

    // =========================================================================
    // AWAKENED ICE SCHOOL 3D GEOMETRY (v0.38.0 — COLOSSAL CLEAR GLACIER ICE!)
    // ПРОЗРАЧНЫЕ ЛЕДЯНЫЕ ПИКИ, 10-М ЛЕДЯНОЕ ДРЕВО, 16-М АЙСБЕРГ, ЛЕДНИКОВЫЕ СКАЛЫ!
    // =========================================================================

    /**
     * Чистый 5/6-гранный заострённый прозрачный ледяной пик БЕЗ тёмно-синего внутреннего стержня!
     * Идеально работает с Френель-шейдером aether_aurora_ice: грань прозрачна в центре и сияет белым на рёбрах!
     */
    public static void drawClearIcePike3D(PoseStack poseStack, Vec3 base, Vec3 axisDir,
                                          float length, float baseRadius, float midRadius,
                                          int sides, float yawRad, float r, float g, float b, float a) {
        if (length <= 0.05f || baseRadius <= 0.01f || a <= 0.01f) return;
        Vec3 up = axisDir.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : axisDir.normalize();
        Vec3 ref = Math.abs(up.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = up.cross(ref).normalize();
        Vec3 fwd = right.cross(up).normalize();

        int n = Math.max(5, Math.min(7, sides));
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        // 3 яруса высоты: широкое основание -> слегка расширенный/ровный излом (62%) -> острая бритвенная вершина (100%)
        float hMid = length * 0.62f;
        Vec3 midCenter = base.add(up.scale(hMid));
        Vec3 tipPos = base.add(up.scale(length));

        for (int i = 0; i < n; i++) {
            double a0 = yawRad + (2.0 * Math.PI * i) / n;
            double a1 = yawRad + (2.0 * Math.PI * (i + 1)) / n;
            // Лёгкая природная асимметрия граней (как у настоящих сколотых ледников!)
            float asym0 = 0.88f + 0.24f * (float) Math.sin(i * 2.1 + yawRad);
            float asym1 = 0.88f + 0.24f * (float) Math.sin((i + 1) * 2.1 + yawRad);

            Vec3 d0 = right.scale(Math.cos(a0)).add(fwd.scale(Math.sin(a0)));
            Vec3 d1 = right.scale(Math.cos(a1)).add(fwd.scale(Math.sin(a1)));

            Vec3 b0 = base.add(d0.scale(baseRadius * asym0));
            Vec3 b1 = base.add(d1.scale(baseRadius * asym1));
            Vec3 m0 = midCenter.add(d0.scale(midRadius * asym0));
            Vec3 m1 = midCenter.add(d1.scale(midRadius * asym1));
            // Очень тонкая вершина для вырожденного в треугольник квада
            Vec3 t0 = tipPos.add(d0.scale(0.02f));
            Vec3 t1 = tipPos.add(d1.scale(0.02f));

            // КАЖДАЯ грань имеет uv.x от 0 до 1 -> ВСЕ рёбра кристалла чётко подсвечиваются белым инеем!
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.62f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.62f).setColor(r, g, b, a);

            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.62f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.62f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) t1.x, (float) t1.y, (float) t1.z).setUv(1f, 1f).setColor(1f, 1f, 1f, a);
            bb.addVertex(mat, (float) t0.x, (float) t0.y, (float) t0.z).setUv(0f, 1f).setColor(1f, 1f, 1f, a);
        }
        flush(bb);
    }

    /**
     * Грандиозный прозрачный «Кластер Ледниковых Пик» (1 исполинский главный шпиль + 4 сколотых боковых пика!).
     */
    public static void drawGlacierSpireCluster3D(PoseStack poseStack, Vec3 base, Vec3 leanDir,
                                                 float height, float width, float seed, float a) {
        if (height <= 0.1f || a <= 0.01f) return;
        Vec3 mainAxis = new Vec3(leanDir.x, 1.0, leanDir.z).normalize();
        drawClearIcePike3D(poseStack, base.add(0, -height * 0.08f, 0), mainAxis,
                height, width * 0.56f, width * 0.36f, 6, seed, 0.90f, 0.98f, 1.00f, a);

        for (int i = 0; i < 4; i++) {
            double ang = seed * 1.4 + i * (Math.PI * 0.5) + (i % 2 == 0 ? 0.25 : -0.20);
            double off = width * (0.36 + (i % 2) * 0.14);
            Vec3 subBase = base.add(Math.cos(ang) * off, -height * 0.10f, Math.sin(ang) * off);
            Vec3 subAxis = mainAxis.add(Math.cos(ang) * 0.34, -0.05, Math.sin(ang) * 0.34).normalize();
            float subH = height * (0.48f + (i % 3) * 0.13f);
            float subR = width * (0.28f + (i % 2) * 0.06f);
            drawClearIcePike3D(poseStack, subBase, subAxis, subH, subR, subR * 0.62f,
                    5, seed + i * 1.1f, 0.94f, 0.99f, 1.00f, a * 0.92f);
        }
    }

    /**
     * Исполинский 10-метровый «Ледяной Дуб / Древо Печати» из прозрачного хрустального льда (для «Печати Холода»!):
     * - Фаза 1: из земли вырываются 12 острых прозрачных пик и копий льда, переплетаясь вокруг жертвы
     * - Фаза 2: 3 витых прозрачных кристальных ствола вырастают вверх
     * - Фаза 3: распускаются 6 раскидистых ветвей, 12 острых веточек, шестиугольные «листья» и сосульки!
     */
    public static void drawIceSealTree3D(PoseStack poseStack, Vec3 base, float height, float growFrac,
                                         float timeSec, float seed, float r, float g, float b, float a) {
        if (height <= 0.1f || growFrac <= 0.01f || a <= 0.01f) return;
        float sc = height / 9.5f;

        float pikeT = Math.min(1.0f, growFrac / 0.36f);
        float pikeEase = 1.0f - (1.0f - pikeT) * (1.0f - pikeT);

        float trunkT = Math.max(0.0f, Math.min(1.0f, (growFrac - 0.16f) / 0.50f));
        float trunkEase = 1.0f - (1.0f - trunkT) * (1.0f - trunkT);

        float crownT = Math.max(0.0f, Math.min(1.0f, (growFrac - 0.50f) / 0.50f));
        float crownEase = 1.0f - (1.0f - crownT) * (1.0f - crownT) * (1.0f - crownT);

        // 1. 12 острых прозрачных пик и копий льда, вырывающихся из земли (6 внутрь в тюрьму, 6 наружу как корни!)
        for (int i = 0; i < 12; i++) {
            double ang = seed + i * (Math.PI / 6.0);
            boolean inner = (i % 2 == 0);
            double rad = (inner ? 1.55 : 2.35) * sc;
            Vec3 pBase = base.add(Math.cos(ang) * rad, -0.35, Math.sin(ang) * rad);
            float lean = inner ? -0.34f : 0.36f;
            Vec3 axis = new Vec3(Math.cos(ang) * lean, 1.0, Math.sin(ang) * lean).normalize();
            float pLen = (inner ? 4.8f : 3.2f) * sc * pikeEase;
            float pRad = (inner ? 0.38f : 0.28f) * sc;
            drawClearIcePike3D(poseStack, pBase, axis, pLen, pRad, pRad * 0.58f, 5, (float) ang,
                    r, g, b, a * 0.96f);
        }

        if (trunkEase <= 0.02f) return;

        // 2. Витой хрустальный ствол (3 переплетающихся прозрачных кристальных ствола!)
        float curH = height * 0.68f * trunkEase;
        for (int c = 0; c < 3; c++) {
            double cAng = seed * 1.3 + c * (Math.PI * 2.0 / 3.0);
            Vec3 cBase = base.add(Math.cos(cAng) * 0.42 * sc, -0.2, Math.sin(cAng) * 0.42 * sc);
            Vec3 cAxis = new Vec3(-Math.sin(cAng) * 0.15, 1.0, Math.cos(cAng) * 0.15).normalize();
            drawClearIcePike3D(poseStack, cBase, cAxis, curH * (0.94f + c * 0.04f),
                    0.62f * sc, 0.38f * sc, 6, (float) cAng, r, g, b, a);
        }
        Vec3 trunkTop = base.add(0, curH * 0.86f, 0);

        if (crownEase <= 0.02f) return;

        // 3. 6 раскидистых главных ледяных ветвей + 12 вторичных веток-копий + хрустальные «листья»!
        for (int bIdx = 0; bIdx < 6; bIdx++) {
            double bAng = seed * 0.7 + bIdx * (Math.PI / 3.0);
            float bLen = (3.8f + (bIdx % 2) * 0.9f) * sc * crownEase;
            float bPitch = 0.48f + (bIdx % 3) * 0.14f;
            Vec3 bDir = new Vec3(Math.cos(bAng) * Math.cos(bPitch), Math.sin(bPitch), Math.sin(bAng) * Math.cos(bPitch)).normalize();
            Vec3 bStart = trunkTop.add(0, (bIdx % 2 == 0 ? 0.15 : -0.55) * sc, 0);
            Vec3 bEnd = bStart.add(bDir.scale(bLen));

            drawClearIcePike3D(poseStack, bStart, bDir, bLen, 0.34f * sc * crownEase, 0.18f * sc * crownEase,
                    5, (float) bAng, r, g, b, a * 0.95f);

            for (int sgn = -1; sgn <= 1; sgn += 2) {
                double tAng = bAng + sgn * 0.56;
                Vec3 tDir = new Vec3(Math.cos(tAng) * 0.80, 0.60, Math.sin(tAng) * 0.80).normalize();
                float tLen = bLen * 0.58f;
                Vec3 tEnd = bEnd.add(tDir.scale(tLen));
                drawClearIcePike3D(poseStack, bEnd, tDir, tLen, 0.18f * sc * crownEase, 0.09f * sc * crownEase,
                        5, (float) tAng, 0.95f, 0.99f, 1.00f, a * 0.90f);

                float sway = (float) Math.sin(timeSec * 1.6 + bIdx + sgn) * 0.10f;
                drawHexIceTile(poseStack, tEnd.add(0, sway, 0), 1.05f * sc * crownEase,
                        0.12f, timeSec * 0.2f + bIdx + sgn, 0.65f * sc * crownEase,
                        0.92f, 0.99f, 1.00f, a * 0.78f);
            }

            drawHexIceTile(poseStack, bEnd, 1.38f * sc * crownEase,
                    0.16f, -timeSec * 0.18f + bIdx, 0.85f * sc * crownEase,
                    0.96f, 1.00f, 1.00f, a * 0.82f);
        }

        // 4. Высокий центральный кристальный шпиль-макушка + парящий ледяной венец!
        float apexH = 3.4f * sc * crownEase;
        drawClearIcePike3D(poseStack, trunkTop, new Vec3(0, 1, 0), apexH, 0.48f * sc, 0.24f * sc,
                6, seed, 0.96f, 1.00f, 1.00f, a);
        drawHexIceTile(poseStack, trunkTop.add(0, apexH * 0.60f, 0), 1.65f * sc * crownEase,
                0.16f, timeSec * 0.25f, 0.95f * sc * crownEase, 0.96f, 1.00f, 1.00f, a * 0.82f);
    }

    /**
     * ИСПОЛИНСКИЙ 3D «ПРОЗРАЧНЫЙ АЙСБЕРГ» (настоящая сколотая ледяная гора — до 16–20 метров в высоту!):
     * pointDown=true: падающий с неба перевёрнутый айсберг; pointDown=false: вырывающаяся из земли гора-айсберг!
     */
    public static void drawColossalIceberg3D(PoseStack poseStack, Vec3 center, float radius, float height,
                                             float yawRad, float seed, boolean pointDown, float a) {
        if (radius <= 0.1f || height <= 0.1f || a <= 0.01f) return;
        float dirY = pointDown ? -1.0f : 1.0f;

        // 1. Главный массивный 6-гранный сколотый массив айсберга
        drawClearIcePike3D(poseStack, center, new Vec3(0, dirY, 0),
                height * 0.72f, radius * 0.78f, radius * 0.56f, 6, yawRad, 0.88f, 0.97f, 1.00f, a);
        // Обратная вершина/корень для естественной цельной формы ледяной глыбы
        drawClearIcePike3D(poseStack, center, new Vec3(0, -dirY, 0),
                height * (pointDown ? 0.36f : 0.22f), radius * 0.76f, radius * 0.48f, 6, yawRad + 0.35f,
                0.96f, 1.00f, 1.00f, a * 0.95f);

        // 2. 7 окружающих асимметричных зубчатых хребтов и пик-сосулек!
        for (int i = 0; i < 7; i++) {
            double ang = yawRad + i * (Math.PI * 2.0 / 7.0) + seed * 0.6;
            double rad = radius * (0.48 + (i % 3) * 0.18);
            Vec3 fBase = center.add(Math.cos(ang) * rad, (i % 2 == 0 ? 0.06f : -0.06f) * height * dirY, Math.sin(ang) * rad);
            Vec3 fAxis = new Vec3(Math.cos(ang) * 0.20, dirY, Math.sin(ang) * 0.20).normalize();
            float fH = height * (0.44f + (i % 3) * 0.14f);
            float fR = radius * (0.32f + (i % 2) * 0.09f);
            drawClearIcePike3D(poseStack, fBase, fAxis, fH, fR, fR * 0.62f, 5, (float) ang + seed,
                    0.92f, 0.98f, 1.00f, a * 0.94f);

            // Встречный острый зубчатый гребень на тыльной стороне айсберга
            if (i % 2 == 0) {
                Vec3 bAxis = new Vec3(Math.cos(ang) * 0.24, -dirY, Math.sin(ang) * 0.24).normalize();
                drawClearIcePike3D(poseStack, fBase, bAxis, fH * (pointDown ? 0.52f : 0.20f), fR * 0.78f, fR * 0.45f,
                        5, (float) ang, 0.98f, 1.00f, 1.00f, a * 0.90f);
            }
        }
    }

    /**
     * Стена-глыба ледника (для «Смыкания Ледников» — 5 массивных сцепленных прозрачных пик в ряд!).
     */
    public static void drawGlacierWallSlab3D(PoseStack poseStack, Vec3 baseCenter, Vec3 alongDir, Vec3 inwardDir,
                                             float width, float height, float seed, float a) {
        if (height <= 0.1f || a <= 0.01f) return;
        Vec3 along = new Vec3(alongDir.x, 0, alongDir.z);
        along = along.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : along.normalize();
        Vec3 in = new Vec3(inwardDir.x, 0, inwardDir.z);
        in = in.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : in.normalize();

        for (int k = -2; k <= 2; k++) {
            float frac = k * 0.5f;
            float h = height * (1.0f - Math.abs(frac) * 0.28f);
            float r = width * (0.28f - Math.abs(frac) * 0.04f);
            Vec3 pBase = baseCenter.add(along.scale(k * (width * 0.22f))).add(0, -height * 0.08f, 0);
            Vec3 axis = new Vec3(in.x * 0.22 + along.x * (frac * 0.12), 1.0, in.z * 0.22 + along.z * (frac * 0.12)).normalize();
            drawClearIcePike3D(poseStack, pBase, axis, h, r, r * 0.65f, 5, seed + k * 0.9f,
                    0.90f, 0.98f, 1.00f, a * (k == 0 ? 0.98f : 0.92f));
        }
    }

    // =========================================================================
    // AWAKENED ICE v0.39.0 — 3D VARIED ICE CHUNKS, FROZEN CLOCKFACE,
    // CRYSTAL MIRAGE STATUE & TOWERING AURORA BOREALIS CURTAINS!
    // =========================================================================

    /**
     * Рисует большую прозрачную льдину одной из 5 абсолютно разных природных форм (для «Вечных Льдин»):
     * 0 = широкий гранёный ромб-кристалл, 1 = массивная глыба-призма, 2 = раздвоенный зубчатый обломок,
     * 3 = острое плоское копьё-плита, 4 = сколотый асимметричный айсберг-клин!
     */
    public static void drawVariedIceChunk3D(PoseStack poseStack, Vec3 center, Vec3 forwardDir,
                                            int shapeKind, float size, float rollRad, float a) {
        if (size <= 0.05f || a <= 0.01f) return;
        Vec3 dir = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : forwardDir.normalize();
        Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(ref).normalize();
        Vec3 up = right.cross(dir).normalize();
        Vec3 back = dir.scale(-1.0);

        switch (Math.abs(shapeKind) % 5) {
            case 0 -> {
                // Широкий двойной ромб-кристалл (остриё вперёд + хвост назад)
                drawClearIcePike3D(poseStack, center, dir, size * 1.45f, size * 0.56f, size * 0.34f, 6, rollRad, 0.94f, 0.99f, 1.00f, a);
                drawClearIcePike3D(poseStack, center, back, size * 0.95f, size * 0.54f, size * 0.28f, 6, rollRad + 0.25f, 0.98f, 1.00f, 1.00f, a * 0.92f);
            }
            case 1 -> {
                // Массивная угловатая шестигранная глыба-монолит льда
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.45)), dir, size * 1.35f, size * 0.72f, size * 0.66f, 6, rollRad, 0.88f, 0.97f, 1.00f, a);
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.45)), back, size * 0.52f, size * 0.68f, size * 0.40f, 6, rollRad, 0.96f, 1.00f, 1.00f, a * 0.90f);
            }
            case 2 -> {
                // Раздвоенный зубчатый V-обломок ледника (2 расходящихся клыка)
                Vec3 d1 = dir.add(right.scale(0.28)).normalize();
                Vec3 d2 = dir.subtract(right.scale(0.28)).normalize();
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.3)), d1, size * 1.55f, size * 0.36f, size * 0.22f, 5, rollRad, 0.92f, 0.99f, 1.00f, a);
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.3)), d2, size * 1.35f, size * 0.32f, size * 0.20f, 5, rollRad + 1.1f, 0.96f, 1.00f, 1.00f, a * 0.94f);
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.3)), back, size * 0.60f, size * 0.48f, size * 0.26f, 5, rollRad, 0.95f, 1.00f, 1.00f, a * 0.88f);
            }
            case 3 -> {
                // Длинное острое лезвие-плита с боковым выступом
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.65)), dir, size * 2.15f, size * 0.42f, size * 0.24f, 5, rollRad, 0.96f, 1.00f, 1.00f, a);
                drawClearIcePike3D(poseStack, center.add(up.scale(size * 0.18)), dir.add(up.scale(0.22)).normalize(), size * 1.05f, size * 0.28f, size * 0.15f, 5, rollRad + 0.7f, 0.90f, 0.98f, 1.00f, a * 0.88f);
            }
            default -> {
                // Сколотая глыба-кластер с 3 разнонаправленными кристаллами
                drawClearIcePike3D(poseStack, center.add(back.scale(size * 0.2)), dir, size * 1.40f, size * 0.62f, size * 0.42f, 5, rollRad, 0.90f, 0.98f, 1.00f, a);
                drawClearIcePike3D(poseStack, center.add(right.scale(size * 0.34)), dir.add(right.scale(0.32)).normalize(), size * 0.92f, size * 0.30f, size * 0.16f, 5, rollRad + 1.4f, 0.96f, 1.00f, 1.00f, a * 0.90f);
                drawClearIcePike3D(poseStack, center.subtract(up.scale(size * 0.30)), dir.subtract(up.scale(0.28)).normalize(), size * 0.85f, size * 0.28f, size * 0.15f, 5, rollRad - 0.9f, 0.94f, 0.99f, 1.00f, a * 0.88f);
            }
        }
    }

    /**
     * Скульптурный гигантский 3D «Ледяной Циферблат Часов» (для «Застывшего Мгновения»):
     * 12 гранёных кристальных часовых делений + вращающиеся острая минутная и широкая часовая стрелки!
     */
    public static void drawIceClockface3D(PoseStack poseStack, Vec3 center, float radius,
                                          float hourAngleRad, float minuteAngleRad, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;

        // 12 острых хрустальных делений по окружности (главные 12/3/6/9 крупнее и выше!)
        for (int i = 0; i < 12; i++) {
            double ang = i * (Math.PI / 6.0);
            boolean major = (i % 3 == 0);
            Vec3 inDir = new Vec3(-Math.cos(ang), 0, -Math.sin(ang));
            Vec3 outerPt = center.add(Math.cos(ang) * radius, 0.08, Math.sin(ang) * radius);
            float len = radius * (major ? 0.18f : 0.10f);
            float thick = radius * (major ? 0.032f : 0.018f);
            drawClearIcePike3D(poseStack, outerPt, inDir, len, thick, thick * 0.7f, 5, (float) ang,
                    major ? 0.98f : 0.86f, 1.00f, 1.00f, a * (major ? 0.96f : 0.82f));
            if (major) {
                // Небольшой стоячий ледяной обелиск на главных отметках циферблата
                drawClearIcePike3D(poseStack, outerPt, new Vec3(0, 1, 0), radius * 0.22f,
                        radius * 0.042f, radius * 0.025f, 5, (float) ang, 0.96f, 1.00f, 1.00f, a * 0.88f);
            }
        }

        // Часовая стрелка (короче и шире)
        Vec3 hDir = new Vec3(Math.sin(hourAngleRad), 0, -Math.cos(hourAngleRad));
        drawClearIcePike3D(poseStack, center.add(0, 0.22, 0).subtract(hDir.scale(radius * 0.14)),
                hDir, radius * 0.68f, radius * 0.048f, radius * 0.032f, 5, hourAngleRad,
                0.88f, 0.98f, 1.00f, a * 0.96f);

        // Минутная стрелка (длинная, тонкая, бритвенно-острая!)
        Vec3 mDir = new Vec3(Math.sin(minuteAngleRad), 0, -Math.cos(minuteAngleRad));
        drawClearIcePike3D(poseStack, center.add(0, 0.30, 0).subtract(mDir.scale(radius * 0.18)),
                mDir, radius * 0.96f, radius * 0.032f, radius * 0.020f, 5, minuteAngleRad,
                0.98f, 1.00f, 1.00f, a);

        // Центральный кристальный шпиль-ось часов
        drawClearIcePike3D(poseStack, center.add(0, -0.05, 0), new Vec3(0, 1, 0),
                radius * 0.16f, radius * 0.055f, radius * 0.035f, 6, minuteAngleRad, 1.00f, 1.00f, 1.00f, a);
    }

    /**
     * Скульптурная прозрачная 3D «Хрустальная Статуя-Мираж» (для «Шага Сквозь Иней»):
     * изящный силуэт мага из прозрачного хрусталя, окружённый парящими крыльями-осколками!
     */
    public static void drawFrostMirageStatue3D(PoseStack poseStack, Vec3 base, float yawRad,
                                               float pulse, float timeSec, float a) {
        if (a <= 0.01f) return;
        float sc = 1.0f + pulse * 0.12f;
        Vec3 right = new Vec3(Math.cos(yawRad), 0, Math.sin(yawRad));
        Vec3 back = new Vec3(Math.sin(yawRad), 0, -Math.cos(yawRad));

        // Центральное тело-кристалл (постамент + торс + голова-ромб)
        drawClearIcePike3D(poseStack, base, new Vec3(0, 1, 0), 2.15f * sc, 0.42f * sc, 0.32f * sc, 6, yawRad, 0.94f, 0.99f, 1.00f, a);
        drawClearIcePike3D(poseStack, base.add(0, 1.75 * sc, 0), new Vec3(0, 1, 0), 0.72f * sc, 0.24f * sc, 0.16f * sc, 6, -yawRad + timeSec, 1.00f, 1.00f, 1.00f, a);

        // 4 парящих крыла-лезвия за спиной статуи, раскрывающихся перед взрывом!
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            for (int tier = 0; tier < 2; tier++) {
                Vec3 wBase = base.add(back.scale(0.35)).add(right.scale(sgn * (0.38 + pulse * 0.35))).add(0, 1.05 + tier * 0.42, 0);
                Vec3 wDir = right.scale(sgn * (0.78 + pulse * 0.35)).add(0, 0.55 - tier * 0.25, 0).add(back.scale(0.30)).normalize();
                drawClearIcePike3D(poseStack, wBase, wDir, (1.45f - tier * 0.35f) * sc, 0.16f, 0.10f, 5, yawRad + sgn, 0.96f, 1.00f, 1.00f, a * 0.92f);
            }
        }
    }

    /**
     * Высокий волнообразный шёлковый 3D-занавес «Северного Сияния» (для шейдера ModShaders.AURORA_SKY!).
     * Рисует плавно изгибающуюся дугу вертикальных полотен в небе (высотой 14–24 блока!).
     */
    public static void drawAuroraCurtain3D(PoseStack poseStack, Vec3 anchorCenter,
                                           double arcStartAngle, double arcSpan, double baseRadius,
                                           double bottomY, float curtainHeight, float wavePhase,
                                           float timeSec, float r, float g, float b, float a) {
        if (curtainHeight <= 0.1f || a <= 0.01f) return;

        int segs = 36;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 prevBot = null;
        Vec3 prevTop = null;
        float prevU = 0f;

        for (int i = 0; i <= segs; i++) {
            float u = (float) i / segs;
            double ang = arcStartAngle + u * arcSpan;
            // Живые плавные шёлковые складки занавеса северного сияния!
            double foldR = Math.sin(u * Math.PI * 5.0 + wavePhase + timeSec * 0.55) * 3.2
                         + Math.cos(u * Math.PI * 9.0 - wavePhase * 1.4 - timeSec * 0.38) * 1.4;
            double foldY = Math.sin(u * Math.PI * 4.0 - wavePhase + timeSec * 0.42) * 2.1;
            double tiltOut = 2.6 + Math.sin(u * Math.PI * 6.0 + timeSec * 0.48) * 1.2;

            double rBot = baseRadius + foldR;
            double rTop = baseRadius + foldR + tiltOut;
            double yBot = anchorCenter.y + bottomY + foldY;
            double yTop = yBot + curtainHeight * (0.72 + 0.28 * Math.sin(u * Math.PI));

            Vec3 curBot = new Vec3(anchorCenter.x + Math.cos(ang) * rBot, yBot, anchorCenter.z + Math.sin(ang) * rBot);
            Vec3 curTop = new Vec3(anchorCenter.x + Math.cos(ang) * rTop, yTop, anchorCenter.z + Math.sin(ang) * rTop);

            if (prevBot != null) {
                bb.addVertex(mat, (float) prevBot.x, (float) prevBot.y, (float) prevBot.z).setUv(prevU, 0f).setColor(r, g, b, a);
                bb.addVertex(mat, (float) curBot.x,  (float) curBot.y,  (float) curBot.z).setUv(u, 0f).setColor(r, g, b, a);
                bb.addVertex(mat, (float) curTop.x,  (float) curTop.y,  (float) curTop.z).setUv(u, 1f).setColor(r, g, b, a);
                bb.addVertex(mat, (float) prevTop.x, (float) prevTop.y, (float) prevTop.z).setUv(prevU, 1f).setColor(r, g, b, a);
            }
            prevBot = curBot;
            prevTop = curTop;
            prevU = u;
        }
        flush(bb);
    }

    // =========================================================================
    // AWAKENED ICE v0.40.0 — СПЛОШНОЙ ЛЕДЯНОЙ ПОЛ КОНУСА + 3D ПЕСОЧНЫЕ ЧАСЫ!
    // =========================================================================

    /**
     * ГАРАНТИРОВАННО ВИДИМАЯ сплошная ледяная основа конуса (встроенный POSITION_COLOR шейдер Minecraft —
     * никогда не отбрасывается из-за UV или кастомных шейдеров!). Полностью перекрывает траву без просветов!
     */
    public static void drawSolidIceConeFloorBase3D(PoseStack poseStack, Vec3 origin, Vec3 flatDir,
                                                   float currentReach, float maxRange, float halfAngleRad,
                                                   int radialRings, int angleSlices, float[][] gridY,
                                                   float yOffset, float alpha) {
        if (currentReach <= 0.1f || alpha <= 0.01f) return;
        Vec3 fwd = new Vec3(flatDir.x, 0, flatDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int ri = 0; ri < radialRings; ri++) {
            float rf0 = (float) ri / (float) radialRings;
            float rf1 = (float) (ri + 1) / (float) radialRings;
            double d0Base = 0.2 + rf0 * (currentReach - 0.2);
            double d1Base = 0.2 + rf1 * (currentReach - 0.2);

            for (int ai = 0; ai < angleSlices; ai++) {
                float af0 = (float) ai / (float) angleSlices;
                float af1 = (float) (ai + 1) / (float) angleSlices;
                double ang0 = (af0 * 2.0 - 1.0) * halfAngleRad;
                double ang1 = (af1 * 2.0 - 1.0) * halfAngleRad;

                double jag0 = 1.0 + 0.08 * Math.sin(ai * 2.3) + 0.05 * Math.cos(ai * 4.7);
                double jag1 = 1.0 + 0.08 * Math.sin((ai + 1) * 2.3) + 0.05 * Math.cos((ai + 1) * 4.7);
                double d0a = Math.min(maxRange * 1.12, d0Base * (1.0 + (jag0 - 1.0) * rf0 * rf0));
                double d0b = Math.min(maxRange * 1.12, d0Base * (1.0 + (jag1 - 1.0) * rf0 * rf0));
                double d1a = Math.min(maxRange * 1.12, d1Base * (1.0 + (jag0 - 1.0) * rf1 * rf1));
                double d1b = Math.min(maxRange * 1.12, d1Base * (1.0 + (jag1 - 1.0) * rf1 * rf1));

                Vec3 dir0 = fwd.scale(Math.cos(ang0)).add(right.scale(Math.sin(ang0)));
                Vec3 dir1 = fwd.scale(Math.cos(ang1)).add(right.scale(Math.sin(ang1)));

                float y00 = gridY[ri][ai] + yOffset;
                float y01 = gridY[ri][ai + 1] + yOffset;
                float y10 = gridY[ri + 1][ai] + yOffset;
                float y11 = gridY[ri + 1][ai + 1] + yOffset;

                // Нежный градиент цвета: морозно-белый центр -> светлый ледниковый аквамарин -> белая инеевая кромка!
                float r0 = 0.80f + 0.14f * (float) Math.pow(rf0, 1.8) + 0.04f * (float) Math.sin(ai * 1.1);
                float g0 = 0.94f + 0.05f * (float) Math.pow(rf0, 1.8);
                float r1 = 0.80f + 0.14f * (float) Math.pow(rf1, 1.8) + 0.04f * (float) Math.sin((ai + 1) * 1.1);
                float g1 = 0.94f + 0.05f * (float) Math.pow(rf1, 1.8);

                float edge0 = rf0 > 0.90f ? Math.max(0.25f, 1.0f - (rf0 - 0.90f) / 0.12f) : 1.0f;
                float edge1 = rf1 > 0.90f ? Math.max(0.15f, 1.0f - (rf1 - 0.90f) / 0.12f) : 1.0f;
                float side0 = af0 < 0.06f ? (0.45f + (af0 / 0.06f) * 0.55f) : (af0 > 0.94f ? (0.45f + ((1.0f - af0) / 0.06f) * 0.55f) : 1.0f);
                float side1 = af1 < 0.06f ? (0.45f + (af1 / 0.06f) * 0.55f) : (af1 > 0.94f ? (0.45f + ((1.0f - af1) / 0.06f) * 0.55f) : 1.0f);

                bb.addVertex(mat, (float) (origin.x + dir0.x * d0a), y00, (float) (origin.z + dir0.z * d0a)).setColor(Math.min(1f, r0), Math.min(1f, g0), 1.0f, alpha * edge0 * side0);
                bb.addVertex(mat, (float) (origin.x + dir1.x * d0b), y01, (float) (origin.z + dir1.z * d0b)).setColor(Math.min(1f, r1), Math.min(1f, g0), 1.0f, alpha * edge0 * side1);
                bb.addVertex(mat, (float) (origin.x + dir1.x * d1b), y11, (float) (origin.z + dir1.z * d1b)).setColor(Math.min(1f, r1), Math.min(1f, g1), 1.0f, alpha * edge1 * side1);
                bb.addVertex(mat, (float) (origin.x + dir0.x * d1a), y10, (float) (origin.z + dir0.z * d1a)).setColor(Math.min(1f, r0), Math.min(1f, g1), 1.0f, alpha * edge1 * side0);
            }
        }
        flush(bb);
        endAdditive();
    }

    /**
     * Сплошной бесшовный радиальный 3D-веер хрустальной глазури (UV строго [0..1] для каждого сегмента!).
     */
    public static void drawSolidIceConeFloor3D(PoseStack poseStack, Vec3 origin, Vec3 flatDir,
                                               float currentReach, float maxRange, float halfAngleRad,
                                               int radialRings, int angleSlices, float[][] gridY,
                                               float yOffset, float r, float g, float b, float a) {
        if (currentReach <= 0.1f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(flatDir.x, 0, flatDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int ri = 0; ri < radialRings; ri++) {
            float rf0 = (float) ri / (float) radialRings;
            float rf1 = (float) (ri + 1) / (float) radialRings;
            double d0Base = 0.2 + rf0 * (currentReach - 0.2);
            double d1Base = 0.2 + rf1 * (currentReach - 0.2);

            for (int ai = 0; ai < angleSlices; ai++) {
                float af0 = (float) ai / (float) angleSlices;
                float af1 = (float) (ai + 1) / (float) angleSlices;
                double ang0 = (af0 * 2.0 - 1.0) * halfAngleRad;
                double ang1 = (af1 * 2.0 - 1.0) * halfAngleRad;

                double jag0 = 1.0 + 0.08 * Math.sin(ai * 2.3) + 0.05 * Math.cos(ai * 4.7);
                double jag1 = 1.0 + 0.08 * Math.sin((ai + 1) * 2.3) + 0.05 * Math.cos((ai + 1) * 4.7);
                double d0a = Math.min(maxRange * 1.12, d0Base * (1.0 + (jag0 - 1.0) * rf0 * rf0));
                double d0b = Math.min(maxRange * 1.12, d0Base * (1.0 + (jag1 - 1.0) * rf0 * rf0));
                double d1a = Math.min(maxRange * 1.12, d1Base * (1.0 + (jag0 - 1.0) * rf1 * rf1));
                double d1b = Math.min(maxRange * 1.12, d1Base * (1.0 + (jag1 - 1.0) * rf1 * rf1));

                Vec3 dir0 = fwd.scale(Math.cos(ang0)).add(right.scale(Math.sin(ang0)));
                Vec3 dir1 = fwd.scale(Math.cos(ang1)).add(right.scale(Math.sin(ang1)));

                float y00 = gridY[ri][ai] + yOffset;
                float y01 = gridY[ri][ai + 1] + yOffset;
                float y10 = gridY[ri + 1][ai] + yOffset;
                float y11 = gridY[ri + 1][ai + 1] + yOffset;

                float edge0 = rf0 > 0.90f ? Math.max(0.20f, 1.0f - (rf0 - 0.90f) / 0.12f) : 1.0f;
                float edge1 = rf1 > 0.90f ? Math.max(0.10f, 1.0f - (rf1 - 0.90f) / 0.12f) : 1.0f;
                float side0 = af0 < 0.06f ? (0.40f + (af0 / 0.06f) * 0.60f) : (af0 > 0.94f ? (0.40f + ((1.0f - af0) / 0.06f) * 0.60f) : 1.0f);
                float side1 = af1 < 0.06f ? (0.40f + (af1 / 0.06f) * 0.60f) : (af1 > 0.94f ? (0.40f + ((1.0f - af1) / 0.06f) * 0.60f) : 1.0f);

                // UV строго [0..1] на весь веер (никаких 0..6, которые ломают edge-маски в шейдерах!)
                bb.addVertex(mat, (float) (origin.x + dir0.x * d0a), y00, (float) (origin.z + dir0.z * d0a)).setUv(af0, rf0).setColor(r, g, b, a * edge0 * side0);
                bb.addVertex(mat, (float) (origin.x + dir1.x * d0b), y01, (float) (origin.z + dir1.z * d0b)).setUv(af1, rf0).setColor(r, g, b, a * edge0 * side1);
                bb.addVertex(mat, (float) (origin.x + dir1.x * d1b), y11, (float) (origin.z + dir1.z * d1b)).setUv(af1, rf1).setColor(r, g, b, a * edge1 * side1);
                bb.addVertex(mat, (float) (origin.x + dir0.x * d1a), y10, (float) (origin.z + dir0.z * d1a)).setUv(af0, rf1).setColor(r, g, b, a * edge1 * side0);
            }
        }
        flush(bb);
    }

    /**
     * Величественные 3D «Ледяные Песочные Часы» (200 ХП, 12с — для «Песочных Часов Холода»):
     * - Прозрачные 8-гранные верхняя и нижняя стеклянные колбы (пленника отлично видно внутри!)
     * - Резные верхняя и нижняя шестиугольные рамы-пьедесталы с 4 кристальными колоннами и пиками-навершиями
     * - Вызывается под ModShaders.AURORA_ICE (стекло и оправа), затем песок рисуется под ModShaders.FROST_CRYSTAL!
     */
    public static void drawIceHourglassFrameAndGlass3D(PoseStack poseStack, Vec3 base, float radius, float height,
                                                       float hpFrac, float timeSec, float a) {
        if (height <= 0.1f || a <= 0.01f) return;
        float midY = height * 0.50f;
        float capH = 0.28f;
        float dmgGlow = 1.0f - hpFrac; // чем меньше ХП у часов, тем ярче белое свечение трещин!
        float cr = 0.88f + dmgGlow * 0.12f;
        float cg = 0.97f + dmgGlow * 0.03f;

        // 1. Нижний и верхний шестиугольные резные постаменты-крышки часов
        drawHexIceTile(poseStack, base.add(0, capH * 0.5, 0), radius * 1.18f, capH, timeSec * 0.12f, 0.0f,
                cr, cg, 1.00f, a * 0.96f);
        drawHexIceTile(poseStack, base.add(0, height - capH * 0.5, 0), radius * 1.18f, capH, timeSec * 0.12f, 0.35f,
                cr, cg, 1.00f, a * 0.96f);

        // 2. 4 тонкие вертикальные кристальные колонны-стойки по углам часов + верхние навершия!
        for (int i = 0; i < 4; i++) {
            double ang = i * (Math.PI * 0.5) + Math.PI * 0.25 + timeSec * 0.12f;
            Vec3 colBot = base.add(Math.cos(ang) * radius * 1.02, capH * 0.6, Math.sin(ang) * radius * 1.02);
            drawClearIcePike3D(poseStack, colBot, new Vec3(0, 1, 0), height - capH * 0.9f,
                    0.12f, 0.10f, 5, (float) ang, 0.94f, 0.99f, 1.00f, a * 0.96f);
            drawClearIcePike3D(poseStack, colBot.add(0, height - capH * 1.1, 0), new Vec3(0, 1, 0),
                    0.72f, 0.16f, 0.08f, 5, (float) ang, 0.98f, 1.00f, 1.00f, a);
        }

        // 3. Нижняя и верхняя 8-гранные прозрачные стеклянные колбы (сужаются к перешейку в центре!)
        int sides = 8;
        float waistR = radius * 0.26f;
        float bulbR = radius * 0.90f;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int half = 0; half < 2; half++) {
            // half=0: нижняя колба (capH -> midY); half=1: верхняя колба (midY -> height - capH)
            float y0 = (half == 0) ? capH : midY;
            float y1 = (half == 0) ? (capH + (midY - capH) * 0.62f) : (midY + (midY - capH) * 0.38f);
            float y2 = (half == 0) ? midY : (height - capH);

            float r0 = (half == 0) ? bulbR * 0.88f : waistR;
            float r1 = (half == 0) ? bulbR : bulbR;
            float r2 = (half == 0) ? waistR : bulbR * 0.88f;

            for (int s = 0; s < sides; s++) {
                double a0 = (2.0 * Math.PI * s) / sides + timeSec * 0.06f;
                double a1 = (2.0 * Math.PI * (s + 1)) / sides + timeSec * 0.06f;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

                float ga = a * (0.86f + dmgGlow * 0.14f);
                // Сегмент 1 (y0 -> y1)
                bb.addVertex(mat, (float) (base.x + c0 * r0), (float) (base.y + y0), (float) (base.z + s0 * r0)).setUv(0f, 0f).setColor(cr, cg, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c1 * r0), (float) (base.y + y0), (float) (base.z + s1 * r0)).setUv(1f, 0f).setColor(cr, cg, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c1 * r1), (float) (base.y + y1), (float) (base.z + s1 * r1)).setUv(1f, 0.6f).setColor(cr, cg, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c0 * r1), (float) (base.y + y1), (float) (base.z + s0 * r1)).setUv(0f, 0.6f).setColor(cr, cg, 1f, ga);
                // Сегмент 2 (y1 -> y2)
                bb.addVertex(mat, (float) (base.x + c0 * r1), (float) (base.y + y1), (float) (base.z + s0 * r1)).setUv(0f, 0.6f).setColor(cr, cg, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c1 * r1), (float) (base.y + y1), (float) (base.z + s1 * r1)).setUv(1f, 0.6f).setColor(cr, cg, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c1 * r2), (float) (base.y + y2), (float) (base.z + s1 * r2)).setUv(1f, 1f).setColor(1f, 1f, 1f, ga);
                bb.addVertex(mat, (float) (base.x + c0 * r2), (float) (base.y + y2), (float) (base.z + s0 * r2)).setUv(0f, 1f).setColor(1f, 1f, 1f, ga);
            }
        }
        flush(bb);
    }

    /**
     * Исполинская изогнутая S-образная 3D-воронка «Снежного Смерча» (v0.41.0):
     * - Плавное живое покачивание оси (НЕ жёсткий прямой конус!)
     * - Реалистичное расширение к небу (узкое турбулентное основание -> широчайший раструб-колокол наверху)
     * - Спиральное закручивание UV + мягкое затухание альфы у самой земли и у облачной шапки наверху!
     */
    public static void drawCurvedTornadoFunnel3D(PoseStack poseStack, Vec3 baseCenter,
                                                 float height, float baseRadius, float topRadius,
                                                 float swayAmp, float timeSec, float twistTurns, float spinSpeed,
                                                 int stacks, int slices,
                                                 float r, float g, float b, float a) {
        if (height <= 0.1f || a <= 0.01f) return;
        int st = Math.max(8, stacks);
        int sl = Math.max(10, slices);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < st; i++) {
            float t0 = (float) i / (float) st;
            float t1 = (float) (i + 1) / (float) st;

            float y0 = t0 * height;
            float y1 = t1 * height;

            // Реалистичный профиль смерча: плавное расширение к широкой воронке вверху
            float flare0 = (float) Math.pow(t0, 1.55) + 0.06f * (float) Math.sin(t0 * Math.PI * 3.0 - timeSec * 2.2);
            float flare1 = (float) Math.pow(t1, 1.55) + 0.06f * (float) Math.sin(t1 * Math.PI * 3.0 - timeSec * 2.2);
            float rad0 = Math.max(0.25f, baseRadius + (topRadius - baseRadius) * flare0);
            float rad1 = Math.max(0.25f, baseRadius + (topRadius - baseRadius) * flare1);

            // S-образное плавное покачивание оси воронки (у земли жёстко закреплена, выше мягко изгибается!)
            float sw0 = swayAmp * t0 * (1.0f - 0.15f * t0);
            float sw1 = swayAmp * t1 * (1.0f - 0.15f * t1);
            double cx0 = baseCenter.x + Math.sin(t0 * 3.2 - timeSec * 0.85) * sw0;
            double cz0 = baseCenter.z + Math.cos(t0 * 2.7 - timeSec * 0.65) * sw0;
            double cx1 = baseCenter.x + Math.sin(t1 * 3.2 - timeSec * 0.85) * sw1;
            double cz1 = baseCenter.z + Math.cos(t1 * 2.7 - timeSec * 0.65) * sw1;

            // Плавное затухание у самой земли и у верхнего края
            float fade0 = Math.min(1.0f, t0 / 0.10f) * Math.min(1.0f, (1.0f - t0) / 0.14f);
            float fade1 = Math.min(1.0f, t1 / 0.10f) * Math.min(1.0f, (1.0f - t1) / 0.14f);
            float a0 = a * (0.20f + 0.80f * fade0);
            float a1 = a * (0.20f + 0.80f * fade1);

            // Лёгкий градиент яркости: у земли чуть светлее снежная пыль, в середине глубже, вверху мягкий иней
            float shade0 = 0.88f + 0.12f * (float) Math.cos(t0 * Math.PI * 1.6);
            float shade1 = 0.88f + 0.12f * (float) Math.cos(t1 * Math.PI * 1.6);

            float twist0 = t0 * twistTurns - timeSec * spinSpeed;
            float twist1 = t1 * twistTurns - timeSec * spinSpeed;

            for (int j = 0; j < sl; j++) {
                float u0 = (float) j / (float) sl;
                float u1 = (float) (j + 1) / (float) sl;
                double ang0 = u0 * Math.PI * 2.0;
                double ang1 = u1 * Math.PI * 2.0;

                float cos0 = (float) Math.cos(ang0), sin0 = (float) Math.sin(ang0);
                float cos1 = (float) Math.cos(ang1), sin1 = (float) Math.sin(ang1);

                // Лёгкая турбулентная волна по окружности
                float wob00 = 1.0f + 0.055f * (float) Math.sin(ang0 * 3.0 + t0 * 8.0 - timeSec * 4.2);
                float wob01 = 1.0f + 0.055f * (float) Math.sin(ang1 * 3.0 + t0 * 8.0 - timeSec * 4.2);
                float wob10 = 1.0f + 0.055f * (float) Math.sin(ang0 * 3.0 + t1 * 8.0 - timeSec * 4.2);
                float wob11 = 1.0f + 0.055f * (float) Math.sin(ang1 * 3.0 + t1 * 8.0 - timeSec * 4.2);

                float x00 = (float) cx0 + cos0 * rad0 * wob00;
                float z00 = (float) cz0 + sin0 * rad0 * wob00;
                float x01 = (float) cx0 + cos1 * rad0 * wob01;
                float z01 = (float) cz0 + sin1 * rad0 * wob01;
                float x11 = (float) cx1 + cos1 * rad1 * wob11;
                float z11 = (float) cz1 + sin1 * rad1 * wob11;
                float x10 = (float) cx1 + cos0 * rad1 * wob10;
                float z10 = (float) cz1 + sin0 * rad1 * wob10;

                float by0 = (float) baseCenter.y + y0;
                float by1 = (float) baseCenter.y + y1;

                bb.addVertex(mat, x00, by0, z00).setUv(u0 * 3.0f + twist0, t0 * 3.0f).setColor(r * shade0, g * shade0, b, a0);
                bb.addVertex(mat, x01, by0, z01).setUv(u1 * 3.0f + twist0, t0 * 3.0f).setColor(r * shade0, g * shade0, b, a0);
                bb.addVertex(mat, x11, by1, z11).setUv(u1 * 3.0f + twist1, t1 * 3.0f).setColor(r * shade1, g * shade1, b, a1);
                bb.addVertex(mat, x10, by1, z10).setUv(u0 * 3.0f + twist1, t1 * 3.0f).setColor(r * shade1, g * shade1, b, a1);
            }
        }
        flush(bb);
    }

    // =========================================================================
    // AWAKENED ICE v0.44.0 — 3D СКУЛЬПТУРНЫЙ «ЛЕДЯНОЙ ЛОТОС» (24 ЛЕПЕСТКА!)
    // =========================================================================

    /**
     * Гранёный изогнутый 3D-лепесток хрустального лотоса с рельефным центральным килем-ребром!
     * Левая и правая половины лепестка имеют противоположный наклон (чашевидный изгиб),
     * поэтому Френель-шейдер aether_aurora_ice чётко подсвечивает как края, так и центральную жилку!
     */
    public static void drawCurvedLotusPetal3D(PoseStack poseStack, Vec3 rootPos, float yawRad,
                                              float openAngleRad, float length, float maxWidth,
                                              float curlAmp, float cupDepth,
                                              float r, float g, float b, float a) {
        if (length <= 0.05f || maxWidth <= 0.02f || a <= 0.01f) return;

        Vec3 radDir = new Vec3(Math.cos(yawRad), 0.0, Math.sin(yawRad));
        Vec3 tanDir = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
        Vec3 upDir = new Vec3(0.0, 1.0, 0.0);

        int segs = 6;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 prevMid = null, prevL = null, prevR = null;
        float prevT = 0.0f;

        for (int i = 0; i <= segs; i++) {
            float t = (float) i / (float) segs;
            // Изящный S-изгиб лепестка: сначала чашеобразно внутрь, у самого кончика грациозно наружу!
            float ang = openAngleRad * (0.82f + 0.34f * t) + curlAmp * (float) Math.sin(t * Math.PI * 1.15f - 0.35f) * t;
            double dist = length * t;
            double reachR = Math.sin(ang) * dist;
            double reachY = Math.cos(ang) * dist;

            // Форма лепестка лотоса: узкое основание -> пышная середина (t ~ 0.52) -> бритвенно-острый кончик!
            float halfW = maxWidth * 0.5f * (float) Math.sin(Math.pow(Math.max(0.015, Math.min(0.992, t)), 0.72) * Math.PI);
            if (i == segs) halfW = 0.018f;

            // Вектор «внутрь чаши» перпендикулярно касательной лепестка (для рельефного V-изгиба)
            Vec3 inward = radDir.scale(-Math.cos(ang)).add(upDir.scale(Math.sin(ang))).normalize();
            float cup = cupDepth * (float) Math.sin(t * Math.PI);

            Vec3 curMid = rootPos.add(radDir.scale(reachR)).add(upDir.scale(reachY)).add(inward.scale(-cup * 0.45f));
            Vec3 curL = rootPos.add(radDir.scale(reachR)).add(upDir.scale(reachY)).add(tanDir.scale(-halfW)).add(inward.scale(cup));
            Vec3 curR = rootPos.add(radDir.scale(reachR)).add(upDir.scale(reachY)).add(tanDir.scale(halfW)).add(inward.scale(cup));

            if (prevMid != null) {
                float tipBoost0 = 0.90f + 0.10f * prevT;
                float tipBoost1 = 0.90f + 0.10f * t;
                float r0 = Math.min(1.0f, r * tipBoost0), g0 = Math.min(1.0f, g * tipBoost0);
                float r1 = Math.min(1.0f, r * tipBoost1), g1 = Math.min(1.0f, g * tipBoost1);

                // Левая грань лепестка (uv.x: 0 = край, 1 = центральный киль)
                bb.addVertex(mat, (float) prevL.x, (float) prevL.y, (float) prevL.z).setUv(0.0f, prevT).setColor(r0, g0, b, a);
                bb.addVertex(mat, (float) prevMid.x, (float) prevMid.y, (float) prevMid.z).setUv(1.0f, prevT).setColor(r0, g0, b, a);
                bb.addVertex(mat, (float) curMid.x, (float) curMid.y, (float) curMid.z).setUv(1.0f, t).setColor(r1, g1, b, a);
                bb.addVertex(mat, (float) curL.x, (float) curL.y, (float) curL.z).setUv(0.0f, t).setColor(r1, g1, b, a);

                // Правая грань лепестка (uv.x: 0 = центральный киль, 1 = край)
                bb.addVertex(mat, (float) prevMid.x, (float) prevMid.y, (float) prevMid.z).setUv(0.0f, prevT).setColor(r0, g0, b, a);
                bb.addVertex(mat, (float) prevR.x, (float) prevR.y, (float) prevR.z).setUv(1.0f, prevT).setColor(r0, g0, b, a);
                bb.addVertex(mat, (float) curR.x, (float) curR.y, (float) curR.z).setUv(1.0f, t).setColor(r1, g1, b, a);
                bb.addVertex(mat, (float) curMid.x, (float) curMid.y, (float) curMid.z).setUv(0.0f, t).setColor(r1, g1, b, a);
            }
            prevMid = curMid;
            prevL = curL;
            prevR = curR;
            prevT = t;
        }
        flush(bb);
    }

    /**
     * Полный 3-ярусный 3D «Ледяной Лотос» (24 лепестка: 8 внешних + 8 средних + 8 внутренних).
     * bloomOuter/Mid/Inner — степень раскрытия каждого яруса от 0.0 (бутон) до 1.0 (полный 13-бл. расцвет).
     */
    public static void drawFrostLotus3D(PoseStack poseStack, Vec3 center, float baseYaw, float scale,
                                        float bloomOuter, float bloomMid, float bloomInner,
                                        float r, float g, float b, float a) {
        if (scale <= 0.02f || a <= 0.01f) return;

        // 1. Внешний ярус: 8 исполинских лепестков (раскрываются почти горизонтально до ~13 бл. в диаметре!)
        float angOut = 0.22f + bloomOuter * 1.12f;
        for (int i = 0; i < 8; i++) {
            float yaw = baseYaw + (float) (i * Math.PI * 0.25);
            Vec3 root = center.add(Math.cos(yaw) * 0.95 * scale, 0.14 * scale, Math.sin(yaw) * 0.95 * scale);
            drawCurvedLotusPetal3D(poseStack, root, yaw, angOut, 6.2f * scale, 2.75f * scale,
                    0.26f, 0.42f * scale, r * 0.92f, g * 0.97f, b, a * 0.96f);
        }

        // 2. Средний ярус: 8 лепестков со сдвигом на 22.5° (грациозная чаша)
        float angMid = 0.14f + bloomMid * 0.80f;
        for (int i = 0; i < 8; i++) {
            float yaw = baseYaw + 0.3927f + (float) (i * Math.PI * 0.25);
            Vec3 root = center.add(Math.cos(yaw) * 0.65 * scale, 0.24 * scale, Math.sin(yaw) * 0.65 * scale);
            drawCurvedLotusPetal3D(poseStack, root, yaw, angMid, 4.9f * scale, 2.15f * scale,
                    0.18f, 0.34f * scale, r * 0.96f, g * 0.99f, b, a * 0.98f);
        }

        // 3. Внутренний ярус: 8 вертикальных лепестков-короны, обнимающих сияющее сердце цветка!
        float angIn = 0.06f + bloomInner * 0.46f;
        for (int i = 0; i < 8; i++) {
            float yaw = baseYaw + (float) (i * Math.PI * 0.25);
            Vec3 root = center.add(Math.cos(yaw) * 0.38 * scale, 0.34 * scale, Math.sin(yaw) * 0.38 * scale);
            drawCurvedLotusPetal3D(poseStack, root, yaw, angIn, 3.6f * scale, 1.55f * scale,
                    0.10f, 0.26f * scale, 1.0f, 1.0f, 1.0f, a);
        }
    }

    // =========================================================================
    // AWAKENED FIRE SCHOOL 3D GEOMETRY (v0.46.0 — VOLUMETRIC DAYTIME-PROOF FIRE!)
    // СКУЛЬПТУРНЫЙ ФЕНИКС, ОБЪЁМНАЯ КИЦУНЭ, ПЫШНЫЕ 3D-ХВОСТЫ, СТЕНЫ ОГНЯ, КЛИНКИ!
    // =========================================================================

    /**
     * Плоский радиально-маскируемый круг (UV строго [0..1]) для шейдера ModShaders.MOLTEN_CRUST.
     */
    public static void drawMoltenDisc3D(PoseStack poseStack, Vec3 center, float radius, float yawRad,
                                        float r, float g, float b, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        double c = Math.cos(yawRad);
        double s = Math.sin(yawRad);
        Vec3 right = new Vec3(c * radius, 0.0, s * radius);
        Vec3 fwd = new Vec3(-s * radius, 0.0, c * radius);

        Vec3 p0 = center.subtract(right).subtract(fwd);
        Vec3 p1 = center.add(right).subtract(fwd);
        Vec3 p2 = center.add(right).add(fwd);
        Vec3 p3 = center.subtract(right).add(fwd);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0.0f, 0.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1.0f, 0.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(1.0f, 1.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(0.0f, 1.0f).setColor(r, g, b, a);
        flush(bb);
    }

    /**
     * Объёмная 8-гранная пламенная 3D-труба вдоль массива точек (используется для тела и шеи Феникса,
     * пышных хвостов Кицунэ и плотных огненных конусов — имеет реальную толщину с ЛЮБОГО ракурса!).
     */
    public static void drawFlameBodyTube3D(PoseStack poseStack, Vec3[] pts, float[] radii, int sides,
                                           float r, float g, float b, float a) {
        int n = pts.length;
        if (n < 2 || a <= 0.01f) return;
        int sl = Math.max(6, sides);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 prevRight = null;
        for (int i = 0; i < n - 1; i++) {
            float v0 = (float) i / (float) (n - 1);
            float v1 = (float) (i + 1) / (float) (n - 1);
            Vec3 c0 = pts[i], c1 = pts[i + 1];
            Vec3 tan = c1.subtract(c0);
            if (tan.lengthSqr() < 1e-6) continue;
            tan = tan.normalize();
            Vec3 ref = Math.abs(tan.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            Vec3 right = tan.cross(ref).normalize();
            if (prevRight != null && prevRight.dot(right) < 0.0) right = right.scale(-1.0);
            prevRight = right;
            Vec3 up = right.cross(tan).normalize();

            float rad0 = Math.max(0.02f, radii[i]);
            float rad1 = Math.max(0.02f, radii[i + 1]);

            for (int s = 0; s < sl; s++) {
                float u0 = (float) s / (float) sl;
                float u1 = (float) (s + 1) / (float) sl;
                double a0 = u0 * Math.PI * 2.0;
                double a1 = u1 * Math.PI * 2.0;
                Vec3 d0 = right.scale(Math.cos(a0)).add(up.scale(Math.sin(a0)));
                Vec3 d1 = right.scale(Math.cos(a1)).add(up.scale(Math.sin(a1)));

                Vec3 p00 = c0.add(d0.scale(rad0));
                Vec3 p10 = c0.add(d1.scale(rad0));
                Vec3 p11 = c1.add(d1.scale(rad1));
                Vec3 p01 = c1.add(d0.scale(rad1));

                // uv.x в середине каждой грани (0.25..0.75) чтобы труба не распадалась на дыры в швах!
                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(0.25f + u0 * 0.5f, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(0.25f + u1 * 0.5f, v0).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(0.25f + u1 * 0.5f, v1).setColor(r, g, b, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(0.25f + u0 * 0.5f, v1).setColor(r, g, b, a);
            }
        }
        flush(bb);
    }

    /**
     * Изящное объёмное 3D огненное перо (2 скрещённые изогнутые плоскости — видно с любого ракурса!).
     */
    public static void drawFlameFeather3D(PoseStack poseStack, Vec3 rootPos, Vec3 dir, Vec3 curveNormal,
                                          float length, float maxWidth, float curveAmp,
                                          float r, float g, float b, float a) {
        if (length <= 0.04f || maxWidth <= 0.01f || a <= 0.01f) return;
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : dir.normalize();
        Vec3 up = curveNormal.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : curveNormal.normalize();
        Vec3 side = fwd.cross(up);
        if (side.lengthSqr() < 1e-4) {
            Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            side = fwd.cross(ref).normalize();
        } else {
            side = side.normalize();
        }
        up = side.cross(fwd).normalize();

        int segs = 5;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int plane = 0; plane < 2; plane++) {
            Vec3 wAxis = (plane == 0) ? side : side.scale(0.35).add(up.scale(0.93)).normalize();
            float wMul = (plane == 0) ? 1.0f : 0.42f;
            Vec3 prevL = null, prevR = null;
            float prevT = 0.0f;
            for (int i = 0; i <= segs; i++) {
                float t = (float) i / (float) segs;
                double along = length * t;
                double bend = Math.sin(t * Math.PI * 1.15 - 0.15) * curveAmp * t;
                float hw = maxWidth * 0.5f * wMul * (float) Math.sin(Math.pow(Math.max(0.02, Math.min(0.99, t)), 0.62) * Math.PI);
                if (i == segs) hw = 0.02f;

                Vec3 c = rootPos.add(fwd.scale(along)).add(up.scale(bend));
                Vec3 pL = c.add(wAxis.scale(-hw));
                Vec3 pR = c.add(wAxis.scale(hw));

                if (prevL != null) {
                    bb.addVertex(mat, (float) prevL.x, (float) prevL.y, (float) prevL.z).setUv(0.0f, prevT).setColor(r, g, b, a);
                    bb.addVertex(mat, (float) prevR.x, (float) prevR.y, (float) prevR.z).setUv(1.0f, prevT).setColor(r, g, b, a);
                    bb.addVertex(mat, (float) pR.x, (float) pR.y, (float) pR.z).setUv(1.0f, t).setColor(r, g, b, a);
                    bb.addVertex(mat, (float) pL.x, (float) pL.y, (float) pL.z).setUv(0.0f, t).setColor(r, g, b, a);
                }
                prevL = pL;
                prevR = pR;
                prevT = t;
            }
        }
        flush(bb);
    }

    /**
     * Величественные 3-ярусные 3D «Крылья Феникса» (36 объёмных изогнутых перьев + огненная дуга-кость!).
     * foldFrac: 0.0 = широко распахнуты, 1.0 = сложены в стрелу для пикирования!
     */
    public static void drawPhoenixWings3D(PoseStack poseStack, Vec3 anchor, Vec3 forwardDir, Vec3 upDir,
                                          float halfSpan, float openFrac, float foldFrac, float flapPhase,
                                          float r, float g, float b, float a) {
        if (halfSpan <= 0.1f || openFrac <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : forwardDir.normalize();
        Vec3 upRef = upDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : upDir.normalize();
        Vec3 right = fwd.cross(upRef);
        right = right.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
        Vec3 up = right.cross(fwd).normalize();

        float span = halfSpan * openFrac * (1.0f - foldFrac * 0.58f);
        float flapInner = (float) Math.sin(flapPhase) * 0.30f * (1.0f - foldFrac);
        float flapOuter = (float) Math.sin(flapPhase - 0.80f) * 0.54f * (1.0f - foldFrac);

        for (float sgn = -1.0f; sgn <= 1.0f; sgn += 2.0f) {
            // Плавная передняя кость-арка крыла (5 точек)
            Vec3[] arm = new Vec3[5];
            float[] armR = new float[5];
            for (int k = 0; k < 5; k++) {
                float f = (float) k / 4.0f;
                float lf = flapInner + (flapOuter - flapInner) * f;
                double backSweep = -(0.08 + f * (0.28 + foldFrac * 0.95));
                arm[k] = anchor.add(right.scale(sgn * span * (0.06f + f * 0.62f)))
                        .add(up.scale(span * (0.10f + (float) Math.sin(f * Math.PI * 0.82) * 0.22f + lf * 0.38f)))
                        .add(fwd.scale(span * backSweep));
                armR[k] = span * (0.048f - f * 0.032f);
            }
            drawFlameBodyTube3D(poseStack, arm, armR, 6, 1.00f, 0.78f, 0.22f, a);

            // 3 яруса по 6 перьев (18 на крыло = 36 всего): алый внешний -> оранжевый средний -> золотой внутренний!
            for (int tier = 0; tier < 3; tier++) {
                int count = 6;
                for (int i = 0; i < count; i++) {
                    float f = (float) i / (float) (count - 1);
                    float lf = flapInner + (flapOuter - flapInner) * f;
                    Vec3 root = anchor.add(right.scale(sgn * span * (0.08f + f * 0.58f)))
                            .add(up.scale(span * (0.08f + (float) Math.sin(f * Math.PI * 0.82) * 0.20f + lf * 0.36f) - tier * span * 0.04f))
                            .add(fwd.scale(-span * (0.10f + f * (0.24f + foldFrac * 0.90f))));

                    double outComp = (0.34 + f * 0.76) * (1.0 - foldFrac * 0.65);
                    double upComp = (0.28 - (1.0 - f) * 0.44) + lf * 0.92 - tier * 0.08;
                    double backComp = -(0.56 + (1.0 - f) * 0.36 + foldFrac * 0.85);
                    Vec3 fDir = right.scale(sgn * outComp).add(up.scale(upComp)).add(fwd.scale(backComp)).normalize();

                    float fLen = span * (tier == 0 ? (0.48f + f * 0.46f) : (tier == 1 ? (0.36f + f * 0.32f) : (0.24f + f * 0.20f)));
                    float fWid = span * (tier == 0 ? (0.19f + (1.0f - f) * 0.06f) : (tier == 1 ? 0.16f : 0.13f));
                    float curve = -fLen * (0.18f + f * 0.12f);

                    float tr = 1.00f;
                    float tg = (tier == 0) ? 0.22f : ((tier == 1) ? 0.52f : 0.88f);
                    float tb = (tier == 0) ? 0.04f : ((tier == 1) ? 0.08f : 0.32f);
                    drawFlameFeather3D(poseStack, root, fDir, up, fLen, fWid, curve, tr, tg, tb, a * (tier == 0 ? 0.96f : 0.90f));
                }
            }
        }
    }

    /**
     * Полноценный скульптурный 3D «Феникс» (БЕЗ кружочка-сферы!):
     * вытянутое обтекаемое 8-гранное туловище и изогнутая шея, голова с острым золотым клювом,
     * 3-перьевой царский хохолок, огромные 3-ярусные крылья (36 перьев) и 5 пышных 3D-хвостов!
     */
    public static void drawSculptedPhoenix3D(PoseStack poseStack, Vec3 center, Vec3 forwardDir, Vec3 upDir,
                                             float scale, float openFrac, float foldFrac, float flapPhase,
                                             float timeSec, float a) {
        if (scale <= 0.1f || openFrac <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : forwardDir.normalize();
        Vec3 upRef = upDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : upDir.normalize();
        Vec3 right = fwd.cross(upRef);
        if (right.lengthSqr() < 1e-5) {
            Vec3 ref = Math.abs(fwd.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            right = fwd.cross(ref).normalize();
        } else {
            right = right.normalize();
        }
        Vec3 up = right.cross(fwd).normalize();

        float sc = scale * openFrac;

        // 1. Обтекаемое 10-сегментное туловище + грациозная лебединая шея Феникса (от хвоста к голове!)
        Vec3[] spine = new Vec3[10];
        float[] sRad = {0.14f, 0.36f, 0.62f, 0.78f, 0.72f, 0.44f, 0.30f, 0.26f, 0.34f, 0.18f};
        for (int i = 0; i < 10; i++) {
            float t = (float) i / 9.0f; // 0 = основание хвоста, 1 = голова
            double zOff = (-2.6 + t * 5.8) * sc;
            double yOff = (t > 0.5 ? Math.sin((t - 0.5) * Math.PI * 1.4) * 0.95 * (1.0 - foldFrac * 0.7) : -Math.sin(t * Math.PI) * 0.15) * sc;
            spine[i] = center.add(fwd.scale(zOff)).add(up.scale(yOff));
            sRad[i] *= sc;
        }
        drawFlameBodyTube3D(poseStack, spine, sRad, 8, 1.00f, 0.46f, 0.08f, a);

        // 2. Голова с острым золотым клювом и царским 3-перьевым хохолком!
        Vec3 headPos = spine[8];
        Vec3 beakDir = fwd.add(up.scale(-0.14 * (1.0 - foldFrac))).normalize();
        drawFlameFeather3D(poseStack, headPos.add(fwd.scale(0.15 * sc)), beakDir, up, 1.45f * sc, 0.46f * sc, -0.18f * sc, 1.00f, 0.90f, 0.38f, a);
        for (int c = -1; c <= 1; c++) {
            Vec3 cDir = fwd.scale(-0.78).add(up.scale(0.58 - Math.abs(c) * 0.12)).add(right.scale(c * 0.28)).normalize();
            drawFlameFeather3D(poseStack, headPos.add(up.scale(0.22 * sc)), cDir, up, (2.2f - Math.abs(c) * 0.45f) * sc, 0.52f * sc, 0.32f * sc, 1.00f, 0.84f, 0.28f, a);
        }

        // 3. Огромные 3-ярусные крылья феникса (36 перьев, размах ~18 бл. при scale=2.2!)
        drawPhoenixWings3D(poseStack, spine[4].add(up.scale(0.32 * sc)), fwd, up,
                4.2f * sc, 1.0f, foldFrac, flapPhase, 1.00f, 0.34f, 0.05f, a);

        // 4. Пять длинных струящихся объёмных 3D-хвостов-перьев с живой волной!
        Vec3 tailRoot = spine[0];
        for (int tIdx = 0; tIdx < 5; tIdx++) {
            float norm = (tIdx - 2.0f) / 2.0f; // -1..+1
            Vec3[] tp = new Vec3[8];
            float[] tr = new float[8];
            float tLen = (5.6f - Math.abs(norm) * 1.45f) * sc;
            for (int i = 0; i < 8; i++) {
                float f = (float) i / 7.0f;
                double waveY = Math.sin(f * Math.PI * 2.2 - timeSec * 7.5 + tIdx * 0.9) * 0.58 * f * sc;
                double waveX = Math.cos(f * Math.PI * 1.8 - timeSec * 5.8 + tIdx * 1.3) * 0.32 * f * sc;
                tp[i] = tailRoot.add(fwd.scale(-f * tLen))
                        .add(right.scale(norm * f * 1.45 * sc + waveX))
                        .add(up.scale(waveY - f * 0.35 * sc));
                tr[i] = (float) Math.sin(Math.pow(Math.max(0.04, 1.0 - f * 0.96), 0.7) * Math.PI * 0.85)
                        * (tIdx == 2 ? 0.30f : 0.20f) * sc;
            }
            drawFlameBodyTube3D(poseStack, tp, tr, 6, 1.00f, tIdx == 2 ? 0.82f : 0.36f, tIdx == 2 ? 0.26f : 0.06f, a * 0.95f);
        }
    }

    /**
     * Толстый, объёмный, широкий 3D огненный полумесяц-росчерк (с углом наклона rollRad для X-ударов!).
     */
    public static void drawVolumetricFlameSlash3D(PoseStack poseStack, Vec3 center, Vec3 forwardDir,
                                                  float radius, float arcSpanRad, float thickness, float rollRad,
                                                  float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Vec3 fwd = forwardDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : forwardDir.normalize();
        Vec3 upRef = Math.abs(fwd.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 r0 = fwd.cross(upRef).normalize();
        Vec3 u0 = r0.cross(fwd).normalize();
        double cr = Math.cos(rollRad), sr = Math.sin(rollRad);
        Vec3 right = r0.scale(cr).add(u0.scale(sr));
        Vec3 up = r0.scale(-sr).add(u0.scale(cr));

        int segs = 14;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        Vec3 pOutPrev = null, pInPrev = null, pTopPrev = null, pBotPrev = null;
        float prevU = 0.0f;
        for (int i = 0; i <= segs; i++) {
            float u = (float) i / (float) segs;
            double ang = (u - 0.5) * arcSpanRad;
            Vec3 radial = fwd.scale(Math.cos(ang)).add(right.scale(Math.sin(ang)));
            float prof = (float) Math.sin(u * Math.PI);
            float th = thickness * prof;
            float h = thickness * 0.32f * prof;

            Vec3 pOut = center.add(radial.scale(radius));
            Vec3 pIn = center.add(radial.scale(Math.max(0.1, radius - th)));
            Vec3 pMid = center.add(radial.scale(Math.max(0.1, radius - th * 0.42)));
            Vec3 pTop = pMid.add(up.scale(h));
            Vec3 pBot = pMid.subtract(up.scale(h));

            if (pOutPrev != null) {
                float a0 = a * (float) Math.sin(prevU * Math.PI);
                float a1 = a * prof;
                // Верхний скос (острая золотая кромка -> раскалённый гребень)
                bb.addVertex(mat, (float) pOutPrev.x, (float) pOutPrev.y, (float) pOutPrev.z).setUv(0.5f, 0.05f).setColor(1.0f, 0.92f, 0.48f, a0);
                bb.addVertex(mat, (float) pOut.x, (float) pOut.y, (float) pOut.z).setUv(0.5f, 0.05f).setColor(1.0f, 0.92f, 0.48f, a1);
                bb.addVertex(mat, (float) pTop.x, (float) pTop.y, (float) pTop.z).setUv(0.5f, 0.48f).setColor(r, g, b, a1);
                bb.addVertex(mat, (float) pTopPrev.x, (float) pTopPrev.y, (float) pTopPrev.z).setUv(0.5f, 0.48f).setColor(r, g, b, a0);
                // Верхний тыл (гребень -> рваный алый хвост пламени)
                bb.addVertex(mat, (float) pTopPrev.x, (float) pTopPrev.y, (float) pTopPrev.z).setUv(0.5f, 0.48f).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) pTop.x, (float) pTop.y, (float) pTop.z).setUv(0.5f, 0.48f).setColor(r, g, b, a1);
                bb.addVertex(mat, (float) pIn.x, (float) pIn.y, (float) pIn.z).setUv(0.5f, 0.98f).setColor(r * 0.8f, g * 0.3f, 0.02f, a1);
                bb.addVertex(mat, (float) pInPrev.x, (float) pInPrev.y, (float) pInPrev.z).setUv(0.5f, 0.98f).setColor(r * 0.8f, g * 0.3f, 0.02f, a0);
                // Нижний скос
                bb.addVertex(mat, (float) pOutPrev.x, (float) pOutPrev.y, (float) pOutPrev.z).setUv(0.5f, 0.05f).setColor(1.0f, 0.92f, 0.48f, a0);
                bb.addVertex(mat, (float) pBotPrev.x, (float) pBotPrev.y, (float) pBotPrev.z).setUv(0.5f, 0.48f).setColor(r, g, b, a0);
                bb.addVertex(mat, (float) pBot.x, (float) pBot.y, (float) pBot.z).setUv(0.5f, 0.48f).setColor(r, g, b, a1);
                bb.addVertex(mat, (float) pOut.x, (float) pOut.y, (float) pOut.z).setUv(0.5f, 0.05f).setColor(1.0f, 0.92f, 0.48f, a1);
            }
            pOutPrev = pOut; pInPrev = pIn; pTopPrev = pTop; pBotPrev = pBot; prevU = u;
        }
        flush(bb);
    }

    /**
     * Стильный резной 3D «Огненный Фонарь-Талисман Кицунэ» (вместо неловких фигурок лис!):
     * гранёный ромб-кристалл с 4 вертикальными лентами-офуда и перекрещённым ореолом!
     */
    public static void drawKitsuneTalisman3D(PoseStack poseStack, Vec3 center, float scale,
                                              float spinRad, float bobPhase,
                                              float r, float g, float b, float a) {
        if (scale <= 0.05f || a <= 0.01f) return;
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        // Двойной вертикальный гранёный ромб-фонарь
        drawMoltenMonolithBlade3D(poseStack, center, up, 1.15f * scale, 0.42f * scale, spinRad, r, g, b, a);
        drawMoltenMonolithBlade3D(poseStack, center, new Vec3(0.0, -1.0, 0.0), 0.95f * scale, 0.38f * scale, spinRad + 0.785f, r, g * 0.75f, b, a * 0.95f);

        // 4 парящих заострённых «бумажных» огненных талисмана офуда по кругу вокруг фонаря
        for (int i = 0; i < 4; i++) {
            double ang = spinRad + i * (Math.PI * 0.5);
            Vec3 rVec = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
            Vec3 tRoot = center.add(rVec.scale(0.68f * scale)).add(0.0, Math.sin(bobPhase + i * 1.57f) * 0.14f * scale - 0.15f * scale, 0.0);
            Vec3 tDir = new Vec3(Math.cos(ang) * 0.18, -0.96, Math.sin(ang) * 0.18).normalize();
            drawFlameFeather3D(poseStack, tRoot, tDir, rVec, 1.15f * scale, 0.28f * scale, 0.12f * scale,
                    1.00f, 0.78f, 0.24f, a * 0.92f);
        }
    }

    /**
     * Скульптурная 7.5-метровая обсидианово-золотая арка «Врат Пекла» (в стиле японских Тории!):
     * - 2 массивные сужающиеся колонны из вулканического базальта с огненным кантом
     * - Нижняя перекладина (нуки) + изогнутая широкая верхняя балка-арка (касаги) с острыми крыльями
     * Вызывается под ModShaders.EARTH_STONE (каменный каркас) и затем отдельно под FLAME_WALL (огненное зеркало)!
     */
    public static void drawInfernoPortalFrame3D(PoseStack poseStack, Vec3 baseCenter, Vec3 facingDir,
                                                float halfWidth, float height, float openFrac,
                                                float r, float g, float b, float a) {
        if (height <= 0.1f || openFrac <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(facingDir.x, 0.0, facingDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);

        float sc = openFrac;
        float h = height * sc;
        float hw = halfWidth * sc;

        // 1. Две сужающиеся обсидиановые колонны-пилоны по бокам + острые пьедесталы
        for (float sgn = -1.0f; sgn <= 1.0f; sgn += 2.0f) {
            Vec3 pBase = baseCenter.add(right.scale(sgn * hw)).add(0.0, -0.35, 0.0);
            Vec3 pTop = baseCenter.add(right.scale(sgn * hw * 0.90f)).add(0.0, h * 0.94f, 0.0);
            drawFlameBodyTube3D(poseStack,
                    new Vec3[]{pBase, pBase.lerp(pTop, 0.5), pTop},
                    new float[]{0.62f * sc, 0.44f * sc, 0.36f * sc},
                    6, r, g, b, a);
            // Мощная базальтовая подставка-камень у ног каждой колонны
            drawMoltenMonolithBlade3D(poseStack, pBase.add(0.0, 0.25, 0.0), up, 1.45f * sc, 0.78f * sc,
                    (float) Math.atan2(fwd.z, fwd.x), r * 0.9f, g * 0.8f, b * 0.8f, a);
        }

        // 2. Вторая поперечная балка (нуки) на высоте ~74%
        Vec3 nukiL = baseCenter.add(right.scale(-hw * 1.24f)).add(0.0, h * 0.74f, 0.0);
        Vec3 nukiR = baseCenter.add(right.scale( hw * 1.24f)).add(0.0, h * 0.74f, 0.0);
        drawFlameBodyTube3D(poseStack,
                new Vec3[]{nukiL, nukiL.lerp(nukiR, 0.5), nukiR},
                new float[]{0.20f * sc, 0.30f * sc, 0.20f * sc},
                6, r * 1.15f, g * 1.15f, b, a);

        // 3. Главная верхняя изогнутая дуга-перекладина Тории (касаги) с вздёрнутыми краями!
        Vec3[] archPts = new Vec3[9];
        float[] archRad = new float[9];
        for (int i = 0; i <= 8; i++) {
            float u = (float) i / 8.0f; // 0..1
            float norm = (u - 0.5f) * 2.0f; // -1..+1
            double side = norm * hw * 1.50;
            // Изящный изгиб вверх на концах арки (norm^2)
            double lift = h * 0.93 + (norm * norm) * 1.15 * sc;
            archPts[i] = baseCenter.add(right.scale(side)).add(0.0, lift, 0.0);
            archRad[i] = (0.50f - Math.abs(norm) * 0.14f) * sc;
        }
        drawFlameBodyTube3D(poseStack, archPts, archRad, 6, r * 1.10f, g * 1.05f, b, a);

        // 4. Центральный вертикальный ромб-табличка (гаку) прямо под сводом арки!
        Vec3 tabletBase = baseCenter.add(0.0, h * 0.71f, 0.0);
        drawMoltenMonolithBlade3D(poseStack, tabletBase, up, 1.55f * sc, 0.42f * sc,
                (float) Math.atan2(fwd.z, fwd.x) + 1.57f, r * 1.2f, g * 1.3f, b, a);
    }

    /**
     * Плоская вертикальная живая завеса пламени ВНУТРИ арки портала (для ModShaders.FLAME_WALL).
     */
    public static void drawInfernoPortalSheet3D(PoseStack poseStack, Vec3 baseCenter, Vec3 facingDir,
                                                float halfWidth, float height, float openFrac,
                                                float r, float g, float b, float a) {
        if (height <= 0.1f || openFrac <= 0.02f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(facingDir.x, 0.0, facingDir.z);
        fwd = fwd.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : fwd.normalize();
        Vec3 right = fwd.cross(new Vec3(0.0, 1.0, 0.0)).normalize();

        float hw = halfWidth * 0.86f * openFrac;
        float h = height * 0.90f * openFrac;
        Vec3 pBL = baseCenter.add(right.scale(-hw)).add(0.0, 0.05, 0.0);
        Vec3 pBR = baseCenter.add(right.scale( hw)).add(0.0, 0.05, 0.0);
        Vec3 pTR = baseCenter.add(right.scale( hw * 0.94f)).add(0.0, h, 0.0);
        Vec3 pTL = baseCenter.add(right.scale(-hw * 0.94f)).add(0.0, h, 0.0);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // uv.x = 0..3 повторяет языки огня, uv.y = 0 (основание) -> 0.86 (не задевает прозрачную пустоту наверху!)
        bb.addVertex(mat, (float) pBL.x, (float) pBL.y, (float) pBL.z).setUv(0.0f, 0.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) pBR.x, (float) pBR.y, (float) pBR.z).setUv(3.0f, 0.0f).setColor(r, g, b, a);
        bb.addVertex(mat, (float) pTR.x, (float) pTR.y, (float) pTR.z).setUv(3.0f, 0.84f).setColor(r, g * 0.6f, b, a);
        bb.addVertex(mat, (float) pTL.x, (float) pTL.y, (float) pTL.z).setUv(0.0f, 0.84f).setColor(r, g * 0.6f, b, a);
        flush(bb);
    }

    /**
     * Высокая живая 3D «Стена Пламени» (дуга от startAngle на arcSpanRad, идеально для ModShaders.FLAME_WALL!).
     */
    public static void drawFlameWallCurtain3D(PoseStack poseStack, Vec3 center, float radius,
                                              float startAngleRad, float arcSpanRad, float height,
                                              float uvRepeats, int segments, float a) {
        if (radius <= 0.1f || height <= 0.05f || Math.abs(arcSpanRad) < 0.01f || a <= 0.01f) return;
        int segs = Math.max(6, segments);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / (float) segs;
            float f1 = (float) (i + 1) / (float) segs;
            double a0 = startAngleRad + f0 * arcSpanRad;
            double a1 = startAngleRad + f1 * arcSpanRad;

            // Мягкое затухание на самом переднем кончике растущей дуги (если круг ещё не замкнут)
            boolean closed = Math.abs(arcSpanRad) >= 6.20f;
            float fade0 = closed ? 1.0f : Math.min(1.0f, Math.min(f0 / 0.06f, (1.0f - f0) / 0.06f));
            float fade1 = closed ? 1.0f : Math.min(1.0f, Math.min(f1 / 0.06f, (1.0f - f1) / 0.06f));

            float x0 = (float) (center.x + Math.cos(a0) * radius);
            float z0 = (float) (center.z + Math.sin(a0) * radius);
            float x1 = (float) (center.x + Math.cos(a1) * radius);
            float z1 = (float) (center.z + Math.sin(a1) * radius);
            float yBot = (float) center.y - 0.1f;
            float yTop = (float) center.y + height;

            float u0 = f0 * uvRepeats;
            float u1 = f1 * uvRepeats;
            bb.addVertex(mat, x0, yBot, z0).setUv(u0, 0.0f).setColor(1.0f, 0.85f, 0.35f, a * fade0);
            bb.addVertex(mat, x1, yBot, z1).setUv(u1, 0.0f).setColor(1.0f, 0.85f, 0.35f, a * fade1);
            bb.addVertex(mat, x1, yTop, z1).setUv(u1, 1.0f).setColor(1.0f, 0.35f, 0.05f, a * fade1);
            bb.addVertex(mat, x0, yTop, z0).setUv(u0, 1.0f).setColor(1.0f, 0.35f, 0.05f, a * fade0);
        }
        flush(bb);
    }

    /**
     * Исполинский 6-гранный обсидианово-огненный клинок-монолит (для «Врат Пекла»!).
     */
    public static void drawMoltenMonolithBlade3D(PoseStack poseStack, Vec3 base, Vec3 axisDir,
                                                 float height, float width, float yawRad,
                                                 float r, float g, float b, float a) {
        if (height <= 0.1f || a <= 0.01f) return;
        Vec3 up = axisDir.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : axisDir.normalize();
        Vec3 ref = Math.abs(up.y) > 0.92 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
        Vec3 r0 = up.cross(ref).normalize();
        Vec3 f0 = r0.cross(up).normalize();
        double cr = Math.cos(yawRad), sr = Math.sin(yawRad);
        Vec3 right = r0.scale(cr).add(f0.scale(sr));
        Vec3 fwd = r0.scale(-sr).add(f0.scale(cr));

        // 3 яруса: основание -> широкая гарда (65%) -> бритвенное остриё (100%)
        Vec3 mid = base.add(up.scale(height * 0.68f));
        Vec3 tip = base.add(up.scale(height));
        float[] sx = {width, 0.0f, -width, 0.0f};
        float[] sz = {0.0f, width * 0.42f, 0.0f, -width * 0.42f};

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vec3 d0 = right.scale(sx[i]).add(fwd.scale(sz[i]));
            Vec3 d1 = right.scale(sx[j]).add(fwd.scale(sz[j]));
            Vec3 b0 = base.add(d0.scale(0.85));
            Vec3 b1 = base.add(d1.scale(0.85));
            Vec3 m0 = mid.add(d0);
            Vec3 m1 = mid.add(d1);

            float sh = (i % 2 == 0) ? 1.0f : 0.72f;
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0.0f, 0.0f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1.0f, 0.0f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1.0f, 0.68f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0.0f, 0.68f).setColor(r * sh, g * sh, b * sh, a);

            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0.0f, 0.68f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1.0f, 0.68f).setColor(r * sh, g * sh, b * sh, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(1.0f, 1.0f).setColor(1.0f, 0.85f, 0.35f, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.0f, 1.0f).setColor(1.0f, 0.85f, 0.35f, a);
        }
        flush(bb);
    }

    /**
     * Скульптурная угловатая 3D «Вулканическая Глыба» (для «Сердца Вулкана» v0.48.0):
     * 8-гранный асимметричный обломок скалы с фасеточными сколами (EARTH_STONE или PHOENIX_FLAME слой).
     * При рисовании внутреннего слоя чуть большего масштаба сквозь трещины сияет раскалённая магма!
     */
    public static void drawMoltenBoulder3D(PoseStack poseStack, Vec3 center, float radius,
                                           float rotY, float rotX, float seed,
                                           float r, float g, float b, float a) {
        if (radius <= 0.04f || a <= 0.01f) return;

        int stacks = 5;
        int slices = 7;
        float cy = (float) Math.cos(rotY), sy = (float) Math.sin(rotY);
        float cx = (float) Math.cos(rotX), sx = (float) Math.sin(rotX);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / (float) stacks;
            float v1 = (float) (i + 1) / (float) stacks;
            double phi0 = (v0 - 0.5) * Math.PI;
            double phi1 = (v1 - 0.5) * Math.PI;

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / (float) slices;
                float u1 = (float) (j + 1) / (float) slices;
                double th0 = u0 * Math.PI * 2.0;
                double th1 = u1 * Math.PI * 2.0;

                Vec3 p00 = boulderVertex(center, radius, phi0, th0, seed, cy, sy, cx, sx);
                Vec3 p10 = boulderVertex(center, radius, phi0, th1, seed, cy, sy, cx, sx);
                Vec3 p11 = boulderVertex(center, radius, phi1, th1, seed, cy, sy, cx, sx);
                Vec3 p01 = boulderVertex(center, radius, phi1, th0, seed, cy, sy, cx, sx);

                // Контрастная фасеточная светотень граней скалы
                float shade = 0.72f + 0.28f * (float) Math.sin(phi0 + 0.8 + j * 1.1);
                float cr = Math.min(1.0f, r * shade);
                float cg = Math.min(1.0f, g * shade);
                float cb = Math.min(1.0f, b * shade);

                bb.addVertex(mat, (float) p00.x, (float) p00.y, (float) p00.z).setUv(u0, v0).setColor(cr, cg, cb, a);
                bb.addVertex(mat, (float) p10.x, (float) p10.y, (float) p10.z).setUv(u1, v0).setColor(cr, cg, cb, a);
                bb.addVertex(mat, (float) p11.x, (float) p11.y, (float) p11.z).setUv(u1, v1).setColor(cr, cg, cb, a);
                bb.addVertex(mat, (float) p01.x, (float) p01.y, (float) p01.z).setUv(u0, v1).setColor(cr, cg, cb, a);
            }
        }
        flush(bb);
    }

    private static Vec3 boulderVertex(Vec3 center, float radius, double phi, double theta,
                                      float seed, float cy, float sy, float cx, float sx) {
        double cp = Math.cos(phi);
        double lx = cp * Math.cos(theta);
        double ly = Math.sin(phi);
        double lz = cp * Math.sin(theta);

        // Детерминированные неровные грани и сколы камня (полюсы чуть сглажены, чтобы не рвать вершины)
        double jag = 1.0 + 0.24 * Math.sin(theta * 3.0 + phi * 2.0 + seed)
                         + 0.16 * Math.cos(theta * 5.0 - phi * 3.0 + seed * 1.7) * cp;
        lx *= radius * jag;
        ly *= radius * jag * 0.88;
        lz *= radius * jag;

        // Поворот вокруг X, затем вокруг Y
        double ry = ly * cx - lz * sx;
        double rz = ly * sx + lz * cx;
        double fx = lx * cy + rz * sy;
        double fz = -lx * sy + rz * cy;
        return new Vec3(center.x + fx, center.y + ry, center.z + fz);
    }
}
