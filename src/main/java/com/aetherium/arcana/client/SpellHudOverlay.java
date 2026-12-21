package com.aetherium.arcana.client;

import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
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
 * Компактный анимированный RPG-HUD с умным обходом хотбара:
 * - Компактная ширина 166px (высота 58px) — не мешает обзору и не налезает на слоты предметов!
 * - На узких экранах / большом GUI Scale автоматически приподнимается выше хотбара и полосы голода.
 * - Полная адаптивная цветовая палитра под Огонь, Лёд и Эпическую Слизь.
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
        boolean isIce = school == MagicSchool.ICE || school == MagicSchool.ICE_AWAKENED;
        boolean isSlime = school == MagicSchool.SLIME;
        boolean isGrav = school == MagicSchool.GRAVITY || school == MagicSchool.GRAVITY_AWAKENED;
        boolean isAsh = school == MagicSchool.ASH;
        boolean isCloud = school == MagicSchool.CLOUD;
        boolean isEarth = school == MagicSchool.EARTH;
        boolean isVoid = school == MagicSchool.VOID;
        boolean isStars = school == MagicSchool.STARS || school == MagicSchool.CLOUD_AWAKENED;
        boolean isRunes = school == MagicSchool.RUNES;
        boolean isTime = school == MagicSchool.TIME;
        boolean isGolem = school == MagicSchool.GOLEM;
        boolean isLight = school == MagicSchool.LIGHTNING;
        boolean isIllu  = school == MagicSchool.ILLUSION;
        boolean isDeath = school == MagicSchool.DEATH;
        boolean awakened = data.isAwakened();

        int baseRgb    = awakened ? school.getColorHex() : 0x9B8EC4;
        int borderMain = !awakened ? 0xFF8C7DB5 : (isDeath ? 0xFFC8D8EC : (isIllu ? 0xFFEA6BFF : (isLight ? 0xFF38D4FF : (isRunes ? 0xFF38F5B0 : (isTime ? 0xFFE8C872 : (isGolem ? 0xFFE89B4C : (isStars ? 0xFFFFD866 : (isVoid ? 0xFFFF2E88 : (isGrav ? 0xFFBA6EFF : (isSlime ? 0xFF39E66B : (isCloud ? 0xFFBCE4FF : (isEarth ? 0xFFD49A42 : (isIce ? 0xFF6CE6FF : (isAsh ? 0xFFE07A48 : 0xFFE8A438))))))))))))));
        int innerTrim  = !awakened ? 0x883D2D59 : (isDeath ? 0x99384254 : (isIllu ? 0x995B2485 : (isLight ? 0x99244C8A : (isRunes ? 0x99165944 : (isTime ? 0x99265C5E : (isGolem ? 0x995E3D1E : (isStars ? 0x99264785 : (isVoid ? 0x99590D34 : (isGrav ? 0x99451F75 : (isSlime ? 0x9916572D : (isCloud ? 0x99355680 : (isEarth ? 0x9959411E : (isIce ? 0x99164B6B : (isAsh ? 0x994D352E : 0x995E2610))))))))))))));
        int cornerCol  = !awakened ? 0xFFD4C6F5 : (isDeath ? 0xFFF2F7FF : (isIllu ? 0xFF7CF7FF : (isLight ? 0xFFD8BCFF : (isRunes ? 0xFFFFE066 : (isTime ? 0xFF5CE6DC : (isGolem ? 0xFF4CE8FF : (isStars ? 0xFF70CCFF : (isVoid ? 0xFF54F5FF : (isGrav ? 0xFFFFE8B5 : (isSlime ? 0xFFC2FFD2 : (isCloud ? 0xFFFFF2B0 : (isEarth ? 0xFFFFDD8A : (isIce ? 0xFFD8F9FF : (isAsh ? 0xFFFFC9A8 : 0xFFFFD878))))))))))))));

        // Компактные габариты + умная защита от перекрытия хотбара!
        int boxW = 166;
        int boxH = 58;
        int x = sw - boxW - 6;
        int hotbarRightEdge = (sw / 2) + 95;
        // Если экран узкий / крупный GUI Scale — поднимаем панель выше хотбара и еды (46px снизу)
        int y = (x < hotbarRightEdge) ? (sh - boxH - 46) : (sh - boxH - 6);
        if (y < 26) y = 26;

        // ---------------------------------------------------------------------
        // A. КОМПАКТНАЯ КАРУСЕЛЬ СЛОТОВ ЗАКЛИНАНИЙ НАД ПАНЕЛЬЮ (18x16px)
        // ---------------------------------------------------------------------
        if (awakened && !data.unlockedSpells().isEmpty()) {
            List<Spell> unlocked = new ArrayList<>();
            for (String id : data.unlockedSpells()) {
                Spell s = Spell.byId(id);
                if (s != null) unlocked.add(s);
            }
            if (!unlocked.isEmpty()) {
                renderSpellDock(gg, mc, player, unlocked, data.getSelectedSpell(), x, y - 21, boxW,
                        isIce, isSlime, isGrav, isCloud, isEarth, isVoid, isStars, isRunes, isTime, isGolem, isLight, isIllu, isDeath, borderMain, cornerCol, timeSec);
            }
        }

        // ---------------------------------------------------------------------
        // B. КОМПАКТНАЯ ОСНОВНАЯ ПАНЕЛЬ
        // ---------------------------------------------------------------------
        float manaFail = ClientMagicState.getManaFailFlash();
        float cdFail = ClientMagicState.getCdFailFlash();
        int shakeX = manaFail > 0.05f ? (int) (Math.sin(timeSec * 65.0f) * 2.0f * manaFail) : 0;
        int px = x + shakeX;

        gg.fill(px - 2, y - 2, px + boxW + 2, y + boxH + 2, 0x4606040C);
        int glowAlpha = (int) (32 + 24 * pulse);
        int glowRgb = manaFail > 0.1f ? 0xFF3B4E : baseRgb;
        gg.fill(px - 1, y - 1, px + boxW + 1, y + boxH + 1, (glowAlpha << 24) | glowRgb);

        int topBg = isDeath ? 0xF00B0D14 : (isIllu ? 0xF01C0930 : (isLight ? 0xF0081430 : (isRunes ? 0xF0071C18 : (isTime ? 0xF0211A0E : (isGolem ? 0xF01C120A : (isStars ? 0xF00A1430 : (isVoid ? 0xF009020C : (isGrav ? 0xEA130824 : (isSlime ? 0xEA091D12 : (isCloud ? 0xEA132038 : (isEarth ? 0xEA1C160E : (isIce ? 0xEA0B1626 : (isAsh ? 0xEA1A1617 : 0xEA150C1F)))))))))))));
        int botBg = !awakened ? 0xEA1D152C : (isDeath ? 0xF0171C28 : (isIllu ? 0xF0321254 : (isLight ? 0xF0122452 : (isRunes ? 0xF00B2E26 : (isTime ? 0xF00E202B : (isGolem ? 0xF02E1C0E : (isStars ? 0xF0122552 : (isVoid ? 0xF01C041A : (isGrav ? 0xEA240E42 : (isSlime ? 0xEA0C2E19 : (isCloud ? 0xEA1E3252 : (isEarth ? 0xEA2E2212 : (isIce ? 0xEA0D273D : (isAsh ? 0xEA2B1E1A : 0xEA29110A))))))))))))));
        gg.fillGradient(px, y, px + boxW, y + boxH, topBg, botBg);
        gg.fillGradient(px + 2, y + 2, px + boxW - 2, y + 10,
                isVoid ? 0x2854F5FF : (isGrav ? 0x26FFE6B0 : (isSlime ? 0x249EFFB8 : (isCloud ? 0x2AFFF7D6 : (isIce ? 0x24A8F4FF : 0x24FFD98A)))),
                0x00FFFFFF);
        ArcaneUiUtils.drawFloatingMotes(gg, px, y, boxW, boxH, timeSec, baseRgb, 6);

        gg.renderOutline(px, y, boxW, boxH, borderMain);
        gg.renderOutline(px + 2, y + 2, boxW - 4, boxH - 4, innerTrim);
        ArcaneUiUtils.drawOrnateCorners(gg, px, y, boxW, boxH, cornerCol, 5);

        // Компактный медальон Гримуара слева (22x22)
        int medX = px + 5;
        int medY = y + 7;
        int medS = 22;
        gg.fillGradient(medX, medY, medX + medS, medY + medS,
                isDeath ? 0xFF121620 : (isIllu ? 0xFF2B0E47 : (isLight ? 0xFF0D2452 : (isRunes ? 0xFF0A2E26 : (isTime ? 0xFF282010 : (isGolem ? 0xFF2E1D0E : (isStars ? 0xFF10214D : (isVoid ? 0xFF1C0418 : (isGrav ? 0xFF220E40 : (isSlime ? 0xFF0C2E19 : (isCloud ? 0xFF1B3052 : (isEarth ? 0xFF2E2212 : (isIce ? 0xFF0E253B : (isAsh ? 0xFF261D1C : 0xFF1F122E))))))))))))), 0xFF090710);
        gg.renderOutline(medX, medY, medS, medS, borderMain);
        int coreAlpha = (int) (40 + 36 * pulse);
        gg.fill(medX + 2, medY + 2, medX + medS - 2, medY + medS - 2, (coreAlpha << 24) | baseRgb);
        gg.renderItem(stack, medX + 3, medY + 3);

        int textX = medX + medS + 6;
        int rightEdge = px + boxW - 6;

        float swProg = ArcaneUiUtils.easeOutCubic(ClientMagicState.getSwitchAnimProgress());
        int slideOffset = (int) ((1.0f - swProg) * 7.0f * ClientMagicState.getLastSwitchDir());

        if (!awakened) {
            gg.drawString(mc.font, "Гримуар", textX, y + 6, 0xFFE3C8FF, true);
            gg.drawString(mc.font, "Нужен Алтарь", textX, y + 17, 0xFF8AAEFF, false);
        } else {
            Spell active = data.getSelectedSpell();
            int schoolColor = isDeath ? 0xFFD8E6F8 : (isIllu ? 0xFFEA6BFF : (isLight ? 0xFF38D4FF : (isRunes ? 0xFF38F5B0 : (isTime ? 0xFFE8C872 : (isGolem ? 0xFFE89B4C : (isStars ? 0xFFFFDF73 : (isVoid ? 0xFFFF429A : (isGrav ? 0xFFD194FF : (isSlime ? 0xFF5CFF8A : (isCloud ? 0xFFD4EEFF : (isEarth ? 0xFFE3AA4E : (isIce ? 0xFF6CE6FF : (isAsh ? 0xFFF08A54 : 0xFFFF9636)))))))))))));

            // Верхняя строка: название активного заклинания + цена MP справа
            int mpBadgeW = 0;
            if (active != null) {
                int effCost = ArcaneEquipmentHelper.getEffectiveManaCost(player, active);
                boolean lowMp = !player.isCreative() && ClientMagicState.getMana() < effCost;
                String mpBadge = effCost + "M";
                mpBadgeW = mc.font.width(mpBadge) + 5;
                int bx = rightEdge - mpBadgeW;
                gg.fill(bx, y + 5, rightEdge, y + 14, lowMp ? 0xCC4A101A : 0xBB0B263B);
                gg.renderOutline(bx, y + 5, mpBadgeW, 9, lowMp ? 0xFFFF5E6E : 0xCC4AC8F0);
                gg.drawString(mc.font, mpBadge, bx + 3, y + 6, lowMp ? 0xFFFFB2B8 : 0xFFA8F2FF, false);
            }

            String rawSpell = active != null ? active.getDisplayName() : "Нет закл.";
            int maxTitleW = Math.max(24, (rightEdge - mpBadgeW - 3) - textX);
            String spellText = mc.font.plainSubstrByWidth(rawSpell, maxTitleW);
            if (spellText.length() < rawSpell.length() && spellText.length() > 1) {
                spellText = spellText.substring(0, spellText.length() - 1) + "…";
            }
            gg.drawString(mc.font, spellText, textX + slideOffset, y + 6, 0xFFFFFFFF, true);

            // Компактная шкала КД активного заклинания
            float cdFrac = ClientMagicState.getCooldownPercent(active, ArcaneEquipmentHelper.getEffectiveCooldownTicks(player, active));
            float readyFrac = 1.0f - cdFrac;
            int cdX = textX, cdY = y + 18, cdW = rightEdge - textX, cdH = 9;

            gg.fill(cdX, cdY, cdX + cdW, cdY + cdH, 0xFF0A0812);
            int baseCdBorder = isDeath ? 0xFF4C5970 : (isIllu ? 0xFF8238B8 : (isLight ? 0xFF2B62B8 : (isRunes ? 0xFF1F755B : (isTime ? 0xFF36787A : (isGolem ? 0xFF82562A : (isStars ? 0xFF3E63AD : (isVoid ? 0xFF8C194F : (isGrav ? 0xFF5B2D96 : (isSlime ? 0xFF1F6E3D : (isCloud ? 0xFF4F78A8 : (isEarth ? 0xFF7D5D2E : (isIce ? 0xFF285F82 : 0xFF6B4423))))))))))));
            int cdBorder = cdFail > 0.1f ? ArcaneUiUtils.lerpColor(baseCdBorder, 0xFFFFAA33, cdFail) : baseCdBorder;
            gg.renderOutline(cdX, cdY, cdW, cdH, cdBorder);

            int cdInnerW = cdW - 2;
            int cdFillW = Math.max(0, Math.min(cdInnerW, Math.round(cdInnerW * readyFrac)));
            if (cdFillW > 0) {
                int barTop, barBot;
                if (isDeath) {
                    barTop = cdFrac > 0.005f ? 0xFF56647D : 0xFFE6F0FF;
                    barBot = cdFrac > 0.005f ? 0xFF1F2533 : 0xFF7B90B0;
                } else if (isIllu) {
                    barTop = cdFrac > 0.005f ? 0xFFB04CE8 : 0xFFF29CFF;
                    barBot = cdFrac > 0.005f ? 0xFF471878 : 0xFF5AE8FF;
                } else if (isLight) {
                    barTop = cdFrac > 0.005f ? 0xFF3A72E8 : 0xFF7AF2FF;
                    barBot = cdFrac > 0.005f ? 0xFF182C7D : 0xFF3088FF;
                } else if (isRunes) {
                    barTop = cdFrac > 0.005f ? 0xFF20AD7E : 0xFF70FFD0;
                    barBot = cdFrac > 0.005f ? 0xFF0C523D : 0xFF1EC48C;
                } else if (isTime) {
                    barTop = cdFrac > 0.005f ? 0xFF2F8E94 : 0xFFFCE292;
                    barBot = cdFrac > 0.005f ? 0xFF18424D : 0xFFC29238;
                } else if (isGolem) {
                    barTop = cdFrac > 0.005f ? 0xFFC27A34 : 0xFFFFC870;
                    barBot = cdFrac > 0.005f ? 0xFF693B14 : 0xFFD17A28;
                } else if (isStars) {
                    barTop = cdFrac > 0.005f ? 0xFF4F8CE8 : 0xFFFFEB94;
                    barBot = cdFrac > 0.005f ? 0xFF1F428A : 0xFFD99F2B;
                } else if (isVoid) {
                    barTop = cdFrac > 0.005f ? 0xFFCC1F6C : 0xFFFF78B8;
                    barBot = cdFrac > 0.005f ? 0xFF4A082A : 0xFFB81260;
                } else if (isGrav) {
                    barTop = cdFrac > 0.005f ? 0xFF8C42E8 : 0xFFE5B8FF;
                    barBot = cdFrac > 0.005f ? 0xFF421480 : 0xFF9440FF;
                } else if (isSlime) {
                    barTop = cdFrac > 0.005f ? 0xFF24AD52 : 0xFF72FF96;
                    barBot = cdFrac > 0.005f ? 0xFF0E5C28 : 0xFF1FC455;
                } else if (isCloud) {
                    barTop = cdFrac > 0.005f ? 0xFF7CAEE6 : 0xFFEAF6FF;
                    barBot = cdFrac > 0.005f ? 0xFF3A5C94 : 0xFF8CC4FF;
                } else if (isEarth) {
                    barTop = cdFrac > 0.005f ? 0xFFB88339 : 0xFFFFDF78;
                    barBot = cdFrac > 0.005f ? 0xFF634218 : 0xFFC28228;
                } else if (isIce) {
                    barTop = cdFrac > 0.005f ? 0xFF3399D6 : 0xFF8EF4FF;
                    barBot = cdFrac > 0.005f ? 0xFF124678 : 0xFF26A6E8;
                } else {
                    barTop = cdFrac > 0.005f ? 0xFFFF6D1F : 0xFFFFD95E;
                    barBot = cdFrac > 0.005f ? 0xFFA82208 : 0xFFE87A14;
                }
                gg.fillGradient(cdX + 1, cdY + 1, cdX + 1 + cdFillW, cdY + cdH - 1, barTop, barBot);
                gg.fill(cdX + 1, cdY + 1, cdX + 1 + cdFillW, cdY + 3, 0x55FFFFFF);

                if (cdFrac <= 0.005f && cdFillW > 12) {
                    float sweep = (timeSec * 0.8f) % 1.0f;
                    int shineX = cdX + 1 + (int) ((cdFillW - 12) * sweep);
                    gg.fill(shineX, cdY + 1, Math.min(cdX + 1 + cdFillW, shineX + 12), cdY + cdH - 1, 0x66FFFFFF);
                }
            }

            String cdText;
            int cdTextCol;
            if (active == null) {
                cdText = "Алтарь";
                cdTextCol = 0xFFFF7A7A;
            } else if (cdFrac > 0.005f) {
                float remSec = ClientMagicState.getCooldownTicks(active) / 20.0f;
                cdText = String.format(Locale.ROOT, "%.1fс [R]", remSec);
                cdTextCol = 0xFFFFEED0;
            } else {
                cdText = "ГОТОВО [R]";
                cdTextCol = isVoid ? 0xFF1C0212 : (isGrav ? 0xFF1F0638 : (isSlime ? 0xFF042B12 : (isCloud ? 0xFF0C1E38 : (isIce ? 0xFF04263A : 0xFF3A1804))));
            }
            int tw = mc.font.width(cdText);
            gg.drawString(mc.font, cdText, cdX + (cdW - tw) / 2, cdY + 1, cdTextCol, cdFrac > 0.005f || active == null);

            // Мини-точка цвета школы в углу медальона
            gg.fill(medX + 1, medY + 1, medX + 4, medY + 4, schoolColor);
        }

        // ---------------------------------------------------------------------
        // C. ЖИДКАЯ ШКАЛА МАНЫ (компактная, во всю ширину)
        // ---------------------------------------------------------------------
        int mpX = px + 6;
        int mpY = y + 32;
        int mpW = boxW - 12;
        int mpH = 10;

        float maxMp = Math.max(1.0f, ClientMagicState.getMaxMana());
        float curMp = player.isCreative() ? maxMp : ClientMagicState.getDisplayedMana();
        float trailMp = player.isCreative() ? maxMp : ClientMagicState.getTrailingMana();
        float mpFrac = Math.max(0.0f, Math.min(1.0f, curMp / maxMp));
        float trailFrac = Math.max(mpFrac, Math.min(1.0f, trailMp / maxMp));

        gg.fill(mpX, mpY, mpX + mpW, mpY + mpH, 0xFF070C18);
        int mpBorder = manaFail > 0.05f ? ArcaneUiUtils.lerpColor(0xFF2B6F9E, 0xFFFF4D62, manaFail) : 0xFF2F7EB5;
        gg.renderOutline(mpX, mpY, mpW, mpH, mpBorder);

        int mpInner = mpW - 2;
        int trailW = Math.round(mpInner * trailFrac);
        int fillW = Math.round(mpInner * mpFrac);
        if (trailW > fillW) {
            gg.fill(mpX + 1 + fillW, mpY + 1, mpX + 1 + trailW, mpY + mpH - 1, 0xAA84D8FF);
        }
        if (fillW > 0) {
            int mpTop = manaFail > 0.1f ? ArcaneUiUtils.lerpColor(0xFF4BE2FF, 0xFFFF6678, manaFail * 0.7f) : 0xFF4BE2FF;
            int mpBot = manaFail > 0.1f ? ArcaneUiUtils.lerpColor(0xFF1452B8, 0xFFA81932, manaFail * 0.7f) : 0xFF1657C4;
            gg.fillGradient(mpX + 1, mpY + 1, mpX + 1 + fillW, mpY + mpH - 1, mpTop, mpBot);
            gg.fill(mpX + 1, mpY + 1, mpX + 1 + fillW, mpY + 3, 0x55FFFFFF);
            if (fillW > 14) {
                float wave = (timeSec * 0.55f) % 1.0f;
                int wx = mpX + 1 + (int) ((fillW - 14) * wave);
                gg.fill(wx, mpY + 1, Math.min(mpX + 1 + fillW, wx + 14), mpY + mpH - 1, 0x44C8F9FF);
            }
        }
        String mpText = player.isCreative() ? "✦ MP: ∞" : ("✦ MP " + Math.round(curMp) + "/" + Math.round(maxMp));
        gg.drawCenteredString(mc.font, mpText, mpX + mpW / 2, mpY + 1, 0xFFFFFFFF);

        // ---------------------------------------------------------------------
        // D. КОМПАКТНАЯ СТРОКА ПРОГРЕССА МАГА
        // ---------------------------------------------------------------------
        int footerY = y + 45;
        String wizLabel = "Ур." + wData.level() + " " + wData.getRankTitle();
        gg.drawString(mc.font, wizLabel, px + 6, footerY, wData.getRankColorHex(), false);

        int xpBarX = px + 6 + mc.font.width(wizLabel) + 5;
        int xpBarW = rightEdge - xpBarX;
        if (xpBarW > 14) {
            int xpBarY = footerY + 2;
            gg.fill(xpBarX, xpBarY, xpBarX + xpBarW, xpBarY + 5, 0xFF0B0814);
            gg.renderOutline(xpBarX, xpBarY, xpBarW, 5, 0x887C68A8);
            int xpFill = Math.round((xpBarW - 2) * wData.getLevelProgress());
            if (xpFill > 0) {
                gg.fillGradient(xpBarX + 1, xpBarY + 1, xpBarX + 1 + xpFill, xpBarY + 4, 0xFF84EBFF, 0xFFB870FF);
            }
        }
    }

    private static void renderSpellDock(GuiGraphics gg, Minecraft mc, Player player, List<Spell> unlocked,
                                        Spell active, int x, int y, int totalW, boolean isIce, boolean isSlime, boolean isGrav, boolean isCloud, boolean isEarth, boolean isVoid, boolean isStars, boolean isRunes, boolean isTime, boolean isGolem, boolean isLight, boolean isIllu, boolean isDeath,
                                        int borderMain, int cornerCol, float timeSec) {
        int count = unlocked.size();
        int slotW = 19;
        int slotH = 17;
        int gap = 2;
        int dockW = count * slotW + (count - 1) * gap;
        int startX = x + totalW - dockW;
        boolean creative = player.isCreative();

        for (int i = 0; i < count; i++) {
            Spell s = unlocked.get(i);
            boolean isSel = (s == active);
            float cdFrac = ClientMagicState.getCooldownPercent(s, ArcaneEquipmentHelper.getEffectiveCooldownTicks(player, s));
            boolean onCd = cdFrac > 0.005f;
            boolean lowMp = !creative && ClientMagicState.getMana() < ArcaneEquipmentHelper.getEffectiveManaCost(player, s);

            int sx = startX + i * (slotW + gap);
            int sy = y + (isSel ? -2 : 0);

            if (isSel) {
                int ga = (int) (75 + 45 * Math.sin(timeSec * 5.0f));
                gg.fill(sx - 1, sy - 1, sx + slotW + 1, sy + slotH + 1, (ga << 24) | (cornerCol & 0xFFFFFF));
            }

            int bgTop = isSel
                    ? (isDeath ? 0xEE222A3B : (isIllu ? 0xEE45186E : (isLight ? 0xEE143878 : (isRunes ? 0xEE104D3D : (isTime ? 0xEE3D2E14 : (isGolem ? 0xEE4D2E14 : (isStars ? 0xEE18326B : (isVoid ? 0xEE4A082C : (isGrav ? 0xEE3C186E : (isSlime ? 0xEE124A26 : (isCloud ? 0xEE2B4873 : (isEarth ? 0xEE473419 : (isIce ? 0xEE183F5C : 0xEE4A2412)))))))))))))
                    : 0xCC110B1A;
            gg.fillGradient(sx, sy, sx + slotW, sy + slotH, bgTop, 0xDD0A0712);

            if (onCd) {
                int cdH = Math.max(1, Math.round((slotH - 2) * cdFrac));
                gg.fill(sx + 1, sy + slotH - 1 - cdH, sx + slotW - 1, sy + slotH - 1, 0xBB3B0D16);
            }

            int frameCol = isSel ? cornerCol : (onCd ? 0xFF704545 : (lowMp ? 0xFF3A5C88 : borderMain));
            gg.renderOutline(sx, sy, slotW, slotH, frameCol);

            if (onCd) {
                float sec = ClientMagicState.getCooldownTicks(s) / 20.0f;
                String tStr = sec >= 10.0f ? String.valueOf((int) Math.ceil(sec)) : String.format(Locale.ROOT, "%.0f", Math.ceil(sec));
                gg.drawCenteredString(mc.font, tStr, sx + slotW / 2, sy + 5, 0xFFFFB266);
            } else {
                String num = String.valueOf(i + 1);
                int col = isSel ? 0xFFFFFFFF : (lowMp ? 0xFF6B8FB8 : (isDeath ? 0xFFD0DFF2 : (isIllu ? 0xFFF09CFF : (isLight ? 0xFF6CEAFF : (isRunes ? 0xFF6BFFCE : (isTime ? 0xFFFCE498 : (isGolem ? 0xFFFFC478 : (isStars ? 0xFFFFE47A : (isVoid ? 0xFFFF66B0 : (isGrav ? 0xFFD9A6FF : (isSlime ? 0xFF7BFF98 : (isCloud ? 0xFFE3F4FF : (isEarth ? 0xFFF2C46D : (isIce ? 0xFF7CE8FF : 0xFFFFC966))))))))))))));
                gg.drawCenteredString(mc.font, num, sx + slotW / 2, sy + 5, col);
            }
        }
    }
}
