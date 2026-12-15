package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.LightningStatusSyncPayload;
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
public class ClientLightningStatusManager {

    private static final Map<Integer, LightningClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class LightningClientEntry {
        public final int entityId;
        public int chargeStacks;
        public int chargeTicks;
        public int stunTicks;

        LightningClientEntry(int entityId, int chargeStacks, int chargeTicks, int stunTicks) {
            this.entityId = entityId;
            this.chargeStacks = chargeStacks;
            this.chargeTicks = chargeTicks;
            this.stunTicks = stunTicks;
        }
    }

    public static void handleSync(LightningStatusSyncPayload p) {
        if (p.chargeTicks() <= 0 && p.stunTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new LightningClientEntry(p.entityId(), p.chargeStacks(), p.chargeTicks(), p.stunTicks()));
        }
    }

    public static Collection<LightningClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        Iterator<Map.Entry<Integer, LightningClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            LightningClientEntry e = it.next().getValue();
            if (e.chargeTicks > 0) e.chargeTicks--;
            else e.chargeStacks = 0;
            if (e.stunTicks > 0) e.stunTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.chargeTicks <= 0 && e.stunTicks <= 0) || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if ((e.chargeTicks > 0 || e.stunTicks > 0) && tickCounter % 3 == 0) {
                double a = (tickCounter * 1.15 + e.entityId) % (Math.PI * 2.0);
                double r = Math.max(0.45, living.getBbWidth() * 0.72);
                Vec3 sp = living.position().add(Math.cos(a) * r, living.getBbHeight() * (0.3 + ((tickCounter % 5) * 0.14)), Math.sin(a) * r);
                boolean violet = (tickCounter / 3) % 3 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.05, 0), 0.11f, 11,
                        violet ? 0.78f : 0.24f, violet ? 0.56f : 0.90f, 1.00f);
            }
        }
    }
}
