package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.network.AltarActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

public class ArcaneAltarScreen extends AbstractContainerScreen<ArcaneAltarMenu> {

    private Button rollButton;
    private Button infuseButton;
    private final List<Button> spellButtons = new ArrayList<>();
    private final List<Spell> displayedSpells = new ArrayList<>();

    public ArcaneAltarScreen(ArcaneAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 256;
        this.imageHeight = 212;
        this.inventoryLabelX = 48;
        this.inventoryLabelY = 117;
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
                .bounds(x + 62, y + 32, 178, 20)
                .build());

        // Кнопка 2: Поглотить опыт + катализатор -> Очки магии
        infuseButton = addRenderableWidget(Button.builder(
                        Component.literal("⚡ Получить очки (XP + Ресурс)"),
                        btn -> PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_INFUSE_POINTS, "")))
                .bounds(x + 62, y + 56, 178, 18)
                .build());

        // Кнопки заклинаний (Школа Огня)
        List<Spell> fireSpells = Spell.bySchool(MagicSchool.FIRE);
        for (int i = 0; i < fireSpells.size(); i++) {
            Spell spell = fireSpells.get(i);
            displayedSpells.add(spell);
            Button sBtn = addRenderableWidget(Button.builder(
                            Component.literal(spell.getDisplayName() + " (" + spell.getCost() + " очк.)"),
                            btn -> PacketDistributor.sendToServer(
                                    new AltarActionPayload(menu.blockEntity.getBlockPos(),
                                            AltarActionPayload.ACTION_UNLOCK_SPELL, spell.getId())))
                    .bounds(x + 62, y + 80 + i * 20, 178, 18)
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
            infuseButton.setMessage(Component.literal("⚡ +" + pts + " очк. (" + xp + " ур. XP + Ресурс)"));
            boolean enoughXp = minecraft != null && minecraft.player != null
                    && (minecraft.player.isCreative() || minecraft.player.experienceLevel >= xp);
            infuseButton.active = awakened && enoughXp;
        } else {
            infuseButton.setMessage(Component.literal("Положите Аметист/Порошок/Алмаз"));
            infuseButton.active = false;
        }

        for (int i = 0; i < spellButtons.size(); i++) {
            Button btn = spellButtons.get(i);
            Spell spell = displayedSpells.get(i);
            boolean show = awakened && spell.getSchool() == data.getSchool();
            btn.visible = show;
            if (show) {
                if (data.hasSpell(spell)) {
                    btn.setMessage(Component.literal("✔ " + spell.getDisplayName() + " [Открыто]"));
                    btn.active = false;
                } else {
                    btn.setMessage(Component.literal("✦ Открыть: " + spell.getDisplayName() + " (" + spell.getCost() + " очк.)"));
                    btn.active = data.points() >= spell.getCost();
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        // Тёмно-обсидиановая панель с золотым арканным обрамлением
        gg.fill(x, y, x + imageWidth, y + imageHeight, 0xEE120D1A);
        gg.renderOutline(x, y, imageWidth, imageHeight, 0xFFD99B38);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, 0xFF4D326B);

        // Заголовочная полоса
        gg.fill(x + 4, y + 4, x + imageWidth - 4, y + 22, 0xFF1F1530);

        // Подсветка слота Гримуара и слота Катализатора
        drawSlotFrame(gg, x + 25, y + 35, 0xFFE8A435);
        drawSlotFrame(gg, x + 25, y + 75, 0xFF9C59D1);

        // Сетка слотов инвентаря игрока
        int invX = x + 47;
        int invY = y + 127;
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
        gg.drawCenteredString(this.font, Component.literal("✦ АЛТАРЬ АРКАНЫ ✦"), imageWidth / 2, 9, 0xFFD875);

        gg.drawString(this.font, "Том", 24, 25, 0xE8A435, false);
        gg.drawString(this.font, "Ресурс", 17, 65, 0xB882E8, false);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        if (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem) {
            GrimoireData data = GrimoireItem.getData(grimoire);
            if (data.isAwakened()) {
                MagicSchool school = data.getSchool();
                gg.drawString(this.font, school.getDisplayName(), 64, 28, school.getColorHex(), true);
                gg.drawString(this.font, "Очки: " + data.points(), 64, 41, 0x66EEFF, true);
            } else {
                gg.drawString(this.font, "Гримуар готов к пробуждению!", 64, 60, 0xCCCCCC, false);
            }
        } else {
            gg.drawString(this.font, "Положите Гримуар в левый слот", 64, 60, 0x9999AA, false);
        }

        gg.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xAAAAAA, false);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        renderTooltip(gg, mouseX, mouseY);
    }
}
