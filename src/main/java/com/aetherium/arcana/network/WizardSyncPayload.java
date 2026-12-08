package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientWizardState;
import com.aetherium.arcana.magic.WizardData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record WizardSyncPayload(WizardData data) implements CustomPacketPayload {

    public static final Type<WizardSyncPayload> TYPE = new Type<>(AetheriumMod.id("wizard_sync"));

    public static final StreamCodec<ByteBuf, WizardSyncPayload> STREAM_CODEC =
            WizardData.STREAM_CODEC.map(WizardSyncPayload::new, WizardSyncPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WizardSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientWizardState.set(payload.data));
    }
}
