package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class SunDeityAmuletItem extends Item {
    public SunDeityAmuletItem(Properties properties) { super(properties); }
    @Override public boolean isFoil(ItemStack stack) { return true; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("☀ Реликвия Пробуждения [Школа Облаков]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Поместите в Пробуждающий Алтарь вместе с Гримуаром").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("   Школы Облаков, чтобы пробудить 8 новых небесных заклинаний!").withStyle(ChatFormatting.YELLOW));
    }
}
