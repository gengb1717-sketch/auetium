package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientDeathStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record DeathStatusSyncPayload(
        int entityId, int bleedTicks, int curseTicks, int puppetTicks, int undeadTicks, int frenzyTicks
) implements CustomPacketPayload {

    public static final Type<DeathStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("death_status_sync"));

    public static final StreamCodec<ByteBuf, DeathStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::bleedTicks,
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::curseTicks,
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::puppetTicks,
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::undeadTicks,
            ByteBufCodecs.VAR_INT, DeathStatusSyncPayload::frenzyTicks,
            DeathStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(DeathStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientDeathStatusManager.handleSync(payload));
    }
}
