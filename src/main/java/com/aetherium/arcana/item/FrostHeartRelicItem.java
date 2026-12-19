package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Реликвия Пробуждения — Сердце Вечной Зимы.
 * Используется на Пробуждающем Алтаре для возвышения Школы Льда в «Вечная Мерзлота [Пробужд.]»!
 */
public class FrostHeartRelicItem extends Item {

    public FrostHeartRelicItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("❄ Реликвия Пробуждения [Школа Льда]").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • Поместите в Пробуждающий Алтарь вместе с Гримуаром").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("   Школы Льда, чтобы пробудить 8 колоссальных заклинаний мерзлоты!").withStyle(ChatFormatting.WHITE));
    }
}
