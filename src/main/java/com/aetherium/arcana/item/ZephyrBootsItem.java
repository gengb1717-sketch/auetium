package com.aetherium.arcana.item;

import com.aetherium.arcana.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ZephyrBootsItem extends ArmorItem {

    public ZephyrBootsItem(Properties properties) {
        super(ModArmorMaterials.ZEPHYR_BOOTS, Type.BOOTS, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [3D Броня]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • +15 к макс. Мане и +25% к скорости бега").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • Полный иммунитет к урону от падения").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal(" • [Пробел в воздухе]: Двойной Прыжок с 3D-кольцом ветра!").withStyle(ChatFormatting.YELLOW));
    }
}
