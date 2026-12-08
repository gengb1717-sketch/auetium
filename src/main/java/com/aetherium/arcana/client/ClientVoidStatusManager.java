package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.VoidStatusSyncPayload;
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
public class ClientVoidStatusManager {

    private static final Map<Integer, VoidClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class VoidClientEntry {
        public final int entityId;
        public int erosionStacks;
        public int erosionTicks;
        public int exileTicks;
        public int mirrorTicks;

        VoidClientEntry(int entityId, int erosionStacks, int erosionTicks, int exileTicks, int mirrorTicks) {
            this.entityId = entityId;
            this.erosionStacks = erosionStacks;
            this.erosionTicks = erosionTicks;
            this.exileTicks = exileTicks;
            this.mirrorTicks = mirrorTicks;
        }
    }

    public static void handleSync(VoidStatusSyncPayload p) {
        if (p.erosionTicks() <= 0 && p.exileTicks() <= 0 && p.mirrorTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new VoidClientEntry(
                    p.entityId(), p.erosionStacks(), p.erosionTicks(), p.exileTicks(), p.mirrorTicks()));
        }
    }

    public static Collection<VoidClientEntry> getAll() {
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

        Iterator<Map.Entry<Integer, VoidClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            VoidClientEntry e = it.next().getValue();
            if (e.erosionTicks > 0) e.erosionTicks--;
            else e.erosionStacks = 0;
            if (e.exileTicks > 0) e.exileTicks--;
            if (e.mirrorTicks > 0) e.mirrorTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.erosionTicks <= 0 && e.exileTicks <= 0 && e.mirrorTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.erosionTicks > 0 && tickCounter % 5 == 0) {
                double ang = (tickCounter * 0.8 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.45, living.getBbWidth() * 0.72);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() * 0.55, Math.sin(ang) * rad);
                boolean cyan = (tickCounter / 5) % 3 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.04, 0), 0.10f, 16,
                        cyan ? 0.34f : 1.00f, cyan ? 0.96f : 0.18f, cyan ? 1.00f : 0.56f);
            }
            if (e.exileTicks > 0 && tickCounter % 3 == 0) {
                double ang = (tickCounter * 1.1 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.85, living.getBbHeight() * 0.5, Math.sin(ang) * 0.85);
                VfxEngine.spawnEmber(sp, new Vec3(-Math.cos(ang) * 0.06, 0.02, -Math.sin(ang) * 0.06),
                        0.12f, 14, 1.00f, 0.16f, 0.54f);
            }
        }
    }
}
