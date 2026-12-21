package com.aetherium.arcana.client;

import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
import com.aetherium.arcana.client.ui.ArcaneButton;
import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.menu.AwakeningAltarMenu;
import com.aetherium.arcana.network.AwakeningActionPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class AwakeningAltarScreen extends AbstractContainerScreen<AwakeningAltarMenu> {
    private ArcaneButton awakenButton;
    private ArcaneButton revertButton;

    public AwakeningAltarScreen(AwakeningAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 312;
        this.imageHeight = 230;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos, y = this.topPos;
        awakenButton = addRenderableWidget(new ArcaneButton(x + 92, y + 108, 204, 24,
                Component.literal("☀ ПРОБУДИТЬ ШКОЛУ ☀"),
                b -> PacketDistributor.sendToServer(new AwakeningActionPayload(menu.blockEntity.getBlockPos(), AwakeningActionPayload.ACTION_AWAKEN)))
                .setStyle(ArcaneButton.Style.PRIMARY_GOLD));
        revertButton = addRenderableWidget(new ArcaneButton(x + 92, y + 108, 204, 24,
                Component.literal("↺ Вернуть в базовую школу"),
                b -> PacketDistributor.sendToServer(new AwakeningActionPayload(menu.blockEntity.getBlockPos(), AwakeningActionPayload.ACTION_REVERT)))
                .setStyle(ArcaneButton.Style.PRIMARY_CLOUD));
        updateButtons();
    }

    @Override protected void containerTick() { super.containerTick(); updateButtons(); }

    private void updateButtons() {
        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();
        int xp = minecraft != null && minecraft.player != null ? minecraft.player.experienceLevel : 0;

        if (grim.isEmpty() || !(grim.getItem() instanceof GrimoireItem)) {
            awakenButton.visible = true; awakenButton.active = false;
            awakenButton.setMessage(Component.literal("Поместите Гримуар в алтарь"));
            revertButton.visible = false;
            return;
        }
        MagicSchool sch = GrimoireItem.getData(grim).getSchool();
        if (sch.isAwakenedForm()) {
            awakenButton.visible = false; revertButton.visible = true; revertButton.active = true;
        } else if (sch.canBeAwakened()) {
            awakenButton.visible = true; revertButton.visible = false;
            Item req = AwakeningAltarBlockEntity.getRequiredRelicFor(sch);
            boolean hasRelic = creative || (req != null && relic.is(req));
            boolean enoughXp = creative || xp >= AwakeningAltarBlockEntity.AWAKEN_XP_COST;
            awakenButton.active = hasRelic && enoughXp;
            String ic = (sch == MagicSchool.ICE) ? "❄" : ((sch == MagicSchool.FIRE) ? "🔥" : ((sch == MagicSchool.GRAVITY) ? "✦" : "☀"));
            if (creative) awakenButton.setMessage(Component.literal(ic + " ПРОБУДИТЬ ШКОЛУ (Креатив) " + ic));
            else if (!hasRelic) awakenButton.setMessage(Component.literal("Нужен: " + (req != null ? req.getDescription().getString() : "Реликвия")));
            else if (!enoughXp) awakenButton.setMessage(Component.literal("Нужно " + AwakeningAltarBlockEntity.AWAKEN_XP_COST + " ур. XP"));
            else awakenButton.setMessage(Component.literal(ic + " ПРОБУДИТЬ ШКОЛУ (" + AwakeningAltarBlockEntity.AWAKEN_XP_COST + " ур. XP) " + ic));
        } else {
            awakenButton.visible = true; awakenButton.active = false;
            awakenButton.setMessage(Component.literal("Для этой школы пробуждения пока нет"));
            revertButton.visible = false;
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;
        gg.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, 0x66040814);
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF5121B36, 0xF5070B18);
        ArcaneUiUtils.drawFloatingMotes(gg, x, y + 22, imageWidth, imageHeight - 24, timeSec, 0xFFE680, 22);
        gg.renderOutline(x, y, imageWidth, imageHeight, 0xFFFFDF73);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, 0xFF3E6299);
        ArcaneUiUtils.drawOrnateCorners(gg, x, y, imageWidth, imageHeight, 0xFFFFF4B8, 9);
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 23, 0xFF1F2F59, 0xFF0E1630);
        gg.fill(x + 4, y + 23, x + imageWidth - 4, y + 24, 0xDDFFE066);
        gg.fillGradient(x + 12, y + 30, x + 76, y + 132, 0xAA101A36, 0xAA080D1C);
        gg.renderOutline(x + 12, y + 30, 64, 102, 0xAA78A2D6);
        gg.fill(x + 34, y + 46, x + 54, y + 66, 0xDD0B1124);
        gg.renderOutline(x + 34, y + 46, 20, 20, 0xFFFFD866);
        gg.fill(x + 34, y + 96, x + 54, y + 116, 0xDD0B1124);
        gg.renderOutline(x + 34, y + 96, 20, 20, 0xFF70D8FF);
        gg.fillGradient(x + 84, y + 30, x + 302, y + 136, 0xAA101B36, 0xAA090E1F);
        gg.renderOutline(x + 84, y + 30, 218, 106, 0xCCFFD866);
        ArcaneUiUtils.drawOrnateCorners(gg, x + 84, y + 30, 218, 106, 0xFF70D8FF, 6);
        gg.fill(x + 12, y + 141, x + imageWidth - 12, y + 142, 0x66FFD866);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        gg.drawCenteredString(this.font, Component.literal("☀ ПРОБУЖДАЮЩИЙ АЛТАРЬ ШКОЛ ☀"), imageWidth / 2, 10, 0xFFFFE680);
        gg.drawCenteredString(this.font, "Гримуар", 44, 35, 0xFFE8B8);
        gg.drawCenteredString(this.font, "Реликвия", 44, 85, 0x9CE2FF);
        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        int px = 92;
        if (grim.isEmpty() || !(grim.getItem() instanceof GrimoireItem)) {
            gg.drawString(this.font, "Положите Гримуар с базовой школой", px, 38, 0xFFE8B8, true);
            gg.drawString(this.font, "и Реликвию Пробуждения слева.", px, 51, 0xC8D8F0, false);
            gg.drawString(this.font, "Доступные Пробуждения:", px, 62, 0x70D8FF, true);
            gg.drawString(this.font, "• Облака + Амулет Солнца", px, 71, 0xFFFFE888, false);
            gg.drawString(this.font, "• Лёд + Сердце Вечной Зимы", px, 80, 0x8CF6FF, false);
            gg.drawString(this.font, "• Пламя + Перо Феникса", px, 89, 0xFF8C42, false);
            gg.drawString(this.font, "• Гравитация + Сердце Сингулярн.", px, 98, 0xC88CFF, false);
            return;
        }
        GrimoireData data = GrimoireItem.getData(grim);
        MagicSchool sch = data.getSchool();
        if (sch.isAwakenedForm()) {
            gg.drawString(this.font, "★ ШКОЛА ПРОБУЖДЕНА!", px, 38, 0xFFFFE866, true);
            gg.drawString(this.font, sch.getDisplayName(), px, 52, 0xFF000000 | sch.getColorHex(), true);
            gg.drawString(this.font, "Открывайте новые заклинания на", px, 68, 0xD2E4FF, false);
            gg.drawString(this.font, "обычном Алтаре Арканы! Очков: " + data.points(), px, 80, 0x84FF9E, false);
            gg.drawString(this.font, "При желании можно вернуть базовую школу.", px, 94, 0xA8B8D0, false);
        } else if (sch.canBeAwakened()) {
            MagicSchool target = sch.getAwakenedForm();
            Item req = AwakeningAltarBlockEntity.getRequiredRelicFor(sch);
            boolean hasRelic = req != null && relic.is(req);
            gg.drawString(this.font, sch.getDisplayName() + " → " + target.getDisplayName(), px, 37, 0xFFFFE678, true);
            gg.drawString(this.font, "Реликвия: " + (req != null ? req.getDescription().getString() : "-"), px, 51, hasRelic ? 0xFF7BFFAA : 0xFFFF7A88, false);
            boolean ice = (sch == MagicSchool.ICE);
            boolean fire = (sch == MagicSchool.FIRE);
            boolean grav = (sch == MagicSchool.GRAVITY);
            String desc1 = ice ? "• 8 колоссальных заклинаний Вечной Мерзлоты" : (fire ? "• 8 заклинаний Первородного Пламени" : (grav ? "• 8 заклинаний Первозданного Космоса" : "• Полностью новые 8 заклинаний (Солнце и Буря)"));
            String desc2 = ice ? "• Ледяной лотос, песочные часы, смерч, аврора!" : (fire ? "• Глыба, обмен Кицунэ, полёт, врата, солнце!" : (grav ? "• Звёзды, метеор, вакуум, Галактический Удар!" : "• Грозы, сон, облачный остров, облачная форма!"));
            int col2 = ice ? 0x8CF6FF : (fire ? 0xFF9E54 : (grav ? 0xD49CFF : 0xFFE688));
            gg.drawString(this.font, desc1, px, 66, 0xDCEBFF, false);
            gg.drawString(this.font, "• Возврат 100% очков + 2 бонусных очка магии", px, 79, 0x84FF9E, false);
            gg.drawString(this.font, desc2, px, 92, col2, false);
        } else {
            gg.drawString(this.font, "Текущая школа: " + sch.getDisplayName(), px, 40, 0xFF000000 | sch.getColorHex(), true);
            gg.drawString(this.font, "Доступны: Облака, Лёд, Пламя,", px, 58, 0xFFE688, false);
            gg.drawString(this.font, "Гравитация (с реликвией).", px, 72, 0xC8D8F0, false);
        }
    }

    @Override public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) { super.render(gg, mouseX, mouseY, partialTick); renderTooltip(gg, mouseX, mouseY); }
}
