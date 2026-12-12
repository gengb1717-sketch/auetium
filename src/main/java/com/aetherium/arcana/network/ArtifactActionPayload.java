package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.magic.ArtifactManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ArtifactActionPayload(int action) implements CustomPacketPayload {

    public static final int ACTION_ZEPHYR_DOUBLE_JUMP = 0;

    public static final Type<ArtifactActionPayload> TYPE = new Type<>(AetheriumMod.id("artifact_action"));

    public static final StreamCodec<ByteBuf, ArtifactActionPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(ArtifactActionPayload::new, ArtifactActionPayload::action);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ArtifactActionPayload msg, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (msg.action == ACTION_ZEPHYR_DOUBLE_JUMP) {
                ArtifactManager.tryZephyrDoubleJump(player);
            }
        });
    }
}
