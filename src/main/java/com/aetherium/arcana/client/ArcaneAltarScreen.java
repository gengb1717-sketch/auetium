package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardData;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.network.AltarActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ArcaneAltarScreen extends AbstractContainerScreen<ArcaneAltarMenu> {

    private Button rollButton;
    private Button infuseButton;
    private final List<Button> spellButtons = new ArrayList<>();
    private final List<Spell> displayedSpells = new ArrayList<>();
    private MagicSchool lastBuiltSchool = MagicSchool.NONE;

    public ArcaneAltarScreen(ArcaneAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 312;
        this.imageHeight = 236;
        this.inventoryLabelX = 76;
        this.inventoryLabelY = 143;
    }

    @Override
    protected void init() {
        super.init();
        rebuildActionButtons(getCurrentSchool());
    }

    private MagicSchool getCurrentSchool() {
        ItemStack grimoire = menu.blockEntity.getGrimoire();
        if (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem) {
            return GrimoireItem.getData(grimoire).getSchool();
        }
        return MagicSchool.NONE;
    }

    private void rebuildActionButtons(MagicSchool school) {
        clearWidgets();
        spellButtons.clear();
        displayedSpells.clear();
        lastBuiltSchool = school;

        int x = this.leftPos;
        int y = this.topPos;

        // Кнопка 1: Пробудить школу (взвешенная крутка)
        rollButton = addRenderableWidget(Button.builder(
                        Component.literal("✦ Крутка школы (1 раз)"),
                        btn -> PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_ROLL_SCHOOL, "")))
                .bounds(x + 68, y + 48, 228, 20)
                .build());

        // Кнопка 2: Поглотить опыт + катализатор -> Очки магии
        infuseButton = addRenderableWidget(Button.builder(
                        Component.literal("⚡ Получить очки"),
                        btn -> PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_INFUSE_POINTS, "")))
                .bounds(x + 178, y + 27, 124, 18)
                .build());

        // Сетка 2x4 для всех 8 заклинаний текущей школы Гримуара
        List<Spell> schoolSpells = school != MagicSchool.NONE ? Spell.bySchool(school) : List.of();
        int colW = 116;
        int gapX = 6;
        int rowH = 20;
        int gridX = x + 64;
        int gridY = y + 54;

        for (int i = 0; i < schoolSpells.size(); i++) {
            Spell spell = schoolSpells.get(i);
            displayedSpells.add(spell);
            int col = i % 2;
            int row = i / 2;
            int bx = gridX + col * (colW + gapX);
            int by = gridY + row * rowH;

            Button sBtn = addRenderableWidget(Button.builder(
                            Component.literal(spell.getDisplayName()),
                            btn -> PacketDistributor.sendToServer(
                                    new AltarActionPayload(menu.blockEntity.getBlockPos(),
                                            AltarActionPayload.ACTION_UNLOCK_SPELL, spell.getId())))
                    .bounds(bx, by, colW, 18)
                    .build());
            spellButtons.add(sBtn);
        }

        updateButtonStates();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        MagicSchool cur = getCurrentSchool();
        if (cur != lastBuiltSchool) {
            rebuildActionButtons(cur);
        } else {
            updateButtonStates();
        }
    }

    private void updateButtonStates() {
        ItemStack grimoire = menu.blockEntity.getGrimoire();
        ItemStack catalyst = menu.blockEntity.getCatalyst();
        boolean hasGrimoire = !grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem;
        GrimoireData data = hasGrimoire ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;
        boolean awakened = hasGrimoire && data.isAwakened();

        WizardData wData = ClientWizardState.get();
        boolean isCreative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();

        rollButton.visible = !awakened;
        rollButton.active = hasGrimoire && !awakened;

        infuseButton.visible = awakened;
        boolean hasCatalyst = !catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst);
        if (hasCatalyst) {
            int xp = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst);
            int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
            infuseButton.setMessage(Component.literal("⚡ +" + pts + " очк. (" + xp + " XP)"));
            boolean enoughXp = minecraft != null && minecraft.player != null
                    && (isCreative || minecraft.player.experienceLevel >= xp);
            infuseButton.active = awakened && enoughXp;
        } else {
            infuseButton.setMessage(Component.literal("Нужен ресурс"));
            infuseButton.active = false;
        }

        for (int i = 0; i < spellButtons.size(); i++) {
            Button btn = spellButtons.get(i);
            Spell spell = displayedSpells.get(i);
            boolean show = awakened && spell.getSchool() == data.getSchool();
            btn.visible = show;
            if (show) {
                String shortName = spell.getDisplayName();
                if (shortName.length() > 12) {
                    shortName = shortName.substring(0, 11) + "…";
                }
                if (data.hasSpell(spell)) {
                    btn.setMessage(Component.literal("✔ " + shortName));
                    btn.active = false;
                } else if (!isCreative && wData.level() < spell.getRequiredWizardLevel()) {
                    btn.setMessage(Component.literal("🔒 Ур." + spell.getRequiredWizardLevel() + " " + shortName));
                    btn.active = false;
                } else {
                    btn.setMessage(Component.literal("✦ " + shortName + " [" + spell.getCost() + "]"));
                    btn.active = data.points() >= spell.getCost();
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        MagicSchool school = getCurrentSchool();
        boolean isIce = school == MagicSchool.ICE;

        int outerBorder = isIce ? 0xFF66D9FF : 0xFFE2A83B;
        int innerBorder = isIce ? 0xFF285880 : 0xFF5A387D;
        int headerTop = isIce ? 0xFF102840 : 0xFF2B1842;
        int headerBot = isIce ? 0xFF0A192B : 0xFF1A0F2B;

        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF2120D1F, 0xF2090610);
        gg.renderOutline(x, y, imageWidth, imageHeight, outerBorder);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, innerBorder);

        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 22, headerTop, headerBot);
        gg.fill(x + 4, y + 22, x + imageWidth - 4, y + 23, isIce ? 0xAA5CE1FF : 0xAAEE9A2C);

        // Левая колонка слотов
        gg.fill(x + 8, y + 26, x + 56, y + 136, 0x88120B1C);
        gg.renderOutline(x + 8, y + 26, 48, 110, innerBorder);

        drawSlotFrame(gg, x + 23, y + 41, outerBorder);
        drawSlotFrame(gg, x + 23, y + 89, 0xFF9C59D1);

        // Полоска опыта Волшебника под заголовком слева
        WizardData wData = ClientWizardState.get();
        int wx = x + 64;
        int wy = y + 46;
        int ww = 108;
        if (school != MagicSchool.NONE) {
            gg.fill(wx, wy, wx + ww, wy + 4, 0xFF0A0612);
            int fill = Math.round((ww - 2) * wData.getLevelProgress());
            if (fill > 0) {
                gg.fillGradient(wx + 1, wy + 1, wx + 1 + fill, wy + 3, 0xFF7CE8FF, 0xFF9A6BFF);
            }
        }

        gg.fill(x + 12, y + 140, x + imageWidth - 12, y + 141, isIce ? 0x555CE1FF : 0x55D99B38);

        int invX = x + 75;
        int invY = y + 153;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(gg, invX + col * 18, invY + row * 18, 0xFF4A3D5C);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(gg, invX + col * 18, invY + 58, 0xFF6B5487);
        }
    }

    private void drawSlotFrame(GuiGraphics gg, int sx, int sy, int borderColor) {
        gg.fill(sx, sy, sx + 18, sy + 18, 0xFF0A0710);
        gg.renderOutline(sx, sy, 18, 18, borderColor);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        WizardData wData = ClientWizardState.get();
        gg.drawCenteredString(this.font, Component.literal("✦ АЛТАРЬ АРКАНЫ ✦"), imageWidth / 2, 9, 0xFFE07D);

        // Индикатор ранга и уровня Волшебника в правом углу заголовка
        String wizBadge = "Маг Ур." + wData.level();
        gg.drawString(this.font, wizBadge, imageWidth - this.font.width(wizBadge) - 10, 9, wData.getRankColorHex(), true);

        gg.drawCenteredString(this.font, Component.literal("Том"), 32, 31, 0xF0B243);
        gg.drawCenteredString(this.font, Component.literal("Ресурс"), 32, 79, 0xC690F5);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        if (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem) {
            GrimoireData data = GrimoireItem.getData(grimoire);
            if (data.isAwakened()) {
                MagicSchool school = data.getSchool();
                gg.drawString(this.font, school.getDisplayName(), 64, 26, school.getColorHex(), true);
                gg.drawString(this.font, "Очки: " + data.points() + " • " + wData.getRankTitle(), 64, 36, 0x66EEFF, false);
            } else {
                gg.drawString(this.font, "Шансы выпадения школ:", 68, 74, 0xFFE294, true);
                int rowY = 87;
                for (MagicSchool s : MagicSchool.getRollableSchools()) {
                    String line = String.format(Locale.ROOT, "• %s (%s) — %.0f%%",
                            s.getDisplayName(), s.getRarity().getLabel(), s.getDropChancePercent());
                    gg.drawString(this.font, line, 68, rowY, s.getColorHex(), false);
                    rowY += 12;
                }
            }
        } else {
            gg.drawString(this.font, "Положите Гримуар в слот «Том»", 68, 76, 0xB8ABC9, false);
            int pct = Math.round((wData.getDamageMultiplier() - 1.0f) * 100.0f);
            gg.drawString(this.font, "Ваш ранг: " + wData.getRankTitle() + " (Ур." + wData.level() + ", сила +" + pct + "%)",
                    68, 92, wData.getRankColorHex(), false);
            gg.drawString(this.font, "Кастуйте магию, чтобы повышать уровень!", 68, 106, 0x86789E, false);
        }

        gg.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xA89DB8, false);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        renderTooltip(gg, mouseX, mouseY);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        GrimoireData data = (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem)
                ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;
        WizardData wData = ClientWizardState.get();

        // Тултип при наведении на кнопку крутки
        if (rollButton != null && rollButton.visible && rollButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("✦ Пробуждение Гримуара").withStyle(ChatFormatting.GOLD));
            lines.add(Component.literal("Каждая школа имеет свой шанс выпадения:").withStyle(ChatFormatting.GRAY));
            for (MagicSchool s : MagicSchool.getRollableSchools()) {
                String pct = String.format(Locale.ROOT, "%.0f%%", s.getDropChancePercent());
                lines.add(Component.literal(" • " + s.getDisplayName() + " [" + s.getRarity().getLabel() + "] — " + pct)
                        .withStyle(s == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.YELLOW));
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Тултип заклинаний (включая требование уровня Волшебника)
        for (int i = 0; i < spellButtons.size(); i++) {
            Button btn = spellButtons.get(i);
            if (btn.visible && btn.isHoveredOrFocused()) {
                Spell spell = displayedSpells.get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("✦ " + spell.getDisplayName())
                        .withStyle(spell.getSchool() == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.GOLD));
                lines.add(Component.literal(spell.getDescription()).withStyle(ChatFormatting.GRAY));
                String cdSec = String.format(Locale.ROOT, "%.1f", spell.getCooldownTicks() / 20.0f);
                lines.add(Component.literal("Перезарядка: " + cdSec + " сек. • Опыт мага: +" + spell.getCastWizardXp())
                        .withStyle(ChatFormatting.YELLOW));

                if (data.hasSpell(spell)) {
                    lines.add(Component.literal("✔ Уже изучено").withStyle(ChatFormatting.GREEN));
                } else {
                    boolean levelOk = wData.level() >= spell.getRequiredWizardLevel();
                    lines.add(Component.literal("Требуемый уровень мага: Ур. " + spell.getRequiredWizardLevel()
                                    + " (у вас Ур. " + wData.level() + ")")
                            .withStyle(levelOk ? ChatFormatting.GREEN : ChatFormatting.RED));
                    boolean canAfford = data.points() >= spell.getCost();
                    lines.add(Component.literal("Стоимость: " + spell.getCost() + " очк. магии")
                            .withStyle(canAfford ? ChatFormatting.AQUA : ChatFormatting.RED));
                }
                gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
                break;
            }
        }
    }
}
