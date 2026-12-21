package com.aetherium.arcana.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("25");
        registrar.playToServer(AltarActionPayload.TYPE, AltarActionPayload.STREAM_CODEC, AltarActionPayload::handle);
        registrar.playToServer(AwakeningActionPayload.TYPE, AwakeningActionPayload.STREAM_CODEC, AwakeningActionPayload::handle);
        registrar.playToServer(SelectSpellPayload.TYPE, SelectSpellPayload.STREAM_CODEC, SelectSpellPayload::handle);
        registrar.playToServer(ForgeCraftPayload.TYPE, ForgeCraftPayload.STREAM_CODEC, ForgeCraftPayload::handle);
        registrar.playToServer(ArtifactActionPayload.TYPE, ArtifactActionPayload.STREAM_CODEC, ArtifactActionPayload::handle);
        registrar.playToClient(VfxPayload.TYPE, VfxPayload.STREAM_CODEC, VfxPayload::handle);
        registrar.playToClient(WizardSyncPayload.TYPE, WizardSyncPayload.STREAM_CODEC, WizardSyncPayload::handle);
        registrar.playToClient(FreezeSyncPayload.TYPE, FreezeSyncPayload.STREAM_CODEC, FreezeSyncPayload::handle);
        registrar.playToClient(MagicStateSyncPayload.TYPE, MagicStateSyncPayload.STREAM_CODEC, MagicStateSyncPayload::handle);
        registrar.playToClient(SlimeStatusSyncPayload.TYPE, SlimeStatusSyncPayload.STREAM_CODEC, SlimeStatusSyncPayload::handle);
        registrar.playToClient(GravityStatusSyncPayload.TYPE, GravityStatusSyncPayload.STREAM_CODEC, GravityStatusSyncPayload::handle);
        registrar.playToClient(AshStatusSyncPayload.TYPE, AshStatusSyncPayload.STREAM_CODEC, AshStatusSyncPayload::handle);
        registrar.playToClient(CloudStatusSyncPayload.TYPE, CloudStatusSyncPayload.STREAM_CODEC, CloudStatusSyncPayload::handle);
        registrar.playToClient(EarthStatusSyncPayload.TYPE, EarthStatusSyncPayload.STREAM_CODEC, EarthStatusSyncPayload::handle);
        registrar.playToClient(VoidStatusSyncPayload.TYPE, VoidStatusSyncPayload.STREAM_CODEC, VoidStatusSyncPayload::handle);
        registrar.playToClient(StarStatusSyncPayload.TYPE, StarStatusSyncPayload.STREAM_CODEC, StarStatusSyncPayload::handle);
        registrar.playToClient(RuneStatusSyncPayload.TYPE, RuneStatusSyncPayload.STREAM_CODEC, RuneStatusSyncPayload::handle);
        registrar.playToClient(GolemStatusSyncPayload.TYPE, GolemStatusSyncPayload.STREAM_CODEC, GolemStatusSyncPayload::handle);
        registrar.playToClient(LightningStatusSyncPayload.TYPE, LightningStatusSyncPayload.STREAM_CODEC, LightningStatusSyncPayload::handle);
        registrar.playToClient(IllusionStatusSyncPayload.TYPE, IllusionStatusSyncPayload.STREAM_CODEC, IllusionStatusSyncPayload::handle);
        registrar.playToClient(DeathStatusSyncPayload.TYPE, DeathStatusSyncPayload.STREAM_CODEC, DeathStatusSyncPayload::handle);
        registrar.playToClient(TimeStatusSyncPayload.TYPE, TimeStatusSyncPayload.STREAM_CODEC, TimeStatusSyncPayload::handle);
        registrar.playToClient(CosmosStatusSyncPayload.TYPE, CosmosStatusSyncPayload.STREAM_CODEC, CosmosStatusSyncPayload::handle);
    }
}
