package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.GravityStatusSyncPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Клиентский контроллер невесомости (Zero-G):
 * плавно наклоняет и медленно вращает парящих в невесомости существ вокруг их центра масс,
 * создавая невероятно красивое ощущение космической невесомости!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientGravityManager {

    private static final Map<Integer, ZeroGClientEntry> ZERO_G = new ConcurrentHashMap<>();
    private static final Set<Integer> PUSHED_IN_FRAME = new HashSet<>();

    public static class ZeroGClientEntry {
        public final int entityId;
        public int remainingTicks;
        public int ageTicks = 0;

        ZeroGClientEntry(int entityId, int ticks) {
            this.entityId = entityId;
            this.remainingTicks = ticks;
        }
    }

    public static void handleSync(GravityStatusSyncPayload p) {
        if (p.zeroGTicks() <= 0) {
            ZERO_G.remove(p.entityId());
        } else {
            ZeroGClientEntry existing = ZERO_G.get(p.entityId());
            if (existing != null) {
                existing.remainingTicks = p.zeroGTicks();
            } else {
                ZERO_G.put(p.entityId(), new ZeroGClientEntry(p.entityId(), p.zeroGTicks()));
            }
        }
    }

    public static Collection<ZeroGClientEntry> getAll() {
        return ZERO_G.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ZERO_G.clear();
            PUSHED_IN_FRAME.clear();
            return;
        }
        if (mc.isPaused() || ZERO_G.isEmpty()) return;

        Iterator<Map.Entry<Integer, ZeroGClientEntry>> it = ZERO_G.entrySet().iterator();
        while (it.hasNext()) {
            ZeroGClientEntry e = it.next().getValue();
            e.ageTicks++;
            e.remainingTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if (e.remainingTicks <= 0 || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        ZeroGClientEntry entry = ZERO_G.get(entity.getId());
        if (entry == null) return;

        float pt = event.getPartialTick();
        float t = (entry.ageTicks + pt) / 20.0f;
        float blendIn = Math.min(1.0f, (entry.ageTicks + pt) / 8.0f);
        float blendOut = Math.min(1.0f, entry.remainingTicks / 8.0f);
        float weight = Math.max(0.0f, Math.min(blendIn, blendOut));
        if (weight <= 0.01f) return;

        float halfH = entity.getBbHeight() * 0.5f;
        float seed = (entity.getId() * 1.37f) % 6.283f;

        // Плавный невесомый наклон, покачивание и медленный космический дрейф вокруг центра масс
        float pitchDeg = (float) Math.sin(t * 1.9f + seed) * 28.0f * weight;
        float rollDeg  = (float) Math.cos(t * 1.5f + seed * 1.7f) * 32.0f * weight;
        float yawSpin  = t * 38.0f * weight;

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        PUSHED_IN_FRAME.add(entity.getId());

        ps.translate(0.0, halfH, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(yawSpin));
        ps.mulPose(Axis.XP.rotationDegrees(pitchDeg));
        ps.mulPose(Axis.ZP.rotationDegrees(rollDeg));
        ps.translate(0.0, -halfH, 0.0);
    }

    @SubscribeEvent
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        int id = event.getEntity().getId();
        if (PUSHED_IN_FRAME.remove(id)) {
            event.getPoseStack().popPose();
        }
    }
}
