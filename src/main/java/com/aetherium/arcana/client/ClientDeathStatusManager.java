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
        public int bleedTicks;
        public int curseTicks;
        public int puppetTicks;
        public int undeadTicks;
        public int frenzyTicks;

        DeathClientEntry(int entityId, int bleedTicks, int curseTicks, int puppetTicks, int undeadTicks, int frenzyTicks) {
            this.entityId = entityId;
            this.bleedTicks = bleedTicks;
            this.curseTicks = curseTicks;
            this.puppetTicks = puppetTicks;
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
            if (e.bleedTicks > 0) e.bleedTicks--;
            if (e.curseTicks > 0) e.curseTicks--;
            if (e.puppetTicks > 0) e.puppetTicks--;
            if (e.undeadTicks > 0) e.undeadTicks--;
            if (e.frenzyTicks > 0) e.frenzyTicks--;

            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.bleedTicks <= 0 && e.curseTicks <= 0 && e.puppetTicks <= 0 && e.undeadTicks <= 0 && e.frenzyTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.bleedTicks > 0 && tickCounter % 3 == 0) {
                double a = (tickCounter * 0.9 + e.entityId) % (Math.PI * 2.0);
                double r = Math.max(0.35, living.getBbWidth() * 0.55);
                Vec3 sp = living.position().add(Math.cos(a) * r, living.getBbHeight() * (0.35 + ((tickCounter % 4) * 0.14)), Math.sin(a) * r);
                VfxEngine.spawnEmber(sp, new Vec3(0, -0.06, 0), 0.13f, 14, 0.94f, 0.08f, 0.18f);
            }
            if (e.curseTicks > 0 && tickCounter % 4 == 0) {
                double a = (-tickCounter * 0.65 + e.entityId) % (Math.PI * 2.0);
                double r = Math.max(0.45, living.getBbWidth() * 0.72);
                Vec3 sp = living.position().add(Math.cos(a) * r, living.getBbHeight() + 0.25, Math.sin(a) * r);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.05, 0), 0.11f, 18, 0.18f, 0.92f, 0.64f);
            }
            if (e.undeadTicks > 0 && tickCounter % 5 == 0) {
                double a = (tickCounter * 0.7 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.55, 0.25, Math.sin(a) * 0.55);
                boolean frenzy = e.frenzyTicks > 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.06, 0), 0.11f, 15,
                        frenzy ? 0.98f : 0.18f, frenzy ? 0.14f : 0.90f, frenzy ? 0.24f : 0.62f);
            }
        }
    }
}
