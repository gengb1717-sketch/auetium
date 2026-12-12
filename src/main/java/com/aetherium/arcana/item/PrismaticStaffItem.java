package com.aetherium.arcana.item;

import com.aetherium.arcana.magic.ArtifactManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class PrismaticStaffItem extends Item {

    public PrismaticStaffItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (!ArtifactManager.castPrismaticChain(sl, sp, this)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Посох-Фокус]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • В любой руке (даже в левой с Гримуаром): +18% урона магии и +15% реген Маны!").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal(" • [ПКМ] (18 MP, КД 2.2с): цепной призматический разряд до 5 врагов!").withStyle(ChatFormatting.AQUA));
    }
}
