package com.aetherium.arcana.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Библиотека векторного и анимированного рендера для арканного интерфейса:
 * настоящие гладкие круговые сектора колеса, вращающиеся рунические кольца,
 * резные уголки, светящиеся плашки и плавающие магические частицы в меню.
 */
public final class ArcaneUiUtils {

    public static float easeOutCubic(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float inv = 1.0f - t;
        return 1.0f - inv * inv * inv;
    }

    public static float easeOutBack(float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float) Math.pow(t - 1.0f, 3.0) + c1 * (float) Math.pow(t - 1.0f, 2.0);
    }

    public static int lerpColor(int argbA, int argbB, float t) {
        t = Math.max(0.0f, Math.min(1.0f, t));
        int aA = (argbA >>> 24) & 0xFF, rA = (argbA >>> 16) & 0xFF, gA = (argbA >>> 8) & 0xFF, bA = argbA & 0xFF;
        int aB = (argbB >>> 24) & 0xFF, rB = (argbB >>> 16) & 0xFF, gB = (argbB >>> 8) & 0xFF, bB = argbB & 0xFF;
        int a = (int) (aA + (aB - aA) * t);
        int r = (int) (rA + (rB - rA) * t);
        int g = (int) (gA + (gB - gA) * t);
        int b = (int) (bA + (bB - bA) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * Рисует гладкий круговой сектор (кольцевую дугу) между радиусами rIn и rOut с радиальным градиентом.
     */
    public static void drawRadialSector(GuiGraphics gg, float cx, float cy, float rIn, float rOut,
                                        float startRad, float endRad, int segments,
                                        int innerArgb, int outerArgb) {
        if (segments < 1 || rOut <= rIn) return;
        gg.flush();

        float ia = ((innerArgb >>> 24) & 0xFF) / 255.0f;
        float ir = ((innerArgb >>> 16) & 0xFF) / 255.0f;
        float ig = ((innerArgb >>> 8) & 0xFF) / 255.0f;
        float ib = (innerArgb & 0xFF) / 255.0f;

        float oa = ((outerArgb >>> 24) & 0xFF) / 255.0f;
        float or = ((outerArgb >>> 16) & 0xFF) / 255.0f;
        float og = ((outerArgb >>> 8) & 0xFF) / 255.0f;
        float ob = (outerArgb & 0xFF) / 255.0f;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Matrix4f mat = gg.pose().last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

        for (int i = 0; i < segments; i++) {
            float a0 = startRad + (endRad - startRad) * ((float) i / segments);
            float a1 = startRad + (endRad - startRad) * ((float) (i + 1) / segments);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);

            bb.addVertex(mat, cx + c0 * rIn,  cy + s0 * rIn,  0).setColor(ir, ig, ib, ia);
            bb.addVertex(mat, cx + c0 * rOut, cy + s0 * rOut, 0).setColor(or, og, ob, oa);
            bb.addVertex(mat, cx + c1 * rOut, cy + s1 * rOut, 0).setColor(or, og, ob, oa);
            bb.addVertex(mat, cx + c1 * rIn,  cy + s1 * rIn,  0).setColor(ir, ig, ib, ia);
        }

        MeshData mesh = bb.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /**
     * Рисует сплошной гладкий круг (например, центральный медальон колеса).
     */
    public static void drawFilledCircle(GuiGraphics gg, float cx, float cy, float radius, int segments,
                                        int centerArgb, int edgeArgb) {
        drawRadialSector(gg, cx, cy, 0.0f, radius, 0.0f, (float) (Math.PI * 2.0), segments, centerArgb, edgeArgb);
    }

    /**
     * Рисует декоративное вращающееся пунктирное арканное кольцо (рунический обод).
     */
    public static void drawDashedArcRing(GuiGraphics gg, float cx, float cy, float rIn, float rOut,
                                         int dashes, float rotOffsetRad, int argb) {
        float step = (float) (Math.PI * 2.0 / dashes);
        float dashLen = step * 0.56f;
        for (int i = 0; i < dashes; i++) {
            float a0 = rotOffsetRad + i * step;
            drawRadialSector(gg, cx, cy, rIn, rOut, a0, a0 + dashLen, 3, argb, argb);
        }
    }

    /**
     * Рисует резные золотые/кристаллические уголки на прямоугольной панели.
     */
    public static void drawOrnateCorners(GuiGraphics gg, int x, int y, int w, int h, int color, int len) {
        // Левый верх
        gg.fill(x, y, x + len, y + 1, color);
        gg.fill(x, y, x + 1, y + len, color);
        gg.fill(x + 2, y + 2, x + 4, y + 4, color);
        // Правый верх
        gg.fill(x + w - len, y, x + w, y + 1, color);
        gg.fill(x + w - 1, y, x + w, y + len, color);
        gg.fill(x + w - 4, y + 2, x + w - 2, y + 4, color);
        // Левый низ
        gg.fill(x, y + h - 1, x + len, y + h, color);
        gg.fill(x, y + h - len, x + 1, y + h, color);
        gg.fill(x + 2, y + h - 4, x + 4, y + h - 2, color);
        // Правый низ
        gg.fill(x + w - len, y + h - 1, x + w, y + h, color);
        gg.fill(x + w - 1, y + h - len, x + w, y + h, color);
        gg.fill(x + w - 4, y + h - 4, x + w - 2, y + h - 2, color);
    }

    /**
     * Рисует процедурные медленно плывущие светящиеся частицы внутри GUI-окна.
     */
    public static void drawFloatingMotes(GuiGraphics gg, int x, int y, int w, int h, float timeSec, int rgbHex, int count) {
        for (int i = 0; i < count; i++) {
            float seed = i * 1.6180339f;
            float speed = 0.08f + (i % 5) * 0.025f;
            float prog = (timeSec * speed + seed) % 1.0f;
            int px = x + 6 + (int) (((Math.sin(seed * 13.7 + timeSec * 0.7) * 0.5 + 0.5)) * (w - 14));
            int py = y + h - 8 - (int) (prog * (h - 16));
            float alpha = (float) Math.sin(prog * Math.PI) * 0.55f;
            int aByte = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
            if (aByte < 8) continue;
            int col = (aByte << 24) | (rgbHex & 0xFFFFFF);
            int size = (i % 3 == 0) ? 2 : 1;
            gg.fill(px, py, px + size, py + size, col);
        }
    }
}
