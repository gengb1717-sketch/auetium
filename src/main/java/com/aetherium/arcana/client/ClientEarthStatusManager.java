package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.EarthStatusSyncPayload;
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
public class ClientEarthStatusManager {

    private static final Map<Integer, EarthClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class EarthClientEntry {
        public final int entityId;
        public int aegisTicks;
        public int sunderTicks;
        public int burrowTicks;

        EarthClientEntry(int entityId, int aegisTicks, int sunderTicks, int burrowTicks) {
            this.entityId = entityId;
            this.aegisTicks = aegisTicks;
            this.sunderTicks = sunderTicks;
            this.burrowTicks = burrowTicks;
        }
    }

    public static void handleSync(EarthStatusSyncPayload p) {
        if (p.aegisTicks() <= 0 && p.sunderTicks() <= 0 && p.burrowTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new EarthClientEntry(p.entityId(), p.aegisTicks(), p.sunderTicks(), p.burrowTicks()));
        }
    }

    public static Collection<EarthClientEntry> getAll() {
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

        Iterator<Map.Entry<Integer, EarthClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            EarthClientEntry e = it.next().getValue();
            if (e.aegisTicks > 0) e.aegisTicks--;
            if (e.sunderTicks > 0) e.sunderTicks--;
            if (e.burrowTicks > 0) e.burrowTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.aegisTicks <= 0 && e.sunderTicks <= 0 && e.burrowTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.aegisTicks > 0 && tickCounter % 4 == 0) {
                double ang = (tickCounter * 0.55 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 1.15, 0.4 + (tickCounter % 12) * 0.11, Math.sin(ang) * 1.15);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.035, 0), 0.09f, 16, 0.96f, 0.72f, 0.24f);
            }
            if (e.sunderTicks > 0 && tickCounter % 6 == 0) {
                double ang = (tickCounter * 0.7 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.55, 0.12, Math.sin(ang) * 0.55);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.05, 0), 0.10f, 14, 1.00f, 0.66f, 0.18f);
            }
        }
    }
}
