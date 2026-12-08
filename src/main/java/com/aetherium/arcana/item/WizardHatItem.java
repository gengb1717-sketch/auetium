package com.aetherium.arcana.item;

import com.aetherium.arcana.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class WizardHatItem extends ArmorItem {

    public WizardHatItem(Properties properties) {
        super(ModArmorMaterials.ARCANE_ROBES, Type.HELMET, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Арканный головной убор").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(" • +30 к макс. Мане").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • +20% к восстановлению Маны").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • -10% к перезарядке заклинаний").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Комплект с Плащом Архимага: ещё -10% КД и +8% урона")
                .withStyle(ChatFormatting.GOLD));
    }
}
