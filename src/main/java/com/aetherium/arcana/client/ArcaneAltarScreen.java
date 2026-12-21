package com.aetherium.arcana.client;

import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.client.ui.ArcaneButton;
import com.aetherium.arcana.client.ui.ArcaneUiUtils;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardData;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.network.AltarActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ArcaneAltarScreen extends AbstractContainerScreen<ArcaneAltarMenu> {

    private ArcaneButton rollButton;
    private ArcaneButton infuseButton;
    private ArcaneButton purgeButton;
    private final List<ArcaneButton> spellButtons = new ArrayList<>();
    private final List<Spell> displayedSpells = new ArrayList<>();
    private MagicSchool lastBuiltSchool = MagicSchool.NONE;
    private int purgeConfirmTicks = 0;

    public ArcaneAltarScreen(ArcaneAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 316;
        this.imageHeight = 238;
        this.inventoryLabelX = 78;
        this.inventoryLabelY = 144;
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
        purgeConfirmTicks = 0;

        int x = this.leftPos;
        int y = this.topPos;

        // Кнопка 1: Пробудить школу
        rollButton = addRenderableWidget(new ArcaneButton(x + 68, y + 44, 232, 22,
                Component.literal("✦ Крутка школы"),
                btn -> PacketDistributor.sendToServer(
                        new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_ROLL_SCHOOL, "")))
                .setStyle(ArcaneButton.Style.PRIMARY_GOLD));

        // Кнопка 2: Поглотить опыт + катализатор -> Очки магии
        infuseButton = addRenderableWidget(new ArcaneButton(x + 162, y + 27, 94, 18,
                Component.literal("⚡ Очки"),
                btn -> PacketDistributor.sendToServer(
                        new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_INFUSE_POINTS, "")))
                .setStyle(school == MagicSchool.RUNES ? ArcaneButton.Style.PRIMARY_RUNES : (school == MagicSchool.TIME ? ArcaneButton.Style.PRIMARY_TIME : (school == MagicSchool.GOLEM ? ArcaneButton.Style.PRIMARY_GOLEM : (school == MagicSchool.STARS ? ArcaneButton.Style.PRIMARY_STARS : (school == MagicSchool.VOID ? ArcaneButton.Style.PRIMARY_VOID : (school == MagicSchool.GRAVITY ? ArcaneButton.Style.PRIMARY_GRAVITY : (school == MagicSchool.SLIME ? ArcaneButton.Style.PRIMARY_SLIME : (school == MagicSchool.DEATH ? ArcaneButton.Style.PRIMARY_DEATH : (school == MagicSchool.ILLUSION ? ArcaneButton.Style.PRIMARY_ILLUSION : (school == MagicSchool.LIGHTNING ? ArcaneButton.Style.PRIMARY_LIGHTNING : (school == MagicSchool.CLOUD_AWAKENED ? ArcaneButton.Style.PRIMARY_CLOUD_AWAKENED : (school == MagicSchool.CLOUD ? ArcaneButton.Style.PRIMARY_CLOUD : (school == MagicSchool.EARTH ? ArcaneButton.Style.PRIMARY_EARTH : (school == MagicSchool.FIRE_AWAKENED ? ArcaneButton.Style.PRIMARY_FIRE_AWAKENED : (school == MagicSchool.GRAVITY_AWAKENED ? ArcaneButton.Style.PRIMARY_GRAVITY_AWAKENED : (school == MagicSchool.ICE_AWAKENED ? ArcaneButton.Style.PRIMARY_ICE_AWAKENED : (school == MagicSchool.ICE ? ArcaneButton.Style.PRIMARY_ICE : (school == MagicSchool.ASH ? ArcaneButton.Style.PRIMARY_ASH : ArcaneButton.Style.PRIMARY_GOLD))))))))))))))))))); 

        // Кнопка 3: Удалить школу (2-шаговое подтверждение)
        purgeButton = addRenderableWidget(new ArcaneButton(x + 259, y + 27, 48, 18,
                Component.literal("✖ Сброс"),
                btn -> {
                    if (purgeConfirmTicks > 0) {
                        purgeConfirmTicks = 0;
                        PacketDistributor.sendToServer(
                                new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_PURGE_SCHOOL, ""));
                    } else {
                        purgeConfirmTicks = 80;
                    }
                })
                .setStyle(ArcaneButton.Style.DANGER));

        // Сетка 2x4 для всех 8 заклинаний текущей школы
        List<Spell> schoolSpells = school != MagicSchool.NONE ? Spell.bySchool(school) : List.of();
        int colW = 119;
        int gapX = 5;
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

            ArcaneButton sBtn = addRenderableWidget(new ArcaneButton(bx, by, colW, 18,
                    Component.literal(spell.getDisplayName()),
                    btn -> PacketDistributor.sendToServer(
                            new AltarActionPayload(menu.blockEntity.getBlockPos(),
                                    AltarActionPayload.ACTION_UNLOCK_SPELL, spell.getId()))));
            spellButtons.add(sBtn);
        }

        updateButtonStates();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (purgeConfirmTicks > 0) {
            purgeConfirmTicks--;
        }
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
        int playerXp = (minecraft != null && minecraft.player != null) ? minecraft.player.experienceLevel : 0;

        // 1) Кнопка крутки школы
        rollButton.visible = !awakened;
        if (!awakened) {
            if (!hasGrimoire) {
                rollButton.setMessage(Component.literal("✦ Положите Гримуар для крутки"));
                rollButton.setRightTag("");
                rollButton.active = false;
            } else if (data.rerollCount() == 0) {
                if (wData.hasBoundSchool()) {
                    String shortSchool = wData.getBoundSchool().getDisplayName().replace("Школа ", "");
                    rollButton.setMessage(Component.literal("✦ Пробудить: " + shortSchool + " (ваша)"));
                } else {
                    rollButton.setMessage(Component.literal("✦ Крутка школы (1-я бесплатно)"));
                }
                rollButton.setRightTag("");
                rollButton.active = true;
            } else {
                int rxp = data.getRollXpCost();
                int rdia = data.getRollDiamondCost();
                boolean hasDia = catalyst.is(Items.DIAMOND) && catalyst.getCount() >= rdia;
                boolean enoughXp = isCreative || playerXp >= rxp;
                rollButton.setMessage(Component.literal("✦ Новая крутка (" + rxp + " XP + " + rdia + " Алм.)"));
                rollButton.setRightTag("");
                rollButton.active = isCreative || (hasDia && enoughXp);
            }
        }

        // 2) Кнопка получения очков (с прогрессивной ценой!)
        infuseButton.visible = awakened;
        boolean hasCatalyst = !catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst);
        if (hasCatalyst && awakened) {
            int xp = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst, data);
            int itemsNeed = ArcaneAltarBlockEntity.getCatalystItemCost(catalyst, data);
            int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
            infuseButton.setMessage(Component.literal("⚡ +" + pts + " (" + xp + "XP)"));
            infuseButton.setRightTag(itemsNeed > 1 ? ("x" + itemsNeed) : "");
            boolean enoughItems = catalyst.getCount() >= itemsNeed;
            infuseButton.active = isCreative || (enoughItems && playerXp >= xp);
        } else {
            infuseButton.setMessage(Component.literal("Нет ресурса"));
            infuseButton.setRightTag("");
            infuseButton.active = false;
        }

        // 3) Кнопка сброса школы
        purgeButton.visible = awakened;
        if (awakened) {
            boolean hasPurgeDia = catalyst.is(Items.DIAMOND) && catalyst.getCount() >= GrimoireData.PURGE_DIAMOND_COST;
            boolean hasPurgeXp = isCreative || playerXp >= GrimoireData.PURGE_XP_COST;
            purgeButton.active = isCreative || (hasPurgeDia && hasPurgeXp);
            purgeButton.setMessage(Component.literal(purgeConfirmTicks > 0 ? "Точно?" : "✖ Сброс"));
            if (!purgeButton.active) purgeConfirmTicks = 0;
        }

        // 4) Кнопки заклинаний со стилями состояний
        for (int i = 0; i < spellButtons.size(); i++) {
            ArcaneButton btn = spellButtons.get(i);
            Spell spell = displayedSpells.get(i);
            boolean show = awakened && spell.getSchool() == data.getSchool();
            btn.visible = show;
            if (show) {
                if (data.hasSpell(spell)) {
                    btn.setStyle(ArcaneButton.Style.SPELL_UNLOCKED);
                    btn.setMessage(Component.literal("✔ " + spell.getDisplayName()));
                    btn.setRightTag(spell.getTierRoman());
                    btn.active = false;
                } else if (!isCreative && wData.level() < spell.getRequiredWizardLevel()) {
                    btn.setStyle(ArcaneButton.Style.SPELL_LOCKED);
                    btn.setMessage(Component.literal("🔒 " + spell.getDisplayName()));
                    btn.setRightTag("Ур." + spell.getRequiredWizardLevel());
                    btn.active = false;
                } else {
                    btn.setStyle(ArcaneButton.Style.SPELL_AVAILABLE);
                    btn.setMessage(Component.literal("✦ " + spell.getDisplayName()));
                    btn.setRightTag(spell.getCost() + " очк");
                    btn.active = data.points() >= spell.getCost();
                }
            }
        }
    }

    @Override
    protected void renderBg(GuiGraphics gg, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        float timeSec = (System.currentTimeMillis() % 60000L) / 1000.0f;

        MagicSchool school = getCurrentSchool();
        boolean isIce = school == MagicSchool.ICE;
        boolean isAwIce = school == MagicSchool.ICE_AWAKENED;
        boolean isAwFire = school == MagicSchool.FIRE_AWAKENED;
        boolean isAwGrav = school == MagicSchool.GRAVITY_AWAKENED;
        boolean isSlime = school == MagicSchool.SLIME;
        boolean isGrav = school == MagicSchool.GRAVITY;
        boolean isAsh = school == MagicSchool.ASH;
        boolean isCloud = school == MagicSchool.CLOUD;
        boolean isAwCloud = school == MagicSchool.CLOUD_AWAKENED;
        boolean isEarth = school == MagicSchool.EARTH;
        boolean isVoid = school == MagicSchool.VOID;
        boolean isStars = school == MagicSchool.STARS;
        boolean isRunes = school == MagicSchool.RUNES;
        boolean isTime = school == MagicSchool.TIME;
        boolean isGolem = school == MagicSchool.GOLEM;
        boolean isLight = school == MagicSchool.LIGHTNING;
        boolean isIllu  = school == MagicSchool.ILLUSION;
        boolean isDeath = school == MagicSchool.DEATH;

        int outerBorder = isAwGrav ? 0xFFD08CFF : (isAwFire ? 0xFFFF6B1A : (isAwIce ? 0xFF8CF6FF : (isAwCloud ? 0xFFFFE678 : (isDeath ? 0xFFC8D8EC : (isIllu ? 0xFFEA6BFF : (isLight ? 0xFF38D4FF : (isRunes ? 0xFF38F5B0 : (isTime ? 0xFFE8C872 : (isGolem ? 0xFFE89B4C : (isStars ? 0xFFFFD866 : (isVoid ? 0xFFFF2E88 : (isGrav ? 0xFFBA6EFF : (isSlime ? 0xFF42F075 : (isCloud ? 0xFFBCE4FF : (isEarth ? 0xFFD49A42 : (isIce ? 0xFF66D9FF : (isAsh ? 0xFFE07A48 : 0xFFE2A83B)))))))))))))))));
        int innerBorder = isAwGrav ? 0xFF4C1D7A : (isAwFire ? 0xFF7A1C0A : (isAwIce ? 0xFF1D628C : (isAwCloud ? 0xFF2B5B8F : (isDeath ? 0xFF3A4458 : (isIllu ? 0xFF5D2A8A : (isLight ? 0xFF244C8A : (isRunes ? 0xFF1A5945 : (isTime ? 0xFF285C5E : (isGolem ? 0xFF634022 : (isStars ? 0xFF284785 : (isVoid ? 0xFF5C1238 : (isGrav ? 0xFF4B2478 : (isSlime ? 0xFF1E6337 : (isCloud ? 0xFF3E5E8A : (isEarth ? 0xFF5C4524 : (isIce ? 0xFF285880 : (isAsh ? 0xFF4F3B36 : 0xFF5A387D)))))))))))))))));
        int cornerCol   = isAwGrav ? 0xFFFFE680 : (isAwFire ? 0xFFFFE880 : (isAwIce ? 0xFFE8FDFF : (isAwCloud ? 0xFF78E6FF : (isDeath ? 0xFFF0F6FF : (isIllu ? 0xFF7CF7FF : (isLight ? 0xFFD4B8FF : (isRunes ? 0xFFFFE066 : (isTime ? 0xFF5CE6DC : (isGolem ? 0xFF4CE8FF : (isStars ? 0xFF70CCFF : (isVoid ? 0xFF54F5FF : (isGrav ? 0xFFFFE8B5 : (isSlime ? 0xFFC4FFD4 : (isCloud ? 0xFFFFF2B2 : (isEarth ? 0xFFFFDC88 : (isIce ? 0xFFD9FAFF : (isAsh ? 0xFFFFCEB0 : 0xFFFFE28A)))))))))))))))));
        int moteRgb     = isAwGrav ? 0xC084FC   : (isAwFire ? 0xFF6B1A   : (isAwIce ? 0x7CF4FF   : (isAwCloud ? 0xFFE678   : (isDeath ? 0xC8D8EC   : (isIllu ? 0xEA6BFF   : (isLight ? 0x38D4FF   : (isRunes ? 0x38F5B0   : (isTime ? 0xE8C872   : (isGolem ? 0xE89B4C   : (isStars ? 0xFFD866   : (isVoid ? 0xFF2E88   : (isGrav ? 0xC075FF   : (isSlime ? 0x39E66B   : (isCloud ? 0xCBEAFF   : (isEarth ? 0xD49A42   : (isIce ? 0x5CE1FF   : (isAsh ? 0xE07A48   : 0xFFA234)))))))))))))))));
        int headerTop   = isAwGrav ? 0xFF210B42 : (isAwFire ? 0xFF471208 : (isAwIce ? 0xFF0A2A4D : (isAwCloud ? 0xFF2E2A12 : (isDeath ? 0xFF141822 : (isIllu ? 0xFF2E104D : (isLight ? 0xFF0C1F4A : (isRunes ? 0xFF0A2922 : (isTime ? 0xFF2C2210 : (isGolem ? 0xFF2E1E10 : (isStars ? 0xFF0E1D45 : (isVoid ? 0xFF1A0518 : (isGrav ? 0xFF241042 : (isSlime ? 0xFF0D2E1B : (isCloud ? 0xFF1E3252 : (isEarth ? 0xFF2E2212 : (isIce ? 0xFF102840 : (isAsh ? 0xFF261E1E : 0xFF2B1842)))))))))))))))));
        int headerBot   = isAwGrav ? 0xFF090214 : (isAwFire ? 0xFF1F0604 : (isAwIce ? 0xFF041428 : (isAwCloud ? 0xFF101D38 : (isDeath ? 0xFF07090E : (isIllu ? 0xFF150726 : (isLight ? 0xFF060E26 : (isRunes ? 0xFF041410 : (isTime ? 0xFF0E1B24 : (isGolem ? 0xFF170F08 : (isStars ? 0xFF070E24 : (isVoid ? 0xFF07010A : (isGrav ? 0xFF110621 : (isSlime ? 0xFF071A10 : (isCloud ? 0xFF101A2E : (isEarth ? 0xFF171108 : (isIce ? 0xFF0A192B : (isAsh ? 0xFF141010 : 0xFF1A0F2B)))))))))))))))));

        // Внешний ореол
        gg.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, 0x5506040C);
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF4120D1F, 0xF408050E);

        // Плавающие арканные частицы на фоне окна!
        ArcaneUiUtils.drawFloatingMotes(gg, x, y + 22, imageWidth, 118, timeSec, moteRgb, 16);

        gg.renderOutline(x, y, imageWidth, imageHeight, outerBorder);
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, innerBorder);
        ArcaneUiUtils.drawOrnateCorners(gg, x, y, imageWidth, imageHeight, cornerCol, 9);

        // Заголовочная полоса
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 22, headerTop, headerBot);
        gg.fill(x + 4, y + 22, x + imageWidth - 4, y + 23, isAwGrav ? 0xBBD08CFF : (isAwFire ? 0xBBFF6B1A : (isAwIce ? 0xBB8CF6FF : (isAwCloud ? 0xBBFFE678 : (isDeath ? 0xBBC8D8EC : (isIllu ? 0xBBEA6BFF : (isLight ? 0xBB38D4FF : (isRunes ? 0xBB38F5B0 : (isTime ? 0xBBE8C872 : (isGolem ? 0xBBE89B4C : (isStars ? 0xBBFFD866 : (isVoid ? 0xBBFF2E88 : (isGrav ? 0xBBBA6EFF : (isSlime ? 0xBB39E66B : (isCloud ? 0xBBBCE4FF : (isEarth ? 0xBBD49A42 : (isIce ? 0xBB5CE1FF : (isAsh ? 0xBBE07A48 : 0xBBEE9A2C))))))))))))))))));

        // Левая панель слотов
        gg.fill(x + 8, y + 26, x + 56, y + 136, 0x99100A1A);
        gg.renderOutline(x + 8, y + 26, 48, 110, innerBorder);

        drawSlotFrame(gg, x + 23, y + 41, outerBorder);
        drawSlotFrame(gg, x + 23, y + 89, 0xFF9C59D1);

        // Полоска опыта Волшебника под заголовком школы
        WizardData wData = ClientWizardState.get();
        int wx = x + 64;
        int wy = y + 46;
        int ww = 92;
        if (school != MagicSchool.NONE) {
            gg.fill(wx, wy, wx + ww, wy + 4, 0xFF0A0612);
            int fill = Math.round((ww - 2) * wData.getLevelProgress());
            if (fill > 0) {
                gg.fillGradient(wx + 1, wy + 1, wx + 1 + fill, wy + 3, 0xFF7CE8FF, 0xFFB070FF);
            }
        }

        gg.fill(x + 12, y + 140, x + imageWidth - 12, y + 141, isAwGrav ? 0x55D08CFF : (isAwFire ? 0x55FF6B1A : (isAwIce ? 0x558CF6FF : (isAwCloud ? 0x55FFE678 : (isDeath ? 0x55C8D8EC : (isIllu ? 0x55EA6BFF : (isLight ? 0x5538D4FF : (isRunes ? 0x5538F5B0 : (isTime ? 0x55E8C872 : (isGolem ? 0x55E89B4C : (isStars ? 0x55FFD866 : (isVoid ? 0x55FF2E88 : (isGrav ? 0x55BA6EFF : (isSlime ? 0x5539E66B : (isCloud ? 0x55BCE4FF : (isEarth ? 0x55D49A42 : (isIce ? 0x555CE1FF : (isAsh ? 0x55E07A48 : 0x55D99B38))))))))))))))))));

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
                gg.drawString(this.font, "Шансы выпадения школ:", 68, 68, 0xFFE294, true);
                List<MagicSchool> allSchools = MagicSchool.getAllDefinedSchools();
                int cols = 3;
                int colStep = 82;
                int rows = (allSchools.size() + cols - 1) / cols;
                int rowStep = rows >= 6 ? 9 : 10;
                for (int i = 0; i < allSchools.size(); i++) {
                    MagicSchool s = allSchools.get(i);
                    int col = i / rows;
                    int row = i % rows;
                    boolean unlocked = s.isUnlockedFor(wData);
                    String line;
                    int textCol;
                    if (!unlocked) {
                        line = "🔒 ??? (Тайн.)";
                        textCol = 0xFF73828A;
                    } else {
                        String shortName = s.getDisplayName().replace("Школа ", "");
                        if (shortName.length() > 9) shortName = shortName.substring(0, 8) + ".";
                        line = String.format(Locale.ROOT, "•%s %.0f%%", shortName, s.getDropChancePercent(wData));
                        textCol = s.getColorHex();
                    }
                    gg.drawString(this.font, line, 66 + col * colStep, 78 + row * rowStep, textCol, false);
                }
                if (data.rerollCount() > 0) {
                    gg.drawString(this.font, "Повторная крутка #" + data.rerollCount() + ": "
                                    + data.getRollXpCost() + " ур. XP + " + data.getRollDiamondCost() + " Алм.",
                            66, 78 + rows * rowStep + 2, 0xFF99DD, false);
                }
            }
        } else {
            gg.drawString(this.font, "Положите Гримуар в слот «Том»", 68, 72, 0xB8ABC9, false);
            var lp = minecraft != null ? minecraft.player : null;
            int pct = Math.round((ArcaneEquipmentHelper.getEffectiveDamageMultiplier(lp, wData) - 1.0f) * 100.0f);
            int maxMp = Math.round(ArcaneEquipmentHelper.getEffectiveMaxMana(lp, wData));
            gg.drawString(this.font, "Ранг: " + wData.getRankTitle() + " (Ур." + wData.level()
                    + ", сила +" + pct + "%, мана " + maxMp + ")", 68, 88, wData.getRankColorHex(), false);
            gg.drawString(this.font, "Опыт мага начисляется за бой и комбо!", 68, 102, 0x86789E, false);
            gg.drawString(this.font, "Катализаторы: Аметист, Лазурит, Алмаз, Эхо, Звезда", 68, 116, 0x6D6185, false);
        }

        gg.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0xA89DB8, false);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        renderTooltip(gg, mouseX, mouseY);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        ItemStack catalyst = menu.blockEntity.getCatalyst();
        GrimoireData data = (!grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem)
                ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;
        WizardData wData = ClientWizardState.get();

        // Тултип кнопки крутки
        if (rollButton != null && rollButton.visible && rollButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("✦ Пробуждение Гримуара").withStyle(ChatFormatting.GOLD));
            if (data.rerollCount() == 0) {
                if (wData.hasBoundSchool()) {
                    lines.add(Component.literal("Ваша закреплённая школа: " + wData.getBoundSchool().getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
                    lines.add(Component.literal("Новые Гримуары получают ту же школу (анти-абуз).").withStyle(ChatFormatting.GRAY));
                    lines.add(Component.literal("Для смены школы используйте «✖ Сброс» в Алтаре.").withStyle(ChatFormatting.YELLOW));
                } else {
                    lines.add(Component.literal("Первая крутка бесплатна (+1 стартовое очко).").withStyle(ChatFormatting.GREEN));
                }
            } else {
                lines.add(Component.literal("Повторная крутка #" + data.rerollCount() + " (анти-абуз):").withStyle(ChatFormatting.LIGHT_PURPLE));
                lines.add(Component.literal("Цена: " + data.getRollXpCost() + " ур. XP + "
                        + data.getRollDiamondCost() + " Алм. (в слот Ресурс)").withStyle(ChatFormatting.AQUA));
            }
            lines.add(Component.literal("Шансы школ:").withStyle(ChatFormatting.GRAY));
            for (MagicSchool s : MagicSchool.getAllDefinedSchools()) {
                if (!s.isUnlockedFor(wData)) {
                    lines.add(Component.literal(" 🔒 ??? [Тайная] — " + s.getUnlockHint())
                            .withStyle(ChatFormatting.DARK_AQUA));
                } else {
                    String pct = String.format(Locale.ROOT, "%.0f%%", s.getDropChancePercent(wData));
                    ChatFormatting cf = s == MagicSchool.RUNES ? ChatFormatting.GREEN
                            : (s == MagicSchool.TIME ? ChatFormatting.YELLOW
                            : (s == MagicSchool.GOLEM ? ChatFormatting.GOLD
                            : (s == MagicSchool.DEATH ? ChatFormatting.GRAY : (s == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE
                            : ((s == MagicSchool.GRAVITY || s == MagicSchool.ILLUSION) ? ChatFormatting.LIGHT_PURPLE
                            : (s == MagicSchool.SLIME ? ChatFormatting.GREEN
                            : (s == MagicSchool.CLOUD ? ChatFormatting.WHITE
                            : (s == MagicSchool.LIGHTNING || s == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.YELLOW))))))));
                    lines.add(Component.literal(" • " + s.getDisplayName() + " [" + s.getRarity().getLabel() + "] — " + pct)
                            .withStyle(cf));
                }
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Тултип кнопки поглощения катализатора (показывает прогрессивную цену!)
        if (infuseButton != null && infuseButton.visible && infuseButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("⚡ Вливание очков магии").withStyle(ChatFormatting.AQUA));
            if (!catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst)) {
                int xp = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst, data);
                int items = ArcaneAltarBlockEntity.getCatalystItemCost(catalyst, data);
                int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
                lines.add(Component.literal("Даст: +" + pts + " очк. магии").withStyle(ChatFormatting.GREEN));
                lines.add(Component.literal("Требуется: " + xp + " ур. XP + " + items + " шт. ресурса").withStyle(ChatFormatting.YELLOW));
                lines.add(Component.literal("Цена растёт с каждым вливанием (влито: " + data.totalPointsInfused() + ")").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.literal("Положите катализатор в слот «Ресурс»:").withStyle(ChatFormatting.GRAY));
                lines.add(Component.literal(" • Аметист / Лазурит / Порошок: +1 очко").withStyle(ChatFormatting.WHITE));
                lines.add(Component.literal(" • Алмаз: +2 очка | Осколок эха: +3 | Звезда Незера: +6").withStyle(ChatFormatting.AQUA));
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Тултип кнопки сброса
        if (purgeButton != null && purgeButton.visible && purgeButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("✖ Удалить школу из Гримуара").withStyle(ChatFormatting.RED));
            lines.add(Component.literal("Сбросит текущую школу и её заклинания.").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Непотраченные очки магии сохранятся.").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("Цена удаления: " + GrimoireData.PURGE_XP_COST + " ур. XP + "
                    + GrimoireData.PURGE_DIAMOND_COST + " Алмаз").withStyle(ChatFormatting.YELLOW));
            lines.add(Component.literal("Следующая крутка: " + data.getNextRollXpCostAfterPurge()
                    + " ур. XP + " + data.getNextRollDiamondCostAfterPurge() + " Алм.").withStyle(ChatFormatting.LIGHT_PURPLE));
            if (purgeConfirmTicks > 0) {
                lines.add(Component.literal("Нажмите ещё раз для подтверждения!").withStyle(ChatFormatting.RED));
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        // Тултип заклинаний (с ценой маны, тиром, КД и уровнем мага)
        for (int i = 0; i < spellButtons.size(); i++) {
            ArcaneButton btn = spellButtons.get(i);
            if (btn.visible && btn.isHoveredOrFocused()) {
                Spell spell = displayedSpells.get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("✦ " + spell.getDisplayName() + " [Тир " + spell.getTierRoman() + "]")
                        .withStyle(spell.getSchool() == MagicSchool.DEATH ? ChatFormatting.GRAY : (spell.getSchool() == MagicSchool.VOID ? ChatFormatting.DARK_PURPLE : ((spell.getSchool() == MagicSchool.GRAVITY || spell.getSchool() == MagicSchool.GRAVITY_AWAKENED || spell.getSchool() == MagicSchool.ILLUSION) ? ChatFormatting.LIGHT_PURPLE : (spell.getSchool() == MagicSchool.SLIME ? ChatFormatting.GREEN : (spell.getSchool() == MagicSchool.CLOUD ? ChatFormatting.WHITE : (spell.getSchool() == MagicSchool.LIGHTNING || spell.getSchool() == MagicSchool.ICE ? ChatFormatting.AQUA : ChatFormatting.GOLD)))))));
                lines.add(Component.literal(spell.getDescription()).withStyle(ChatFormatting.GRAY));
                String cdSec = String.format(Locale.ROOT, "%.1f", spell.getCooldownTicks() / 20.0f);
                lines.add(Component.literal("Мана: " + spell.getManaCost() + " MP  •  Перезарядка: " + cdSec + " сек.")
                        .withStyle(ChatFormatting.AQUA));

                if (data.hasSpell(spell)) {
                    lines.add(Component.literal("✔ Уже изучено").withStyle(ChatFormatting.GREEN));
                } else {
                    boolean levelOk = wData.level() >= spell.getRequiredWizardLevel();
                    lines.add(Component.literal("Требуется уровень мага: Ур. " + spell.getRequiredWizardLevel()
                                    + " (у вас Ур. " + wData.level() + ")")
                            .withStyle(levelOk ? ChatFormatting.GREEN : ChatFormatting.RED));
                    boolean canAfford = data.points() >= spell.getCost();
                    lines.add(Component.literal("Стоимость: " + spell.getCost() + " очк. магии")
                            .withStyle(canAfford ? ChatFormatting.YELLOW : ChatFormatting.RED));
                }
                gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
                break;
            }
        }
    }
}
