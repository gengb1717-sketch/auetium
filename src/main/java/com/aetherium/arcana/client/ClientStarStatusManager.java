package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.StarStatusSyncPayload;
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
public class ClientStarStatusManager {

    private static final Map<Integer, StarClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class StarClientEntry {
        public final int entityId;
        public int markTicks;
        public int bindTicks;
        public int aegisTicks;

        StarClientEntry(int entityId, int markTicks, int bindTicks, int aegisTicks) {
            this.entityId = entityId;
            this.markTicks = markTicks;
            this.bindTicks = bindTicks;
            this.aegisTicks = aegisTicks;
        }
    }

    public static void handleSync(StarStatusSyncPayload p) {
        if (p.markTicks() <= 0 && p.bindTicks() <= 0 && p.aegisTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new StarClientEntry(p.entityId(), p.markTicks(), p.bindTicks(), p.aegisTicks()));
        }
    }

    public static Collection<StarClientEntry> getAll() {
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

        Iterator<Map.Entry<Integer, StarClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            StarClientEntry e = it.next().getValue();
            if (e.markTicks > 0) e.markTicks--;
            if (e.bindTicks > 0) e.bindTicks--;
            if (e.aegisTicks > 0) e.aegisTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.markTicks <= 0 && e.bindTicks <= 0 && e.aegisTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.markTicks > 0 && tickCounter % 5 == 0) {
                double ang = (tickCounter * 0.65 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.35, living.getBbWidth() * 0.65);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() + 0.45, Math.sin(ang) * rad);
                boolean blue = (tickCounter / 5) % 3 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.04, 0), 0.10f, 18,
                        blue ? 0.36f : 1.00f, blue ? 0.78f : 0.88f, blue ? 1.00f : 0.38f);
            }
            if (e.aegisTicks > 0 && tickCounter % 3 == 0) {
                double ang = (tickCounter * 0.7 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 1.15, 0.5 + (tickCounter % 12) * 0.12, Math.sin(ang) * 1.15);
                boolean blue = (tickCounter / 3) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.035, 0), 0.09f, 18,
                        blue ? 0.38f : 1.00f, blue ? 0.82f : 0.90f, blue ? 1.00f : 0.44f);
            }
        }
    }
}
