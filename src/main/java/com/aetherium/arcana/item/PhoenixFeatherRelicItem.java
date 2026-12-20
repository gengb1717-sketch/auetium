package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Реликвия Пробуждения — Перо Первородного Феникса.
 * Используется на Пробуждающем Алтаре для возвышения Школы Пламени в «Первородное Пламя [Пробужд.]»!
 */
public class PhoenixFeatherRelicItem extends Item {

    public PhoenixFeatherRelicItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("🔥 Реликвия Пробуждения [Школа Пламени]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Поместите в Пробуждающий Алтарь вместе с Гримуаром").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("   Школы Пламени, чтобы пробудить 8 заклинаний феникса, лисы и солнца!").withStyle(ChatFormatting.YELLOW));
    }
}
