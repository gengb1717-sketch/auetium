package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardProgressionManager;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record AwakeningActionPayload(BlockPos pos, int actionType) implements CustomPacketPayload {
    public static final int ACTION_AWAKEN = 0;
    public static final int ACTION_REVERT = 1;
    public static final Type<AwakeningActionPayload> TYPE = new Type<>(AetheriumMod.id("awakening_action"));
    public static final StreamCodec<ByteBuf, AwakeningActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AwakeningActionPayload::pos,
            ByteBufCodecs.VAR_INT, AwakeningActionPayload::actionType,
            AwakeningActionPayload::new
    );
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(AwakeningActionPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5) > 64.0) return;
            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(msg.pos) instanceof AwakeningAltarBlockEntity altar)) return;
            ItemStack grimoire = altar.getGrimoire();
            if (grimoire.isEmpty() || !(grimoire.getItem() instanceof GrimoireItem)) return;

            GrimoireData data = GrimoireItem.getData(grimoire);
            MagicSchool school = data.getSchool();
            double cx = msg.pos.getX() + 0.5, cy = msg.pos.getY() + 1.25, cz = msg.pos.getZ() + 0.5;

            if (msg.actionType == ACTION_AWAKEN) {
                if (!school.canBeAwakened()) {
                    player.displayClientMessage(Component.literal("✦ Для этой школы ритуал Пробуждения пока не открыт!").withStyle(ChatFormatting.YELLOW), true);
                    return;
                }
                MagicSchool awakened = school.getAwakenedForm();
                Item reqRelic = AwakeningAltarBlockEntity.getRequiredRelicFor(school);
                ItemStack relicStack = altar.getRelic();

                if (!player.isCreative()) {
                    if (reqRelic != null && (relicStack.isEmpty() || !relicStack.is(reqRelic))) {
                        player.displayClientMessage(Component.literal("✦ Требуется реликвия: " + reqRelic.getDescription().getString() + "!").withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    if (player.experienceLevel < AwakeningAltarBlockEntity.AWAKEN_XP_COST) {
                        player.displayClientMessage(Component.literal("✦ Недостаточно опыта! Нужно " + AwakeningAltarBlockEntity.AWAKEN_XP_COST + " ур. XP!").withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    player.giveExperienceLevels(-AwakeningAltarBlockEntity.AWAKEN_XP_COST);
                    if (!relicStack.isEmpty()) relicStack.shrink(1);
                } else if (!relicStack.isEmpty() && reqRelic != null && relicStack.is(reqRelic)) {
                    relicStack.shrink(1);
                }

                List<Spell> newSpells = Spell.bySchool(awakened);
                Spell starter = newSpells.isEmpty() ? null : newSpells.get(0);
                GrimoireData updated = data.awakenToTranscendent(awakened, 2, starter);
                GrimoireItem.setData(grimoire, updated);
                WizardProgressionManager.setBoundSchool(player, awakened);
                WizardProgressionManager.grantXp(player, 120, false);
                altar.syncToClient();

                boolean isIceAw = (awakened == MagicSchool.ICE_AWAKENED);
                boolean isFireAw = (awakened == MagicSchool.FIRE_AWAKENED);
                boolean isGravAw = (awakened == MagicSchool.GRAVITY_AWAKENED);
                level.playSound(null, msg.pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.05f, isIceAw ? 1.65f : (isFireAw ? 0.92f : (isGravAw ? 0.62f : 1.45f)));
                level.playSound(null, msg.pos, isIceAw ? SoundEvents.GLASS_BREAK : (isFireAw ? SoundEvents.BLAZE_SHOOT : (isGravAw ? SoundEvents.BEACON_ACTIVATE : SoundEvents.LIGHTNING_BOLT_THUNDER)),
                        SoundSource.BLOCKS, 1.45f, isIceAw ? 0.72f : (isFireAw ? 0.78f : (isGravAw ? 0.68f : 1.15f)));
                level.playSound(null, msg.pos, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 1.05f, isIceAw ? 1.40f : (isFireAw ? 1.05f : (isGravAw ? 0.85f : 1.20f)));
                level.playSound(null, msg.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.10f, 1.25f);

                int ritualType = isIceAw ? VfxPayload.TYPE_ICE_AWAKENING_RITUAL : (isFireAw ? VfxPayload.TYPE_FIRE_AWAKENING_RITUAL : (isGravAw ? VfxPayload.TYPE_COSMOS_AWAKENING_RITUAL : VfxPayload.TYPE_AWAKENING_RITUAL));
                PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 140.0,
                        new VfxPayload(ritualType, cx, cy, cz, 0, 80, 0, 2.5f));

                String sym = isIceAw ? "❄" : (isFireAw ? "🔥" : (isGravAw ? "✦" : "☀"));
                ChatFormatting titleCol = isIceAw ? ChatFormatting.AQUA : (isFireAw ? ChatFormatting.RED : (isGravAw ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
                String starterName = starter != null ? starter.getDisplayName() : "стартовый скилл";
                player.sendSystemMessage(Component.literal(sym + " ПРОБУЖДЕНИЕ СВЕРШИЛОСЬ! ").withStyle(titleCol)
                        .append(Component.literal("Гримуар возвысился до «" + awakened.getDisplayName() + "»!").withStyle(isIceAw ? ChatFormatting.WHITE : ChatFormatting.YELLOW))
                        .append(Component.literal(" Все очки возвращены (+2 бонусных очка, открыт «" + starterName + "»!).").withStyle(ChatFormatting.AQUA)));
            } else if (msg.actionType == ACTION_REVERT) {
                if (!school.isAwakenedForm()) return;
                MagicSchool base = school.getBaseSchool();
                GrimoireItem.setData(grimoire, data.revertFromAwakened(base));
                WizardProgressionManager.setBoundSchool(player, base);
                altar.syncToClient();
                level.playSound(null, msg.pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 0.95f);
                player.displayClientMessage(Component.literal("↺ Школа возвращена к базовой («" + base.getDisplayName() + "»). Все очки сохранены!").withStyle(ChatFormatting.AQUA), true);
            }
        });
    }
}
