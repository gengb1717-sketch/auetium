package com.aetherium.arcana.client;

import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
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
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        int boxW = 194;
        int boxH = 54;
        int x = sw - boxW - 12;
        int y = sh - boxH - 12;

        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 3.4f);

        MagicSchool school = data.getSchool();
        int baseColor = data.isAwakened() ? school.getColorHex() : 0x9B8EC4;
        int borderGold = data.isAwakened() ? 0xFFE8A438 : 0xFF8C7DB5;
        int innerTrim = data.isAwakened() ? 0x995E2610 : 0x883D2D59;

        // 1. Внешнее мягкое свечение (тень-ореол)
        gg.fill(x - 2, y - 2, x + boxW + 2, y + boxH + 2, 0x4408040E);
        int glowAlpha = (int) (36 + 26 * pulse);
        gg.fill(x - 1, y - 1, x + boxW + 1, y + boxH + 1, (glowAlpha << 24) | baseColor);

        // 2. Глубокий градиентный фон панели (обсидиан -> тёплый тлеющий низ)
        int topBg = 0xE6140C1E;
        int botBg = data.isAwakened() ? 0xE628110A : 0xE61D152C;
        gg.fillGradient(x, y, x + boxW, y + boxH, topBg, botBg);

        // Тонкая верхняя подсветка-блик
        gg.fillGradient(x + 2, y + 2, x + boxW - 2, y + 12, 0x26FFD98A, 0x00FFD98A);

        // 3. Двойная декоративная рамка + резные золотые уголки
        gg.renderOutline(x, y, boxW, boxH, borderGold);
        gg.renderOutline(x + 2, y + 2, boxW - 4, boxH - 4, innerTrim);
        drawOrnateCorners(gg, x, y, boxW, boxH, 0xFFFFD878);

        // 4. Медальон Гримуара слева (28x28)
        int medX = x + 7;
        int medY = y + 13;
        int medS = 28;
        gg.fillGradient(medX, medY, medX + medS, medY + medS, 0xFF1F122E, 0xFF0E0714);
        gg.renderOutline(medX, medY, medS, medS, borderGold);
        gg.renderOutline(medX + 1, medY + 1, medS - 2, medS - 2, 0x66FF9B30);

        // Пульсирующая подложка внутри медальона
        int coreAlpha = (int) (45 + 40 * pulse);
        gg.fill(medX + 3, medY + 3, medX + medS - 3, medY + medS - 3, (coreAlpha << 24) | baseColor);
        gg.renderItem(stack, medX + 6, medY + 6);

        int textX = medX + medS + 8;
        int rightEdge = x + boxW - 8;

        if (!data.isAwakened()) {
            gg.drawString(mc.font, "✦ Арканный Гримуар", textX, y + 10, 0xFFE3C8FF, true);
            gg.drawString(mc.font, "Не пробуждён", textX, y + 23, 0xFFA599BA, false);
            gg.drawString(mc.font, "Положите в Алтарь Арканы", textX, y + 36, 0xFF7FA6FF, false);
            return;
        }

        // 5. Верхняя строка: Название школы + счётчик открытых заклинаний [1/8]
        gg.drawString(mc.font, "✦ " + school.getDisplayName(), textX, y + 7, 0xFFFF9636, true);

        Spell active = data.getSelectedSpell();
        int unlockedCount = data.unlockedSpells().size();
        if (unlockedCount > 0 && active != null) {
            int curIdx = data.unlockedSpells().indexOf(active.getId()) + 1;
            String badge = curIdx + "/" + unlockedCount;
            int bw = mc.font.width(badge) + 6;
            int bx = rightEdge - bw;
            gg.fill(bx, y + 6, rightEdge, y + 16, 0xAA2E1710);
            gg.renderOutline(bx, y + 6, bw, 10, 0xCCB86D24);
            gg.drawString(mc.font, badge, bx + 3, y + 7, 0xFFFFDF8E, false);
        }

        // 6. Средняя строка: Активное заклинание
        String spellText = active != null ? active.getDisplayName() : "Нет заклинаний";
        gg.drawString(mc.font, spellText, textX, y + 20, 0xFFFFFFFF, true);

        // 7. Нижняя строка: Стильная шкала перезарядки с градиентом и переливом
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        float cd = player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick);
        float readyFrac = 1.0f - cd;

        int barX = textX;
        int barY = y + 35;
        int barW = rightEdge - textX;
        int barH = 9;

        // Углублённый желоб шкалы
        gg.fill(barX, barY, barX + barW, barY + barH, 0xFF0C0712);
        gg.renderOutline(barX, barY, barW, barH, 0xFF6B4423);

        int innerW = barW - 2;
        int fillW = Math.max(0, Math.min(innerW, (int) Math.round(innerW * readyFrac)));
        if (fillW > 0) {
            int barTop = cd > 0.01f ? 0xFFFF6D1F : 0xFFFFD95E;
            int barBot = cd > 0.01f ? 0xFFA82208 : 0xFFE87A14;
            gg.fillGradient(barX + 1, barY + 1, barX + 1 + fillW, barY + barH - 1, barTop, barBot);
            // Верхний глянцевый блик полосы
            gg.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 3, 0x55FFFFFF);

            // Бегущий золотой блик, когда заклинание полностью готово
            if (cd <= 0.01f && fillW > 14) {
                float sweep = (timeSec * 0.75f) % 1.0f;
                int shineX = barX + 1 + (int) ((fillW - 12) * sweep);
                gg.fill(shineX, barY + 1, Math.min(barX + 1 + fillW, shineX + 12), barY + barH - 1, 0x66FFFBE0);
            }
        }

        // Декоративные деления на шкале (4 сегмента)
        for (int s = 1; s < 4; s++) {
            int tickX = barX + (barW * s) / 4;
            gg.fill(tickX, barY + 1, tickX + 1, barY + barH - 1, 0x55120918);
        }

        // Текст статуса поверх/внутри шкалы или чуть правее
        String statusText;
        int statusColor;
        if (active == null) {
            statusText = "Алтарь";
            statusColor = 0xFFFF7A7A;
        } else if (cd > 0.01f) {
            float remSec = (active.getCooldownTicks() * cd) / 20.0f;
            statusText = String.format(Locale.ROOT, "%.1fс", remSec);
            statusColor = 0xFFFFE5B8;
        } else {
            statusText = unlockedCount > 1 ? "ГОТОВО • Shift+ПКМ" : "ГОТОВО";
            statusColor = 0xFF3A1804;
        }
        int tw = mc.font.width(statusText);
        int tx = barX + (barW - tw) / 2;
        boolean shadow = (cd > 0.01f || active == null);
        gg.drawString(mc.font, statusText, tx, barY + 1, statusColor, shadow);
    }

    private static void drawOrnateCorners(GuiGraphics gg, int x, int y, int w, int h, int color) {
        int L = 7;
        // Левый верх
        gg.fill(x, y, x + L, y + 1, color);
        gg.fill(x, y, x + 1, y + L, color);
        gg.fill(x + 2, y + 2, x + 4, y + 4, color);
        // Правый верх
        gg.fill(x + w - L, y, x + w, y + 1, color);
        gg.fill(x + w - 1, y, x + w, y + L, color);
        gg.fill(x + w - 4, y + 2, x + w - 2, y + 4, color);
        // Левый низ
        gg.fill(x, y + h - 1, x + L, y + h, color);
        gg.fill(x, y + h - L, x + 1, y + h, color);
        gg.fill(x + 2, y + h - 4, x + 4, y + h - 2, color);
        // Правый низ
        gg.fill(x + w - L, y + h - 1, x + w, y + h, color);
        gg.fill(x + w - 1, y + h - L, x + w, y + h, color);
        gg.fill(x + w - 4, y + h - 4, x + w - 2, y + h - 2, color);
    }
}
