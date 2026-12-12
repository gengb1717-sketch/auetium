package com.aetherium.arcana.client;

import com.aetherium.arcana.client.ui.ArcaneButton;
import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.magic.ArcaneForgeRecipes;
import com.aetherium.arcana.menu.ArcaneForgeMenu;
import com.aetherium.arcana.network.ForgeCraftPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Интерфейс Арканной Кузни:
 * - Слева: список всех 8 уникальных 3D-артефактов с их 2D-иконками.
 * - Справа: карточка выбранного артефакта, полные свойства, иконки требуемых ресурсов (есть/нужно),
 *   требуемый опыт и кнопка «⚒ Выковать Артефакт» (ресурсы берутся прямо из инвентаря!).
 */
public class ArcaneForgeScreen extends AbstractContainerScreen<ArcaneForgeMenu> {

    private final List<ArcaneForgeRecipes.ForgeRecipe> recipes = ArcaneForgeRecipes.getAll();
    private final List<ArcaneButton> recipeButtons = new ArrayList<>();
    private ArcaneButton forgeButton;
    private int selectedIndex = 0;

    public ArcaneForgeScreen(ArcaneForgeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 326;
        this.imageHeight = 224;
    }

    @Override
    protected void init() {
        super.init();
        recipeButtons.clear();

        int x = this.leftPos;
        int y = this.topPos;

        // Левая колонка: 8 кнопок артефактов
        int listX = x + 10;
        int listY = y + 30;
        int btnW = 140;
        int btnH = 21;

        for (int i = 0; i < recipes.size(); i++) {
            final int idx = i;
            ArcaneForgeRecipes.ForgeRecipe rec = recipes.get(i);
            ArcaneButton btn = addRenderableWidget(new ArcaneButton(listX, listY + i * 23, btnW, btnH,
                    Component.literal("   " + shortTitle(rec.displayName())),
                    b -> {
                        selectedIndex = idx;
                        if (minecraft != null && minecraft.player != null) {
                            minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, 1.35f);
                        }
                        updateButtons();
                    }));
            recipeButtons.add(btn);
        }

        // Правая нижняя кнопка ковки
        forgeButton = addRenderableWidget(new ArcaneButton(x + 162, y + 188, 152, 24,
                Component.literal("⚒ Выковать Артефакт"),
                b -> {
                    ArcaneForgeRecipes.ForgeRecipe rec = getSelected();
                    if (rec != null) {
                        PacketDistributor.sendToServer(new ForgeCraftPayload(menu.blockEntity.getBlockPos(), rec.id()));
                    }
                })
                .setStyle(ArcaneButton.Style.PRIMARY_GOLD));

        updateButtons();
    }

    private String shortTitle(String s) {
        return s.length() > 17 ? s.substring(0, 16) + "…" : s;
    }

    private ArcaneForgeRecipes.ForgeRecipe getSelected() {
        if (recipes.isEmpty()) return null;
        return recipes.get(Math.max(0, Math.min(recipes.size() - 1, selectedIndex)));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private void updateButtons() {
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
        Inventory inv = minecraft != null && minecraft.player != null ? minecraft.player.getInventory() : null;
        int xpLvl = minecraft != null && minecraft.player != null ? minecraft.player.experienceLevel : 0;

        for (int i = 0; i < recipeButtons.size(); i++) {
            ArcaneButton btn = recipeButtons.get(i);
            ArcaneForgeRecipes.ForgeRecipe rec = recipes.get(i);
            boolean canMake = creative || (inv != null && xpLvl >= rec.xpLevelCost() && ArcaneForgeRecipes.hasAllIngredients(inv, rec));
            if (i == selectedIndex) {
                btn.setStyle(ArcaneButton.Style.PRIMARY_GOLD);
            } else if (canMake) {
                btn.setStyle(ArcaneButton.Style.SPELL_AVAILABLE);
            } else {
                btn.setStyle(ArcaneButton.Style.SPELL_LOCKED);
            }
            btn.setRightTag(canMake ? "✔" : (rec.xpLevelCost() + "XP"));
            btn.active = true;
        }

        ArcaneForgeRecipes.ForgeRecipe sel = getSelected();
        if (forgeButton != null && sel != null) {
            boolean enoughXp = creative || xpLvl >= sel.xpLevelCost();
            boolean enoughItems = creative || (inv != null && ArcaneForgeRecipes.hasAllIngredients(inv, sel));
            forgeButton.active = enoughXp && enoughItems;
            if (creative) {
                forgeButton.setMessage(Component.literal("⚒ Выковать (Креатив)"));
            } else if (!enoughItems) {
                forgeButton.setMessage(Component.literal("Не хватает ресурсов"));
            } else if (!enoughXp) {
                forgeButton.setMessage(Component.literal("Нужно " + sel.xpLevelCost() + " ур. XP"));
            } else {
                forgeButton.setMessage(Component.literal("⚒ Выковать (" + sel.xpLevelCost() + " ур. XP)"));
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;

        ArcaneForgeRecipes.ForgeRecipe sel = getSelected();
        int accent = sel != null ? sel.accentHex() : 0xFFA234;

        // Внешняя тень и обсидиановый фон окна
        gg.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, 0x6606040C);
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF5150E22, 0xF5090612);
        ArcaneUiUtils.drawFloatingMotes(gg, x, y + 22, imageWidth, imageHeight - 24, timeSec, accent, 18);

        gg.renderOutline(x, y, imageWidth, imageHeight, 0xFFE8B042);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, 0xFF5A3E7A);
        ArcaneUiUtils.drawOrnateCorners(gg, x, y, imageWidth, imageHeight, 0xFFFFE694, 9);

        // Шапка окна
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 23, 0xFF2B1840, 0xFF160B24);
        gg.fill(x + 4, y + 23, x + imageWidth - 4, y + 24, 0xCCFFB84D);

        // Правая карточка инспектора артефакта
        int px = x + 156;
        int py = y + 29;
        int pw = 162;
        int ph = 186;
        gg.fillGradient(px, py, px + pw, py + ph, 0xAA160E26, 0xAA0C0716);
        gg.renderOutline(px, py, pw, ph, 0xBB7A58A6);
        ArcaneUiUtils.drawOrnateCorners(gg, px, py, pw, ph, 0xFF000000 | accent, 6);

        // Медальон выбранного артефакта
        int medX = px + 8;
        int medY = py + 8;
        gg.fillGradient(medX, medY, medX + 30, medY + 30, 0xFF231538, 0xFF0B0714);
        gg.renderOutline(medX, medY, 30, 30, 0xFF000000 | accent);
        gg.fill(medX + 2, medY + 2, medX + 28, medY + 28, 0x33000000 | accent);

        // Разделитель перед ингредиентами
        gg.fill(px + 8, py + 94, px + pw - 8, py + 95, 0x66E8B042);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        gg.drawCenteredString(this.font, Component.literal("⚒ АРКАННАЯ КУЗНЯ АРТЕФАКТОВ ⚒"), imageWidth / 2, 10, 0xFFE28A);

        int xpLvl = minecraft != null && minecraft.player != null ? minecraft.player.experienceLevel : 0;
        String xpBadge = "XP: " + xpLvl;
        gg.drawString(this.font, xpBadge, imageWidth - this.font.width(xpBadge) - 10, 10, 0x84FF9E, true);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);

        int x = this.leftPos;
        int y = this.topPos;

        // Рисуем 2D-иконки артефактов прямо поверх левых кнопок!
        for (int i = 0; i < recipes.size(); i++) {
            ItemStack icon = recipes.get(i).createResult();
            gg.renderItem(icon, x + 13, y + 32 + i * 23);
        }

        // Рисуем детали выбранного артефакта справа
        ArcaneForgeRecipes.ForgeRecipe sel = getSelected();
        if (sel != null) {
            int px = x + 156;
            int py = y + 29;
            ItemStack resultStack = sel.createResult();

            // Крупная иконка в медальоне (отцентрирована)
            gg.renderItem(resultStack, px + 15, py + 15);

            // Название и категория
            String title = this.font.plainSubstrByWidth(sel.displayName(), 114);
            gg.drawString(this.font, title, px + 44, py + 10, 0xFF000000 | sel.accentHex(), true);
            gg.drawString(this.font, "[" + sel.category() + "] • 2D/3D", px + 44, py + 22, 0xFFC8BEE0, false);

            // Перенос описания на 3-4 аккуратные строки
            var wrapped = this.font.split(Component.literal(sel.shortSummary()), 148);
            int descY = py + 44;
            for (int i = 0; i < Math.min(4, wrapped.size()); i++) {
                gg.drawString(this.font, wrapped.get(i), px + 8, descY + i * 11, 0xFFDCD6EB, false);
            }

            // Требуемые ресурсы с иконками и live-счётчиком (есть/нужно)
            gg.drawString(this.font, "Ресурсы из инвентаря:", px + 8, py + 100, 0xFFFFDE88, true);

            Inventory inv = minecraft != null && minecraft.player != null ? minecraft.player.getInventory() : null;
            boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
            List<ArcaneForgeRecipes.IngredientReq> reqs = sel.ingredients();

            int ingStartX = px + 10;
            int ingY = py + 114;
            ItemStack hoveredIng = ItemStack.EMPTY;

            for (int i = 0; i < reqs.size(); i++) {
                ArcaneForgeRecipes.IngredientReq req = reqs.get(i);
                ItemStack reqStack = new ItemStack(req.item(), req.count());
                int ix = ingStartX + i * 36;
                int have = inv != null ? ArcaneForgeRecipes.countItem(inv, req.item()) : 0;
                boolean ok = creative || have >= req.count();

                gg.fill(ix - 2, ingY - 2, ix + 22, ingY + 22, ok ? 0xAA102A1E : 0xAA2E1016);
                gg.renderOutline(ix - 2, ingY - 2, 24, 24, ok ? 0xFF42E088 : 0xFFFF5E6E);
                gg.renderItem(reqStack, ix + 2, ingY + 2);

                String cntTxt = Math.min(have, 99) + "/" + req.count();
                gg.drawCenteredString(this.font, cntTxt, ix + 10, ingY + 25, ok ? 0xFF7BFFAA : 0xFFFF8892);

                if (mouseX >= ix - 2 && mouseX <= ix + 22 && mouseY >= ingY - 2 && mouseY <= ingY + 22) {
                    hoveredIng = reqStack;
                }
            }

            // Тултип при наведении на ресурс или на иконку результата
            if (!hoveredIng.isEmpty()) {
                gg.renderTooltip(this.font, hoveredIng, mouseX, mouseY);
            } else if (mouseX >= px + 8 && mouseX <= px + 38 && mouseY >= py + 8 && mouseY <= py + 38) {
                gg.renderTooltip(this.font, resultStack, mouseX, mouseY);
            }
        }
    }
}
