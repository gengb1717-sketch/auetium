package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientTimeStatusManager;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TimeStatusSyncPayload(
        int entityId,
        int stasisTicks,
        boolean zeroSecond,
        int dejaVuTicks,
        int debtTicks,
        float storedDamage,
        float yRot,
        float xRot,
        float yHeadRot,
        float yBodyRot
) implements CustomPacketPayload {

    public static final Type<TimeStatusSyncPayload> TYPE = new Type<>(AetheriumMod.id("time_status_sync"));

    public static final StreamCodec<ByteBuf, TimeStatusSyncPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public TimeStatusSyncPayload decode(ByteBuf buf) {
            return new TimeStatusSyncPayload(
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readBoolean(),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat()
            );
        }

        @Override
        public void encode(ByteBuf buf, TimeStatusSyncPayload val) {
            ByteBufCodecs.VAR_INT.encode(buf, val.entityId);
            ByteBufCodecs.VAR_INT.encode(buf, val.stasisTicks);
            buf.writeBoolean(val.zeroSecond);
            ByteBufCodecs.VAR_INT.encode(buf, val.dejaVuTicks);
            ByteBufCodecs.VAR_INT.encode(buf, val.debtTicks);
            buf.writeFloat(val.storedDamage);
            buf.writeFloat(val.yRot);
            buf.writeFloat(val.xRot);
            buf.writeFloat(val.yHeadRot);
            buf.writeFloat(val.yBodyRot);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TimeStatusSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientTimeStatusManager.handleSync(payload));
    }
}
