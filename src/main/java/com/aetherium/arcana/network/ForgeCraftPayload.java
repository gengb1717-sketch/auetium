package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.ArcaneForgeBlockEntity;
import com.aetherium.arcana.magic.ArcaneForgeRecipes;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ForgeCraftPayload(BlockPos pos, String recipeId) implements CustomPacketPayload {

    public static final Type<ForgeCraftPayload> TYPE = new Type<>(AetheriumMod.id("forge_craft"));

    public static final StreamCodec<ByteBuf, ForgeCraftPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ForgeCraftPayload::pos,
            ByteBufCodecs.STRING_UTF8, ForgeCraftPayload::recipeId,
            ForgeCraftPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ForgeCraftPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5) > 64.0) return;

            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(msg.pos) instanceof ArcaneForgeBlockEntity forge)) return;

            ArcaneForgeRecipes.ForgeRecipe recipe = ArcaneForgeRecipes.byId(msg.recipeId);
            if (recipe == null) return;

            boolean creative = player.isCreative();
            if (!creative) {
                if (player.experienceLevel < recipe.xpLevelCost()) {
                    player.displayClientMessage(
                            Component.literal("Недостаточно опыта! Требуется " + recipe.xpLevelCost() + " ур.")
                                    .withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (!ArcaneForgeRecipes.hasAllIngredients(player.getInventory(), recipe)) {
                    player.displayClientMessage(
                            Component.literal("Недостаточно ресурсов в инвентаре для ковки!")
                                    .withStyle(ChatFormatting.RED), true);
                    return;
                }
                player.giveExperienceLevels(-recipe.xpLevelCost());
                ArcaneForgeRecipes.consumeIngredients(player.getInventory(), recipe);
            }

            ItemStack forged = recipe.createResult();
            if (!player.getInventory().add(forged)) {
                player.drop(forged, false);
            }
            forge.setLastForgedId(recipe.id());

            double cx = msg.pos.getX() + 0.5;
            double cy = msg.pos.getY() + 1.15;
            double cz = msg.pos.getZ() + 0.5;

            level.playSound(null, msg.pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.0f, 1.15f);
            level.playSound(null, msg.pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.1f, 1.25f);
            level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.85f, 1.35f);

            PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 96.0,
                    new VfxPayload(VfxPayload.TYPE_FORGE_CRAFT, cx, cy, cz, 0, 1, 0, 1.35f));

            player.sendSystemMessage(Component.literal("⚒ В Арканной Кузне выкован артефакт: ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(recipe.displayName()).withStyle(ChatFormatting.AQUA)));
        });
    }
}
