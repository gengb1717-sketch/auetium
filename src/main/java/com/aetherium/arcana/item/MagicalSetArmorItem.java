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
 * Универсальный класс для 4 уникальных 3D магических комплектов (v0.28.0):
 * - ASHEN_LICH (Владыка Пепла): Некромант / Смерть (рогатая корона, рёбра, 3 рваных шлейфа)
 * - SOLAR_SERAPH (Солнечный Серафим): Боевой Маг Света (вращающийся нимб, 3D-крылья света)
 * - ASTRAL_ORACLE (Астральный Звездочёт): Чистый Кастер (кольцо Сатурна, 3D-астролябия, кимоно)
 * - GLACIAL_KNIGHT (Ледниковый Рыцарь): Крио-Танк (ледяной визор, меховой воротник, 3 парящих клинка)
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
        Type t = this.getType();
        switch (setKind) {
            case ASHEN_LICH -> {
                tooltip.add(Component.literal("✦ Комплект «Владыка Пепла» [3D Броня]").withStyle(ChatFormatting.GRAY));
                switch (t) {
                    case HELMET -> tooltip.add(Component.literal(" • +30 Маны • -6% КД • +5% урон магии").withStyle(ChatFormatting.AQUA));
                    case CHESTPLATE -> tooltip.add(Component.literal(" • +40 Маны • +15% реген • +8% урон магии").withStyle(ChatFormatting.AQUA));
                    case LEGGINGS -> tooltip.add(Component.literal(" • +20 Маны • +10% реген • -5% КД").withStyle(ChatFormatting.AQUA));
                    default -> tooltip.add(Component.literal(" • +15 Маны • -4% КД • +4% урон магии").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Полный сет (4/4): 8% магический вампиризм + иммунитет к Иссушению").withStyle(ChatFormatting.GOLD));
            }
            case SOLAR_SERAPH -> {
                tooltip.add(Component.literal("✦ Комплект «Солнечный Серафим» [3D Крылья & Нимб]").withStyle(ChatFormatting.YELLOW));
                switch (t) {
                    case HELMET -> tooltip.add(Component.literal(" • +25 Маны • +15% реген • -5% КД").withStyle(ChatFormatting.AQUA));
                    case CHESTPLATE -> tooltip.add(Component.literal(" • +35 Маны • +15% реген • +10% урон магии").withStyle(ChatFormatting.AQUA));
                    case LEGGINGS -> tooltip.add(Component.literal(" • +20 Маны • +10% реген • +5% урон магии").withStyle(ChatFormatting.AQUA));
                    default -> tooltip.add(Component.literal(" • +10 Маны • +5% реген • мягкое приземление").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Полный сет (4/4): Парение на [Shift] в воздухе + щит Поглощения каждые 14с").withStyle(ChatFormatting.GOLD));
            }
            case ASTRAL_ORACLE -> {
                tooltip.add(Component.literal("✦ Комплект «Астральный Звездочёт» [3D Астролябия]").withStyle(ChatFormatting.LIGHT_PURPLE));
                switch (t) {
                    case HELMET -> tooltip.add(Component.literal(" • +40 Маны • +15% реген • -6% расход Маны").withStyle(ChatFormatting.AQUA));
                    case CHESTPLATE -> tooltip.add(Component.literal(" • +50 Маны • +20% реген • -8% расход • -8% КД").withStyle(ChatFormatting.AQUA));
                    case LEGGINGS -> tooltip.add(Component.literal(" • +35 Маны • +12% реген • -5% КД").withStyle(ChatFormatting.AQUA));
                    default -> tooltip.add(Component.literal(" • +20 Маны • +8% реген • -5% КД").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Полный сет (4/4): Скорость I + 18% шанс вернуть 40% потраченной Маны!").withStyle(ChatFormatting.GOLD));
            }
            case GLACIAL_KNIGHT -> {
                tooltip.add(Component.literal("✦ Комплект «Ледниковый Рыцарь» [3D Крио-Броня]").withStyle(ChatFormatting.AQUA));
                switch (t) {
                    case HELMET -> tooltip.add(Component.literal(" • +20 Маны • +4% урон магии • защита от холода").withStyle(ChatFormatting.AQUA));
                    case CHESTPLATE -> tooltip.add(Component.literal(" • +30 Маны • +8% урон магии • -6% получаемого урона").withStyle(ChatFormatting.AQUA));
                    case LEGGINGS -> tooltip.add(Component.literal(" • +15 Маны • +3% урон магии • -5% получаемого урона").withStyle(ChatFormatting.AQUA));
                    default -> tooltip.add(Component.literal(" • +15 Маны • -4% получаемого урона").withStyle(ChatFormatting.AQUA));
                }
                tooltip.add(Component.literal("Полный сет (4/4): Иммунитет к холоду/замедлению + заморозка атакующих (1.8с)!").withStyle(ChatFormatting.GOLD));
            }
        }
    }
}
