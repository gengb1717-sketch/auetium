package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.FreezeSyncPayload;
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

/**
 * Клиентский фиксатор статуйной заморозки:
 * каждый тик и прямо перед отрисовкой модели (RenderLivingEvent.Pre) жёстко фиксирует
 * повороты головы, тела, шаг конечностей и взмахи, чтобы замороженное существо не шевелилось совсем.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientFreezeManager {

    private static final Map<Integer, ClientFrozenEntity> FROZEN = new ConcurrentHashMap<>();

    public static class ClientFrozenEntity {
        public final int entityId;
        public int remainingTicks;
        public final float yRot;
        public final float xRot;
        public final float yHeadRot;
        public final float yBodyRot;

        ClientFrozenEntity(int entityId, int ticks, float yRot, float xRot, float yHeadRot, float yBodyRot) {
            this.entityId = entityId;
            this.remainingTicks = ticks;
            this.yRot = yRot;
            this.xRot = xRot;
            this.yHeadRot = yHeadRot;
            this.yBodyRot = yBodyRot;
        }
    }

    public static void handleSync(FreezeSyncPayload p) {
        if (p.ticks() <= 0) {
            FROZEN.remove(p.entityId());
        } else {
            FROZEN.put(p.entityId(), new ClientFrozenEntity(
                    p.entityId(), p.ticks(), p.yRot(), p.xRot(), p.yHeadRot(), p.yBodyRot()));
        }
    }

    public static Collection<ClientFrozenEntity> getFrozenEntities() {
        return FROZEN.values();
    }

    private static void lockEntityPose(LivingEntity entity, ClientFrozenEntity fe) {
        entity.setYRot(fe.yRot);
        entity.yRotO = fe.yRot;
        entity.setXRot(fe.xRot);
        entity.xRotO = fe.xRot;
        entity.setYHeadRot(fe.yHeadRot);
        entity.yHeadRotO = fe.yHeadRot;
        entity.setYBodyRot(fe.yBodyRot);
        entity.yBodyRotO = fe.yBodyRot;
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
            FROZEN.clear();
            return;
        }
        if (mc.isPaused() || FROZEN.isEmpty()) return;

        Iterator<Map.Entry<Integer, ClientFrozenEntity>> it = FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            ClientFrozenEntity fe = it.next().getValue();
            fe.remainingTicks--;
            Entity ent = mc.level.getEntity(fe.entityId);
            if (fe.remainingTicks <= 0 || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
                continue;
            }
            lockEntityPose(living, fe);
        }
    }

    @SubscribeEvent
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        ClientFrozenEntity fe = FROZEN.get(entity.getId());
        if (fe != null) {
            lockEntityPose(entity, fe);
        }
    }
}
