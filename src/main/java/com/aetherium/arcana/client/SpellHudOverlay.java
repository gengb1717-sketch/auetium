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

        int boxW = 158;
        int boxH = 44;
        int x = sw - boxW - 10;
        int y = sh - boxH - 10;

        MagicSchool school = data.getSchool();
        int accent = data.isAwakened() ? (0xFF000000 | school.getColorHex()) : 0xFF8888AA;

        gg.fill(x, y, x + boxW, y + boxH, 0xCC120C1A);
        gg.renderOutline(x, y, boxW, boxH, accent);
        gg.fill(x, y, x + 3, y + boxH, accent);

        if (!data.isAwakened()) {
            gg.drawString(mc.font, "Гримуар не пробуждён", x + 8, y + 8, 0xDDDDDD, true);
            gg.drawString(mc.font, "Нужен Алтарь Арканы", x + 8, y + 23, 0xAAAAFF, false);
            return;
        }

        gg.drawString(mc.font, school.getDisplayName(), x + 8, y + 6, school.getColorHex(), true);

        Spell active = data.getSelectedSpell();
        String spellText = active != null ? active.getDisplayName() : "Нет заклинаний";
        gg.drawString(mc.font, spellText, x + 8, y + 19, 0xFFFFFF, true);

        float cd = player.getCooldowns().getCooldownPercent(stack.getItem(), deltaTracker.getGameTimeDeltaPartialTick(true));
        int barX = x + 8;
        int barY = y + 33;
        int barW = boxW - 16;
        gg.fill(barX, barY, barX + barW, barY + 5, 0xFF281D36);
        int readyW = (int) (barW * (1.0f - cd));
        gg.fill(barX, barY, barX + readyW, barY + 5, cd > 0.01f ? 0xFFE86A20 : 0xFFFFD866);
    }
}
