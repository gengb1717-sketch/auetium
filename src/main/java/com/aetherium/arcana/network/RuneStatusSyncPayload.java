package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientRuneStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RuneStatusSyncPayload(
        int entityId, int brandTicks, int petrifyTicks, int deathTicks, int giantTicks, int imprisonedTicks
) implements CustomPacketPayload {

    public static final Type<RuneStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("rune_status_sync"));

    public static final StreamCodec<ByteBuf, RuneStatusSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::entityId,
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::brandTicks,
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::petrifyTicks,
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::deathTicks,
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::giantTicks,
            ByteBufCodecs.VAR_INT, RuneStatusSyncPayload::imprisonedTicks,
            RuneStatusSyncPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RuneStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientRuneStatusManager.handleSync(payload));
    }
}
