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
        public int petrifyTicks;
        public int deathTicks;
        public int giantTicks;
        public int imprisonedTicks;

        RuneClientEntry(int entityId, int brandTicks, int petrifyTicks, int deathTicks, int giantTicks, int imprisonedTicks) {
            this.entityId = entityId;
            this.brandTicks = brandTicks;
            this.petrifyTicks = petrifyTicks;
            this.deathTicks = deathTicks;
            this.giantTicks = giantTicks;
            this.imprisonedTicks = imprisonedTicks;
        }
    }

    public static void handleSync(RuneStatusSyncPayload p) {
        if (p.brandTicks() <= 0 && p.petrifyTicks() <= 0 && p.deathTicks() <= 0 && p.giantTicks() <= 0 && p.imprisonedTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new RuneClientEntry(
                    p.entityId(), p.brandTicks(), p.petrifyTicks(), p.deathTicks(), p.giantTicks(), p.imprisonedTicks()));
        }
    }

    public static boolean isLocalPlayerImprisoned() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        if (mc.level != null && mc.level.dimension().location().equals(AetheriumMod.id("prison_realm"))) {
            return true;
        }
        RuneClientEntry e = ENTRIES.get(mc.player.getId());
        return e != null && e.imprisonedTicks > 0;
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
            if (e.petrifyTicks > 0) e.petrifyTicks--;
            if (e.deathTicks > 0) e.deathTicks--;
            if (e.giantTicks > 0) e.giantTicks--;
            if (e.imprisonedTicks > 0) e.imprisonedTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.brandTicks <= 0 && e.petrifyTicks <= 0 && e.deathTicks <= 0 && e.giantTicks <= 0 && e.imprisonedTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.deathTicks > 0 && tickCounter % 3 == 0) {
                double a = (tickCounter * 0.8 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.65, living.getBbHeight() + 0.5, Math.sin(a) * 0.65);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.05, 0), 0.12f, 16, 1.00f, 0.14f, 0.28f);
            } else if (e.giantTicks > 0 && tickCounter % 3 == 0) {
                double a = (tickCounter * 0.65 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(1.2, living.getBbWidth() * 0.85);
                Vec3 sp = living.position().add(Math.cos(a) * rad, 0.2 + ((tickCounter % 12) * 0.35), Math.sin(a) * rad);
                boolean gold = (tickCounter / 3) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.08, 0), 0.16f, 20,
                        gold ? 1.00f : 0.22f, gold ? 0.88f : 0.96f, gold ? 0.36f : 0.68f);
            } else if (e.petrifyTicks > 0 && tickCounter % 5 == 0) {
                double a = (tickCounter * 0.5 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(a) * 0.7, living.getBbHeight() * 0.5, Math.sin(a) * 0.7);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.03, 0), 0.10f, 16, 0.22f, 0.96f, 0.68f);
            }
        }
    }
}
