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
 * огненные колонны, крылья-полумесяцы, ударные купола и лучи плазмы.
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

    public static void endAdditive() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /**
     * Процедурный 3D рунический круг, ориентированный вдоль заданной нормали.
     */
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

    /**
     * Процедурная 3D UV-сфера плазмы.
     */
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
     * Процедурный полусферический купол ударной волны (для Сверхновой и Метеора).
     */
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

    /**
     * Потоковая 3D-лента (camera-facing ribbon strip), плавно сужающаяся к хвосту.
     */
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

    /**
     * Процедурный огненный клинок-полумесяц (для Веера Феникса).
     */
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
            float ang = (u - 0.5f) * 2.15f; // дуга ~123°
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

    /**
     * Процедурная 3D-воронка торнадо с динамическим закручиванием и изгибом оси.
     */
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

    /**
     * Процедурный извергающийся столп плазмы (для Столпов Геенны).
     */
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

    /**
     * Крестообразный объёмный 3D-луч плазмы между двумя точками (для Короны Солнца).
     */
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

        // Плоскость 1
        addBeamQuad(bb, mat, start, end, sideA, vLen, r, g, b, alpha);
        // Плоскость 2 (перпендикулярная для 3D-объёма с любого ракурса)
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

    /**
     * Биллборд-искра (камера-ориентированный светящийся спрайт для шейдера aether_ember_glow).
     */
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
}
