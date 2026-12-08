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
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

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
     * Процедурный 3D гранёный ледяной кристалл / глыба / обелиск (с заострённой вершиной и фасетками).
     */
    public static void drawCrystalPrism(PoseStack poseStack, Vec3 base, float radiusBottom, float radiusMid,
                                        float height, int sides, float yawRad, float tiltX, float tiltZ,
                                        float r, float g, float b, float a) {
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        float midH = height * 0.68f;
        Vec3 apex = base.add(tiltX * height, height, tiltZ * height);

        for (int i = 0; i < sides; i++) {
            float a0 = yawRad + (float) (2.0 * Math.PI * i / sides);
            float a1 = yawRad + (float) (2.0 * Math.PI * (i + 1) / sides);

            // Лёгкий контраст граней для настоящего кристаллического объёма
            float facetShade = 0.78f + 0.22f * ((i % 2 == 0) ? 1.0f : 0.35f);
            float fr = Math.min(1f, r * facetShade);
            float fg = Math.min(1f, g * facetShade);
            float fb = Math.min(1f, b * facetShade);

            Vec3 b0 = base.add(Math.cos(a0) * radiusBottom, 0, Math.sin(a0) * radiusBottom);
            Vec3 b1 = base.add(Math.cos(a1) * radiusBottom, 0, Math.sin(a1) * radiusBottom);
            Vec3 m0 = base.add(tiltX * midH + Math.cos(a0) * radiusMid, midH, tiltZ * midH + Math.sin(a0) * radiusMid);
            Vec3 m1 = base.add(tiltX * midH + Math.cos(a1) * radiusMid, midH, tiltZ * midH + Math.sin(a1) * radiusMid);

            // Нижняя секция кристалла
            bb.addVertex(mat, (float) b0.x, (float) b0.y, (float) b0.z).setUv(0f, 0f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) b1.x, (float) b1.y, (float) b1.z).setUv(1f, 0f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.7f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.7f).setColor(fr, fg, fb, a);

            // Верхний заострённый шпиль (схлопываем в острие как вырожденный квад)
            bb.addVertex(mat, (float) m0.x, (float) m0.y, (float) m0.z).setUv(0f, 0.7f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) m1.x, (float) m1.y, (float) m1.z).setUv(1f, 0.7f).setColor(fr, fg, fb, a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(1.0f, 1.0f, 1.0f, a);
            bb.addVertex(mat, (float) apex.x, (float) apex.y, (float) apex.z).setUv(0.5f, 1.0f).setColor(1.0f, 1.0f, 1.0f, a);
        }
        flush(bb);
    }

    /**
     * Вытянутое гранёное 3D ледяное копьё, ориентированное вдоль направления полёта.
     */
    public static void drawIceLance(PoseStack poseStack, Vec3 center, Vec3 dir, float length, float radius,
                                    float rollRad, float r, float g, float b, float a) {
        Vec3 fwd = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        Vec3 ref = Math.abs(fwd.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 uAxis = fwd.cross(ref).normalize();
        Vec3 vAxis = fwd.cross(uAxis).normalize();

        Vec3 tip = center.add(fwd.scale(length * 0.65));
        Vec3 tail = center.subtract(fwd.scale(length * 0.45));
        Vec3 collar = center.add(fwd.scale(length * 0.10));

        int sides = 6;
        Matrix4f mat = poseStack.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

        for (int i = 0; i < sides; i++) {
            double a0 = rollRad + (2.0 * Math.PI * i) / sides;
            double a1 = rollRad + (2.0 * Math.PI * (i + 1)) / sides;
            Vec3 p0 = collar.add(uAxis.scale(Math.cos(a0) * radius)).add(vAxis.scale(Math.sin(a0) * radius));
            Vec3 p1 = collar.add(uAxis.scale(Math.cos(a1) * radius)).add(vAxis.scale(Math.sin(a1) * radius));

            // Переднее острие
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.4f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.4f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 1.0f).setColor(1f, 1f, 1f, a);
            bb.addVertex(mat, (float) tip.x, (float) tip.y, (float) tip.z).setUv(0.5f, 1.0f).setColor(1f, 1f, 1f, a);

            // Задний хвост кристалла
            bb.addVertex(mat, (float) tail.x, (float) tail.y, (float) tail.z).setUv(0.5f, 0.0f).setColor(r * 0.6f, g * 0.8f, b, a * 0.65f);
            bb.addVertex(mat, (float) tail.x, (float) tail.y, (float) tail.z).setUv(0.5f, 0.0f).setColor(r * 0.6f, g * 0.8f, b, a * 0.65f);
            bb.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setUv(1f, 0.4f).setColor(r, g, b, a);
            bb.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setUv(0f, 0.4f).setColor(r, g, b, a);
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
}
