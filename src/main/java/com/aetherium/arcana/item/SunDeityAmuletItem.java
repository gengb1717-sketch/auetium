package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Древняя реликвия — Амулет Божества Солнца.
 * Пока не имеет активного эффекта: потребуется для ритуала пробуждения Школы Облаков.
 */
public class SunDeityAmuletItem extends Item {

    public SunDeityAmuletItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("☀ Древняя реликвия небесного светила").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Пока дремлет и не проявляет активной силы.").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Потребуется для пробуждения Школы Облаков.").withStyle(ChatFormatting.AQUA));
    }
}
