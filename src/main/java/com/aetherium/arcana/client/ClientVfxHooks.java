package com.aetherium.arcana.client;

import com.aetherium.arcana.client.vfx.CosmosVfx;
import com.aetherium.arcana.client.vfx.TimeVfx;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.VfxPayload;

public class ClientVfxHooks {
    public static void handlePacket(VfxPayload payload) {
        if (TimeVfx.handlePacket(payload)) return;
        if (CosmosVfx.handlePacket(payload)) return;
        VfxEngine.spawnFromPacket(payload);
    }
}
