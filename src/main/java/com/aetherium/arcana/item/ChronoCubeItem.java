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

public class ChronoCubeItem extends Item {

    public ChronoCubeItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (!ArtifactManager.castChronoRewind(sl, sp, this)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Магический Куб]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Пассивно (в хотбаре/руке): КД всех заклинаний идут на 20% быстрее!").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • [ПКМ] (45 MP, КД 18с): Обращение Времени — мгновенный сброс всех КД,").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("   +40 Маны и 6.5-бл. купол Замедления Времени на 4 сек.!").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
