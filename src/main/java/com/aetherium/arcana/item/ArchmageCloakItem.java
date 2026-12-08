package com.aetherium.arcana.item;

import com.aetherium.arcana.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class ArchmageCloakItem extends ArmorItem {

    public ArchmageCloakItem(Properties properties) {
        super(ModArmorMaterials.ARCANE_ROBES, Type.CHESTPLATE, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Мантия Верховного Архимага").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(" • +55 к макс. Мане").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • +30% к восстановлению Маны").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • +15% к урону всех заклинаний").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal(" • -12% к затратам Маны").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Комплект со Шляпой Волшебника: ещё -10% КД и +8% урона")
                .withStyle(ChatFormatting.GOLD));
    }
}
