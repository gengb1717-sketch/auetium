package com.aetherium.arcana.item;

import com.aetherium.arcana.magic.ArtifactManager;
import com.aetherium.arcana.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class EternalElixirItem extends Item {

    public static final int MAX_CHARGES = 3;
    public static final int RECHARGE_TICKS = 280; // 14 сек на +1 заряд

    public EternalElixirItem(Properties properties) {
        super(properties);
    }

    public static int getCharges(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.ELIXIR_CHARGES.get(), MAX_CHARGES);
    }

    public static void setCharges(ItemStack stack, int charges) {
        stack.set(ModDataComponents.ELIXIR_CHARGES.get(), Math.max(0, Math.min(MAX_CHARGES, charges)));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getCharges(stack) < MAX_CHARGES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * getCharges(stack) / (float) MAX_CHARGES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5CE8FF;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!level.isClientSide) {
            int cur = getCharges(stack);
            if (cur < MAX_CHARGES) {
                int timer = stack.getOrDefault(ModDataComponents.ELIXIR_RECHARGE.get(), 0) + 1;
                if (timer >= RECHARGE_TICKS) {
                    setCharges(stack, cur + 1);
                    stack.set(ModDataComponents.ELIXIR_RECHARGE.get(), 0);
                } else {
                    stack.set(ModDataComponents.ELIXIR_RECHARGE.get(), timer);
                }
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        int charges = getCharges(stack);
        if (charges <= 0 && !player.isCreative()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("⏳ Эликсир ещё наполняется эфиром...").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (!player.isCreative()) {
                setCharges(stack, charges - 1);
            }
            ArtifactManager.drinkEternalElixir(sl, sp, this);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int cur = getCharges(stack);
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Вечное Зелье]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Заряды: " + cur + " / " + MAX_CHARGES + " (авто-реген раз в 14с и за убийства)")
                .withStyle(cur > 0 ? ChatFormatting.AQUA : ChatFormatting.RED));
        tooltip.add(Component.literal(" • [ПКМ]: мгновенно +8 ХП, +50 Маны, Регенерация II и снятие дебаффов!").withStyle(ChatFormatting.GREEN));
    }
}
