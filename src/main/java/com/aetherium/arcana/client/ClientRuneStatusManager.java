package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.RuneStatusSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientRuneStatusManager {

    private static final Map<Integer, RuneClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class RuneClientEntry {
        public final int entityId;
        public int brandTicks;
        public int silenceTicks;
        public int overchargeTicks;

        RuneClientEntry(int entityId, int brandTicks, int silenceTicks, int overchargeTicks) {
            this.entityId = entityId;
            this.brandTicks = brandTicks;
            this.silenceTicks = silenceTicks;
            this.overchargeTicks = overchargeTicks;
        }
    }

    public static void handleSync(RuneStatusSyncPayload p) {
        if (p.brandTicks() <= 0 && p.silenceTicks() <= 0 && p.overchargeTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new RuneClientEntry(p.entityId(), p.brandTicks(), p.silenceTicks(), p.overchargeTicks()));
        }
    }

    public static Collection<RuneClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        Iterator<Map.Entry<Integer, RuneClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            RuneClientEntry e = it.next().getValue();
            if (e.brandTicks > 0) e.brandTicks--;
            if (e.silenceTicks > 0) e.silenceTicks--;
            if (e.overchargeTicks > 0) e.overchargeTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.brandTicks <= 0 && e.silenceTicks <= 0 && e.overchargeTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.brandTicks > 0 && tickCounter % 5 == 0) {
                double a = (tickCounter * 0.65 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.6, living.getBbHeight() + 0.35, Math.sin(a) * 0.6);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.04, 0), 0.10f, 16, 0.24f, 0.96f, 0.68f);
            }
        }
    }
}
