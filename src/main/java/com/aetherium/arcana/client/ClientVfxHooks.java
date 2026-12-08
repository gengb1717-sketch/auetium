package com.aetherium.arcana.client;

import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.VfxPayload;

public class ClientVfxHooks {
    public static void handlePacket(VfxPayload payload) {
        VfxEngine.spawnFromPacket(payload);
    }
}
