package com.aetherium.arcana.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class AetherEssenceItem extends Item {

    public AetherEssenceItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Чистая концентрированная магия (без XP)").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • Алтарь Арканы: 1 шт. → +1 очко магии").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal(" • Перекрутка школы: 3 шт. (или 1 Алмаз)").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(" • Добыча: враждебные мобы, боссы и уровни Мага").withStyle(ChatFormatting.DARK_GRAY));
    }
}
