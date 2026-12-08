package com.aetherium.arcana.client;

import com.aetherium.arcana.client.ui.ArcaneUiUtils;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Премиальный анимированный RPG-HUD:
 * - Карусель ВСЕХ открытых заклинаний с индивидуальным таймером перезарядки на каждом слоте
 * - Анимированная жидкая шкала Маны с мягким шлейфом расхода, переливом и вспышкой при нехватке
 * - Карточка активного заклинания, шкала его КД и прогресс ранга Волшебника
 */
public class SpellHudOverlay {

    private static long lastFrameMs = System.currentTimeMillis();

    public static void render(GuiGraphics gg, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui) return;

        ItemStack stack = ClientInputHandler.findHeldGrimoire(player);
        if (stack.isEmpty()) return;

        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastFrameMs) / 1000.0f);
        lastFrameMs = now;
        ClientMagicState.updateRenderSmoothing(dt);

        GrimoireData data = GrimoireItem.getData(stack);
        WizardData wData = ClientWizardState.get();
        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        float timeSec = (now % 60000L) / 1000.0f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 3.4f);

        MagicSchool school = data.getSchool();
        boolean isIce = school == MagicSchool.ICE;
        boolean awakened = data.isAwakened();

        int baseRgb    = awakened ? school.getColorHex() : 0x9B8EC4;
        int borderMain = !awakened ? 0xFF8C7DB5 : (isIce ? 0xFF6CE6FF : 0xFFE8A438);
        int innerTrim  = !awakened ? 0x883D2D59 : (isIce ? 0x99164B6B : 0x995E2610);
        int cornerCol  = !awakened ? 0xFFD4C6F5 : (isIce ? 0xFFD8F9FF : 0xFFFFD878);

        int boxW = 222;
        int boxH = 74;
        int x = sw - boxW - 12;
        int y = sh - boxH - 12;

        // ---------------------------------------------------------------------
        // A. ВЕРХНЯЯ ПАНЕЛЬ-КАРУСЕЛЬ ЗАКЛИНАНИЙ С НЕЗАВИСИМЫМИ ПЕРЕЗАРЯДКАМИ
        // ---------------------------------------------------------------------
        if (awakened && !data.unlockedSpells().isEmpty()) {
            List<Spell> unlocked = new ArrayList<>();
            for (String id : data.unlockedSpells()) {
                Spell s = Spell.byId(id);
                if (s != null) unlocked.add(s);
            }
            if (!unlocked.isEmpty()) {
                renderSpellDock(gg, mc, player, unlocked, data.getSelectedSpell(), x, y - 28, boxW, isIce, borderMain, cornerCol, timeSec);
            }
        }

        // ---------------------------------------------------------------------
        // B. ОСНОВНАЯ ПАНЕЛЬ ГРИМУАРА, МАНЫ И ПРОГРЕССА ВОЛШЕБНИКА
        // ---------------------------------------------------------------------
        float manaFail = ClientMagicState.getManaFailFlash();
        float cdFail = ClientMagicState.getCdFailFlash();
        int shakeX = manaFail > 0.05f ? (int) (Math.sin(timeSec * 65.0f) * 2.5f * manaFail) : 0;
        int px = x + shakeX;

        // Внешнее дыхание-ореол
        gg.fill(px - 2, y - 2, px + boxW + 2, y + boxH + 2, 0x4806040C);
        int glowAlpha = (int) (34 + 28 * pulse);
        int glowRgb = manaFail > 0.1f ? 0xFF3B4E : baseRgb;
        gg.fill(px - 1, y - 1, px + boxW + 1, y + boxH + 1, (glowAlpha << 24) | glowRgb);

        // Глубокий градиентный фон + плавающие магические искорки внутри панели
        int topBg = isIce ? 0xEA0B1626 : 0xEA150C1F;
        int botBg = !awakened ? 0xEA1D152C : (isIce ? 0xEA0D273D : 0xEA29110A);
        gg.fillGradient(px, y, px + boxW, y + boxH, topBg, botBg);
        gg.fillGradient(px + 2, y + 2, px + boxW - 2, y + 13,
                isIce ? 0x26A8F4FF : 0x26FFD98A, isIce ? 0x00A8F4FF : 0x00FFD98A);
        ArcaneUiUtils.drawFloatingMotes(gg, px, y, boxW, boxH, timeSec, baseRgb, 8);

        // Двойная рамка + резные уголки
        gg.renderOutline(px, y, boxW, boxH, borderMain);
        gg.renderOutline(px + 2, y + 2, boxW - 4, boxH - 4, innerTrim);
        ArcaneUiUtils.drawOrnateCorners(gg, px, y, boxW, boxH, cornerCol, 7);

        // Медальон Гримуара слева (30x30)
        int medX = px + 7;
        int medY = y + 10;
        int medS = 30;
        gg.fillGradient(medX, medY, medX + medS, medY + medS, isIce ? 0xFF0E253B : 0xFF1F122E, 0xFF090710);
        gg.renderOutline(medX, medY, medS, medS, borderMain);
        gg.renderOutline(medX + 1, medY + 1, medS - 2, medS - 2, isIce ? 0x666CE6FF : 0x66FF9B30);
        int coreAlpha = (int) (42 + 38 * pulse);
        gg.fill(medX + 3, medY + 3, medX + medS - 3, medY + medS - 3, (coreAlpha << 24) | baseRgb);
        gg.renderItem(stack, medX + 7, medY + 7);

        int textX = medX + medS + 8;
        int rightEdge = px + boxW - 8;

        // Анимация плавного въезда названия заклинания при переключении
        float swProg = ArcaneUiUtils.easeOutCubic(ClientMagicState.getSwitchAnimProgress());
        int slideOffset = (int) ((1.0f - swProg) * 10.0f * ClientMagicState.getLastSwitchDir());

        if (!awakened) {
            gg.drawString(mc.font, "✦ Арканный Гримуар", textX, y + 9, 0xFFE3C8FF, true);
            gg.drawString(mc.font, "Не пробуждён", textX, y + 22, 0xFFA599BA, false);
            gg.drawString(mc.font, "Положите в Алтарь Арканы", textX, y + 34, 0xFF7FA6FF, false);
        } else {
            Spell active = data.getSelectedSpell();
            int schoolColor = isIce ? 0xFF6CE6FF : 0xFFFF9636;
            gg.drawString(mc.font, "✦ " + school.getDisplayName(), textX, y + 6, schoolColor, true);

            // Правый бейдж цены маны активного заклинания
            if (active != null) {
                boolean lowMp = !player.isCreative() && ClientMagicState.getMana() < active.getManaCost();
                String mpBadge = active.getManaCost() + " MP";
                int bw = mc.font.width(mpBadge) + 6;
                int bx = rightEdge - bw;
                gg.fill(bx, y + 5, rightEdge, y + 15, lowMp ? 0xCC4A101A : 0xBB0B263B);
                gg.renderOutline(bx, y + 5, bw, 10, lowMp ? 0xFFFF5E6E : 0xCC4AC8F0);
                gg.drawString(mc.font, mpBadge, bx + 3, y + 6, lowMp ? 0xFFFFB2B8 : 0xFFA8F2FF, false);
            }

            // Название активного заклинания с плавным слайдом
            String spellText = active != null ? active.getDisplayName() : "Нет заклинаний";
            gg.drawString(mc.font, spellText, textX + slideOffset, y + 18, 0xFFFFFFFF, true);

            // Индивидуальная шкала перезарядки активного заклинания
            float cdFrac = ClientMagicState.getCooldownPercent(active);
            float readyFrac = 1.0f - cdFrac;
            int cdX = textX, cdY = y + 30, cdW = rightEdge - textX, cdH = 9;

            gg.fill(cdX, cdY, cdX + cdW, cdY + cdH, 0xFF0A0812);
            int cdBorder = cdFail > 0.1f
                    ? ArcaneUiUtils.lerpColor(isIce ? 0xFF285F82 : 0xFF6B4423, 0xFFFFAA33, cdFail)
                    : (isIce ? 0xFF285F82 : 0xFF6B4423);
            gg.renderOutline(cdX, cdY, cdW, cdH, cdBorder);

            int cdInnerW = cdW - 2;
            int cdFillW = Math.max(0, Math.min(cdInnerW, Math.round(cdInnerW * readyFrac)));
            if (cdFillW > 0) {
                int barTop = isIce
                        ? (cdFrac > 0.005f ? 0xFF3399D6 : 0xFF8EF4FF)
                        : (cdFrac > 0.005f ? 0xFFFF6D1F : 0xFFFFD95E);
                int barBot = isIce
                        ? (cdFrac > 0.005f ? 0xFF124678 : 0xFF26A6E8)
                        : (cdFrac > 0.005f ? 0xFFA82208 : 0xFFE87A14);
                gg.fillGradient(cdX + 1, cdY + 1, cdX + 1 + cdFillW, cdY + cdH - 1, barTop, barBot);
                gg.fill(cdX + 1, cdY + 1, cdX + 1 + cdFillW, cdY + 3, 0x55FFFFFF);

                if (cdFrac <= 0.005f && cdFillW > 14) {
                    float sweep = (timeSec * 0.8f) % 1.0f;
                    int shineX = cdX + 1 + (int) ((cdFillW - 14) * sweep);
                    gg.fill(shineX, cdY + 1, Math.min(cdX + 1 + cdFillW, shineX + 14), cdY + cdH - 1, 0x66FFFFFF);
                }
            }

            String cdText;
            int cdTextCol;
            if (active == null) {
                cdText = "Откройте в Алтаре";
                cdTextCol = 0xFFFF7A7A;
            } else if (cdFrac > 0.005f) {
                float remSec = ClientMagicState.getCooldownTicks(active) / 20.0f;
                cdText = String.format(Locale.ROOT, "⏳ %.1fс • [R] сменить", remSec);
                cdTextCol = isIce ? 0xFFD9F7FF : 0xFFFFE5B8;
            } else {
                cdText = "ГОТОВО • [R] Колесо";
                cdTextCol = isIce ? 0xFF04263A : 0xFF3A1804;
            }
            int tw = mc.font.width(cdText);
            gg.drawString(mc.font, cdText, cdX + (cdW - tw) / 2, cdY + 1, cdTextCol, cdFrac > 0.005f || active == null);
        }

        // ---------------------------------------------------------------------
        // C. АНИМИРОВАННАЯ ЖИДКАЯ ШКАЛА МАНЫ (на всю ширину панели!)
        // ---------------------------------------------------------------------
        int mpX = px + 8;
        int mpY = y + 44;
        int mpW = boxW - 16;
        int mpH = 10;

        float maxMp = Math.max(1.0f, ClientMagicState.getMaxMana());
        float curMp = player.isCreative() ? maxMp : ClientMagicState.getDisplayedMana();
        float trailMp = player.isCreative() ? maxMp : ClientMagicState.getTrailingMana();
        float mpFrac = Math.max(0.0f, Math.min(1.0f, curMp / maxMp));
        float trailFrac = Math.max(mpFrac, Math.min(1.0f, trailMp / maxMp));

        gg.fill(mpX, mpY, mpX + mpW, mpY + mpH, 0xFF070C18);
        int mpBorder = manaFail > 0.05f
                ? ArcaneUiUtils.lerpColor(0xFF2B6F9E, 0xFFFF4D62, manaFail)
                : 0xFF2F7EB5;
        gg.renderOutline(mpX, mpY, mpW, mpH, mpBorder);

        int mpInner = mpW - 2;
        int trailW = Math.round(mpInner * trailFrac);
        int fillW = Math.round(mpInner * mpFrac);

        // Белый/голубой «шлейф» недавно потраченной маны
        if (trailW > fillW) {
            gg.fill(mpX + 1 + fillW, mpY + 1, mpX + 1 + trailW, mpY + mpH - 1, 0xAA84D8FF);
        }
        if (fillW > 0) {
            int mpTop = manaFail > 0.1f ? ArcaneUiUtils.lerpColor(0xFF4BE2FF, 0xFFFF6678, manaFail * 0.7f) : 0xFF4BE2FF;
            int mpBot = manaFail > 0.1f ? ArcaneUiUtils.lerpColor(0xFF1452B8, 0xFFA81932, manaFail * 0.7f) : 0xFF1657C4;
            gg.fillGradient(mpX + 1, mpY + 1, mpX + 1 + fillW, mpY + mpH - 1, mpTop, mpBot);
            // Верхний жидкий блик
            gg.fill(mpX + 1, mpY + 1, mpX + 1 + fillW, mpY + 3, 0x55FFFFFF);

            // Плавная бегущая энергетическая волна по мане
            if (fillW > 18) {
                float wave = (timeSec * 0.55f) % 1.0f;
                int wx = mpX + 1 + (int) ((fillW - 18) * wave);
                gg.fill(wx, mpY + 1, Math.min(mpX + 1 + fillW, wx + 18), mpY + mpH - 1, 0x44C8F9FF);
            }
        }

        String mpText = player.isCreative()
                ? "✦ МАНА: ∞"
                : ("✦ МАНА: " + Math.round(curMp) + " / " + Math.round(maxMp));
        gg.drawCenteredString(mc.font, mpText, mpX + mpW / 2, mpY + 1, 0xFFFFFFFF);

        // ---------------------------------------------------------------------
        // D. НИЖНЯЯ СТРОКА ПРОГРЕССА ВОЛШЕБНИКА (РАНГ, УРОВЕНЬ, XP-ПОЛОСА)
        // ---------------------------------------------------------------------
        int footerY = y + 58;
        String wizLabel = "Маг Ур." + wData.level() + " • " + wData.getRankTitle();
        gg.drawString(mc.font, wizLabel, px + 8, footerY, wData.getRankColorHex(), false);

        int xpBarX = px + 8 + mc.font.width(wizLabel) + 6;
        int xpBarW = rightEdge - xpBarX;
        if (xpBarW > 18) {
            int xpBarY = footerY + 2;
            gg.fill(xpBarX, xpBarY, xpBarX + xpBarW, xpBarY + 5, 0xFF0B0814);
            gg.renderOutline(xpBarX, xpBarY, xpBarW, 5, 0x887C68A8);
            int xpFill = Math.round((xpBarW - 2) * wData.getLevelProgress());
            if (xpFill > 0) {
                gg.fillGradient(xpBarX + 1, xpBarY + 1, xpBarX + 1 + xpFill, xpBarY + 4, 0xFF84EBFF, 0xFFB870FF);
            }
        }
    }

    /**
     * Компактная анимированная полоса всех открытых заклинаний над основной панелью.
     * Показывает индивидуальное КД каждого заклинания, готовность и подсвечивает активное!
     */
    private static void renderSpellDock(GuiGraphics gg, Minecraft mc, Player player, List<Spell> unlocked,
                                        Spell active, int x, int y, int totalW, boolean isIce,
                                        int borderMain, int cornerCol, float timeSec) {
        int count = unlocked.size();
        int slotW = 24;
        int slotH = 22;
        int gap = 3;
        int dockW = count * slotW + (count - 1) * gap;
        int startX = x + totalW - dockW;

        boolean creative = player.isCreative();

        for (int i = 0; i < count; i++) {
            Spell s = unlocked.get(i);
            boolean isSel = (s == active);
            float cdFrac = ClientMagicState.getCooldownPercent(s);
            boolean onCd = cdFrac > 0.005f;
            boolean lowMp = !creative && ClientMagicState.getMana() < s.getManaCost();

            int sx = startX + i * (slotW + gap);
            int sy = y + (isSel ? -3 : 0); // активный слот плавно приподнят!

            // Свечение выбранного слота
            if (isSel) {
                int ga = (int) (75 + 45 * Math.sin(timeSec * 5.0f));
                gg.fill(sx - 1, sy - 1, sx + slotW + 1, sy + slotH + 1, (ga << 24) | (cornerCol & 0xFFFFFF));
            }

            int bgTop = isSel ? (isIce ? 0xEE183F5C : 0xEE4A2412) : 0xCC110B1A;
            int bgBot = 0xDD0A0712;
            gg.fillGradient(sx, sy, sx + slotW, sy + slotH, bgTop, bgBot);

            // Вертикальная шторка перезарядки на слоте
            if (onCd) {
                int cdH = Math.max(1, Math.round((slotH - 2) * cdFrac));
                gg.fill(sx + 1, sy + slotH - 1 - cdH, sx + slotW - 1, sy + slotH - 1, 0xBB3B0D16);
            }

            int frameCol = isSel ? cornerCol : (onCd ? 0xFF704545 : (lowMp ? 0xFF3A5C88 : borderMain));
            gg.renderOutline(sx, sy, slotW, slotH, frameCol);

            // Номер слота в верхнем левом углу
            gg.drawString(mc.font, String.valueOf(i + 1), sx + 2, sy + 2, isSel ? cornerCol : 0xFF7A708F, false);

            // В центре слота: таймер КД или краткий код/тир заклинания
            if (onCd) {
                float sec = ClientMagicState.getCooldownTicks(s) / 20.0f;
                String tStr = sec >= 10.0f ? String.valueOf((int) Math.ceil(sec)) : String.format(Locale.ROOT, "%.1f", sec);
                gg.drawCenteredString(mc.font, tStr, sx + slotW / 2, sy + 10, 0xFFFFB266);
            } else {
                String tier = s.getTierRoman();
                int col = isSel ? 0xFFFFFFFF : (lowMp ? 0xFF6B8FB8 : (isIce ? 0xFF7CE8FF : 0xFFFFC966));
                gg.drawCenteredString(mc.font, tier, sx + slotW / 2 + 2, sy + 10, col);
            }
        }
    }
}
