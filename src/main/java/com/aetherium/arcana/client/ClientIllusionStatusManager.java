package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.vfx.VfxEngine;
import com.aetherium.arcana.network.IllusionStatusSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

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
        public int paradoxTicks;
        public Vec3 cageAnchor;

        IllusionClientEntry(int entityId, int hazeTicks, int dreamTicks, int cageTicks,
                            int stealthTicks, int paradoxTicks, Vec3 cageAnchor) {
            this.entityId = entityId;
            this.hazeTicks = hazeTicks;
            this.dreamTicks = dreamTicks;
            this.cageTicks = cageTicks;
            this.stealthTicks = stealthTicks;
            this.paradoxTicks = paradoxTicks;
            this.cageAnchor = cageAnchor;
        }
    }

    public static void handleSync(IllusionStatusSyncPayload p) {
        if (p.hazeTicks() <= 0 && p.dreamTicks() <= 0 && p.cageTicks() <= 0
                && p.stealthTicks() <= 0 && p.paradoxTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            IllusionClientEntry prev = ENTRIES.get(p.entityId());
            Vec3 anchor = (prev != null && prev.cageTicks > 0) ? prev.cageAnchor : null;
            if (p.cageTicks() > 0 && anchor == null) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) {
                    Entity ent = mc.level.getEntity(p.entityId());
                    if (ent != null) anchor = ent.position();
                }
            }
            ENTRIES.put(p.entityId(), new IllusionClientEntry(
                    p.entityId(), p.hazeTicks(), p.dreamTicks(), p.cageTicks(),
                    p.stealthTicks(), p.paradoxTicks(), anchor));
        }
    }

    public static IllusionClientEntry getLocalEntry() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        return ENTRIES.get(mc.player.getId());
    }

    public static Collection<IllusionClientEntry> getAll() {
        return ENTRIES.values();
    }

    // 1. ИНВЕРСИЯ И ПОДМЕНА УПРАВЛЕНИЯ ПРИ «ПАРАДОКСЕ ТЕССЕРАКТА»!
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || event.getEntity() != mc.player) return;
        IllusionClientEntry e = ENTRIES.get(mc.player.getId());
        if (e == null || e.paradoxTicks <= 0) return;

        Input inp = event.getInput();
        float fwd = inp.forwardImpulse;
        float left = inp.leftImpulse;

        // Каждые 2.5с (50 тиков) оси управления сдвигаются: полная инверсия <-> поворот на 90°!
        int phase = (int) ((tickCounter / 50L) % 3L);
        if (phase == 0) {
            inp.forwardImpulse = -fwd;
            inp.leftImpulse = -left;
        } else if (phase == 1) {
            inp.forwardImpulse = left;
            inp.leftImpulse = -fwd;
        } else {
            inp.forwardImpulse = -left;
            inp.leftImpulse = fwd;
        }
    }

    // 2. КАЧКА КАМЕРЫ ИЗ СТОРОНЫ В СТОРОНУ ПРИ ПАРАДОКСЕ / ТУМАНЕ И ДРОЖЬ УЖАСА В ПСИХИЧЕСКОЙ КЛЕТКЕ!
    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        IllusionClientEntry e = ENTRIES.get(mc.player.getId());
        if (e == null) return;

        double t = (tickCounter + event.getPartialTick()) * 0.05;
        if (e.paradoxTicks > 0) {
            float fade = Math.min(1.0f, e.paradoxTicks / 15.0f);
            float roll = (float) (Math.sin(t * 2.4) * 14.5 + Math.cos(t * 5.2) * 4.2) * fade;
            event.setRoll(event.getRoll() + roll);
        } else if (e.cageTicks > 0) {
            float fade = Math.min(1.0f, e.cageTicks / 12.0f);
            float tremor = (float) (Math.sin(t * 19.0) * 1.8) * fade;
            event.setRoll(event.getRoll() + tremor);
        } else if (e.hazeTicks > 0) {
            float fade = Math.min(1.0f, e.hazeTicks / 15.0f);
            float sway = (float) (Math.sin(t * 1.9) * 5.5) * fade;
            event.setRoll(event.getRoll() + sway);
        }
    }

    // 3. САМОПРОИЗВОЛЬНЫЙ ПОВОРОТ ГОЛОВЫ ПРИ ПАРАДОКСЕ ТЕССЕРАКТА + КЛИЕНТСКИЕ ЧАСТИЦЫ!
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;
        tickCounter++;

        // Непроизвольное вращение головы у поражённого Парадоксом локального игрока!
        if (mc.player != null) {
            IllusionClientEntry local = ENTRIES.get(mc.player.getId());
            if (local != null && local.paradoxTicks > 0) {
                double wave = Math.sin(tickCounter * 0.16) * 2.4 + Math.cos(tickCounter * 0.37) * 1.8;
                double pitchDrift = Math.sin(tickCounter * 0.23) * 1.25;
                mc.player.setYRot((float) (mc.player.getYRot() + wave));
                float newPitch = (float) Math.max(-85.0, Math.min(85.0, mc.player.getXRot() + pitchDrift));
                mc.player.setXRot(newPitch);
            }
        }

        Iterator<Map.Entry<Integer, IllusionClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            IllusionClientEntry e = it.next().getValue();
            if (e.hazeTicks > 0) e.hazeTicks--;
            if (e.dreamTicks > 0) e.dreamTicks--;
            if (e.cageTicks > 0) e.cageTicks--;
            if (e.stealthTicks > 0) e.stealthTicks--;
            if (e.paradoxTicks > 0) e.paradoxTicks--;

            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.hazeTicks <= 0 && e.dreamTicks <= 0 && e.cageTicks <= 0 && e.stealthTicks <= 0 && e.paradoxTicks <= 0)
                    || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            if ((e.hazeTicks > 0 || e.dreamTicks > 0 || e.paradoxTicks > 0) && tickCounter % 4 == 0) {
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
