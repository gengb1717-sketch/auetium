package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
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
        rebuildActionButtons();
    }

    private void rebuildActionButtons() {
        clearWidgets();
        spellButtons.clear();
        displayedSpells.clear();

        int x = this.leftPos;
        int y = this.topPos;

        // Кнопка 1: Пробудить школу (1 рандомная крутка)
        rollButton = addRenderableWidget(Button.builder(
                        Component.literal("✦ Крутка школы (1 раз)"),
                        btn -> PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_ROLL_SCHOOL, "")))
                .bounds(x + 68, y + 48, 228, 22)
                .build());

        // Кнопка 2: Поглотить опыт + катализатор -> Очки магии
        infuseButton = addRenderableWidget(Button.builder(
                        Component.literal("⚡ Получить очки"),
                        btn -> PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_INFUSE_POINTS, "")))
                .bounds(x + 150, y + 27, 150, 18)
                .build());

        // Сетка 2 колонки x 4 ряда для всех 8 заклинаний Школы Огня
        List<Spell> fireSpells = Spell.bySchool(MagicSchool.FIRE);
        int colW = 116;
        int gapX = 6;
        int rowH = 20;
        int gridX = x + 64;
        int gridY = y + 54;

        for (int i = 0; i < fireSpells.size(); i++) {
            Spell spell = fireSpells.get(i);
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
        updateButtonStates();
    }

    private void updateButtonStates() {
        ItemStack grimoire = menu.blockEntity.getGrimoire();
        ItemStack catalyst = menu.blockEntity.getCatalyst();
        boolean hasGrimoire = !grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem;
        GrimoireData data = hasGrimoire ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;
        boolean awakened = hasGrimoire && data.isAwakened();

        rollButton.visible = !awakened;
        rollButton.active = hasGrimoire && !awakened;

        infuseButton.visible = awakened;
        boolean hasCatalyst = !catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst);
        if (hasCatalyst) {
            int xp = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst);
            int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
            infuseButton.setMessage(Component.literal("⚡ +" + pts + " очк. (" + xp + " ур. XP)"));
            boolean enoughXp = minecraft != null && minecraft.player != null
                    && (minecraft.player.isCreative() || minecraft.player.experienceLevel >= xp);
            infuseButton.active = awakened && enoughXp;
        } else {
            infuseButton.setMessage(Component.literal("Нужен катализатор"));
            infuseButton.active = false;
        }

        for (int i = 0; i < spellButtons.size(); i++) {
            Button btn = spellButtons.get(i);
            Spell spell = displayedSpells.get(i);
            boolean show = awakened && spell.getSchool() == data.getSchool();
            btn.visible = show;
            if (show) {
                String shortName = spell.getDisplayName();
                if (shortName.length() > 14) {
                    shortName = shortName.substring(0, 13) + "…";
                }
                if (data.hasSpell(spell)) {
                    btn.setMessage(Component.literal("✔ " + shortName));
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

        // Градиентная тёмно-обсидиановая панель с золотым обрамлением
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF2150D22, 0xF20B0712);
        gg.renderOutline(x, y, imageWidth, imageHeight, 0xFFE2A83B);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, 0xFF5A387D);

        // Заголовочная полоса
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 22, 0xFF2B1842, 0xFF1A0F2B);
        gg.fill(x + 4, y + 22, x + imageWidth - 4, y + 23, 0xAAEE9A2C);

        // Разделительная панель слева (слоты Гримуара и Катализатора)
        gg.fill(x + 8, y + 26, x + 56, y + 136, 0x88140C20);
        gg.renderOutline(x + 8, y + 26, 48, 110, 0xFF473063);

        drawSlotFrame(gg, x + 23, y + 41, 0xFFE8A435);
        drawSlotFrame(gg, x + 23, y + 89, 0xFF9C59D1);

        // Разделитель над инвентарём
        gg.fill(x + 12, y + 140, x + imageWidth - 12, y + 141, 0x55D99B38);

        // Сетка инвентаря игрока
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
        gg.drawCenteredString(this.font, Component.literal("✦ АЛТАРЬ АРКАНЫ ✦"), imageWidth / 2, 9, 0xFFE07D);

        gg.drawCenteredString(this.font, Component.literal("Том"), 32, 31, 0xF0B243);
        gg.drawCenteredString(this.font, Component.literal("Ресурс"), 32, 79, 0xC690F5);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        if (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem) {
            GrimoireData data = GrimoireItem.getData(grimoire);
            if (data.isAwakened()) {
                MagicSchool school = data.getSchool();
                gg.drawString(this.font, school.getDisplayName(), 65, 27, school.getColorHex(), true);
                gg.drawString(this.font, "Очки: " + data.points(), 65, 39, 0x66EEFF, true);
            } else {
                gg.drawString(this.font, "Гримуар готов к пробуждению!", 68, 80, 0xE5D8FF, false);
                gg.drawString(this.font, "Нажмите кнопку выше для крутки школы.", 68, 93, 0x9F93B8, false);
            }
        } else {
            gg.drawString(this.font, "Положите Гримуар в слот «Том»", 68, 80, 0xB8ABC9, false);
            gg.drawString(this.font, "Катализаторы: Аметист, Порошок, Лазурит, Алмаз", 68, 94, 0x86789E, false);
        }

        gg.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xA89DB8, false);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        renderTooltip(gg, mouseX, mouseY);

        // Подробная подсказка при наведении на кнопку заклинания
        ItemStack grimoire = menu.blockEntity.getGrimoire();
        GrimoireData data = (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem)
                ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;

        for (int i = 0; i < spellButtons.size(); i++) {
            Button btn = spellButtons.get(i);
            if (btn.visible && btn.isHoveredOrFocused()) {
                Spell spell = displayedSpells.get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("✦ " + spell.getDisplayName()).withStyle(ChatFormatting.GOLD));
                lines.add(Component.literal(spell.getDescription()).withStyle(ChatFormatting.GRAY));
                String cdSec = String.format(Locale.ROOT, "%.1f", spell.getCooldownTicks() / 20.0f);
                lines.add(Component.literal("Перезарядка: " + cdSec + " сек.").withStyle(ChatFormatting.YELLOW));
                if (data.hasSpell(spell)) {
                    lines.add(Component.literal("✔ Уже изучено").withStyle(ChatFormatting.GREEN));
                } else {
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
