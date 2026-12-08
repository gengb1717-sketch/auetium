package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientMagicState;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;

public record MagicStateSyncPayload(
        float mana,
        float maxMana,
        Map<String, Integer> cooldowns
) implements CustomPacketPayload {

    public static final Type<MagicStateSyncPayload> TYPE = new Type<>(AetheriumMod.id("magic_state_sync"));

    public static final StreamCodec<ByteBuf, MagicStateSyncPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public MagicStateSyncPayload decode(ByteBuf buf) {
            float mana = buf.readFloat();
            float maxMana = buf.readFloat();
            int size = ByteBufCodecs.VAR_INT.decode(buf);
            Map<String, Integer> map = new HashMap<>(size);
            for (int i = 0; i < size; i++) {
                String k = ByteBufCodecs.STRING_UTF8.decode(buf);
                int v = ByteBufCodecs.VAR_INT.decode(buf);
                map.put(k, v);
            }
            return new MagicStateSyncPayload(mana, maxMana, map);
        }

        @Override
        public void encode(ByteBuf buf, MagicStateSyncPayload val) {
            buf.writeFloat(val.mana);
            buf.writeFloat(val.maxMana);
            ByteBufCodecs.VAR_INT.encode(buf, val.cooldowns.size());
            for (Map.Entry<String, Integer> e : val.cooldowns.entrySet()) {
                ByteBufCodecs.STRING_UTF8.encode(buf, e.getKey());
                ByteBufCodecs.VAR_INT.encode(buf, e.getValue());
            }
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(MagicStateSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientMagicState.applyServerSync(payload.mana, payload.maxMana, payload.cooldowns));
    }
}
