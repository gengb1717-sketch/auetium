package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.CloudStatusSyncPayload;
import net.minecraft.client.Minecraft;
import com.aetherium.arcana.entity.FrostDragonEntity;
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
        public int cloudFormTicks;
        public int heldLightningTicks;

        CloudClientEntry(int entityId, int sleepTicks, int sunTicks, int cloudFormTicks, int heldLightningTicks) {
            this.entityId = entityId;
            this.sleepTicks = sleepTicks;
            this.sunTicks = sunTicks;
            this.cloudFormTicks = cloudFormTicks;
            this.heldLightningTicks = heldLightningTicks;
        }
    }

    public static void handleSync(CloudStatusSyncPayload p) {
        if (p.sleepTicks() <= 0 && p.sunTicks() <= 0 && p.cloudFormTicks() <= 0 && p.heldLightningTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new CloudClientEntry(
                    p.entityId(), p.sleepTicks(), p.sunTicks(), p.cloudFormTicks(), p.heldLightningTicks()));
        }
    }

    public static Collection<CloudClientEntry> getAll() { return ENTRIES.values(); }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused()) return;
        if (mc.player != null && mc.player.getVehicle() instanceof FrostDragonEntity dragon) {
            dragon.setClientAscend(mc.options.keyJump.isDown());
        }
        if (ENTRIES.isEmpty()) return;
        tickCounter++;

        if (mc.player != null) {
            CloudClientEntry local = ENTRIES.get(mc.player.getId());
            if (local != null && local.cloudFormTicks > 0 && !mc.player.getAbilities().flying) {
                Vec3 cur = mc.player.getDeltaMovement();
                double vy;
                if (mc.options.keyJump.isDown()) vy = Math.min(0.46, cur.y + 0.14);
                else if (mc.options.keyShift.isDown()) vy = Math.max(-0.38, cur.y - 0.12);
                else vy = cur.y * 0.65 + Math.sin(tickCounter * 0.22) * 0.015;

                double vx = cur.x, vz = cur.z;
                if (mc.options.keyUp.isDown()) {
                    Vec3 look = mc.player.getLookAngle();
                    Vec3 flat = new Vec3(look.x, 0, look.z);
                    if (flat.lengthSqr() > 1e-4) {
                        flat = flat.normalize();
                        vx = vx * 0.72 + flat.x * 0.24;
                        vz = vz * 0.72 + flat.z * 0.24;
                    }
                }
                mc.player.setDeltaMovement(vx, vy, vz);
                mc.player.fallDistance = 0.0f;
            }
        }

        Iterator<Map.Entry<Integer, CloudClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            CloudClientEntry e = it.next().getValue();
            if (e.sleepTicks > 0) e.sleepTicks--;
            if (e.sunTicks > 0) e.sunTicks--;
            if (e.cloudFormTicks > 0) e.cloudFormTicks--;
            if (e.heldLightningTicks > 0) e.heldLightningTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.sleepTicks <= 0 && e.sunTicks <= 0 && e.cloudFormTicks <= 0 && e.heldLightningTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove(); continue;
            }
            if (e.sleepTicks > 0 && tickCounter % 5 == 0) {
                double ang = (tickCounter * 0.45 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.35, living.getBbWidth() * 0.55);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() + 0.35, Math.sin(ang) * rad);
                boolean gold = (tickCounter / 5) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(Math.cos(ang) * 0.015, 0.045, Math.sin(ang) * 0.015), 0.10f, 22, gold ? 1.0f : 0.78f, gold ? 0.92f : 0.84f, gold ? 0.52f : 1.0f);
            }
            if (e.sunTicks > 0 && tickCounter % 3 == 0) {
                double ang = (tickCounter * 0.75 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.75, 0.2 + (tickCounter % 15) * 0.11, Math.sin(ang) * 0.75);
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.06, 0), 0.11f, 20, 1.0f, 0.90f, 0.45f);
            }
            if (e.cloudFormTicks > 0 && tickCounter % 2 == 0) {
                double ang = (tickCounter * 0.95 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.75, 0.35 + ((tickCounter % 8) * 0.16), Math.sin(ang) * 0.75);
                boolean gold = (tickCounter / 2) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.03, 0), 0.12f, 18, gold ? 1.00f : 0.62f, gold ? 0.92f : 0.92f, gold ? 0.48f : 1.00f);
            }
            if (e.heldLightningTicks > 0 && tickCounter % 2 == 0) {
                double ang = (tickCounter * 1.35 + e.entityId) % (Math.PI * 2.0);
                Vec3 sp = living.position().add(Math.cos(ang) * 0.85, 0.75 + ((tickCounter % 6) * 0.20), Math.sin(ang) * 0.85);
                boolean gold = (tickCounter / 2) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(Math.cos(ang) * 0.04, 0.05, Math.sin(ang) * 0.04), 0.12f, 14,
                        gold ? 1.00f : 0.48f, gold ? 0.92f : 0.94f, gold ? 0.42f : 1.00f);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        CloudClientEntry ce = ENTRIES.get(entity.getId());
        if (ce != null && ce.sleepTicks > 0 && entity != Minecraft.getInstance().player) {
            float nod = 35.0f + (float) Math.sin((tickCounter + event.getPartialTick()) * 0.14 + entity.getId()) * 5.0f;
            entity.setXRot(nod); entity.xRotO = nod;
            entity.walkAnimation.setSpeed(0.0f); entity.swingTime = 0; entity.attackAnim = 0.0f; entity.oAttackAnim = 0.0f;
        }
    }
}
