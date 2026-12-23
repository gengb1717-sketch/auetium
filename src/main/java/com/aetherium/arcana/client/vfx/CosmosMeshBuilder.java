package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.client.ModShaders;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * Процедурный 3D-генератор геометрии «Первозданного Космоса» (v0.50.1).
 * Твёрдые тела (планетоид, ядра звёзд, астероиды) рендерятся с depthMask(true) и disableBlend() (beginOpaque),
 * чтобы не просвечивать насквозь, а купола и джеты — с плавными краями и высоким разрешением.
 */
public final class CosmosMeshBuilder {

    private CosmosMeshBuilder() {}

    public static void beginOpaque(ShaderInstance shader) {
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> shader);
    }

    public static void endOpaque() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    private static Vec3[] basis(Vec3 normal) {
        Vec3 n = normal.lengthSqr() < 1e-6 ? new Vec3(0.0, 1.0, 0.0) : normal.normalize();
        if (Math.abs(n.y) > 0.96) {
            return new Vec3[]{new Vec3(1.0, 0.0, 0.0), new Vec3(0.0, 0.0, n.y >= 0.0 ? 1.0 : -1.0), n};
        }
        Vec3 r = n.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        Vec3 f = r.cross(n).normalize();
        return new Vec3[]{r, f, n};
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

    private static void addUvQuadAlpha(BufferBuilder bb, Matrix4f mat,
                                       Vec3 p0, float u0, float v0, float a0,
                                       Vec3 p1, float u1, float v1, float a1,
                                       Vec3 p2, float u2, float v2, float a2,
                                       Vec3 p3, float u3, float v3, float a3,
                                       float r, float g, float b) {
        float cr = Math.max(0.0f, Math.min(1.0f, r));
        float cg = Math.max(0.0f, Math.min(1.0f, g));
        float cb = Math.max(0.0f, Math.min(1.0f, b));
        bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(u0, v0).setColor(cr, cg, cb, Math.max(0.0f, Math.min(1.0f, a0)));
        bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(u1, v1).setColor(cr, cg, cb, Math.max(0.0f, Math.min(1.0f, a1)));
        bb.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setUv(u2, v2).setColor(cr, cg, cb, Math.max(0.0f, Math.min(1.0f, a2)));
        bb.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setUv(u3, v3).setColor(cr, cg, cb, Math.max(0.0f, Math.min(1.0f, a3)));
    }

    /**
     * Полусфера или полная сфера (в локальных координатах центра через poseStack.translate).
     */
    public static void drawSphereDome3D(PoseStack poseStack, ShaderInstance shader, Vec3 center,
                                        float radius, float heightScale, float phiStartFrac, float phiEndFrac,
                                        int stacks, int slices, boolean opaque, float r, float g, float b, float a) {
        if (shader == null || radius <= 0.05f || a <= 0.01f) return;
        poseStack.pushPose();
        poseStack.translate(center.x, center.y, center.z);
        if (opaque) beginOpaque(shader);
        else VfxMeshBuilder.beginTranslucent(shader);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = (phiStartFrac + (phiEndFrac - phiStartFrac) * v0) * Math.PI - Math.PI * 0.5;
            double phi1 = (phiStartFrac + (phiEndFrac - phiStartFrac) * v1) * Math.PI - Math.PI * 0.5;
            float y0 = (float) (Math.sin(phi0) * radius * heightScale);
            float y1 = (float) (Math.sin(phi1) * radius * heightScale);
            float r0 = (float) (Math.cos(phi0) * radius);
            float r1 = (float) (Math.cos(phi1) * radius);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = u0 * Math.PI * 2.0;
                double th1 = u1 * Math.PI * 2.0;

                Vec3 p00 = new Vec3(Math.cos(th0) * r0, y0, Math.sin(th0) * r0);
                Vec3 p10 = new Vec3(Math.cos(th1) * r0, y0, Math.sin(th1) * r0);
                Vec3 p11 = new Vec3(Math.cos(th1) * r1, y1, Math.sin(th1) * r1);
                Vec3 p01 = new Vec3(Math.cos(th0) * r1, y1, Math.sin(th0) * r1);

                addUvQuad(bb, mat, p00, u0, v0, p10, u1, v0, p11, u1, v1, p01, u0, v1, r, g, b, a);
            }
        }
        VfxMeshBuilder.flush(bb);
        if (opaque) endOpaque();
        else VfxMeshBuilder.endAdditive();
        poseStack.popPose();
    }

    /**
     * Перегрузка для обратной совместимости (translucent).
     */
    public static void drawSphereDome3D(PoseStack poseStack, ShaderInstance shader, Vec3 center,
                                        float radius, float heightScale, float phiStartFrac, float phiEndFrac,
                                        int stacks, int slices, float r, float g, float b, float a) {
        drawSphereDome3D(poseStack, shader, center, radius, heightScale, phiStartFrac, phiEndFrac, stacks, slices, false, r, g, b, a);
    }

    private static Vec3 planetoidPt(double phi, double th, float radius, float seed, float rough, float cy, float sy, float cx, float sx) {
        double cp = Math.cos(phi);
        double dx = cp * Math.cos(th);
        double dy = Math.sin(phi);
        double dz = cp * Math.sin(th);
        double n1 = Math.sin(dx * 3.1 + seed) * Math.cos(dy * 2.9 - seed * 0.7) * Math.sin(dz * 3.3 + seed * 1.3);
        double n2 = Math.cos(dx * 6.4 - dy * 5.2 + dz * 5.8 + seed * 2.1);
        double crater = Math.max(0.0, Math.sin(dx * 4.5 + dz * 3.7 + seed) * Math.cos(dy * 4.2));
        double rad = radius * (1.0 + rough * (n1 * 0.16 + n2 * 0.06 - crater * 0.12));
        double x = dx * rad, y = dy * rad, z = dz * rad;
        // Rotate Y then X
        double rx = x * cy + z * sy;
        double rz = -x * sy + z * cy;
        double ry = y * cx - rz * sx;
        double rz2 = y * sx + rz * cx;
        return new Vec3(rx, ry, rz2);
    }

    /**
     * Твёрдый (opaque, depthMask=true) высокополигональный 3D-планетоид с кратерами и раскалёнными трещинами!
     */
    public static void drawPlanetoid3D(PoseStack poseStack, ShaderInstance shader, Vec3 center,
                                       float radius, float rotY, float rotX, float seed, float rough,
                                       int stacks, int slices, float r, float g, float b) {
        if (shader == null || radius <= 0.05f) return;
        float cy = (float) Math.cos(rotY), sy = (float) Math.sin(rotY);
        float cx = (float) Math.cos(rotX), sx = (float) Math.sin(rotX);

        poseStack.pushPose();
        poseStack.translate(center.x, center.y, center.z);
        beginOpaque(shader);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            double phi0 = (v0 - 0.5) * Math.PI;
            double phi1 = (v1 - 0.5) * Math.PI;
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = u0 * Math.PI * 2.0;
                double th1 = u1 * Math.PI * 2.0;
                Vec3 p00 = planetoidPt(phi0, th0, radius, seed, rough, cy, sy, cx, sx);
                Vec3 p10 = planetoidPt(phi0, th1, radius, seed, rough, cy, sy, cx, sx);
                Vec3 p11 = planetoidPt(phi1, th1, radius, seed, rough, cy, sy, cx, sx);
                Vec3 p01 = planetoidPt(phi1, th0, radius, seed, rough, cy, sy, cx, sx);
                addUvQuad(bb, mat, p00, u0, v0, p10, u1, v0, p11, u1, v1, p01, u0, v1, r, g, b, 1.0f);
            }
        }
        VfxMeshBuilder.flush(bb);
        endOpaque();
        poseStack.popPose();
    }

    /**
     * Пылающий конус входа в атмосферу (Mach cone) вокруг нижней части падающего метеора с плавным затуханием вверх.
     */
    public static void drawReentryCone3D(PoseStack poseStack, Vec3 center, float radius, float tailHeight,
                                         float spinRad, float r, float g, float b, float a) {
        if (ModShaders.STAR_LIGHT == null || radius <= 0.1f || a <= 0.01f) return;
        VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        int stacks = 10;
        int slices = 24;
        for (int i = 0; i < stacks; i++) {
            float f0 = (float) i / stacks;
            float f1 = (float) (i + 1) / stacks;
            float rad0 = radius * (0.35f + 0.92f * (float) Math.sin(f0 * Math.PI * 0.55) + f0 * 0.45f);
            float rad1 = radius * (0.35f + 0.92f * (float) Math.sin(f1 * Math.PI * 0.55) + f1 * 0.45f);
            float y0 = -radius * 0.92f + f0 * tailHeight;
            float y1 = -radius * 0.92f + f1 * tailHeight;
            float a0 = a * (1.0f - f0) * (1.0f - f0) * Math.min(1.0f, f0 * 5.0f + 0.35f);
            float a1 = a * (1.0f - f1) * (1.0f - f1) * Math.min(1.0f, f1 * 5.0f + 0.35f);

            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                double th0 = spinRad + u0 * Math.PI * 2.0 + f0 * 1.4;
                double th1 = spinRad + u1 * Math.PI * 2.0 + f0 * 1.4;
                double th0b = spinRad + u0 * Math.PI * 2.0 + f1 * 1.4;
                double th1b = spinRad + u1 * Math.PI * 2.0 + f1 * 1.4;
                Vec3 p00 = center.add(Math.cos(th0) * rad0, y0, Math.sin(th0) * rad0);
                Vec3 p10 = center.add(Math.cos(th1) * rad0, y0, Math.sin(th1) * rad0);
                Vec3 p11 = center.add(Math.cos(th1b) * rad1, y1, Math.sin(th1b) * rad1);
                Vec3 p01 = center.add(Math.cos(th0b) * rad1, y1, Math.sin(th0b) * rad1);
                addUvQuadAlpha(bb, mat, p00, u0 * 2.0f, f0, a0, p10, u1 * 2.0f, f0, a0, p11, u1 * 2.0f, f1, a1, p01, u0 * 2.0f, f1, a1, r, g, b);
            }
        }
        VfxMeshBuilder.flush(bb);
        VfxMeshBuilder.endAdditive();
    }

    /**
     * Объёмный 3D-круглый сужающийся луч/джет с мягким затуханием на концах (никаких плоских прямоугольных досок!).
     */
    public static void drawTaperedJet3D(PoseStack poseStack, Vec3 start, Vec3 end,
                                        float startRadius, float endRadius, int sides,
                                        float r, float g, float b, float a, boolean additive) {
        ShaderInstance shader = additive ? ModShaders.STAR_LIGHT : ModShaders.GRAVITY_WARP;
        if (shader == null || a <= 0.01f) return;
        Vec3 diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.05) return;
        Vec3 dir = diff.scale(1.0 / len);
        Vec3[] bas = basis(dir);
        Vec3 right = bas[0], fwd = bas[1];

        if (additive) VfxMeshBuilder.beginAdditive(shader);
        else VfxMeshBuilder.beginTranslucent(shader);

        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        int segs = 10;
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs;
            float f1 = (float) (i + 1) / segs;
            Vec3 c0 = start.lerp(end, f0);
            Vec3 c1 = start.lerp(end, f1);
            float rad0 = startRadius + (endRadius - startRadius) * f0;
            float rad1 = startRadius + (endRadius - startRadius) * f1;
            float fade0 = Math.min(1.0f, Math.min(f0 * 7.0f + 0.25f, (1.0f - f0) * 5.0f));
            float fade1 = Math.min(1.0f, Math.min(f1 * 7.0f + 0.25f, (1.0f - f1) * 5.0f));
            float a0 = a * fade0;
            float a1 = a * fade1;

            for (int j = 0; j < sides; j++) {
                float u0 = (float) j / sides;
                float u1 = (float) (j + 1) / sides;
                double th0 = u0 * Math.PI * 2.0;
                double th1 = u1 * Math.PI * 2.0;
                Vec3 d0 = right.scale(Math.cos(th0)).add(fwd.scale(Math.sin(th0)));
                Vec3 d1 = right.scale(Math.cos(th1)).add(fwd.scale(Math.sin(th1)));
                addUvQuadAlpha(bb, mat,
                        c0.add(d0.scale(rad0)), u0, f0 * 3.0f, a0,
                        c0.add(d1.scale(rad0)), u1, f0 * 3.0f, a0,
                        c1.add(d1.scale(rad1)), u1, f1 * 3.0f, a1,
                        c1.add(d0.scale(rad1)), u0, f1 * 3.0f, a1,
                        r, g, b);
            }
        }
        VfxMeshBuilder.flush(bb);
        VfxMeshBuilder.endAdditive();
    }

    /**
     * Круглый портал-окно в глубокий космос (Метеорный Разлом / ритуал).
     */
    public static void drawCosmosPortalDisc3D(PoseStack poseStack, Vec3 center, Vec3 normal,
                                              float radius, int segments, float r, float g, float b, float a) {
        if (ModShaders.COSMOS_SKY == null || radius <= 0.05f || a <= 0.01f) return;
        Vec3[] bas = basis(normal);
        Vec3 right = bas[0], fwd = bas[1];

        VfxMeshBuilder.beginTranslucent(ModShaders.COSMOS_SKY);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < segments; i++) {
            double a0 = (Math.PI * 2.0 * i) / segments;
            double a1 = (Math.PI * 2.0 * (i + 1)) / segments;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            Vec3 p0 = center.add(right.scale(c0 * radius)).add(fwd.scale(s0 * radius));
            Vec3 p1 = center.add(right.scale(c1 * radius)).add(fwd.scale(s1 * radius));
            addUvQuadAlpha(bb, mat,
                    center, 0.5f, 0.5f, a,
                    p0, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, a * 0.82f,
                    p1, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, a * 0.82f,
                    center, 0.5f, 0.5f, a,
                    r, g, b);
        }
        VfxMeshBuilder.flush(bb);
        VfxMeshBuilder.endAdditive();
    }

    /**
     * Объёмное 3D-кольцо (тор) с 8-гранным сечением.
     */
    public static void drawGravityTorusRing3D(PoseStack poseStack, ShaderInstance shader, Vec3 center, Vec3 normal,
                                              float majorR, float minorR, int majorSegs, int minorSegs,
                                              float spinRad, float r, float g, float b, float a) {
        if (shader == null || majorR <= 0.05f || minorR <= 0.01f || a <= 0.01f) return;
        Vec3[] bas = basis(normal);
        Vec3 right = bas[0], fwd = bas[1], n = bas[2];

        VfxMeshBuilder.beginTranslucent(shader);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < majorSegs; i++) {
            float u0 = (float) i / majorSegs;
            float u1 = (float) (i + 1) / majorSegs;
            double a0 = spinRad + u0 * Math.PI * 2.0;
            double a1 = spinRad + u1 * Math.PI * 2.0;
            Vec3 rad0 = right.scale(Math.cos(a0)).add(fwd.scale(Math.sin(a0)));
            Vec3 rad1 = right.scale(Math.cos(a1)).add(fwd.scale(Math.sin(a1)));
            Vec3 c0 = center.add(rad0.scale(majorR));
            Vec3 c1 = center.add(rad1.scale(majorR));

            for (int j = 0; j < minorSegs; j++) {
                float v0 = (float) j / minorSegs;
                float v1 = (float) (j + 1) / minorSegs;
                double b0 = v0 * Math.PI * 2.0;
                double b1 = v1 * Math.PI * 2.0;

                Vec3 p00 = c0.add(rad0.scale(Math.cos(b0) * minorR)).add(n.scale(Math.sin(b0) * minorR));
                Vec3 p10 = c1.add(rad1.scale(Math.cos(b0) * minorR)).add(n.scale(Math.sin(b0) * minorR));
                Vec3 p11 = c1.add(rad1.scale(Math.cos(b1) * minorR)).add(n.scale(Math.sin(b1) * minorR));
                Vec3 p01 = c0.add(rad0.scale(Math.cos(b1) * minorR)).add(n.scale(Math.sin(b1) * minorR));

                addUvQuad(bb, mat, p00, u0 * 4.0f, v0, p10, u1 * 4.0f, v0, p11, u1 * 4.0f, v1, p01, u0 * 4.0f, v1, r, g, b, a);
            }
        }
        VfxMeshBuilder.flush(bb);
        VfxMeshBuilder.endAdditive();
    }

    /**
     * Парные серповидные 3D-крылья из чистого чёрного звёздного космоса с золотой каймой.
     */
    public static void drawCosmosWings3D(PoseStack poseStack, Vec3 anchor, Vec3 flatFwd,
                                         float halfSpan, float flapPhase, float a) {
        if (ModShaders.COSMOS_SKY == null || halfSpan <= 0.1f || a <= 0.01f) return;
        Vec3 fwd = new Vec3(flatFwd.x, 0.0, flatFwd.z);
        fwd = fwd.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : fwd.normalize();
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 right = fwd.cross(up).normalize();

        VfxMeshBuilder.beginTranslucent(ModShaders.COSMOS_SKY);
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int side : new int[]{-1, 1}) {
            Vec3 sDir = right.scale(side);
            int segs = 12;
            for (int i = 0; i < segs; i++) {
                float f0 = (float) i / segs;
                float f1 = (float) (i + 1) / segs;
                double flap0 = Math.sin(flapPhase - f0 * 1.4) * 0.55 * f0;
                double flap1 = Math.sin(flapPhase - f1 * 1.4) * 0.55 * f1;

                Vec3 lead0 = anchor
                        .add(sDir.scale(0.35 + f0 * halfSpan))
                        .add(up.scale(Math.sin(f0 * Math.PI * 0.78) * halfSpan * 0.52 + flap0))
                        .subtract(fwd.scale(0.45 + f0 * f0 * halfSpan * 0.42));
                Vec3 lead1 = anchor
                        .add(sDir.scale(0.35 + f1 * halfSpan))
                        .add(up.scale(Math.sin(f1 * Math.PI * 0.78) * halfSpan * 0.52 + flap1))
                        .subtract(fwd.scale(0.45 + f1 * f1 * halfSpan * 0.42));

                float chord0 = (float) (Math.sin(f0 * Math.PI * 0.92 + 0.15) * halfSpan * 0.36 * (1.0 - f0 * 0.35));
                float chord1 = (float) (Math.sin(f1 * Math.PI * 0.92 + 0.15) * halfSpan * 0.36 * (1.0 - f1 * 0.35));

                Vec3 trail0 = lead0.subtract(up.scale(chord0 * 0.75)).subtract(fwd.scale(chord0 * 0.65));
                Vec3 trail1 = lead1.subtract(up.scale(chord1 * 0.75)).subtract(fwd.scale(chord1 * 0.65));

                addUvQuad(bb, mat, lead0, f0, 0.0f, lead1, f1, 0.0f, trail1, f1, 1.0f, trail0, f0, 1.0f,
                        0.95f, 0.85f, 1.0f, a * 0.95f);
            }
        }
        VfxMeshBuilder.flush(bb);
        VfxMeshBuilder.endAdditive();

        if (ModShaders.STAR_LIGHT != null) {
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            for (int side : new int[]{-1, 1}) {
                Vec3 sDir = right.scale(side);
                for (int k = 1; k <= 4; k++) {
                    float f = k / 4.2f;
                    double flap = Math.sin(flapPhase - f * 1.4) * 0.55 * f;
                    Vec3 p = anchor
                            .add(sDir.scale(0.35 + f * halfSpan))
                            .add(up.scale(Math.sin(f * Math.PI * 0.78) * halfSpan * 0.52 + flap))
                            .subtract(fwd.scale(0.45 + f * f * halfSpan * 0.42));
                    VfxMeshBuilder.drawStar3D(poseStack, p, 0.22f * a, flapPhase + k, 1.0f, 0.90f, 0.52f, a * 0.92f);
                }
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    /**
     * Твёрдая (opaque) кипящая 3D-звезда с внешней короной и уникальными кольцами для каждого типа!
     * kind: 0=Красный Гигант, 1=Голубой Сверхгигант, 2=Нейтронная Звезда, 3=Белый Карлик.
     */
    public static void drawStarWithCorona3D(PoseStack poseStack, Vec3 center, float radius, int kind,
                                            float timeSec, float a) {
        if (radius <= 0.04f || a <= 0.01f) return;
        float r, g, b;
        switch (kind) {
            case 0 -> { r = 1.00f; g = 0.26f; b = 0.06f; } // Red Giant
            case 1 -> { r = 0.22f; g = 0.78f; b = 1.00f; } // Blue Supergiant
            case 2 -> { r = 0.72f; g = 0.42f; b = 1.00f; } // Neutron Star
            default -> { r = 0.92f; g = 0.98f; b = 1.00f; } // White Dwarf
        }

        // Твёрдое высокополигональное ядро (16x24, opaque)
        drawSphereDome3D(poseStack, ModShaders.STELLAR_SURFACE, center, radius, 1.0f, 0.0f, 1.0f, 16, 24, true, r, g, b, 1.0f);
        // Мягкая внешняя светящаяся атмосфера-корона
        drawSphereDome3D(poseStack, ModShaders.STELLAR_SURFACE, center, radius * 1.24f, 1.0f, 0.0f, 1.0f, 12, 18, false, r, g, b, a * 0.34f);

        Vec3 ringNorm = new Vec3(Math.sin(timeSec * 0.8 + kind) * 0.38, 0.92, Math.cos(timeSec * 0.8 + kind) * 0.38).normalize();
        if (ModShaders.GRAVITY_WARP != null) {
            VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, ringNorm, radius * 1.32f, radius * 2.25f,
                    timeSec * (2.6f + kind * 0.9f), 32, r, g, b, a * 0.82f);
            if (kind == 0 || kind == 2) {
                Vec3 ringNorm2 = new Vec3(-ringNorm.z, 0.55, ringNorm.x).normalize();
                VfxMeshBuilder.drawAccretionDisk(poseStack, center, ringNorm2, radius * 1.45f, radius * 1.95f,
                        -timeSec * (3.6f + kind * 1.2f), 28, 1.0f, 0.88f, 0.55f, a * 0.72f);
            }
            VfxMeshBuilder.endAdditive();
        }
        if (ModShaders.STAR_LIGHT != null) {
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawStar3D(poseStack, center, radius * 1.95f, timeSec * 2.4f + kind, r, g, b, a * 0.68f);
            VfxMeshBuilder.endAdditive();
        }
    }

    /**
     * Чёрная дыра «Гаргантюа» с круглыми сужающимися джетами (drawTaperedJet3D).
     */
    public static void drawBlackHoleGargantua3D(PoseStack poseStack, Vec3 center, Quaternionf camRot,
                                                float coreRadius, float diskOuterR, boolean withJets,
                                                float timeSec, float a) {
        if (coreRadius <= 0.05f || a <= 0.01f) return;
        Vec3 diskNorm = new Vec3(0.20, 0.96, -0.16).normalize();

        drawCosmosPortalDisc3D(poseStack, center, diskNorm, diskOuterR * 0.92f, 40, 0.92f, 0.82f, 1.0f, a * 0.82f);

        if (ModShaders.GRAVITY_WARP != null) {
            VfxMeshBuilder.beginTranslucent(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, diskNorm, coreRadius * 1.15f, diskOuterR,
                    timeSec * 1.4f, 48, 0.82f, 0.36f, 1.00f, a * 0.92f);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, diskNorm, coreRadius * 1.05f, diskOuterR * 0.68f,
                    -timeSec * 2.4f, 44, 1.00f, 0.86f, 0.50f, a * 0.96f);
            VfxMeshBuilder.endAdditive();
        }

        if (withJets) {
            Vec3 top = center.add(diskNorm.scale(diskOuterR * 1.25));
            Vec3 bot = center.subtract(diskNorm.scale(diskOuterR * 1.25));
            drawTaperedJet3D(poseStack, center, top, coreRadius * 0.30f, coreRadius * 0.04f, 12, 0.72f, 0.36f, 1.00f, a * 0.78f, false);
            drawTaperedJet3D(poseStack, center, top, coreRadius * 0.13f, coreRadius * 0.02f, 10, 1.00f, 0.94f, 0.76f, a * 0.92f, true);
            drawTaperedJet3D(poseStack, center, bot, coreRadius * 0.30f, coreRadius * 0.04f, 12, 0.72f, 0.36f, 1.00f, a * 0.78f, false);
            drawTaperedJet3D(poseStack, center, bot, coreRadius * 0.13f, coreRadius * 0.02f, 10, 1.00f, 0.94f, 0.76f, a * 0.92f, true);
        }

        if (ModShaders.SINGULARITY_LENS != null) {
            VfxMeshBuilder.beginTranslucent(ModShaders.SINGULARITY_LENS);
            VfxMeshBuilder.drawCameraBillboard(poseStack, center, camRot, coreRadius * 2.55f, 1.0f, 0.94f, 1.0f, a);
            VfxMeshBuilder.endAdditive();
        }
    }

    /**
     * 4-рукавная исполинская спиральная галактика в пространстве.
     */
    public static void drawSpiralGalaxy4Arms3D(PoseStack poseStack, Vec3 center, Vec3 normal, Vec3 camPos,
                                               float radius, int arms, float spinRad, float timeSec, float a) {
        if (ModShaders.COSMOS_SKY == null || radius <= 0.5f || a <= 0.01f) return;
        Vec3[] bas = basis(normal);
        Vec3 right = bas[0], fwd = bas[1], n = bas[2];

        VfxMeshBuilder.beginTranslucent(ModShaders.COSMOS_SKY);
        for (int arm = 0; arm < arms; arm++) {
            double baseAng = spinRad + arm * (Math.PI * 2.0 / arms);
            List<Vec3> pts = new ArrayList<>(26);
            for (int s = 0; s <= 24; s++) {
                float f = s / 24.0f;
                double r = radius * (0.14 + 0.86 * f);
                double ang = baseAng + f * 3.85;
                double wave = Math.sin(f * Math.PI * 2.0 + timeSec * 1.2 + arm) * radius * 0.04;
                pts.add(center.add(right.scale(Math.cos(ang) * r)).add(fwd.scale(Math.sin(ang) * r)).add(n.scale(wave)));
            }
            boolean warm = (arm % 2 == 0);
            VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, radius * 0.14f,
                    warm ? 0.96f : 0.62f, warm ? 0.82f : 0.52f, warm ? 1.00f : 1.00f, a * 0.88f);
        }
        VfxMeshBuilder.endAdditive();

        if (ModShaders.STAR_LIGHT != null) {
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            int starCount = 48;
            for (int i = 0; i < starCount; i++) {
                int arm = i % arms;
                float f = ((i / arms) + 0.8f) / ((starCount / arms) + 1.0f);
                double ang = spinRad + arm * (Math.PI * 2.0 / arms) + f * 3.85 + Math.sin(i * 3.7) * 0.24;
                double r = radius * (0.18 + 0.82 * f);
                double yOff = Math.sin(i * 2.3 + timeSec * 1.8) * radius * 0.08;
                Vec3 sp = center.add(right.scale(Math.cos(ang) * r)).add(fwd.scale(Math.sin(ang) * r)).add(n.scale(yOff));
                float sz = (0.28f + 0.22f * (float) Math.abs(Math.sin(timeSec * 3.0f + i * 1.7f))) * Math.min(1.6f, radius / 18.0f);
                boolean gold = (i % 3 == 0);
                boolean cyan = (i % 3 == 1);
                VfxMeshBuilder.drawStar3D(poseStack, sp, sz, timeSec * 2.0f + i,
                        gold ? 1.0f : (cyan ? 0.42f : 0.90f),
                        gold ? 0.90f : (cyan ? 0.92f : 0.56f),
                        gold ? 0.52f : 1.00f, a * 0.92f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }
}
