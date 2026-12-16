package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 4 уникальных 2-частных 3D-комплекта магической одежды (Голова + Мантия/Плащ, v0.29.0):
 * Совместимы с «Сапогами Небесного Зефира»!
 */
public class MagicalSetArmorItem extends ArmorItem {

    public enum ArmorSetKind {
        ASHEN_LICH,
        SOLAR_SERAPH,
        ASTRAL_ORACLE,
        GLACIAL_KNIGHT
    }

    private final ArmorSetKind setKind;

    public MagicalSetArmorItem(ArmorSetKind setKind, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.setKind = setKind;
    }

    public ArmorSetKind getSetKind() {
        return this.setKind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean isHead = (this.getType() == Type.HELMET);
        switch (setKind) {
            case ASHEN_LICH -> {
                tooltip.add(Component.literal("✦ Одеяние Повелителя Смерти [3D Корона & Мантия]").withStyle(ChatFormatting.GRAY));
                if (isHead) {
                    tooltip.add(Component.literal(" • +40 к макс. Мане • +20% реген • -10% КД").withStyle(ChatFormatting.AQUA));
                } else {
                    tooltip.add(Component.literal(" • +65 к макс. Мане • +25% реген • +18% урон магии • -10% расход").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Комплект (2/2): 10% магический вампиризм, +10% урона и иммунитет к Иссушению")
                        .withStyle(ChatFormatting.GOLD));
            }
            case SOLAR_SERAPH -> {
                tooltip.add(Component.literal("✦ Одеяние Солнечного Серафима [3D Крылья & Нимб]").withStyle(ChatFormatting.YELLOW));
                if (isHead) {
                    tooltip.add(Component.literal(" • +35 к макс. Мане • +25% реген • -10% КД").withStyle(ChatFormatting.AQUA));
                } else {
                    tooltip.add(Component.literal(" • +55 к макс. Мане • +30% реген • +18% урон магии").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Комплект (2/2): Парение на [Shift] в воздухе, 0 урона от падения и щит каждые 14с")
                        .withStyle(ChatFormatting.GOLD));
            }
            case ASTRAL_ORACLE -> {
                tooltip.add(Component.literal("✦ Одеяние Звёздного Оракула [3D Сет 2/2]").withStyle(ChatFormatting.LIGHT_PURPLE));
                if (isHead) {
                    tooltip.add(Component.literal(" • +55 к макс. Мане • +25% реген • -10% расход Маны").withStyle(ChatFormatting.AQUA));
                } else {
                    tooltip.add(Component.literal(" • +85 к макс. Мане • +35% реген • -14% расход • -12% КД").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Комплект (2/2): Скорость I, ещё -8% КД и 22% шанс вернуть 40% потраченной Маны!")
                        .withStyle(ChatFormatting.GOLD));
            }
            case GLACIAL_KNIGHT -> {
                tooltip.add(Component.literal("✦ Одеяние Вечной Зимы [3D Корона & Ледяные Кристаллы]").withStyle(ChatFormatting.AQUA));
                if (isHead) {
                    tooltip.add(Component.literal(" • +35 к макс. Мане • +15% реген • -8% КД • +6% урона").withStyle(ChatFormatting.AQUA));
                } else {
                    tooltip.add(Component.literal(" • +50 к макс. Мане • +20% реген • +12% урона • -12% входящего урона").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Комплект (2/2): Иммунитет к холоду/замедлению и заморозка атакующих (2с)!")
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
