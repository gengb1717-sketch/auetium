package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Реликвия Пробуждения — Сердце Сингулярности.
 * Используется на Пробуждающем Алтаре для возвышения Школы Гравитации в «Первозданный Космос [Пробужд.]»!
 */
public class SingularityCoreRelicItem extends Item {

    public SingularityCoreRelicItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Реликвия Пробуждения [Школа Гравитации]").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(" • Поместите в Пробуждающий Алтарь вместе с Гримуаром").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("   Школы Гравитации, чтобы пробудить 8 заклинаний звёзд, вакуума и Гаргантюа!").withStyle(ChatFormatting.YELLOW));
    }
}
