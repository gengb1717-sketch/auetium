package com.aetherium.arcana.client;

import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardData;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

public class SpellHudOverlay {

    public static void render(GuiGraphics gg, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof GrimoireItem)) {
            stack = player.getOffhandItem();
            if (!(stack.getItem() instanceof GrimoireItem)) return;
        }

        GrimoireData data = GrimoireItem.getData(stack);
        WizardData wData = ClientWizardState.get();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        int boxW = 204;
        int boxH = 62;
        int x = sw - boxW - 12;
        int y = sh - boxH - 12;

        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 3.4f);

        MagicSchool school = data.getSchool();
        boolean isIce = school == MagicSchool.ICE;
        boolean awakened = data.isAwakened();

        int baseColor = awakened ? school.getColorHex() : 0x9B8EC4;
        int borderMain = !awakened ? 0xFF8C7DB5 : (isIce ? 0xFF6CE6FF : 0xFFE8A438);
        int innerTrim  = !awakened ? 0x883D2D59 : (isIce ? 0x99164B6B : 0x995E2610);
        int cornerCol  = !awakened ? 0xFFD4C6F5 : (isIce ? 0xFFD8F9FF : 0xFFFFD878);

        // 1. Внешнее свечение и тень
        gg.fill(x - 2, y - 2, x + boxW + 2, y + boxH + 2, 0x4406040C);
        int glowAlpha = (int) (36 + 26 * pulse);
        gg.fill(x - 1, y - 1, x + boxW + 1, y + boxH + 1, (glowAlpha << 24) | baseColor);

        // 2. Градиентный фон панели
        int topBg = isIce ? 0xE60B1526 : 0xE6140C1E;
        int botBg = !awakened ? 0xE61D152C : (isIce ? 0xE60E273B : 0xE628110A);
        gg.fillGradient(x, y, x + boxW, y + boxH, topBg, botBg);
        gg.fillGradient(x + 2, y + 2, x + boxW - 2, y + 12,
                isIce ? 0x26A8F4FF : 0x26FFD98A,
                isIce ? 0x00A8F4FF : 0x00FFD98A);

        // 3. Двойная рамка и резные уголки
        gg.renderOutline(x, y, boxW, boxH, borderMain);
        gg.renderOutline(x + 2, y + 2, boxW - 4, boxH - 4, innerTrim);
        drawOrnateCorners(gg, x, y, boxW, boxH, cornerCol);

        // 4. Медальон Гримуара слева (28x28)
        int medX = x + 7;
        int medY = y + 12;
        int medS = 28;
        gg.fillGradient(medX, medY, medX + medS, medY + medS, isIce ? 0xFF0E253B : 0xFF1F122E, 0xFF090710);
        gg.renderOutline(medX, medY, medS, medS, borderMain);
        gg.renderOutline(medX + 1, medY + 1, medS - 2, medS - 2, isIce ? 0x666CE6FF : 0x66FF9B30);
        int coreAlpha = (int) (45 + 40 * pulse);
        gg.fill(medX + 3, medY + 3, medX + medS - 3, medY + medS - 3, (coreAlpha << 24) | baseColor);
        gg.renderItem(stack, medX + 6, medY + 6);

        int textX = medX + medS + 8;
        int rightEdge = x + boxW - 8;

        if (!awakened) {
            gg.drawString(mc.font, "✦ Арканный Гримуар", textX, y + 9, 0xFFE3C8FF, true);
            gg.drawString(mc.font, "Не пробуждён", textX, y + 22, 0xFFA599BA, false);
            gg.drawString(mc.font, "Положите в Алтарь Арканы", textX, y + 34, 0xFF7FA6FF, false);
        } else {
            // Верхняя строка: Название школы + счётчик заклинаний
            int schoolColor = isIce ? 0xFF6CE6FF : 0xFFFF9636;
            gg.drawString(mc.font, "✦ " + school.getDisplayName(), textX, y + 7, schoolColor, true);

            Spell active = data.getSelectedSpell();
            int unlockedCount = data.unlockedSpells().size();
            if (unlockedCount > 0 && active != null) {
                int curIdx = data.unlockedSpells().indexOf(active.getId()) + 1;
                String badge = curIdx + "/" + unlockedCount;
                int bw = mc.font.width(badge) + 6;
                int bx = rightEdge - bw;
                gg.fill(bx, y + 6, rightEdge, y + 16, isIce ? 0xAA0C283B : 0xAA2E1710);
                gg.renderOutline(bx, y + 6, bw, 10, isIce ? 0xCC4BB8E0 : 0xCCB86D24);
                gg.drawString(mc.font, badge, bx + 3, y + 7, isIce ? 0xFFD9FAFF : 0xFFFFDF8E, false);
            }

            // Средняя строка: Активное заклинание
            String spellText = active != null ? active.getDisplayName() : "Нет заклинаний";
            gg.drawString(mc.font, spellText, textX, y + 19, 0xFFFFFFFF, true);

            // Шкала перезарядки
            float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
            float cd = player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick);
            float readyFrac = 1.0f - cd;

            int barX = textX;
            int barY = y + 32;
            int barW = rightEdge - textX;
            int barH = 9;

            gg.fill(barX, barY, barX + barW, barY + barH, 0xFF0A0812);
            gg.renderOutline(barX, barY, barW, barH, isIce ? 0xFF285F82 : 0xFF6B4423);

            int innerW = barW - 2;
            int fillW = Math.max(0, Math.min(innerW, (int) Math.round(innerW * readyFrac)));
            if (fillW > 0) {
                int barTop = isIce
                        ? (cd > 0.01f ? 0xFF3399D6 : 0xFF8EF4FF)
                        : (cd > 0.01f ? 0xFFFF6D1F : 0xFFFFD95E);
                int barBot = isIce
                        ? (cd > 0.01f ? 0xFF124678 : 0xFF26A6E8)
                        : (cd > 0.01f ? 0xFFA82208 : 0xFFE87A14);
                gg.fillGradient(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, barTop, barBot);
                gg.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 3, 0x55FFFFFF);

                if (cd <= 0.01f && fillW > 14) {
                    float sweep = (timeSec * 0.75f) % 1.0f;
                    int shineX = barX + 1 + (int) ((fillW - 12) * sweep);
                    gg.fill(shineX, barY + 1, Math.min(barX + 1 + fillW, shineX + 12), barY + barH - 1, 0x66FFFFFF);
                }
            }

            for (int s = 1; s < 4; s++) {
                int tickX = barX + (barW * s) / 4;
                gg.fill(tickX, barY + 1, tickX + 1, barY + barH - 1, 0x55100A18);
            }

            String statusText;
            int statusColor;
            if (active == null) {
                statusText = "Алтарь";
                statusColor = 0xFFFF7A7A;
            } else if (cd > 0.01f) {
                float remSec = (active.getCooldownTicks() * cd) / 20.0f;
                statusText = String.format(Locale.ROOT, "%.1fс", remSec);
                statusColor = isIce ? 0xFFD9F7FF : 0xFFFFE5B8;
            } else {
                statusText = unlockedCount > 1 ? "ГОТОВО • Shift+ПКМ" : "ГОТОВО";
                statusColor = isIce ? 0xFF04263A : 0xFF3A1804;
            }
            int tw = mc.font.width(statusText);
            int tx = barX + (barW - tw) / 2;
            gg.drawString(mc.font, statusText, tx, barY + 1, statusColor, cd > 0.01f || active == null);
        }

        // 5. Нижняя полоса прогресса Волшебника (Уровень, Ранг и XP-полоска)
        int footerY = y + 46;
        String wizLabel = "Маг Ур." + wData.level() + " (" + wData.getRankTitle() + ")";
        gg.drawString(mc.font, wizLabel, x + 8, footerY, wData.getRankColorHex(), false);

        int xpBarX = x + 8 + mc.font.width(wizLabel) + 6;
        int xpBarW = (rightEdge - xpBarX);
        if (xpBarW > 18) {
            int xpBarY = footerY + 2;
            gg.fill(xpBarX, xpBarY, xpBarX + xpBarW, xpBarY + 5, 0xFF0B0814);
            gg.renderOutline(xpBarX, xpBarY, xpBarW, 5, 0x887C68A8);
            int xpFill = Math.round((xpBarW - 2) * wData.getLevelProgress());
            if (xpFill > 0) {
                gg.fillGradient(xpBarX + 1, xpBarY + 1, xpBarX + 1 + xpFill, xpBarY + 4, 0xFF84EBFF, 0xFFB070FF);
            }
        }
    }

    private static void drawOrnateCorners(GuiGraphics gg, int x, int y, int w, int h, int color) {
        int L = 7;
        gg.fill(x, y, x + L, y + 1, color);
        gg.fill(x, y, x + 1, y + L, color);
        gg.fill(x + 2, y + 2, x + 4, y + 4, color);

        gg.fill(x + w - L, y, x + w, y + 1, color);
        gg.fill(x + w - 1, y, x + w, y + L, color);
        gg.fill(x + w - 4, y + 2, x + w - 2, y + 4, color);

        gg.fill(x, y + h - 1, x + L, y + h, color);
        gg.fill(x, y + h - L, x + 1, y + h, color);
        gg.fill(x + 2, y + h - 4, x + 4, y + h - 2, color);

        gg.fill(x + w - L, y + h - 1, x + w, y + h, color);
        gg.fill(x + w - 1, y + h - L, x + w, y + h, color);
        gg.fill(x + w - 4, y + h - 4, x + w - 2, y + h - 2, color);
    }
}
