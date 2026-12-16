package com.aetherium.arcana.item;

import com.aetherium.arcana.magic.AstralPlaneManager;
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

/**
 * Артефакт «Астральный Компас» (v0.32.0):
 * - Переносит вас в личный компактный Астральный План (21×21 блок, Y 56..84),
 *   где вы можете спокойно строить свою базу, ставить Алтарь, Кузню и сундуки!
 * - Повторное нажатие ПКМ возвращает вас точно туда, откуда вы вошли.
 */
public class AstralCompassItem extends Item {

    public AstralCompassItem(Properties properties) {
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
            if (!AstralPlaneManager.useAstralCompass(sl, sp, this)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Карманный План]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Пассивно (в хотбаре/руке): +20 к макс. Мане").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • [ПКМ]: Телепорт в личный Астральный План (21×21) или обратно!").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal(" • Внутри плана можно строить базу, хранить вещи и +100% реген Маны").withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal(" • [Shift + ПКМ] в плане: вернуться в центр острова").withStyle(ChatFormatting.GRAY));
    }
}
