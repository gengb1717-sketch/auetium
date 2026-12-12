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

public class RingOfAetherItem extends Item {

    public RingOfAetherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            ArtifactManager.castAetherSurge(sl, sp, this);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Кольцо]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Пассивно (в хотбаре/левой руке): +40 макс. Маны, +25% реген, -10% расход").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • [ПКМ] (КД 14с): Прилив Эфира — +65% Маны и +20% к урону магии на 5с!").withStyle(ChatFormatting.YELLOW));
    }
}
