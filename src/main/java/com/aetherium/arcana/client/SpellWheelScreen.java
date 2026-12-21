package com.aetherium.arcana.client;

import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.network.SelectSpellPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Анимированное Радиальное Колесо Заклинаний (клавиша [R]).
 * Поддерживает оба режима:
 * - Зажать [R] -> навести мышкой -> отпустить [R] (мгновенный выбор)
 * - Нажать [R] -> кликнуть ЛКМ по сектору
 * Работает прямо в бою (игра не ставится на паузу) и даже когда заклинания на перезарядке!
 */
public class SpellWheelScreen extends Screen {

    private final ItemStack grimoireStack;
    private final MagicSchool school;
    private final List<Spell> spells = new ArrayList<>();
    private final String initialSelectedId;
    private final long openTimeMs;
    private int hoveredIndex = -1;
    private final float[] sectorHoverAnim;

    public SpellWheelScreen(ItemStack grimoireStack) {
        super(Component.literal("Колесо Заклинаний"));
        this.grimoireStack = grimoireStack;
        GrimoireData data = GrimoireItem.getData(grimoireStack);
        this.school = data.getSchool();
        this.initialSelectedId = data.selectedSpellId();
        for (String id : data.unlockedSpells()) {
            Spell s = Spell.byId(id);
            if (s != null) spells.add(s);
        }
        this.sectorHoverAnim = new float[Math.max(1, spells.size())];
        this.openTimeMs = System.currentTimeMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        // Не размываем экран — рисуем лёгкую атмосферную виньетку поверх живого мира!
        float openT = ArcaneUiUtils.easeOutCubic((System.currentTimeMillis() - openTimeMs) / 160.0f);
        int bgAlpha = (int) (openT * 115.0f);
        gg.fill(0, 0, this.width, this.height, (bgAlpha << 24) | 0x06040C);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        renderBackground(gg, mouseX, mouseY, partialTick);

        if (spells.isEmpty()) {
            onClose();
            return;
        }

        long now = System.currentTimeMillis();
        float timeSec = (now % 60000L) / 1000.0f;
        float openRaw = Math.min(1.0f, (now - openTimeMs) / 170.0f);
        float scale = 0.35f + 0.65f * ArcaneUiUtils.easeOutBack(openRaw);
        float alpha = ArcaneUiUtils.easeOutCubic(openRaw);

        float cx = this.width / 2.0f;
        float cy = this.height / 2.0f;
        float rInner = 46.0f * scale;
        float rOuter = 114.0f * scale;

        // Определяем наведённый сектор по полярному углу мыши
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dist = Math.hypot(dx, dy);
        int count = spells.size();

        if (dist >= rInner * 0.72f && dist <= rOuter * 1.45f) {
            double angle = Math.atan2(dy, dx) + Math.PI * 0.5; // 0 = строго вверх (12 часов)
            if (angle < 0) angle += Math.PI * 2.0;
            double sectorArc = (Math.PI * 2.0) / count;
            angle = (angle + sectorArc * 0.5) % (Math.PI * 2.0);
            hoveredIndex = Math.min(count - 1, (int) (angle / sectorArc));
        } else {
            hoveredIndex = -1;
        }

        // Обновляем плавную анимацию выдвижения каждого сектора
        for (int i = 0; i < count; i++) {
            float target = (i == hoveredIndex) ? 1.0f : 0.0f;
            sectorHoverAnim[i] += (target - sectorHoverAnim[i]) * 0.25f;
        }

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
        int accentRgb = isDeath ? 0xC8D8EC : (isIllu ? 0xEA6BFF : (isLight ? 0x38D4FF : (isRunes ? 0x38F5B0 : (isTime ? 0xE8C872 : (isGolem ? 0xE89B4C : (isStars ? 0xFFD866 : (isVoid ? 0xFF2E88 : (isGrav ? 0xB466FF : (isSlime ? 0x39E66B : (isCloud ? 0xBCE4FF : (isEarth ? 0xD49A42 : (isIce ? 0x5CE1FF : (isAsh ? 0xE07A48 : 0xFFA234)))))))))))));
        int hotRgb = isDeath ? 0xF0F6FF : (isIllu ? 0x7CF7FF : (isLight ? 0xD4B8FF : (isRunes ? 0xFFE066 : (isTime ? 0x5CE6DC : (isGolem ? 0x4CE8FF : (isStars ? 0x70CCFF : (isVoid ? 0x54F5FF : (isGrav ? 0xFFE6B0 : (isSlime ? 0xB8FFC9 : (isCloud ? 0xFFF2AD : (isEarth ? 0xFFE28A : (isIce ? 0xC8F8FF : (isAsh ? 0xFFC8A6 : 0xFFE27D)))))))))))));

        // 1. Вращающиеся внешние арканные рунические кольца
        int ringAlpha = (int) (alpha * 165.0f);
        ArcaneUiUtils.drawDashedArcRing(gg, cx, cy, rOuter + 6.0f, rOuter + 9.0f, 24,
                timeSec * 0.45f, (ringAlpha << 24) | accentRgb);
        ArcaneUiUtils.drawDashedArcRing(gg, cx, cy, rOuter + 12.0f, rOuter + 13.5f, 16,
                -timeSec * 0.75f, ((ringAlpha / 2) << 24) | hotRgb);

        // 2. Сектора заклинаний
        float sectorSpan = (float) (Math.PI * 2.0 / count);
        float gap = count > 1 ? 0.045f : 0.0f;
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();

        for (int i = 0; i < count; i++) {
            Spell spell = spells.get(i);
            float hAnim = sectorHoverAnim[i];
            boolean isCurrent = spell.getId().equals(initialSelectedId);
            int effCd = ArcaneEquipmentHelper.getEffectiveCooldownTicks(minecraft != null ? minecraft.player : null, spell);
            int effMp = ArcaneEquipmentHelper.getEffectiveManaCost(minecraft != null ? minecraft.player : null, spell);
            float cdFrac = ClientMagicState.getCooldownPercent(spell, effCd);
            boolean onCd = cdFrac > 0.005f;
            boolean lowMana = !creative && ClientMagicState.getMana() < effMp;

            float midAng = (float) (-Math.PI * 0.5 + i * sectorSpan);
            float a0 = midAng - sectorSpan * 0.5f + gap;
            float a1 = midAng + sectorSpan * 0.5f - gap;

            float sIn = rInner + hAnim * 4.0f;
            float sOut = rOuter + hAnim * 12.0f;

            int baseIn = isDeath ? 0xDD090B10 : (isIllu ? 0xDD1A082E : (isLight ? 0xDD071430 : (isRunes ? 0xDD061C17 : (isTime ? 0xDD1A140B : (isGolem ? 0xDD1F130A : (isStars ? 0xDD09132E : (isVoid ? 0xDD08020A : (isGrav ? 0xCC140829 : (isSlime ? 0xCC082112 : (isCloud ? 0xCC14223B : (isEarth ? 0xCC1F180E : (isIce ? 0xCC0A1B2E : (isAsh ? 0xCC1A1617 : 0xCC1E101E)))))))))))));
            int baseOut = isDeath ? 0xDD181E2B : (isIllu ? 0xDD38125E : (isLight ? 0xDD112A63 : (isRunes ? 0xDD0D3329 : (isTime ? 0xDD2E2514 : (isGolem ? 0xDD382211 : (isStars ? 0xDD132859 : (isVoid ? 0xDD1F0418 : (isGrav ? 0xCC27104A : (isSlime ? 0xCC0F361E : (isCloud ? 0xCC243B61 : (isEarth ? 0xCC362816 : (isIce ? 0xCC102B47 : (isAsh ? 0xCC2E2220 : 0xCC2E1712)))))))))))));
            if (isCurrent) {
                baseOut = isDeath ? 0xEE2B354A : (isIllu ? 0xEE6320A1 : (isLight ? 0xEE1E4B9E : (isRunes ? 0xEE165947 : (isTime ? 0xEE4A3B1C : (isGolem ? 0xEE59361A : (isStars ? 0xEE21428C : (isVoid ? 0xEE4A0830 : (isGrav ? 0xDD441B7A : (isSlime ? 0xDD1A5C30 : (isCloud ? 0xDD375D94 : (isEarth ? 0xDD59401E : (isIce ? 0xDD1A4A73 : (isAsh ? 0xDD523326 : 0xDD4D2712)))))))))))));
            }

            int fillIn = ArcaneUiUtils.lerpColor(baseIn, (0xDD000000 | accentRgb), hAnim * 0.35f);
            int fillOut = ArcaneUiUtils.lerpColor(baseOut, (0xEE000000 | accentRgb), hAnim * 0.55f);

            int segs = Math.max(8, 48 / count);
            ArcaneUiUtils.drawRadialSector(gg, cx, cy, sIn, sOut, a0, a1, segs, fillIn, fillOut);

            // Живая радиальная шкала перезарядки поверх сектора (если в КД)
            if (onCd) {
                float cdOut = sIn + (sOut - sIn) * cdFrac;
                ArcaneUiUtils.drawRadialSector(gg, cx, cy, sIn, cdOut, a0, a1, segs, 0xAA26080E, 0x88521218);
            }

            // Светящаяся внешняя кайма сектора
            int rimCol = hAnim > 0.1f
                    ? ArcaneUiUtils.lerpColor((0xFF000000 | accentRgb), 0xFFFFFFFF, hAnim * 0.65f)
                    : (isCurrent ? (0xFF000000 | hotRgb) : (0x99000000 | accentRgb));
            ArcaneUiUtils.drawRadialSector(gg, cx, cy, sOut - 2.5f, sOut, a0, a1, segs, rimCol, rimCol);

            // Текст названия, маны и КД внутри каждого сектора
            float textRad = (sIn + sOut) * 0.50f;
            int tx = (int) (cx + Math.cos(midAng) * textRad);
            int ty = (int) (cy + Math.sin(midAng) * textRad);

            String label = spell.getDisplayName();
            if (label.length() > 13) label = label.substring(0, 12) + "…";
            int labelCol = hAnim > 0.4f ? 0xFFFFFFFF : (onCd ? 0xFFCCB8B8 : (lowMana ? 0xFF8AB8E8 : 0xFFEDE6FA));
            gg.drawCenteredString(this.font, label, tx, ty - 9, labelCol);

            // Вторая строка: статус КД или стоимость маны
            if (onCd) {
                float remSec = ClientMagicState.getCooldownTicks(spell) / 20.0f;
                String cdStr = String.format(Locale.ROOT, "⏳ %.1fс", remSec);
                gg.drawCenteredString(this.font, cdStr, tx, ty + 2, 0xFFFFB266);
            } else {
                String mpStr = "✦ " + effMp + " MP";
                gg.drawCenteredString(this.font, mpStr, tx, ty + 2, lowMana ? 0xFFFF6E7A : 0xFF7BE8FF);
            }
        }

        // 3. Центральный хрустально-обсидиановый медальон
        ArcaneUiUtils.drawFilledCircle(gg, cx, cy, rInner - 2.0f, 36, 0xEE181026, 0xEE0B0712);
        ArcaneUiUtils.drawRadialSector(gg, cx, cy, rInner - 3.5f, rInner - 1.5f, 0, (float) (Math.PI * 2.0),
                36, (0xFF000000 | accentRgb), (0xFF000000 | hotRgb));

        Spell focusSpell = (hoveredIndex >= 0 && hoveredIndex < count)
                ? spells.get(hoveredIndex)
                : GrimoireItem.getData(grimoireStack).getSelectedSpell();

        // Иконка Гримуара в центре
        gg.renderItem(grimoireStack, (int) cx - 8, (int) cy - 16);

        if (focusSpell != null) {
            String shortCenter = focusSpell.getDisplayName();
            if (shortCenter.length() > 14) shortCenter = shortCenter.substring(0, 13) + "…";
            gg.drawCenteredString(this.font, shortCenter, (int) cx, (int) cy + 3, 0xFFFFFFFF);
            int focusMp = ArcaneEquipmentHelper.getEffectiveManaCost(minecraft != null ? minecraft.player : null, focusSpell);
            int focusCd = ArcaneEquipmentHelper.getEffectiveCooldownTicks(minecraft != null ? minecraft.player : null, focusSpell);
            String manaLine = focusMp + " MP • "
                    + String.format(Locale.ROOT, "%.1fс", focusCd / 20.0f);
            gg.drawCenteredString(this.font, manaLine, (int) cx, (int) cy + 14, 0xFF8BE8FF);
        }

        // 4. Нижняя информационная плашка с полным описанием наведённого заклинания
        if (focusSpell != null && openRaw > 0.35f) {
            int infoW = 300;
            int infoH = 38;
            int ix = (this.width - infoW) / 2;
            int iy = (int) (cy + rOuter + 24);
            if (iy + infoH > this.height - 6) iy = this.height - infoH - 6;

            gg.fillGradient(ix, iy, ix + infoW, iy + infoH, 0xDD140D22, 0xDD0A0612);
            gg.renderOutline(ix, iy, infoW, infoH, (0xCC000000 | accentRgb));
            ArcaneUiUtils.drawOrnateCorners(gg, ix, iy, infoW, infoH, (0xFF000000 | hotRgb), 6);

            gg.drawCenteredString(this.font, "✦ " + focusSpell.getDisplayName() + " [Тир " + focusSpell.getTierRoman() + "]",
                    this.width / 2, iy + 5, 0xFF000000 | hotRgb);
            String desc = this.font.plainSubstrByWidth(focusSpell.getDescription(), infoW - 18);
            gg.drawCenteredString(this.font, desc, this.width / 2, iy + 18, 0xFFD4CCE6);
        }

        // Подсказка сверху
        gg.drawCenteredString(this.font, "Наведите на сектор и отпустите [R] или нажмите ЛКМ",
                this.width / 2, (int) (cy - rOuter - 26), 0xBBD8D0EB);
    }

    private void confirmSelectionAndClose() {
        if (hoveredIndex >= 0 && hoveredIndex < spells.size()) {
            Spell chosen = spells.get(hoveredIndex);
            ClientMagicState.triggerSwitchAnim(1);
            PacketDistributor.sendToServer(new SelectSpellPayload(chosen.getId(), 0));
            if (minecraft != null && minecraft.player != null) {
                minecraft.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, 1.45f);
            }
        }
        onClose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            confirmSelectionAndClose();
            return true;
        }
        if (button == 1) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        // Режим «зажал R -> выбрал -> отпустил R»
        if (ModKeybinds.SPELL_WHEEL.matches(keyCode, scanCode)) {
            if (System.currentTimeMillis() - openTimeMs > 170L) {
                confirmSelectionAndClose();
                return true;
            }
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Если нажали R повторно в режиме клика — закрываем
        if (ModKeybinds.SPELL_WHEEL.matches(keyCode, scanCode) && System.currentTimeMillis() - openTimeMs > 170L) {
            confirmSelectionAndClose();
            return true;
        }
        // Цифры 1..8 мгновенно выбирают заклинание из колеса!
        if (keyCode >= 49 && keyCode <= 56) {
            int idx = keyCode - 49;
            if (idx < spells.size()) {
                hoveredIndex = idx;
                confirmSelectionAndClose();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
