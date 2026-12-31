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
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ArcaneAltarScreen extends AbstractContainerScreen<ArcaneAltarMenu> {

    private record Palette(int outer, int inner, int corner, int mote, int headerTop, int headerBot) {}
    private record CatalystDisplay(Item item, String tag, String detail) {}

    private ArcaneButton rollButton;
    private ArcaneButton infuseButton;
    private ArcaneButton infuseAllButton;
    private ArcaneButton purgeButton;
    private final List<ArcaneButton> spellButtons = new ArrayList<>();
    private final List<Spell> displayedSpells = new ArrayList<>();
    private MagicSchool lastBuiltSchool = MagicSchool.NONE;
    private int purgeConfirmTicks = 0;

    public ArcaneAltarScreen(ArcaneAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 340;
        this.imageHeight = 236;
        this.inventoryLabelX = 89;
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

    private static Palette resolvePalette(MagicSchool school) {
        return switch (school) {
            case GRAVITY_AWAKENED -> new Palette(0xFFD08CFF, 0xFF4C1D7A, 0xFFFFE680, 0xC084FC, 0xFF210B42, 0xFF090214);
            case FIRE_AWAKENED    -> new Palette(0xFFFF6B1A, 0xFF7A1C0A, 0xFFFFE880, 0xFF6B1A, 0xFF471208, 0xFF1F0604);
            case ICE_AWAKENED     -> new Palette(0xFF8CF6FF, 0xFF1D628C, 0xFFE8FDFF, 0x7CF4FF, 0xFF0A2A4D, 0xFF041428);
            case CLOUD_AWAKENED   -> new Palette(0xFFFFE678, 0xFF2B5B8F, 0xFF78E6FF, 0xFFE678, 0xFF2E2A12, 0xFF101D38);
            case DEATH            -> new Palette(0xFFC8D8EC, 0xFF3A4458, 0xFFF0F6FF, 0xC8D8EC, 0xFF141822, 0xFF07090E);
            case ILLUSION         -> new Palette(0xFFEA6BFF, 0xFF5D2A8A, 0xFF7CF7FF, 0xEA6BFF, 0xFF2E104D, 0xFF150726);
            case LIGHTNING        -> new Palette(0xFF38D4FF, 0xFF244C8A, 0xFFD4B8FF, 0x38D4FF, 0xFF0C1F4A, 0xFF060E26);
            case RUNES            -> new Palette(0xFF38F5B0, 0xFF1A5945, 0xFFFFE066, 0x38F5B0, 0xFF0A2922, 0xFF041410);
            case TIME             -> new Palette(0xFFE8C872, 0xFF285C5E, 0xFF5CE6DC, 0xE8C872, 0xFF2C2210, 0xFF0E1B24);
            case GOLEM            -> new Palette(0xFFE89B4C, 0xFF634022, 0xFF4CE8FF, 0xE89B4C, 0xFF2E1E10, 0xFF170F08);
            case STARS            -> new Palette(0xFFFFD866, 0xFF284785, 0xFF70CCFF, 0xFFD866, 0xFF0E1D45, 0xFF070E24);
            case VOID             -> new Palette(0xFFFF2E88, 0xFF5C1238, 0xFF54F5FF, 0xFF2E88, 0xFF1A0518, 0xFF07010A);
            case GRAVITY          -> new Palette(0xFFBA6EFF, 0xFF4B2478, 0xFFFFE8B5, 0xC075FF, 0xFF241042, 0xFF110621);
            case SLIME            -> new Palette(0xFF42F075, 0xFF1E6337, 0xFFC4FFD4, 0x39E66B, 0xFF0D2E1B, 0xFF071A10);
            case CLOUD            -> new Palette(0xFFBCE4FF, 0xFF3E5E8A, 0xFFFFF2B2, 0xCBEAFF, 0xFF1E3252, 0xFF101A2E);
            case EARTH            -> new Palette(0xFFD49A42, 0xFF5C4524, 0xFFFFDC88, 0xD49A42, 0xFF2E2212, 0xFF171108);
            case ICE              -> new Palette(0xFF66D9FF, 0xFF285880, 0xFFD9FAFF, 0x5CE1FF, 0xFF102840, 0xFF0A192B);
            case ASH              -> new Palette(0xFFE07A48, 0xFF4F3B36, 0xFFFFCEB0, 0xE07A48, 0xFF261E1E, 0xFF141010);
            default               -> new Palette(0xFFE2A83B, 0xFF5A387D, 0xFFFFE28A, 0xFFA234, 0xFF2B1842, 0xFF1A0F2B);
        };
    }

    private static ArcaneButton.Style primaryStyleFor(MagicSchool school) {
        return switch (school) {
            case GRAVITY_AWAKENED -> ArcaneButton.Style.PRIMARY_GRAVITY_AWAKENED;
            case FIRE_AWAKENED    -> ArcaneButton.Style.PRIMARY_FIRE_AWAKENED;
            case ICE_AWAKENED     -> ArcaneButton.Style.PRIMARY_ICE_AWAKENED;
            case CLOUD_AWAKENED   -> ArcaneButton.Style.PRIMARY_CLOUD_AWAKENED;
            case RUNES            -> ArcaneButton.Style.PRIMARY_RUNES;
            case TIME             -> ArcaneButton.Style.PRIMARY_TIME;
            case GOLEM            -> ArcaneButton.Style.PRIMARY_GOLEM;
            case STARS            -> ArcaneButton.Style.PRIMARY_STARS;
            case VOID             -> ArcaneButton.Style.PRIMARY_VOID;
            case GRAVITY          -> ArcaneButton.Style.PRIMARY_GRAVITY;
            case SLIME            -> ArcaneButton.Style.PRIMARY_SLIME;
            case DEATH            -> ArcaneButton.Style.PRIMARY_DEATH;
            case ILLUSION         -> ArcaneButton.Style.PRIMARY_ILLUSION;
            case LIGHTNING        -> ArcaneButton.Style.PRIMARY_LIGHTNING;
            case CLOUD            -> ArcaneButton.Style.PRIMARY_CLOUD;
            case EARTH            -> ArcaneButton.Style.PRIMARY_EARTH;
            case ICE              -> ArcaneButton.Style.PRIMARY_ICE;
            case ASH              -> ArcaneButton.Style.PRIMARY_ASH;
            default               -> ArcaneButton.Style.PRIMARY_GOLD;
        };
    }

    private static ChatFormatting chatColorFor(MagicSchool s) {
        return switch (s) {
            case RUNES, SLIME -> ChatFormatting.GREEN;
            case TIME, STARS, CLOUD_AWAKENED, ASH, EARTH, FIRE, FIRE_AWAKENED, GOLEM -> ChatFormatting.GOLD;
            case DEATH -> ChatFormatting.GRAY;
            case VOID -> ChatFormatting.DARK_PURPLE;
            case GRAVITY, GRAVITY_AWAKENED, ILLUSION -> ChatFormatting.LIGHT_PURPLE;
            case CLOUD -> ChatFormatting.WHITE;
            case LIGHTNING, ICE, ICE_AWAKENED -> ChatFormatting.AQUA;
            default -> ChatFormatting.YELLOW;
        };
    }

    private List<CatalystDisplay> getShowcaseCatalysts() {
        return List.of(
                new CatalystDisplay(ModItems.AETHER_ESSENCE.get(), "1→+1", "1 шт. → +1 очко • 3 шт. → перекрутка"),
                new CatalystDisplay(Items.LAPIS_LAZULI, "3→+1", "3 шт. → +1 очко (также Светопыль/Порошок)"),
                new CatalystDisplay(Items.AMETHYST_SHARD, "3→+1", "3 шт. → +1 очко"),
                new CatalystDisplay(Items.ENDER_PEARL, "2→+1", "2 шт. → +1 очко (также Изумруд)"),
                new CatalystDisplay(Items.DIAMOND, "1→+2", "1 шт. → +2 очка • 1 шт. → перекрутка"),
                new CatalystDisplay(Items.ECHO_SHARD, "1→+4", "1 шт. → +4 очка"),
                new CatalystDisplay(Items.NETHER_STAR, "1→+10", "1 шт. → +10 очков")
        );
    }

    private void rebuildActionButtons(MagicSchool school) {
        clearWidgets();
        spellButtons.clear();
        displayedSpells.clear();
        lastBuiltSchool = school;
        purgeConfirmTicks = 0;

        int x = this.leftPos;
        int y = this.topPos;

        rollButton = addRenderableWidget(new ArcaneButton(x + 102, y + 32, 222, 19,
                Component.literal("✦ Пробудить школу"),
                btn -> PacketDistributor.sendToServer(
                        new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_ROLL_SCHOOL, "")))
                .setStyle(ArcaneButton.Style.PRIMARY_GOLD));

        ArcaneButton.Style pStyle = primaryStyleFor(school);
        infuseButton = addRenderableWidget(new ArcaneButton(x + 102, y + 40, 108, 16,
                Component.literal("⚡ Влить"),
                btn -> {
                    int act = Screen.hasShiftDown() ? AltarActionPayload.ACTION_INFUSE_ALL : AltarActionPayload.ACTION_INFUSE_POINTS;
                    PacketDistributor.sendToServer(new AltarActionPayload(menu.blockEntity.getBlockPos(), act, ""));
                })
                .setStyle(pStyle));

        infuseAllButton = addRenderableWidget(new ArcaneButton(x + 213, y + 40, 52, 16,
                Component.literal("⚡ Всё"),
                btn -> PacketDistributor.sendToServer(
                        new AltarActionPayload(menu.blockEntity.getBlockPos(), AltarActionPayload.ACTION_INFUSE_ALL, "")))
                .setStyle(pStyle));

        purgeButton = addRenderableWidget(new ArcaneButton(x + 268, y + 40, 56, 16,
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

        List<Spell> schoolSpells = school != MagicSchool.NONE ? Spell.bySchool(school) : List.of();
        int colW = 109;
        int gapX = 4;
        int rowH = 19;
        int gridX = x + 102;
        int gridY = y + 60;

        for (int i = 0; i < schoolSpells.size(); i++) {
            Spell spell = schoolSpells.get(i);
            displayedSpells.add(spell);
            int col = i % 2;
            int row = i / 2;
            ArcaneButton sBtn = addRenderableWidget(new ArcaneButton(
                    gridX + col * (colW + gapX), gridY + row * rowH, colW, 17,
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
        if (purgeConfirmTicks > 0) purgeConfirmTicks--;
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

        // 1) Кнопка крутки школы (показывается ТОЛЬКО если положен непробуждённый Гримуар)
        rollButton.visible = hasGrimoire && !awakened;
        if (rollButton.visible) {
            if (data.rerollCount() == 0) {
                if (wData.hasBoundSchool()) {
                    String shortSchool = wData.getBoundSchool().getDisplayName().replace("Школа ", "");
                    rollButton.setMessage(Component.literal("✦ Настроить: " + shortSchool));
                } else {
                    rollButton.setMessage(Component.literal("✦ Крутка школы (бесплатно)"));
                }
                rollButton.setRightTag("+1 очк");
                rollButton.active = true;
            } else {
                boolean canAfford = isCreative || ArcaneAltarBlockEntity.canAffordReroll(catalyst);
                rollButton.setMessage(Component.literal(isCreative
                        ? "✦ Новая крутка (Креатив)"
                        : "✦ Крутка (" + GrimoireData.REROLL_ESSENCE_COST + " Эсс. / " + GrimoireData.REROLL_DIAMOND_COST + " Алм.)"));
                rollButton.setRightTag("0 XP");
                rollButton.active = canAfford;
            }
        }

        // 2) Кнопки вливания очков (0 XP, фиксированная цена!)
        infuseButton.visible = awakened;
        boolean hasCatalyst = !catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst);
        if (hasCatalyst && awakened) {
            int itemsNeed = ArcaneAltarBlockEntity.getCatalystItemCost(catalyst, data);
            int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
            int batches = isCreative ? Math.max(1, catalyst.getCount() / itemsNeed) : ArcaneAltarBlockEntity.getAvailableBatches(catalyst, data);
            infuseButton.setMessage(Component.literal("⚡ +" + pts + " очк."));
            infuseButton.setRightTag(isCreative ? "∞" : (itemsNeed + " шт"));
            infuseButton.active = isCreative || batches >= 1;

            infuseAllButton.visible = true;
            infuseAllButton.active = batches >= 2;
            infuseAllButton.setMessage(Component.literal(batches >= 2 ? ("+" + (pts * batches)) : "Всё"));
            infuseAllButton.setRightTag(batches >= 2 ? "×" + batches : "");
        } else {
            infuseButton.setMessage(Component.literal("Нет ресурса"));
            infuseButton.setRightTag("");
            infuseButton.active = false;
            infuseAllButton.visible = awakened;
            infuseAllButton.active = false;
            infuseAllButton.setMessage(Component.literal("Всё"));
            infuseAllButton.setRightTag("");
        }

        // 3) Кнопка сброса школы (БЕСПЛАТНО + 100% возврат очков!)
        purgeButton.visible = awakened;
        if (awakened) {
            purgeButton.active = true;
            purgeButton.setMessage(Component.literal(purgeConfirmTicks > 0 ? "Точно?" : "✖ Сброс"));
            purgeButton.setRightTag("");
        }

        // 4) Сетка заклинаний 2x4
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
                    btn.setRightTag(spell.getCost() + "о");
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
        Palette pal = resolvePalette(school);
        ItemStack grimoire = menu.blockEntity.getGrimoire();
        ItemStack catalyst = menu.blockEntity.getCatalyst();
        boolean hasGrim = !grimoire.isEmpty();
        boolean hasCat = !catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst);

        // Внешняя тень и обсидиановое тело окна
        gg.fill(x - 3, y - 3, x + imageWidth + 3, y + imageHeight + 3, 0x6605030A);
        gg.fillGradient(x, y, x + imageWidth, y + imageHeight, 0xF5130D21, 0xF507040D);
        ArcaneUiUtils.drawFloatingMotes(gg, x, y + 22, imageWidth, imageHeight - 24, timeSec, pal.mote(), 20);

        gg.renderOutline(x, y, imageWidth, imageHeight, pal.outer());
        gg.renderOutline(x + 2, y + 2, imageWidth - 4, imageHeight - 4, pal.inner());
        ArcaneUiUtils.drawOrnateCorners(gg, x, y, imageWidth, imageHeight, pal.corner(), 10);

        // Шапка окна
        gg.fillGradient(x + 4, y + 4, x + imageWidth - 4, y + 22, pal.headerTop(), pal.headerBot());
        gg.fill(x + 4, y + 22, x + imageWidth - 4, y + 23, (0xCC << 24) | (pal.outer() & 0xFFFFFF));

        // Левая ритуальная панель-пьедестал
        gg.fillGradient(x + 10, y + 26, x + 90, y + 140, 0xAA160F24, 0xAA0A0612);
        gg.renderOutline(x + 10, y + 26, 80, 114, pal.inner());
        ArcaneUiUtils.drawOrnateCorners(gg, x + 10, y + 26, 80, 114, (0xAA << 24) | (pal.corner() & 0xFFFFFF), 5);

        // Пульсирующий энергетический канал между слотами Гримуара и Ресурса
        float pulse = 0.5f + 0.5f * (float) Math.sin(timeSec * 4.2f);
        int conduitAlpha = (hasGrim && hasCat) ? (int) (130 + 95 * pulse) : 45;
        gg.fill(x + 49, y + 66, x + 51, y + 96, (conduitAlpha << 24) | (pal.corner() & 0xFFFFFF));

        // Вращающиеся рунические кольца вокруг слотов Гримуара (50, 56) и Ресурса (50, 106)
        int ringColA = ((hasGrim ? 185 : 75) << 24) | (pal.outer() & 0xFFFFFF);
        int ringColB = ((hasCat ? 185 : 75) << 24) | (pal.corner() & 0xFFFFFF);
        ArcaneUiUtils.drawDashedArcRing(gg, x + 50.0f, y + 56.0f, 12.5f, 14.5f, 10, timeSec * (hasGrim ? 1.1f : 0.35f), ringColA);
        ArcaneUiUtils.drawDashedArcRing(gg, x + 50.0f, y + 106.0f, 12.5f, 14.5f, 10, -timeSec * (hasCat ? 1.2f : 0.35f), ringColB);

        drawSlotFrame(gg, x + 41, y + 47, pal.outer());
        drawSlotFrame(gg, x + 41, y + 97, hasCat ? pal.corner() : 0xFF8B58C4);

        // Плашка статуса очков / цены внизу левого пьедестала
        gg.fill(x + 15, y + 122, x + 85, y + 135, 0xCC090612);
        gg.renderOutline(x + 15, y + 122, 70, 13, (0x88 << 24) | (pal.outer() & 0xFFFFFF));

        // Правая основная панель
        gg.fillGradient(x + 96, y + 26, x + 330, y + 140, 0xAA160F24, 0xAA0A0612);
        gg.renderOutline(x + 96, y + 26, 234, 114, pal.inner());
        ArcaneUiUtils.drawOrnateCorners(gg, x + 96, y + 26, 234, 114, (0xAA << 24) | (pal.corner() & 0xFFFFFF), 5);

        // Внутренний декор правой панели для пустого Гримуара
        if (!hasGrim) {
            gg.fillGradient(x + 102, y + 32, x + 324, y + 77, 0x991E1430, 0x990D0818);
            gg.renderOutline(x + 102, y + 32, 222, 45, (0x88 << 24) | (pal.outer() & 0xFFFFFF));

            WizardData wData = ClientWizardState.get();
            int bx = x + 108, by = y + 58, bw = 210;
            gg.fill(bx, by, bx + bw, by + 5, 0xFF080510);
            int fill = Math.round((bw - 2) * wData.getLevelProgress());
            if (fill > 0) {
                gg.fillGradient(bx + 1, by + 1, bx + 1 + fill, by + 4, 0xFF7CE8FF, 0xFFB070FF);
            }

            // Рамки 7 катализаторов
            for (int i = 0; i < 7; i++) {
                int ix = x + 111 + i * 31;
                int iy = y + 95;
                drawSlotFrame(gg, ix - 1, iy - 1, i == 0 ? 0xFF5CE6FF : 0xFF5B4875);
            }
        } else if (school != MagicSchool.NONE) {
            // Тонкая полоска прогресса Мага под названием школы
            WizardData wData = ClientWizardState.get();
            int bx = x + 102, by = y + 37, bw = 222;
            gg.fill(bx, by, bx + bw, by + 2, 0x88080510);
            int fill = Math.round(bw * wData.getLevelProgress());
            if (fill > 0) {
                gg.fillGradient(bx, by, bx + fill, by + 2, 0xFF7CE8FF, pal.corner());
            }
        }

        // Разделитель и общая рамка инвентаря
        gg.fill(x + 12, y + 143, x + imageWidth - 12, y + 144, (0x55 << 24) | (pal.outer() & 0xFFFFFF));
        gg.fill(x + 83, y + 148, x + 257, y + 232, 0x88090610);
        gg.renderOutline(x + 83, y + 148, 174, 84, (0x66 << 24) | (pal.inner() & 0xFFFFFF));

        int invX = x + 88;
        int invY = y + 153;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(gg, invX + col * 18, invY + row * 18, 0xFF473A59);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(gg, invX + col * 18, invY + 58, 0xFF6B5487);
        }
    }

    private void drawSlotFrame(GuiGraphics gg, int sx, int sy, int borderColor) {
        gg.fill(sx, sy, sx + 18, sy + 18, 0xFF0A0710);
        gg.fill(sx + 1, sy + 1, sx + 17, sy + 2, 0xFF040208);
        gg.fill(sx + 1, sy + 1, sx + 2, sy + 17, 0xFF040208);
        gg.renderOutline(sx, sy, 18, 18, borderColor);
    }

    @Override
    protected void renderLabels(GuiGraphics gg, int mouseX, int mouseY) {
        WizardData wData = ClientWizardState.get();
        gg.drawCenteredString(this.font, Component.literal("✦ АЛТАРЬ АРКАНЫ ✦"), imageWidth / 2, 9, 0xFFFFE07D);

        String wizBadge = "Ур." + wData.level() + " " + wData.getRankTitle();
        gg.drawString(this.font, wizBadge, imageWidth - this.font.width(wizBadge) - 10, 9, wData.getRankColorHex(), true);

        gg.drawCenteredString(this.font, "Гримуар", 50, 32, 0xFFF0B84A);
        gg.drawCenteredString(this.font, "Ресурс", 50, 82, 0xFFC690F5);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        boolean hasGrim = !grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem;
        if (!hasGrim) {
            gg.drawCenteredString(this.font, "0 XP • Ресурсы", 50, 125, 0xFF7BFFAA);

            var lp = minecraft != null ? minecraft.player : null;
            int pct = Math.round((ArcaneEquipmentHelper.getEffectiveDamageMultiplier(lp, wData) - 1.0f) * 100.0f);
            int maxMp = Math.round(ArcaneEquipmentHelper.getEffectiveMaxMana(lp, wData));
            String regen = String.format(Locale.ROOT, "%.1f", ArcaneEquipmentHelper.getEffectiveManaRegen(lp, wData));

            gg.drawCenteredString(this.font, "Положите Гримуар в слот слева", 213, 36, 0xFFFFE8A6);
            gg.drawCenteredString(this.font, wData.getRankTitle() + " • Ур. " + wData.level() + "/" + WizardData.MAX_LEVEL, 213, 47, wData.getRankColorHex());
            gg.drawCenteredString(this.font, "Сила +" + pct + "%  •  Мана " + maxMp + "  •  " + regen + "/с", 213, 66, 0xFFD0C4E8);

            gg.drawCenteredString(this.font, "Катализаторы (без опыта, цена не растёт):", 213, 83, 0xFF9CE8FF);
            List<CatalystDisplay> list = getShowcaseCatalysts();
            for (int i = 0; i < list.size(); i++) {
                gg.drawCenteredString(this.font, list.get(i).tag(), 119 + i * 31, 115, i == 0 ? 0xFF66F2FF : 0xFFE8DCA8);
            }
            gg.drawCenteredString(this.font, "Эссенция падает с мобов, боссов и за уровни Мага", 213, 128, 0xFF8B7EA6);
            return;
        }

        GrimoireData data = GrimoireItem.getData(grimoire);
        if (data.isAwakened()) {
            MagicSchool school = data.getSchool();
            gg.drawCenteredString(this.font, "✦ " + data.points() + " очк.", 50, 125, 0xFF66EEFF);

            String progressStr = data.unlockedSpells().size() + "/8";
            int progW = this.font.width(progressStr);
            String titleStr = this.font.plainSubstrByWidth(school.getDisplayName(), 216 - progW);
            gg.drawString(this.font, titleStr, 102, 28, 0xFF000000 | school.getColorHex(), true);
            gg.drawString(this.font, progressStr, 324 - progW, 28, 0xFF84FF9E, false);
        } else {
            String leftNote = data.rerollCount() == 0 ? "Бесплатно" : (GrimoireData.REROLL_DIAMOND_COST + " Алм / " + GrimoireData.REROLL_ESSENCE_COST + " Эсс");
            gg.drawCenteredString(this.font, leftNote, 50, 125, data.rerollCount() == 0 ? 0xFF7BFFAA : 0xFFFFB8EE);

            gg.drawString(this.font, "Шансы выпадения школ:", 102, 55, 0xFFFFE294, true);
            List<MagicSchool> allSchools = MagicSchool.getAllDefinedSchools();
            int cols = 3;
            int colStep = 74;
            int rows = (allSchools.size() + cols - 1) / cols;
            int rowStep = rows >= 6 ? 10 : 12;
            for (int i = 0; i < allSchools.size(); i++) {
                MagicSchool s = allSchools.get(i);
                int col = i / rows;
                int row = i % rows;
                int sx = 102 + col * colStep;
                int sy = 67 + row * rowStep;
                boolean unlocked = s.isUnlockedFor(wData);
                int barCol = unlocked ? (0xFF000000 | s.getColorHex()) : 0xFF55626B;
                gg.fill(sx, sy + 1, sx + 2, sy + 8, barCol);
                String line;
                int textCol;
                if (!unlocked) {
                    line = "🔒 ???";
                    textCol = 0xFF7A8B94;
                } else {
                    String shortName = s.getDisplayName().replace("Школа ", "");
                    if (shortName.length() > 8) shortName = shortName.substring(0, 7) + ".";
                    line = String.format(Locale.ROOT, "%s %.0f%%", shortName, s.getDropChancePercent(wData));
                    textCol = 0xFF000000 | s.getColorHex();
                }
                gg.drawString(this.font, line, sx + 4, sy, textCol, false);
            }
            gg.drawCenteredString(this.font, "Перекрутка: 3 Эссенции или 1 Алмаз (0 XP) • 100% возврат", 213, 129, 0xFFA698C2);
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);

        ItemStack grimoire = menu.blockEntity.getGrimoire();
        boolean hasGrim = !grimoire.isEmpty() && grimoire.getItem() instanceof GrimoireItem;
        GrimoireData data = hasGrim ? GrimoireItem.getData(grimoire) : GrimoireData.EMPTY;
        WizardData wData = ClientWizardState.get();

        // Рендер иконок катализаторов, когда Гримуар ещё не вставлен
        if (!hasGrim) {
            List<CatalystDisplay> list = getShowcaseCatalysts();
            for (int i = 0; i < list.size(); i++) {
                CatalystDisplay cd = list.get(i);
                int ix = this.leftPos + 111 + i * 31;
                int iy = this.topPos + 95;
                gg.renderItem(new ItemStack(cd.item()), ix, iy);
                if (mouseX >= ix - 2 && mouseX <= ix + 18 && mouseY >= iy - 2 && mouseY <= iy + 18) {
                    List<Component> tip = List.of(
                            cd.item().getDescription().copy().withStyle(i == 0 ? ChatFormatting.AQUA : ChatFormatting.GOLD),
                            Component.literal(cd.detail()).withStyle(ChatFormatting.GRAY),
                            Component.literal("Ванильный опыт не тратится!").withStyle(ChatFormatting.GREEN)
                    );
                    gg.renderComponentTooltip(this.font, tip, mouseX, mouseY);
                    return;
                }
            }
        } else if (!data.isAwakened()) {
            // Тултипы при наведении на любую школу в сетке шансов
            List<MagicSchool> allSchools = MagicSchool.getAllDefinedSchools();
            int cols = 3;
            int colStep = 74;
            int rows = (allSchools.size() + cols - 1) / cols;
            int rowStep = rows >= 6 ? 10 : 12;
            for (int i = 0; i < allSchools.size(); i++) {
                MagicSchool s = allSchools.get(i);
                int col = i / rows;
                int row = i % rows;
                int sx = this.leftPos + 102 + col * colStep;
                int sy = this.topPos + 67 + row * rowStep;
                if (mouseX >= sx && mouseX <= sx + 70 && mouseY >= sy && mouseY <= sy + rowStep) {
                    List<Component> tip = new ArrayList<>();
                    if (!s.isUnlockedFor(wData)) {
                        tip.add(Component.literal("🔒 Тайная школа (закрыта)").withStyle(ChatFormatting.DARK_AQUA));
                        tip.add(Component.literal("Как открыть: " + s.getUnlockHint()).withStyle(ChatFormatting.YELLOW));
                    } else {
                        String pct = String.format(Locale.ROOT, "%.1f%%", s.getDropChancePercent(wData));
                        tip.add(Component.literal("✦ " + s.getDisplayName()).withStyle(chatColorFor(s)));
                        tip.add(Component.literal("Редкость: " + s.getRarity().getLabel() + " • Шанс: " + pct).withStyle(ChatFormatting.GRAY));
                        if (s.canBeAwakened()) {
                            tip.add(Component.literal("★ Можно пробудить на Пробуждающем Алтаре!").withStyle(ChatFormatting.GOLD));
                        }
                    }
                    gg.renderComponentTooltip(this.font, tip, mouseX, mouseY);
                    return;
                }
            }
        }

        renderTooltip(gg, mouseX, mouseY);
        ItemStack catalyst = menu.blockEntity.getCatalyst();

        if (rollButton != null && rollButton.visible && rollButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("✦ Пробуждение Гримуара").withStyle(ChatFormatting.GOLD));
            if (data.rerollCount() == 0) {
                if (wData.hasBoundSchool()) {
                    lines.add(Component.literal("Ваша закреплённая школа: " + wData.getBoundSchool().getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
                    lines.add(Component.literal("Для смены нажмите «✖ Сброс» (бесплатно) после пробуждения.").withStyle(ChatFormatting.YELLOW));
                } else {
                    lines.add(Component.literal("Первая крутка бесплатна (+1 стартовое очко).").withStyle(ChatFormatting.GREEN));
                }
            } else {
                lines.add(Component.literal("Новая крутка #" + data.rerollCount() + " (0 XP!)").withStyle(ChatFormatting.GREEN));
                lines.add(Component.literal("Положите в слот «Ресурс»: " + GrimoireData.REROLL_ESSENCE_COST
                        + " Эфирной Эссенции ИЛИ " + GrimoireData.REROLL_DIAMOND_COST + " Алмаз.").withStyle(ChatFormatting.AQUA));
            }
            lines.add(Component.literal("Наведите на школу ниже, чтобы узнать шанс и условие открытия.").withStyle(ChatFormatting.GRAY));
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        if ((infuseButton != null && infuseButton.visible && infuseButton.isHoveredOrFocused())
                || (infuseAllButton != null && infuseAllButton.visible && infuseAllButton.isHoveredOrFocused())) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("⚡ Вливание очков магии (0 XP!)").withStyle(ChatFormatting.AQUA));
            if (!catalyst.isEmpty() && ArcaneAltarBlockEntity.isCatalyst(catalyst)) {
                int items = ArcaneAltarBlockEntity.getCatalystItemCost(catalyst, data);
                int pts = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);
                int batches = ArcaneAltarBlockEntity.getAvailableBatches(catalyst, data);
                lines.add(Component.literal("1 вливание: " + items + " шт. → +" + pts + " очк.").withStyle(ChatFormatting.GREEN));
                if (batches >= 2) {
                    lines.add(Component.literal("Всё сразу (" + (items * batches) + " шт.) → +" + (pts * batches) + " очк.").withStyle(ChatFormatting.YELLOW));
                }
                lines.add(Component.literal("Цена фиксирована и больше не растёт!").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.literal("Положите ресурс в слот «Ресурс» (цена не растёт):").withStyle(ChatFormatting.GRAY));
                lines.add(Component.literal(" • Эфирная Эссенция: 1 шт. → +1 очко").withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal(" • Лазурит / Аметист / Порошок / Светопыль: 3 → +1").withStyle(ChatFormatting.WHITE));
                lines.add(Component.literal(" • Жемчуг Края / Изумруд: 2 → +1").withStyle(ChatFormatting.WHITE));
                lines.add(Component.literal(" • Алмаз: 1 → +2  |  Эхо: 1 → +4  |  Звезда Незера: 1 → +10").withStyle(ChatFormatting.GOLD));
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        if (purgeButton != null && purgeButton.visible && purgeButton.isHoveredOrFocused()) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.literal("✖ Сбросить школу (БЕСПЛАТНО)").withStyle(ChatFormatting.RED));
            lines.add(Component.literal("100% потраченных очков заклинаний вернутся в Гримуар!").withStyle(ChatFormatting.GREEN));
            lines.add(Component.literal("Цена следующей крутки: " + GrimoireData.REROLL_ESSENCE_COST
                    + " Эссенции или " + GrimoireData.REROLL_DIAMOND_COST + " Алмаз (0 XP).").withStyle(ChatFormatting.AQUA));
            if (purgeConfirmTicks > 0) {
                lines.add(Component.literal("Нажмите ещё раз для подтверждения!").withStyle(ChatFormatting.YELLOW));
            }
            gg.renderComponentTooltip(this.font, lines, mouseX, mouseY);
            return;
        }

        for (int i = 0; i < spellButtons.size(); i++) {
            ArcaneButton btn = spellButtons.get(i);
            if (btn.visible && btn.isHoveredOrFocused()) {
                Spell spell = displayedSpells.get(i);
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("✦ " + spell.getDisplayName() + " [Тир " + spell.getTierRoman() + "]")
                        .withStyle(chatColorFor(spell.getSchool())));
                lines.add(Component.literal(spell.getDescription()).withStyle(ChatFormatting.GRAY));
                String cdSec = String.format(Locale.ROOT, "%.1f", spell.getCooldownTicks() / 20.0f);
                lines.add(Component.literal("Мана: " + spell.getManaCost() + " MP  •  КД: " + cdSec + "с")
                        .withStyle(ChatFormatting.AQUA));
                if (data.hasSpell(spell)) {
                    lines.add(Component.literal("✔ Уже изучено").withStyle(ChatFormatting.GREEN));
                } else {
                    boolean levelOk = wData.level() >= spell.getRequiredWizardLevel();
                    lines.add(Component.literal("Уровень мага: Ур. " + spell.getRequiredWizardLevel()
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
