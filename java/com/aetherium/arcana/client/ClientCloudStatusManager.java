package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.CloudStatusSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientCloudStatusManager {

    private static final Map<Integer, CloudClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class CloudClientEntry {
        public final int entityId;
        public int sleepTicks;
        public int sunTicks;

        CloudClientEntry(int entityId, int sleepTicks, int sunTicks) {
            this.entityId = entityId;
            this.sleepTicks = sleepTicks;
            this.sunTicks = sunTicks;
        }
    }

    public static void handleSync(CloudStatusSyncPayload p) {
        if (p.sleepTicks() <= 0 && p.sunTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new CloudClientEntry(p.entityId(), p.sleepTicks(), p.sunTicks()));
        }
    }

    public static Collection<CloudClientEntry> getAll() {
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

        Iterator<Map.Entry<Integer, CloudClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            CloudClientEntry e = it.next().getValue();
            if (e.sleepTicks > 0) e.sleepTicks--;
            if (e.sunTicks > 0) e.sunTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.sleepTicks <= 0 && e.sunTicks <= 0) || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if (e.sleepTicks > 0 && tickCounter % 5 == 0) {
                double ang = (tickCounter * 0.45 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.35, living.getBbWidth() * 0.55);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() + 0.35, Math.sin(ang) * rad);
                boolean gold = (tickCounter / 5) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(Math.cos(ang) * 0.015, 0.045, Math.sin(ang) * 0.015),
                        0.10f, 22, gold ? 1.0f : 0.78f, gold ? 0.92f : 0.84f, gold ? 0.52f : 1.0f);
            }
            if (e.sunTicks > 0 && tickCounter % 3 == 0) {
                double ang = (tickCounter * 0.75 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.75, 0.2 + (tickCounter % 15) * 0.11, Math.sin(ang) * 0.75);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.06, 0), 0.11f, 20, 1.0f, 0.90f, 0.45f);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        CloudClientEntry ce = ENTRIES.get(entity.getId());
        if (ce != null && ce.sleepTicks > 0 && entity != Minecraft.getInstance().player) {
            float nod = 35.0f + (float) Math.sin((tickCounter + event.getPartialTick()) * 0.14 + entity.getId()) * 5.0f;
            entity.setXRot(nod);
            entity.xRotO = nod;
            entity.walkAnimation.setSpeed(0.0f);
            entity.swingTime = 0;
            entity.attackAnim = 0.0f;
            entity.oAttackAnim = 0.0f;
        }
    }
}
