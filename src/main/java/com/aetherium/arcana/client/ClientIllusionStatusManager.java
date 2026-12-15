package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.IllusionStatusSyncPayload;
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
public class ClientIllusionStatusManager {

    private static final Map<Integer, IllusionClientEntry> ENTRIES = new ConcurrentHashMap<>();
    private static long tickCounter = 0;

    public static class IllusionClientEntry {
        public final int entityId;
        public int hazeTicks;
        public int dreamTicks;
        public int cageTicks;
        public int stealthTicks;

        IllusionClientEntry(int entityId, int hazeTicks, int dreamTicks, int cageTicks, int stealthTicks) {
            this.entityId = entityId;
            this.hazeTicks = hazeTicks;
            this.dreamTicks = dreamTicks;
            this.cageTicks = cageTicks;
            this.stealthTicks = stealthTicks;
        }
    }

    public static void handleSync(IllusionStatusSyncPayload p) {
        if (p.hazeTicks() <= 0 && p.dreamTicks() <= 0 && p.cageTicks() <= 0 && p.stealthTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new IllusionClientEntry(
                    p.entityId(), p.hazeTicks(), p.dreamTicks(), p.cageTicks(), p.stealthTicks()));
        }
    }

    public static Collection<IllusionClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        Iterator<Map.Entry<Integer, IllusionClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            IllusionClientEntry e = it.next().getValue();
            if (e.hazeTicks > 0) e.hazeTicks--;
            if (e.dreamTicks > 0) e.dreamTicks--;
            if (e.cageTicks > 0) e.cageTicks--;
            if (e.stealthTicks > 0) e.stealthTicks--;

            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.hazeTicks <= 0 && e.dreamTicks <= 0 && e.cageTicks <= 0 && e.stealthTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if ((e.hazeTicks > 0 || e.dreamTicks > 0) && tickCounter % 4 == 0) {
                double a = (tickCounter * 0.72 + e.entityId) % (Math.PI * 2.0);
                double r = Math.max(0.45, living.getBbWidth() * 0.75);
                Vec3 sp = living.position().add(Math.cos(a) * r, living.getBbHeight() + 0.32, Math.sin(a) * r);
                boolean aqua = (tickCounter / 4) % 2 == 0;
                VfxEngine.spawnEmber(sp, new Vec3(0, 0.04, 0), 0.11f, 18,
                        aqua ? 0.36f : 0.94f, aqua ? 0.95f : 0.38f, 1.00f);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        IllusionClientEntry ie = ENTRIES.get(entity.getId());
        if (ie != null && ie.dreamTicks > 0 && entity != Minecraft.getInstance().player) {
            float nod = 36.0f + (float) Math.sin((tickCounter + event.getPartialTick()) * 0.14 + entity.getId()) * 5.5f;
            entity.setXRot(nod);
            entity.xRotO = nod;
            entity.walkAnimation.setSpeed(0.0f);
            entity.swingTime = 0;
            entity.attackAnim = 0.0f;
            entity.oAttackAnim = 0.0f;
        }
    }
}
