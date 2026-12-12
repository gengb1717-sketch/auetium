package com.aetherium.arcana.item;

import com.aetherium.arcana.magic.ArtifactManager;
import com.aetherium.arcana.magic.PlayerMagicManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class AstralGreatswordItem extends SwordItem {

    public AstralGreatswordItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(SwordItem.createAttributes(Tiers.DIAMOND, 5, -2.2F)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer sp) {
            PlayerMagicManager.restoreMana(sp, 8.0f);
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            if (!ArtifactManager.castAstralSlash(sl, sp, stack, this)) {
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✦ Артефакт Арканной Кузни [Оружие]").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal(" • Удар в ближнем бою восстанавливает +8 Маны").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(" • [ПКМ] (22 MP, КД 3.5с): выпускает 3D-дугу звёздной плазмы на 10 бл.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
