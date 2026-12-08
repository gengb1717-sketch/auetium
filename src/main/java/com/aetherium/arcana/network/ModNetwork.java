package com.aetherium.arcana.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToServer(AltarActionPayload.TYPE, AltarActionPayload.STREAM_CODEC, AltarActionPayload::handle);
        registrar.playToClient(VfxPayload.TYPE, VfxPayload.STREAM_CODEC, VfxPayload::handle);
        registrar.playToClient(WizardSyncPayload.TYPE, WizardSyncPayload.STREAM_CODEC, WizardSyncPayload::handle);
        registrar.playToClient(FreezeSyncPayload.TYPE, FreezeSyncPayload.STREAM_CODEC, FreezeSyncPayload::handle);
    }
}
