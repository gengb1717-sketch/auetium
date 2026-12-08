package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.MagicSchool;
import com.aetherium.arcana.magic.Spell;
import com.aetherium.arcana.magic.WizardData;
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
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Locale;

public record AltarActionPayload(BlockPos pos, int actionType, String payloadData) implements CustomPacketPayload {

    public static final int ACTION_ROLL_SCHOOL = 0;
    public static final int ACTION_INFUSE_POINTS = 1;
    public static final int ACTION_UNLOCK_SPELL = 2;

    public static final Type<AltarActionPayload> TYPE = new Type<>(AetheriumMod.id("altar_action"));

    public static final StreamCodec<ByteBuf, AltarActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AltarActionPayload::pos,
            ByteBufCodecs.VAR_INT, AltarActionPayload::actionType,
            ByteBufCodecs.STRING_UTF8, AltarActionPayload::payloadData,
            AltarActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AltarActionPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5, msg.pos.getZ() + 0.5) > 64.0) return;

            ServerLevel level = player.serverLevel();
            if (!(level.getBlockEntity(msg.pos) instanceof ArcaneAltarBlockEntity altar)) return;

            ItemStack grimoire = altar.getGrimoire();
            if (grimoire.isEmpty() || !(grimoire.getItem() instanceof GrimoireItem)) return;

            GrimoireData data = GrimoireItem.getData(grimoire);
            double cx = msg.pos.getX() + 0.5;
            double cy = msg.pos.getY() + 1.15;
            double cz = msg.pos.getZ() + 0.5;

            switch (msg.actionType) {
                case ACTION_ROLL_SCHOOL -> {
                    if (data.isAwakened()) return;
                    MagicSchool rolled = MagicSchool.rollRandom(level.random);
                    GrimoireData updated = data.awaken(rolled, 1);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    WizardProgressionManager.grantXp(player, 20, false);

                    boolean isIce = rolled == MagicSchool.ICE;
                    level.playSound(null, msg.pos, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.85f, isIce ? 1.35f : 1.15f);
                    level.playSound(null, msg.pos, isIce ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.FIRECHARGE_USE,
                            SoundSource.BLOCKS, 1.0f, isIce ? 1.2f : 0.8f);

                    String pct = String.format(Locale.ROOT, "%.0f%%", rolled.getDropChancePercent());
                    player.sendSystemMessage(Component.literal("✦ Гримуар пробудился! Выпала ")
                            .withStyle(ChatFormatting.GOLD)
                            .append(Component.literal(rolled.getDisplayName())
                                    .withStyle(isIce ? ChatFormatting.AQUA : ChatFormatting.YELLOW))
                            .append(Component.literal(" [" + rolled.getRarity().getLabel() + ", шанс " + pct + "] (+1 очко)")
                                    .withStyle(ChatFormatting.GRAY)));

                    int vfxType = isIce ? VfxPayload.TYPE_ALTAR_RITUAL_ICE : VfxPayload.TYPE_ALTAR_RITUAL;
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(vfxType, cx, cy, cz, 0, 1, 0, 1.6f));
                }

                case ACTION_INFUSE_POINTS -> {
                    if (!data.isAwakened()) return;
                    ItemStack catalyst = altar.getCatalyst();
                    if (catalyst.isEmpty() || !ArcaneAltarBlockEntity.isCatalyst(catalyst)) return;

                    int xpCost = ArcaneAltarBlockEntity.getCatalystXpCost(catalyst);
                    int yield = ArcaneAltarBlockEntity.getCatalystPointsYield(catalyst);

                    if (!player.isCreative() && player.experienceLevel < xpCost) {
                        player.displayClientMessage(
                                Component.literal("Недостаточно опыта! Требуется " + xpCost + " ур.")
                                        .withStyle(ChatFormatting.RED), true);
                        return;
                    }

                    if (!player.isCreative()) {
                        player.giveExperienceLevels(-xpCost);
                        catalyst.shrink(1);
                    }
                    GrimoireData updated = data.addPoints(yield);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    WizardProgressionManager.grantXp(player, 10 * yield, false);

                    level.playSound(null, msg.pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0f, 1.2f);
                    int vfxType = data.getSchool() == MagicSchool.ICE ? VfxPayload.TYPE_ALTAR_RITUAL_ICE : VfxPayload.TYPE_ALTAR_RITUAL;
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(vfxType, cx, cy, cz, 0, 1, 0, 1.0f));
                }

                case ACTION_UNLOCK_SPELL -> {
                    if (!data.isAwakened()) return;
                    Spell spell = Spell.byId(msg.payloadData);
                    if (spell == null || spell.getSchool() != data.getSchool()) return;
                    if (data.hasSpell(spell) || data.points() < spell.getCost()) return;

                    WizardData wData = WizardProgressionManager.get(player);
                    if (!player.isCreative() && wData.level() < spell.getRequiredWizardLevel()) {
                        player.displayClientMessage(
                                Component.literal("Нужен " + spell.getRequiredWizardLevel()
                                        + " ур. Волшебника! (Ваш уровень: " + wData.level() + ")")
                                        .withStyle(ChatFormatting.RED), true);
                        return;
                    }

                    GrimoireData updated = data.unlockSpell(spell);
                    GrimoireItem.setData(grimoire, updated);
                    altar.syncToClient();

                    level.playSound(null, msg.pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.3f);
                    int vfxType = data.getSchool() == MagicSchool.ICE ? VfxPayload.TYPE_ALTAR_RITUAL_ICE : VfxPayload.TYPE_ALTAR_RITUAL;
                    PacketDistributor.sendToPlayersNear(level, null, cx, cy, cz, 80.0,
                            new VfxPayload(vfxType, cx, cy, cz, 0, 1, 0, 1.25f));
                }
            }
        });
    }
}
