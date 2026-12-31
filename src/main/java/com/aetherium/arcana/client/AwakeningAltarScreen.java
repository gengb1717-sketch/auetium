package com.aetherium.arcana.client;

import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
import com.aetherium.arcana.client.ui.ArcaneButton;
import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.menu.AwakeningAltarMenu;
import com.aetherium.arcana.network.AwakeningActionPayload;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class AwakeningAltarScreen extends AbstractContainerScreen<AwakeningAltarMenu> {

    private record Theme(int outer, int inner, int corner, int mote, int headTop, int headBot, int bgTop, int bgBot) {}
    private record AwakenPair(String name, Item relic, int colorHex, String summary) {}

    private ArcaneButton awakenButton;
    private ArcaneButton revertButton;

    public AwakeningAltarScreen(AwakeningAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 328;
        this.imageHeight = 234;
        this.inventoryLabelX = 83;
        this.inventoryLabelY = 142;
    }

    @Override
    protected void init() {
        super.init();
        int x = this.leftPos, y = this.topPos;
        awakenButton = addRenderableWidget(new ArcaneButton(x + 100, y + 112, 210, 20,
                Component.literal("✦ ПРОБУДИТЬ ШКОЛУ ✦"),
                b -> PacketDistributor.sendToServer(new AwakeningActionPayload(menu.blockEntity.getBlockPos(), AwakeningActionPayload.ACTION_AWAKEN)))
                .setStyle(ArcaneButton.Style.PRIMARY_GOLD));
        revertButton = addRenderableWidget(new ArcaneButton(x + 100, y + 112, 210, 20,
                Component.literal("↺ Вернуть в базовую школу"),
                b -> PacketDistributor.sendToServer(new AwakeningActionPayload(menu.blockEntity.getBlockPos(), AwakeningActionPayload.ACTION_REVERT)))
                .setStyle(ArcaneButton.Style.PRIMARY_CLOUD));
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private Theme resolveTheme() {
        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        MagicSchool sch = (!grim.isEmpty() && grim.getItem() instanceof GrimoireItem)
                ? GrimoireItem.getData(grim).getSchool() : MagicSchool.NONE;

        if (sch == MagicSchool.ICE || sch == MagicSchool.ICE_AWAKENED || relic.is(ModItems.FROST_HEART_RELIC.get())) {
            return new Theme(0xFF8CF6FF, 0xFF1F668F, 0xFFE8FDFF, 0x7CF4FF, 0xFF0A2A4D, 0xFF041428, 0xF50A1B33, 0xF5040A16);
        }
        if (sch == MagicSchool.FIRE || sch == MagicSchool.FIRE_AWAKENED || relic.is(ModItems.PHOENIX_FEATHER_RELIC.get())) {
            return new Theme(0xFFFF7A26, 0xFF7D240E, 0xFFFFE680, 0xFF6B1A, 0xFF451408, 0xFF1E0604, 0xF5260C08, 0xF50D0404);
        }
        if (sch == MagicSchool.GRAVITY || sch == MagicSchool.GRAVITY_AWAKENED || relic.is(ModItems.SINGULARITY_CORE_RELIC.get())) {
            return new Theme(0xFFD08CFF, 0xFF522085, 0xFFFFE680, 0xC084FC, 0xFF230B47, 0xFF0A0216, 0xF5170A2E, 0xF5060210);
        }
        return new Theme(0xFFFFDF73, 0xFF3E6299, 0xFF70D8FF, 0xFFE680, 0xFF1F2F59, 0xFF0E1630, 0xF5121B36, 0xF5070B18);
    }

    private List<AwakenPair> getPairs() {
        return List.of(
                new AwakenPair("Облака", ModItems.SUN_DEITY_AMULET.get(), 0xFFFFE888, "Небесные Облака — Бог Солнца и Бурь"),
                new AwakenPair("Лёд", ModItems.FROST_HEART_RELIC.get(), 0xFF8CF6FF, "Вечная Мерзлота — Лотос, Смерч, Аврора"),
                new AwakenPair("Пламя", ModItems.PHOENIX_FEATHER_RELIC.get(), 0xFFFF9654, "Первородное Пламя — Феникс, Кицунэ, Солнце"),
                new AwakenPair("Гравитация", ModItems.SINGULARITY_CORE_RELIC.get(), 0xFFD49CFF, "Первозданный Космос — Звёзды и Гаргантюа")
        );
    }

    private void updateButtons() {
        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.isCreative();

        if (grim.isEmpty() || !(grim.getItem() instanceof GrimoireItem)) {
            awakenButton.visible = true;
            awakenButton.active = false;
            awakenButton.setMessage(Component.literal("Поместите Гримуар в слот слева"));
            awakenButton.setRightTag("");
            revertButton.visible = false;
            return;
        }
        MagicSchool sch = GrimoireItem.getData(grim).getSchool();
        if (sch.isAwakenedForm()) {
            awakenButton.visible = false;
            revertButton.visible = true;
            revertButton.active = true;
            revertButton.setRightTag("100% очк");
        } else if (sch.canBeAwakened()) {
            awakenButton.visible = true;
            revertButton.visible = false;
            Item req = AwakeningAltarBlockEntity.getRequiredRelicFor(sch);
            boolean hasRelic = creative || (req != null && relic.is(req));
            awakenButton.active = hasRelic;
            awakenButton.setStyle(sch == MagicSchool.ICE ? ArcaneButton.Style.PRIMARY_ICE_AWAKENED
                    : (sch == MagicSchool.FIRE ? ArcaneButton.Style.PRIMARY_FIRE_AWAKENED
                    : (sch == MagicSchool.GRAVITY ? ArcaneButton.Style.PRIMARY_GRAVITY_AWAKENED
                    : ArcaneButton.Style.PRIMARY_CLOUD_AWAKENED)));
            String ic = (sch == MagicSchool.ICE) ? "❄" : ((sch == MagicSchool.FIRE) ? "🔥" : ((sch == MagicSchool.GRAVITY) ? "✦" : "☀"));
            if (creative) {
                awakenButton.setMessage(Component.literal(ic + " ПРОБУДИТЬ (Креатив) " + ic));
                awakenButton.setRightTag("");
            } else if (!hasRelic) {
                awakenButton.setMessage(Component.literal("Нужна реликвия слева"));
                awakenButton.setRightTag("0 XP");
            } else {
                awakenButton.setMessage(Component.literal(ic + " ПРОБУДИТЬ ШКОЛУ " + ic));
                awakenButton.setRightTag("0 XP");
            }
        } else {
            awakenButton.visible = true;
            awakenButton.active = false;
            awakenButton.setMessage(Component.literal("Пробуждения для этой школы пока нет"));
            awakenButton.setRightTag("");
            revertButton.visible = false;
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;
        Theme th = resolveTheme();
        boolean hasGrim = !menu.blockEntity.getGrimoire().isEmpty();
        boolean hasRelic = !menu.blockEntity.getRelic().isEmpty();

        gg.fill(x - 3, y - 3, x + imageWidth + 3, y + imageHeight + 3, 0x66040610);
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, th.bgTop(), th.bgBot());
        ArcaneUiUtils.drawFloatingMotes(gg, x, y + 22, imageWidth, imageHeight - 24, timeSec, th.mote(), 24);
        gg.renderOutline(x, y, imageWidth, imageHeight, th.outer());
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, th.inner());
        ArcaneUiUtils.drawOrnateCorners(gg, x, y, imageWidth, imageHeight, th.corner(), 10);

        // Шапка
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 22, th.headTop(), th.headBot());
        gg.fill(x + 4, y + 22, x + imageWidth - 4, y + 23, (0xCC << 24) | (th.outer() & 0xFFFFFF));

        // Левый пьедестал
        gg.fillGradient(x + 10, y + 26, x + 86, y + 138, 0xAA0D1429, 0xAA060914);
        gg.renderOutline(x + 10, y + 26, 76, 112, th.inner());
        ArcaneUiUtils.drawOrnateCorners(gg, x + 10, y + 26, 76, 112, (0xAA << 24) | (th.corner() & 0xFFFFFF), 5);

        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 4.0f);
        int beamAlpha = (hasGrim && hasRelic) ? (int) (140 + 95 * pulse) : 45;
        gg.fill(x + 47, y + 66, x + 49, y + 96, (beamAlpha << 24) | (th.corner() & 0xFFFFFF));

        ArcaneUiUtils.drawDashedArcRing(gg, x + 48.0f, y + 56.0f, 12.5f, 14.5f, 12, timeSec * (hasGrim ? 1.15f : 0.35f),
                ((hasGrim ? 190 : 75) << 24) | (th.outer() & 0xFFFFFF));
        ArcaneUiUtils.drawDashedArcRing(gg, x + 48.0f, y + 106.0f, 12.5f, 14.5f, 12, -timeSec * (hasRelic ? 1.25f : 0.35f),
                ((hasRelic ? 190 : 75) << 24) | (th.corner() & 0xFFFFFF));

        drawSlotFrame(gg, x + 39, y + 47, th.outer());
        drawSlotFrame(gg, x + 39, y + 97, hasRelic ? th.corner() : 0xFF5D8AC4);

        gg.fill(x + 16, y + 121, x + 80, y + 133, 0xCC060914);
        gg.renderOutline(x + 16, y + 121, 64, 12, (0x88 << 24) | (th.outer() & 0xFFFFFF));

        // Правая карточка
        gg.fillGradient(x + 92, y + 26, x + 318, y + 138, 0xAA0E162B, 0xAA070B17);
        gg.renderOutline(x + 92, y + 26, 226, 112, (0xCC << 24) | (th.outer() & 0xFFFFFF));
        ArcaneUiUtils.drawOrnateCorners(gg, x + 92, y + 26, 226, 112, th.corner(), 6);

        // Инвентарь (36 аккуратных рамок!)
        gg.fill(x + 12, y + 141, x + imageWidth - 12, y + 142, (0x55 << 24) | (th.outer() & 0xFFFFFF));
        gg.fill(x + 77, y + 146, x + 251, y + 230, 0x88060812);
        gg.renderOutline(x + 77, y + 146, 174, 84, (0x66 << 24) | (th.inner() & 0xFFFFFF));

        int invX = x + 82, invY = y + 151;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(gg, invX + col * 18, invY + row * 18, 0xFF3E4A66);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(gg, invX + col * 18, invY + 58, 0xFF5D6F96);
        }
    }

    private void drawSlotFrame(GuiGraphics gg, int sx, int sy, int borderColor) {
        gg.fill(sx, sy, sx + 18, sy + 18, 0xFF080B14);
        gg.fill(sx + 1, sy + 1, sx + 17, sy + 2, 0xFF03050A);
        gg.fill(sx + 1, sy + 1, sx + 2, sy + 17, 0xFF03050A);
        gg.renderOutline(sx, sy, 18, 18, borderColor);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        gg.drawCenteredString(this.font, Component.literal("✦ ПРОБУЖДАЮЩИЙ АЛТАРЬ ✦"), imageWidth / 2, 9, 0xFFFFE680);
        gg.drawCenteredString(this.font, "Гримуар", 48, 32, 0xFFFFE8B8);
        gg.drawCenteredString(this.font, "Реликвия", 48, 82, 0xFF9CE2FF);
        gg.drawCenteredString(this.font, "Без XP!", 48, 123, 0xFF7BFFAA);

        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        int px = 100;

        if (grim.isEmpty() || !(grim.getItem() instanceof GrimoireItem)) {
            gg.drawString(this.font, "Возвышение базовых школ:", px, 33, 0xFFFFE8B8, true);
            gg.drawString(this.font, "Нужна только реликвия (0 XP).", px, 45, 0xFF7BFFAA, false);
            List<AwakenPair> pairs = getPairs();
            for (int i = 0; i < pairs.size(); i++) {
                AwakenPair p = pairs.get(i);
                int cx = px + (i % 2) * 108;
                int cy = 60 + (i / 2) * 24;
                gg.drawString(this.font, p.name(), cx + 22, cy + 5, p.colorHex(), true);
            }
            return;
        }

        GrimoireData data = GrimoireItem.getData(grim);
        MagicSchool sch = data.getSchool();
        if (sch.isAwakenedForm()) {
            gg.drawString(this.font, "★ ШКОЛА ПРОБУЖДЕНА!", px, 34, 0xFFFFE866, true);
            String sName = this.font.plainSubstrByWidth(sch.getDisplayName(), 210);
            gg.drawString(this.font, sName, px, 48, 0xFF000000 | sch.getColorHex(), true);
            gg.drawString(this.font, "Открывайте заклинания на обычном", px, 64, 0xFFD2E4FF, false);
            gg.drawString(this.font, "Алтаре Арканы! Очков: " + data.points(), px, 76, 0xFF84FF9E, false);
            gg.drawString(this.font, "Можно в любой момент вернуть базовую.", px, 92, 0xFFA8B8D0, false);
        } else if (sch.canBeAwakened()) {
            MagicSchool target = sch.getAwakenedForm();
            Item req = AwakeningAltarBlockEntity.getRequiredRelicFor(sch);
            boolean hasRelic = req != null && relic.is(req);
            String arrow = this.font.plainSubstrByWidth(sch.getDisplayName().replace("Школа ", "") + " → " + target.getDisplayName(), 210);
            gg.drawString(this.font, arrow, px, 33, 0xFFFFE678, true);

            String reqName = req != null ? this.font.plainSubstrByWidth(req.getDescription().getString(), 184) : "-";
            gg.drawString(this.font, reqName, px + 24, 48, hasRelic ? 0xFF7BFFAA : 0xFFFF9AA4, true);
            gg.drawString(this.font, hasRelic ? "✔ Реликвия готова (0 XP)" : "✖ Положите в слот «Реликвия»", px + 24, 59, hasRelic ? 0xFF84FF9E : 0xFFB8C4D8, false);

            boolean ice = (sch == MagicSchool.ICE);
            boolean fire = (sch == MagicSchool.FIRE);
            boolean grav = (sch == MagicSchool.GRAVITY);
            String desc1 = ice ? "• 8 заклинаний Вечной Мерзлоты"
                    : (fire ? "• 8 заклинаний Первородного Пламени"
                    : (grav ? "• 8 заклинаний Первозданного Космоса"
                    : "• 8 заклинаний Бога Солнца и Бурь"));
            String desc2 = ice ? "• Лотос, песочные часы, смерч, аврора!"
                    : (fire ? "• Глыба, Кицунэ, полёт, врата, солнце!"
                    : (grav ? "• Звёзды, метеор, вакуум, Гаргантюа!"
                    : "• Грозы, сон, остров, облачная форма!"));
            int col2 = ice ? 0xFF8CF6FF : (fire ? 0xFFFF9E54 : (grav ? 0xFFD49CFF : 0xFFFFE688));
            gg.drawString(this.font, desc1, px, 74, 0xFFDCEBFF, false);
            gg.drawString(this.font, "• 100% возврат очков + 2 бонусных очка", px, 86, 0xFF84FF9E, false);
            gg.drawString(this.font, desc2, px, 98, col2, false);
        } else {
            String cur = this.font.plainSubstrByWidth("Школа: " + sch.getDisplayName(), 210);
            gg.drawString(this.font, cur, px, 38, 0xFF000000 | sch.getColorHex(), true);
            gg.drawString(this.font, "Сейчас доступны пробуждения:", px, 56, 0xFFFFE688, false);
            gg.drawString(this.font, "Облака, Лёд, Пламя и Гравитация.", px, 70, 0xFFC8D8F0, false);
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);

        ItemStack grim = menu.blockEntity.getGrimoire();
        ItemStack relic = menu.blockEntity.getRelic();
        if (grim.isEmpty() || !(grim.getItem() instanceof GrimoireItem)) {
            List<AwakenPair> pairs = getPairs();
            for (int i = 0; i < pairs.size(); i++) {
                AwakenPair p = pairs.get(i);
                int ix = this.leftPos + 100 + (i % 2) * 108;
                int iy = this.topPos + 60 + (i / 2) * 24;
                drawSlotFrame(gg, ix - 1, iy - 1, p.colorHex());
                ItemStack stack = new ItemStack(p.relic());
                gg.renderItem(stack, ix, iy);
                if (mouseX >= ix - 2 && mouseX <= ix + 98 && mouseY >= iy - 2 && mouseY <= iy + 18) {
                    gg.renderComponentTooltip(this.font, List.of(
                            Component.literal("✦ " + p.summary()).withStyle(ChatFormatting.GOLD),
                            Component.literal("Реликвия: " + p.relic().getDescription().getString()).withStyle(ChatFormatting.AQUA),
                            Component.literal("Опыт не требуется (0 XP).").withStyle(ChatFormatting.GREEN)
                    ), mouseX, mouseY);
                    return;
                }
            }
        } else {
            MagicSchool sch = GrimoireItem.getData(grim).getSchool();
            if (sch.canBeAwakened() && !sch.isAwakenedForm()) {
                Item req = AwakeningAltarBlockEntity.getRequiredRelicFor(sch);
                if (req != null) {
                    boolean hasRelic = relic.is(req);
                    int ix = this.leftPos + 100;
                    int iy = this.topPos + 48;
                    drawSlotFrame(gg, ix - 1, iy - 1, hasRelic ? 0xFF42E088 : 0xFFFF6E7A);
                    ItemStack reqStack = new ItemStack(req);
                    gg.renderItem(reqStack, ix, iy);
                    if (mouseX >= ix - 2 && mouseX <= ix + 18 && mouseY >= iy - 2 && mouseY <= iy + 18) {
                        gg.renderTooltip(this.font, reqStack, mouseX, mouseY);
                        return;
                    }
                }
            }
        }

        renderTooltip(gg, mouseX, mouseY);
    }
}
