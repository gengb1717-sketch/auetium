package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.TimeStatusSyncPayload;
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
public class ClientTimeStatusManager {

    private static final Map<Integer, TimeClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class TimeClientEntry {
        public final int entityId;
        public int stasisTicks;
        public boolean zeroSecond;
        public int dejaVuTicks;
        public int debtTicks;
        public float storedDamage;
        public final float yRot, xRot, yHeadRot, yBodyRot;

        TimeClientEntry(TimeStatusSyncPayload p) {
            this.entityId = p.entityId();
            this.stasisTicks = p.stasisTicks();
            this.zeroSecond = p.zeroSecond();
            this.dejaVuTicks = p.dejaVuTicks();
            this.debtTicks = p.debtTicks();
            this.storedDamage = p.storedDamage();
            this.yRot = p.yRot();
            this.xRot = p.xRot();
            this.yHeadRot = p.yHeadRot();
            this.yBodyRot = p.yBodyRot();
        }
    }

    public static void handleSync(TimeStatusSyncPayload p) {
        if (p.stasisTicks() <= 0 && p.dejaVuTicks() <= 0 && p.debtTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new TimeClientEntry(p));
        }
    }

    public static Collection<TimeClientEntry> getAll() {
        return ENTRIES.values();
    }

    private static void lockPose(LivingEntity entity, TimeClientEntry te) {
        entity.setYRot(te.yRot);
        entity.yRotO = te.yRot;
        entity.setXRot(te.xRot);
        entity.xRotO = te.xRot;
        entity.setYHeadRot(te.yHeadRot);
        entity.yHeadRotO = te.yHeadRot;
        entity.setYBodyRot(te.yBodyRot);
        entity.yBodyRotO = te.yBodyRot;
        entity.setDeltaMovement(Vec3.ZERO);
        entity.walkAnimation.setSpeed(0.0f);
        entity.swingTime = 0;
        entity.attackAnim = 0.0f;
        entity.oAttackAnim = 0.0f;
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

        Iterator<Map.Entry<Integer, TimeClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            TimeClientEntry e = it.next().getValue();
            if (e.stasisTicks > 0) e.stasisTicks--;
            if (e.dejaVuTicks > 0) e.dejaVuTicks--;
            if (e.debtTicks > 0) e.debtTicks--;

            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.stasisTicks <= 0 && e.dejaVuTicks <= 0 && e.debtTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }

            if (e.stasisTicks > 0) {
                lockPose(living, e);
            }

            if (e.dejaVuTicks > 0 && tickCounter % 4 == 0) {
                double ang = (tickCounter * 0.72 + e.entityId) % (Math.PI * 2.0);
                double rad = Math.max(0.45, living.getBbWidth() * 0.75);
                Vec3 sp = living.position().add(Math.cos(ang) * rad, living.getBbHeight() * 0.65, Math.sin(ang) * rad);
                boolean teal = (tickCounter / 4) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0.0, 0.035, 0.0), 0.11f, 16,
                        teal ? 0.36f : 0.96f, teal ? 0.92f : 0.82f, teal ? 0.88f : 0.44f);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        TimeClientEntry te = ENTRIES.get(entity.getId());
        if (te != null && te.stasisTicks > 0) {
            lockPose(entity, te);
        }
    }
}
