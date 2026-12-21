package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.client.ModShaders;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Процедурный 3D-генератор геометрии Тайной Школы Времени (v0.49.0):
 * экструдированные шестерни со спицами, гранёные стрелки часов, объёмный серп маятника,
 * трескающиеся купола временного стекла, 3D-осколки, русло Реки Времени и песочные часы.
 */
public final class TimeMeshBuilder {

    private static final double L1X = 0.44, L1Y = 0.84, L1Z = 0.32;
    private static final double L2X = -0.58, L2Y = 0.42, L2Z = -0.70;

    private TimeMeshBuilder() {}

    public static void beginBronze() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }

    public static void end() {
        VfxMeshBuilder.endAdditive();
    }

    private static Vec3[] basis(Vec3 normal) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
        if (Math.abs(n.y) > 0.96) {
            // Горизонтальная плоскость XZ: угол 0 -> +X, угол pi/2 -> +Z (совпадает с Math.atan2(z, x))
            Vec3 r = new Vec3(1.0, 0.0, 0.0);
            Vec3 f = new Vec3(0.0, 0.0, n.y >= 0.0 ? 1.0 : -1.0);
            return new Vec3[]{r, f, n};
        }
        Vec3 ref = new Vec3(0.0, 1.0, 0.0);
        Vec3 r = n.cross(ref).normalize();
        Vec3 f = r.cross(n).normalize();
        return new Vec3[]{r, f, n};
    }

    private static float shade(Vec3 p0, Vec3 p1, Vec3 p2) {
        Vec3 e1 = p1.subtract(p0);
        Vec3 e2 = p2.subtract(p0);
        Vec3 n = e1.cross(e2);
        double len = n.length();
        if (len < 1e-6) return 0.78f;
        double nx = n.x / len, ny = n.y / len, nz = n.z / len;
        double d1 = Math.abs(nx * L1X + ny * L1Y + nz * L1Z);
        double d2 = Math.abs(nx * L2X + ny * L2Y + nz * L2Z);
        return (float) Math.min(1.18, 0.38 + d1 * 0.62 + d2 * 0.24);
    }

    private static void addLitQuad(BufferBuilder bb, Matrix4f mat,
                                   Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
                                   float r, float g, float b, float a) {
        float s = shade(p0, p1, p2);
        float cr = Math.max(0.0f, Math.min(1.0f, r * s));
        float cg = Math.max(0.0f, Math.min(1.0f, g * s));
        float cb = Math.max(0.0f, Math.min(1.0f, b * s));
        float ca = Math.max(0.0f, Math.min(1.0f, a));
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setColor(cr, cg, cb, ca);
    }

    private static void addUvQuad(BufferBuilder bb, Matrix4f mat,
                                  Vec3 p0, float u0, float v0,
                                  Vec3 p1, float u1, float v1,
                                  Vec3 p2, float u2, float v2,
                                  Vec3 p3, float u3, float v3,
                                  float r, float g, float b, float a) {
        float cr = Math.max(0.0f, Math.min(1.0f, r));
        float cg = Math.max(0.0f, Math.min(1.0f, g));
        float cb = Math.max(0.0f, Math.min(1.0f, b));
        float ca = Math.max(0.0f, Math.min(1.0f, a));
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(u0, v0).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(u1, v1).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(u2, v2).setColor(cr, cg, cb, ca);
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(u3, v3).setColor(cr, cg, cb, ca);
    }

    private static void addLitBox(BufferBuilder bb, Matrix4f mat, Vec3 center,
                                  Vec3 axX, Vec3 axY, Vec3 axZ,
                                  float hx, float hy, float hz,
                                  float r, float g, float b, float a) {
        Vec3 vx = axX.scale(hx), vy = axY.scale(hy), vz = axZ.scale(hz);
        Vec3 p000 = center.subtract(vx).subtract(vy).subtract(vz);
        Vec3 p100 = center.add(vx).subtract(vy).subtract(vz);
        Vec3 p110 = center.add(vx).add(vy).subtract(vz);
        Vec3 p010 = center.subtract(vx).add(vy).subtract(vz);
        Vec3 p001 = center.subtract(vx).subtract(vy).add(vz);
        Vec3 p101 = center.add(vx).subtract(vy).add(vz);
        Vec3 p111 = center.add(vx).add(vy).add(vz);
        Vec3 p011 = center.subtract(vx).add(vy).add(vz);

        addLitQuad(bb, mat, p000, p100, p110, p010, r, g, b, a);
        addLitQuad(bb, mat, p001, p011, p111, p101, r, g, b, a);
        addLitQuad(bb, mat, p000, p001, p101, p100, r, g, b, a);
        addLitQuad(bb, mat, p010, p110, p111, p011, r, g, b, a);
        addLitQuad(bb, mat, p000, p010, p011, p001, r, g, b, a);
        addLitQuad(bb, mat, p100, p101, p111, p110, r, g, b, a);
    }

    /**
     * Циферблат с кастомным шейдером aether_chrono_dial (вызывать внутри beginTranslucent(CHRONO_DIAL) или напрямую).
     */
    public static void drawClockDial(PoseStack poseStack, Vec3 center, Vec3 normal, float radius,
                                     float rollRad, float r, float g, float b, float a) {
        if (ModShaders.CHRONO_DIAL == null || radius <= 0.02f || a <= 0.01f) return;
        VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_DIAL);
        VfxMeshBuilder.drawMagicRing(poseStack, center, normal, radius, rollRad, r, g, b, a);
        end();
    }

    /**
     * Настоящая 3D-экструдированная бронзовая шестерня с ободом, зубцами, спицами и ступицей.
     */
    public static void drawOrnateGear3D(PoseStack poseStack, Vec3 center, Vec3 normal,
                                        float outerR, float innerR, float halfThick,
                                        int teeth, int spokes, float rollRad,
                                        float r, float g, float b, float a) {
        if (outerR <= 0.05f || a <= 0.01f) return;
        Vec3[] bas = basis(normal);
        Vec3 right = bas[0], fwd = bas[1], n = bas[2];
        Vec3 nOff = n.scale(halfThick);

        beginBronze();
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        int segs = Math.max(12, teeth * 2);
        for (int i = 0; i < segs; i++) {
            double a0 = rollRad + (Math.PI * 2.0 * i) / segs;
            double a1 = rollRad + (Math.PI * 2.0 * (i + 1)) / segs;
            Vec3 d0 = right.scale(Math.cos(a0)).add(fwd.scale(Math.sin(a0)));
            Vec3 d1 = right.scale(Math.cos(a1)).add(fwd.scale(Math.sin(a1)));

            Vec3 in0F = center.add(d0.scale(innerR)).add(nOff);
            Vec3 in1F = center.add(d1.scale(innerR)).add(nOff);
            Vec3 out0F = center.add(d0.scale(outerR)).add(nOff);
            Vec3 out1F = center.add(d1.scale(outerR)).add(nOff);

            Vec3 in0B = center.add(d0.scale(innerR)).subtract(nOff);
            Vec3 in1B = center.add(d1.scale(innerR)).subtract(nOff);
            Vec3 out0B = center.add(d0.scale(outerR)).subtract(nOff);
            Vec3 out1B = center.add(d1.scale(outerR)).subtract(nOff);

            addLitQuad(bb, mat, in0F, out0F, out1F, in1F, r, g, b, a);
            addLitQuad(bb, mat, in0B, in1B, out1B, out0B, r * 0.85f, g * 0.85f, b * 0.85f, a);
            addLitQuad(bb, mat, out0B, out0F, out1F, out1B, r * 0.92f, g * 0.90f, b * 0.84f, a);
            addLitQuad(bb, mat, in0B, in1B, in1F, in0F, r * 0.72f, g * 0.70f, b * 0.68f, a);
        }

        float toothH = (outerR - innerR) * 0.52f;
        float toothW = (float) ((Math.PI * outerR) / Math.max(6, teeth)) * 0.42f;
        for (int i = 0; i < teeth; i++) {
            double ang = rollRad + (Math.PI * 2.0 * i) / teeth;
            Vec3 rad = right.scale(Math.cos(ang)).add(fwd.scale(Math.sin(ang)));
            Vec3 tang = fwd.scale(Math.cos(ang)).subtract(right.scale(Math.sin(ang)));
            Vec3 tp = center.add(rad.scale(outerR + toothH * 0.88f));
            addLitBox(bb, mat, tp, rad, tang, n, toothH, toothW, halfThick * 0.92f,
                    Math.min(1.0f, r * 1.08f), Math.min(1.0f, g * 1.05f), b * 0.95f, a);
        }

        float hubR = Math.max(0.08f, innerR * 0.28f);
        float spokeLen = Math.max(0.05f, (innerR - hubR) * 0.52f);
        float spokeW = Math.max(0.04f, outerR * 0.055f);
        for (int i = 0; i < spokes; i++) {
            double ang = rollRad + (Math.PI * 2.0 * i) / Math.max(1, spokes);
            Vec3 rad = right.scale(Math.cos(ang)).add(fwd.scale(Math.sin(ang)));
            Vec3 tang = fwd.scale(Math.cos(ang)).subtract(right.scale(Math.sin(ang)));
            Vec3 sp = center.add(rad.scale(hubR + spokeLen));
            addLitBox(bb, mat, sp, rad, tang, n, spokeLen, spokeW, halfThick * 0.78f,
                    r * 0.78f, g * 0.74f, b * 0.68f, a);
        }

        // Центральная гранёная ступица (8-гранная)
        for (int i = 0; i < 8; i++) {
            double a0 = rollRad + (Math.PI * 0.25 * i);
            double a1 = rollRad + (Math.PI * 0.25 * (i + 1));
            Vec3 d0 = right.scale(Math.cos(a0)).add(fwd.scale(Math.sin(a0))).scale(hubR);
            Vec3 d1 = right.scale(Math.cos(a1)).add(fwd.scale(Math.sin(a1))).scale(hubR);
            Vec3 cF = center.add(n.scale(halfThick * 1.55f));
            Vec3 cB = center.subtract(n.scale(halfThick * 1.55f));
            addLitQuad(bb, mat, cF, center.add(d0).add(nOff), center.add(d1).add(nOff), cF, 0.36f, 0.92f, 0.88f, a);
            addLitQuad(bb, mat, cB, center.add(d1).subtract(nOff), center.add(d0).subtract(nOff), cB, 0.26f, 0.72f, 0.74f, a);
            addLitQuad(bb, mat, center.add(d0).subtract(nOff), center.add(d0).add(nOff),
                    center.add(d1).add(nOff), center.add(d1).subtract(nOff), r, g, b, a);
        }

        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Гранёная 3D-стрелка часов (как клинок с ромбическим сечением и противовесом).
     */
    public static void drawClockHand3D(PoseStack poseStack, Vec3 pivot, Vec3 normal, float angleRad,
                                       float length, float halfWidth, float halfThick,
                                       float r, float g, float b, float a) {
        if (length <= 0.05f || a <= 0.01f) return;
        Vec3[] bas = basis(normal);
        Vec3 dir = bas[0].scale(Math.cos(angleRad)).add(bas[1].scale(Math.sin(angleRad)));
        Vec3 side = bas[1].scale(Math.cos(angleRad)).subtract(bas[0].scale(Math.sin(angleRad)));
        Vec3 up = bas[2];

        Vec3 tail = pivot.subtract(dir.scale(length * 0.22));
        Vec3 shoulder = pivot.add(dir.scale(length * 0.14));
        Vec3 tip = pivot.add(dir.scale(length));

        Vec3 sL = shoulder.subtract(side.scale(halfWidth));
        Vec3 sR = shoulder.add(side.scale(halfWidth));
        Vec3 sT = shoulder.add(up.scale(halfThick));
        Vec3 sB = shoulder.subtract(up.scale(halfThick));

        beginBronze();
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        // Передний длинный клинок (4 скошенные грани)
        addLitQuad(bb, mat, sT, sR, tip, tip, r, g, b, a);
        addLitQuad(bb, mat, sT, tip, tip, sL, Math.min(1.0f, r * 1.1f), Math.min(1.0f, g * 1.08f), b, a);
        addLitQuad(bb, mat, sB, tip, tip, sR, r * 0.72f, g * 0.68f, b * 0.65f, a);
        addLitQuad(bb, mat, sB, sL, tip, tip, r * 0.68f, g * 0.64f, b * 0.62f, a);

        // Задний противовес-ромб (тёмная бронза/обсидиан)
        float tr = r * 0.45f, tg = g * 0.42f, tb = b * 0.46f;
        addLitQuad(bb, mat, sT, sL, tail, tail, tr, tg, tb, a);
        addLitQuad(bb, mat, sT, tail, tail, sR, tr, tg, tb, a);
        addLitQuad(bb, mat, sB, tail, tail, sL, tr * 0.75f, tg * 0.75f, tb * 0.75f, a);
        addLitQuad(bb, mat, sB, sR, tail, tail, tr * 0.75f, tg * 0.75f, tb * 0.75f, a);

        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Объёмный изогнутый 3D-серп «Маятника Секунд» с бирюзовым режущим краем и бронзовым обухом.
     */
    public static void drawPendulumCrescent3D(PoseStack poseStack, Vec3 center, Vec3 forward, float radius,
                                              float arcSpanRad, float thickness, float rollRad,
                                              float r, float g, float b, float a) {
        if (radius <= 0.1f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(forward.x, 0.0, forward.z);
        fwd = fwd.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : fwd.normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 right = fwd.cross(up).normalize();
        // Лёгкий крен серпа
        Vec3 tiltUp = up.scale(Math.cos(rollRad)).add(right.scale(Math.sin(rollRad)));
        Vec3 tiltRight = right.scale(Math.cos(rollRad)).subtract(up.scale(Math.sin(rollRad)));

        beginBronze();
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        int segs = 18;
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs;
            float f1 = (float) (i + 1) / segs;
            double a0 = -arcSpanRad * 0.5 + f0 * arcSpanRad;
            double a1 = -arcSpanRad * 0.5 + f1 * arcSpanRad;
            float env0 = (float) Math.sin(f0 * Math.PI);
            float env1 = (float) Math.sin(f1 * Math.PI);

            Vec3 d0 = fwd.scale(Math.cos(a0)).add(tiltRight.scale(Math.sin(a0)));
            Vec3 d1 = fwd.scale(Math.cos(a1)).add(tiltRight.scale(Math.sin(a1)));

            float w0 = thickness * env0;
            float w1 = thickness * env1;
            float h0 = thickness * 0.24f * env0;
            float h1 = thickness * 0.24f * env1;

            Vec3 outer0 = center.add(d0.scale(radius));
            Vec3 outer1 = center.add(d1.scale(radius));
            Vec3 inner0 = center.add(d0.scale(radius - w0));
            Vec3 inner1 = center.add(d1.scale(radius - w1));
            Vec3 spine0T = center.add(d0.scale(radius - w0 * 0.62f)).add(tiltUp.scale(h0));
            Vec3 spine1T = center.add(d1.scale(radius - w1 * 0.62f)).add(tiltUp.scale(h1));
            Vec3 spine0B = center.add(d0.scale(radius - w0 * 0.62f)).subtract(tiltUp.scale(h0));
            Vec3 spine1B = center.add(d1.scale(radius - w1 * 0.62f)).subtract(tiltUp.scale(h1));

            // Внешняя режущая грань (светлая бирюза/золото)
            addLitQuad(bb, mat, spine0T, outer0, outer1, spine1T, 0.38f, 0.94f, 0.90f, a);
            addLitQuad(bb, mat, spine0B, spine1B, outer1, outer0, 0.26f, 0.76f, 0.78f, a);
            // Внутренний бронзовый обух
            addLitQuad(bb, mat, inner0, spine0T, spine1T, inner1, r, g, b, a);
            addLitQuad(bb, mat, inner0, inner1, spine1B, spine0B, r * 0.72f, g * 0.66f, b * 0.58f, a);
        }

        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Гранёный полупрозрачный купол временного стекла с нарастающими трещинами Вороного (crackFrac in 0..1).
     */
    public static void drawChronoDome3D(PoseStack poseStack, Vec3 center, float radius,
                                        int stacks, int slices, float crackFrac, float a) {
        if (ModShaders.CHRONO_GLASS == null || radius <= 0.05f || a <= 0.01f) return;
        float cf = Math.max(0.06f, Math.min(1.0f, crackFrac));
        VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = v0 * Math.PI * 0.52;
            double phi1 = v1 * Math.PI * 0.52;
            float y0 = (float) (Math.sin(phi0) * radius);
            float y1 = (float) (Math.sin(phi1) * radius);
            float r0 = (float) (Math.cos(phi0) * radius);
            float r1 = (float) (Math.cos(phi1) * radius);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = u0 * Math.PI * 2.0;
                double th1 = u1 * Math.PI * 2.0;

                Vec3 p00 = center.add(Math.cos(th0) * r0, y0, Math.sin(th0) * r0);
                Vec3 p10 = center.add(Math.cos(th1) * r0, y0, Math.sin(th1) * r0);
                Vec3 p11 = center.add(Math.cos(th1) * r1, y1, Math.sin(th1) * r1);
                Vec3 p01 = center.add(Math.cos(th0) * r1, y1, Math.sin(th0) * r1);

                addUvQuad(bb, mat, p00, u0, v0, p10, u1, v0, p11, u1, v1, p01, u0, v1, cf, 0.92f, 0.92f, a);
            }
        }
        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Разлетающиеся кувыркающиеся 3D-осколки временного стекла (для раскола купола и разлома «Дежавю»).
     */
    public static void drawShatterShards3D(PoseStack poseStack, Vec3 center, float startRadius,
                                           float progress, float seed, int count, float a) {
        if (ModShaders.CHRONO_GLASS == null || count <= 0 || a <= 0.01f) return;
        float ease = 1.0f - (1.0f - progress) * (1.0f - progress);
        VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < count; i++) {
            float fi = i * 1.6180339f + seed;
            double th = fi * 6.28318;
            double phi = (Math.abs(Math.sin(fi * 3.17)) * 0.78) * Math.PI * 0.5;
            Vec3 dir = new Vec3(Math.cos(th) * Math.cos(phi), Math.sin(phi), Math.sin(th) * Math.cos(phi));
            double dist = startRadius * (0.45 + 0.55 * Math.abs(Math.cos(fi * 2.1))) + ease * (startRadius * 0.95 + 1.8);
            double grav = -progress * progress * 2.4;
            Vec3 sp = center.add(dir.scale(dist)).add(0.0, grav, 0.0);

            float sz = (0.32f + 0.34f * (float) Math.abs(Math.sin(fi * 5.3))) * (1.0f - progress * 0.45f);
            float spin = progress * 9.0f + fi * 4.0f;
            Vec3 ax = new Vec3(Math.cos(spin), Math.sin(spin * 0.7f), Math.sin(spin * 1.3f)).normalize();
            Vec3 ref = Math.abs(ax.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            Vec3 u = ax.cross(ref).normalize().scale(sz * 0.48f);
            Vec3 v = ax.scale(sz);

            Vec3 p0 = sp.subtract(v);
            Vec3 p1 = sp.add(u);
            Vec3 p2 = sp.add(v);
            Vec3 p3 = sp.subtract(u);
            addUvQuad(bb, mat, p0, 0.5f, 0.0f, p1, 1.0f, 0.5f, p2, 0.5f, 1.0f, p3, 0.0f, 0.5f, 0.95f, 0.95f, 0.92f, a);
        }
        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Непрерывная извилистая 3D-поверхность «Реки Времени», стелющаяся по рельефу, с рельефными бронзовыми берегами.
     */
    public static void drawTimeRiverMesh3D(PoseStack poseStack, Vec3[] centers, Vec3[] rights,
                                           float halfWidth, float uvScroll, float a) {
        if (ModShaders.CHRONO_SAND == null || centers.length < 2 || a <= 0.01f) return;
        VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_SAND);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < centers.length - 1; i++) {
            float f0 = (float) i / (centers.length - 1);
            float f1 = (float) (i + 1) / (centers.length - 1);
            float taper0 = (float) Math.min(1.0, Math.min(f0 * 9.0, (1.0 - f0) * 6.0));
            float taper1 = (float) Math.min(1.0, Math.min(f1 * 9.0, (1.0 - f1) * 6.0));
            float w0 = halfWidth * (0.28f + 0.72f * taper0);
            float w1 = halfWidth * (0.28f + 0.72f * taper1);

            Vec3 c0 = centers[i].add(0.0, 0.14, 0.0);
            Vec3 c1 = centers[i + 1].add(0.0, 0.14, 0.0);
            Vec3 l0 = c0.subtract(rights[i].scale(w0));
            Vec3 r0 = c0.add(rights[i].scale(w0));
            Vec3 l1 = c1.subtract(rights[i + 1].scale(w1));
            Vec3 r1 = c1.add(rights[i + 1].scale(w1));

            float v0 = f0 * 9.5f - uvScroll;
            float v1 = f1 * 9.5f - uvScroll;
            addUvQuad(bb, mat, l0, 0.0f, v0, r0, 1.0f, v0, r1, 1.0f, v1, l1, 0.0f, v1, 1.0f, 0.96f, 0.88f, a);

            // Поднятые светящиеся золотые кромки берегов
            Vec3 l0Up = l0.add(0.0, 0.34, 0.0);
            Vec3 l1Up = l1.add(0.0, 0.34, 0.0);
            Vec3 r0Up = r0.add(0.0, 0.34, 0.0);
            Vec3 r1Up = r1.add(0.0, 0.34, 0.0);
            addUvQuad(bb, mat, l0, 0.02f, v0, l0Up, 0.08f, v0, l1Up, 0.08f, v1, l1, 0.02f, v1, 1.0f, 0.90f, 0.62f, a * 0.75f);
            addUvQuad(bb, mat, r0, 0.98f, v0, r1, 0.98f, v1, r1Up, 0.92f, v1, r0Up, 0.92f, v0, 1.0f, 0.90f, 0.62f, a * 0.75f);
        }

        VfxMeshBuilder.flush(bb);
        end();
    }

    /**
     * Скульптурные 3D песочные часы-маяк (для «Петли Кадра»).
     */
    public static void drawHourglass3D(PoseStack poseStack, Vec3 base, float radius, float height, float sandFrac, float timeSec, float a) {
        if (radius <= 0.05f || a <= 0.01f) return;
        float halfH = height * 0.5f;
        Vec3 mid = base.add(0.0, halfH, 0.0);

        beginBronze();
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 axX = new Vec3(1.0, 0.0, 0.0);
        Vec3 axZ = new Vec3(0.0, 0.0, 1.0);
        // 4 бронзовые стойки
        for (int i = 0; i < 4; i++) {
            double ang = timeSec * 0.8 + i * Math.PI * 0.5;
            Vec3 pp = mid.add(Math.cos(ang) * radius * 0.88, 0.0, Math.sin(ang) * radius * 0.88);
            addLitBox(bb, mat, pp, axX, axZ, up, radius * 0.08f, radius * 0.08f, halfH, 0.90f, 0.74f, 0.36f, a);
        }
        // Верхняя и нижняя пластины
        addLitBox(bb, mat, base.add(0.0, height, 0.0), axX, axZ, up, radius * 0.95f, radius * 0.95f, 0.07f, 0.95f, 0.80f, 0.42f, a);
        addLitBox(bb, mat, base, axX, axZ, up, radius * 0.95f, radius * 0.95f, 0.07f, 0.95f, 0.80f, 0.42f, a);
        VfxMeshBuilder.flush(bb);
        end();

        // Две колбы временного стекла
        if (ModShaders.CHRONO_GLASS != null) {
            VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
            BufferBuilder gbb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            int segs = 10;
            for (int i = 0; i < segs; i++) {
                double a0 = (Math.PI * 2.0 * i) / segs;
                double a1 = (Math.PI * 2.0 * (i + 1)) / segs;
                float u0 = (float) i / segs, u1 = (float) (i + 1) / segs;
                Vec3 t0 = base.add(Math.cos(a0) * radius * 0.72, height - 0.08, Math.sin(a0) * radius * 0.72);
                Vec3 t1 = base.add(Math.cos(a1) * radius * 0.72, height - 0.08, Math.sin(a1) * radius * 0.72);
                Vec3 b0 = base.add(Math.cos(a0) * radius * 0.72, 0.08, Math.sin(a0) * radius * 0.72);
                Vec3 b1 = base.add(Math.cos(a1) * radius * 0.72, 0.08, Math.sin(a1) * radius * 0.72);
                addUvQuad(gbb, mat, mid, u0, 0.0f, t0, u0, 1.0f, t1, u1, 1.0f, mid, u1, 0.0f, 0.25f + (1.0f - sandFrac) * 0.55f, 0.95f, 0.95f, a * 0.82f);
                addUvQuad(gbb, mat, mid, u0, 0.0f, mid, u1, 0.0f, b1, u1, 1.0f, b0, u0, 1.0f, 0.25f + sandFrac * 0.55f, 0.95f, 0.95f, a * 0.82f);
            }
            VfxMeshBuilder.flush(gbb);
            end();
        }
    }

    /**
     * Крестообразный стеклянный разлом времени для срабатывания «Дежавю».
     */
    public static void drawTemporalRiftCross3D(PoseStack poseStack, Vec3 center, Quaternionf camRot,
                                             float scale, float openFrac, float a) {
        if (ModShaders.CHRONO_GLASS == null || a <= 0.01f) return;
        Vector3f rx = new Vector3f(1.0f, 0.0f, 0.0f).rotate(camRot);
        Vector3f ry = new Vector3f(0.0f, 1.0f, 0.0f).rotate(camRot);
        Vec3 right = new Vec3(rx.x, rx.y, rx.z);
        Vec3 up = new Vec3(ry.x, ry.y, ry.z);

        VfxMeshBuilder.beginTranslucent(ModShaders.CHRONO_GLASS);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int k = 0; k < 2; k++) {
            double ang = (k == 0) ? 0.55 : -0.78;
            Vec3 axis = right.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
            Vec3 perp = up.scale(Math.cos(ang)).subtract(right.scale(Math.sin(ang)));
            float halfLen = (k == 0 ? 2.15f : 1.55f) * scale;
            float halfWid = (k == 0 ? 0.42f : 0.30f) * scale * openFrac;
            addUvQuad(bb, mat,
                    center.subtract(axis.scale(halfLen)), 0.5f, 0.0f,
                    center.add(perp.scale(halfWid)), 1.0f, 0.5f,
                    center.add(axis.scale(halfLen)), 0.5f, 1.0f,
                    center.subtract(perp.scale(halfWid)), 0.0f, 0.5f,
                    1.0f, 0.96f, 0.94f, a);
        }
        VfxMeshBuilder.flush(bb);
        end();
    }
}
