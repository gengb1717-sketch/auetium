package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.DeathStatusSyncPayload;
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
public class ClientDeathStatusManager {

    private static final Map<Integer, DeathClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class DeathClientEntry {
        public final int entityId;
        public int markTicks;
        public int chainTicks;
        public int wraithTicks;
        public int undeadTicks;
        public int frenzyTicks;

        DeathClientEntry(int entityId, int markTicks, int chainTicks, int wraithTicks, int undeadTicks, int frenzyTicks) {
            this.entityId = entityId;
            this.markTicks = markTicks;
            this.chainTicks = chainTicks;
            this.wraithTicks = wraithTicks;
            this.undeadTicks = undeadTicks;
            this.frenzyTicks = frenzyTicks;
        }
    }

    public static void handleSync(DeathStatusSyncPayload p) {
        if (p.bleedTicks() <= 0 && p.curseTicks() <= 0 && p.puppetTicks() <= 0
                && p.undeadTicks() <= 0 && p.frenzyTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new DeathClientEntry(
                    p.entityId(), p.bleedTicks(), p.curseTicks(), p.puppetTicks(), p.undeadTicks(), p.frenzyTicks()));
        }
    }

    public static Collection<DeathClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        Iterator<Map.Entry<Integer, DeathClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            DeathClientEntry e = it.next().getValue();
            if (e.markTicks > 0) e.markTicks--;
            if (e.chainTicks > 0) e.chainTicks--;
            if (e.wraithTicks > 0) e.wraithTicks--;
            if (e.undeadTicks > 0) e.undeadTicks--;
            if (e.frenzyTicks > 0) e.frenzyTicks--;

            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.markTicks <= 0 && e.chainTicks <= 0 && e.wraithTicks <= 0 && e.undeadTicks <= 0 && e.frenzyTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if ((e.markTicks > 0 || e.chainTicks > 0) && tickCounter % 4 == 0) {
                double a = (tickCounter * 0.8 + e.entityId) % (Math.PI * 2.0);
                double r = Math.max(0.42, living.getBbWidth() * 0.65);
                Vec3 sp = living.position().add(Math.cos(a) * r, living.getBbHeight() * 0.72, Math.sin(a) * r);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.05, 0), 0.10f, 16, 0.76f, 0.84f, 0.94f);
            }
            if (e.undeadTicks > 0 && tickCounter % 5 == 0) {
                double a = (tickCounter * 0.7 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.52, 0.25, Math.sin(a) * 0.52);
                float lum = e.frenzyTicks > 0 ? 0.94f : 0.72f;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.06, 0), 0.10f, 15, lum * 0.88f, lum * 0.94f, lum);
            }
            if (e.wraithTicks > 0 && tickCounter % 2 == 0) {
                double a = (tickCounter * 0.95 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.85, 0.3 + ((tickCounter % 8) * 0.22), Math.sin(a) * 0.85);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.07, 0), 0.12f, 18, 0.82f, 0.88f, 0.96f);
            }
        }
    }
}
