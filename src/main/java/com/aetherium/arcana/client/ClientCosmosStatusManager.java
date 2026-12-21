package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.CosmosStatusSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientCosmosStatusManager {

    private static final Map<Integer, CosmosClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class CosmosClientEntry {
        public final int entityId;
        public int riftStacks;
        public int riftTicks;

        CosmosClientEntry(int entityId, int riftStacks, int riftTicks) {
            this.entityId = entityId;
            this.riftStacks = riftStacks;
            this.riftTicks = riftTicks;
        }
    }

    public static void handleSync(CosmosStatusSyncPayload p) {
        if (p.riftTicks() <= 0 || p.riftStacks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new CosmosClientEntry(p.entityId(), p.riftStacks(), p.riftTicks()));
        }
    }

    public static Collection<CosmosClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ENTRIES.clear();
            return;
        }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        for (CosmosClientEntry e : new ArrayList<>(ENTRIES.values())) {
            e.riftTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if (e.riftTicks <= 0 || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                ENTRIES.remove(e.entityId, e);
                continue;
            }
            if (tickCounter % 4 == 0) {
                double ang = (tickCounter * 0.9 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.45, living.getBbWidth() * 0.78);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() * 0.55, Math.sin(ang) * rad);
                boolean gold = (tickCounter / 4) % 3 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(-Math.cos(ang) * 0.03, 0.04, -Math.sin(ang) * 0.03), 0.11f, 15,
                        gold ? 1.0f : 0.76f, gold ? 0.90f : 0.34f, gold ? 0.52f : 1.0f);
            }
        }
    }
}
