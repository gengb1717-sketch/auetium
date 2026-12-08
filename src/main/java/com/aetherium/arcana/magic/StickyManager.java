package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.SlimeStatusSyncPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Управляет уникальными статусами Школы Слизи:
 * 1. Приклеивание к земле (Glued): враг намертво прилипает ногами к поверхности — не может идти
 *    и не может прыгнуть, его тянет вниз (при этом он остаётся живым и может крутиться, в отличие от статуи Льда!).
 * 2. Паразитная слизь (Parasite): синхронизирует на клиент живых пульсирующих слизней, вцепившихся во врага.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class StickyManager {

    private static final Map<UUID, GluedEntry> GLUED = new HashMap<>();
    private static final Map<UUID, ParasiteVisEntry> PARASITED = new HashMap<>();

    private static class GluedEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final double anchorX;
        final double anchorZ;
        int remainingTicks;

        GluedEntry(ServerLevel level, LivingEntity entity, int ticks) {
            this.level = level;
            this.entity = entity;
            this.anchorX = entity.getX();
            this.anchorZ = entity.getZ();
            this.remainingTicks = ticks;
        }
    }

    private static class ParasiteVisEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int remainingTicks;
        int count;

        ParasiteVisEntry(ServerLevel level, LivingEntity entity, int ticks, int count) {
            this.level = level;
            this.entity = entity;
            this.remainingTicks = ticks;
            this.count = count;
        }
    }

    public static boolean isGlued(LivingEntity entity) {
        return GLUED.containsKey(entity.getUUID());
    }

    public static void glueToGround(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;

        GluedEntry existing = GLUED.get(entity.getUUID());
        if (existing != null) {
            existing.remainingTicks = Math.max(existing.remainingTicks, durationTicks);
            sync(level, entity);
            return;
        }

        GluedEntry entry = new GluedEntry(level, entity, durationTicks);
        GLUED.put(entity.getUUID(), entry);
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 4, false, false));
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.9f, 0.85f);
        sync(level, entity);
    }

    public static void setParasiteVisual(ServerLevel level, LivingEntity entity, int durationTicks, int parasiteCount) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        ParasiteVisEntry cur = PARASITED.get(entity.getUUID());
        if (cur != null) {
            cur.remainingTicks = Math.max(cur.remainingTicks, durationTicks);
            cur.count = Math.min(4, cur.count + parasiteCount);
        } else {
            PARASITED.put(entity.getUUID(), new ParasiteVisEntry(level, entity, durationTicks, Math.min(4, parasiteCount)));
        }
        sync(level, entity);
    }

    public static void clearAll(ServerLevel level, LivingEntity entity) {
        GLUED.remove(entity.getUUID());
        PARASITED.remove(entity.getUUID());
        sync(level, entity);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        GluedEntry g = GLUED.get(entity.getUUID());
        ParasiteVisEntry p = PARASITED.get(entity.getUUID());
        int gTicks = g != null ? g.remainingTicks : 0;
        int pTicks = p != null ? p.remainingTicks : 0;
        int pCount = p != null ? p.count : 0;
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new SlimeStatusSyncPayload(entity.getId(), gTicks, pTicks, pCount));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!GLUED.isEmpty()) {
            Iterator<Map.Entry<UUID, GluedEntry>> it = GLUED.entrySet().iterator();
            while (it.hasNext()) {
                GluedEntry entry = it.next().getValue();
                LivingEntity e = entry.entity;
                if (!e.isAlive() || e.isRemoved()) {
                    it.remove();
                    continue;
                }
                entry.remainingTicks--;
                if (entry.remainingTicks <= 0) {
                    it.remove();
                    sync(entry.level, e);
                    continue;
                }

                // Приклеиваем X/Z к земле и гасим любую попытку подпрыгнуть вверх
                Vec3 dm = e.getDeltaMovement();
                double pullY = e.onGround() ? -0.15 : Math.min(dm.y - 0.14, -0.25);
                e.setDeltaMovement(0.0, pullY, 0.0);
                double dx = e.getX() - entry.anchorX;
                double dz = e.getZ() - entry.anchorZ;
                if (dx * dx + dz * dz > 0.04) {
                    e.setPos(entry.anchorX, e.getY(), entry.anchorZ);
                }
                e.hurtMarked = true;

                if (entry.remainingTicks % 15 == 0) {
                    sync(entry.level, e);
                }
            }
        }

        if (!PARASITED.isEmpty()) {
            Iterator<Map.Entry<UUID, ParasiteVisEntry>> pit = PARASITED.entrySet().iterator();
            while (pit.hasNext()) {
                ParasiteVisEntry pe = pit.next().getValue();
                LivingEntity e = pe.entity;
                if (!e.isAlive() || e.isRemoved()) {
                    pit.remove();
                    continue;
                }
                pe.remainingTicks--;
                if (pe.remainingTicks <= 0) {
                    pit.remove();
                    sync(pe.level, e);
                } else if (pe.remainingTicks % 15 == 0) {
                    sync(pe.level, e);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level() instanceof ServerLevel sl && (GLUED.containsKey(e.getUUID()) || PARASITED.containsKey(e.getUUID()))) {
            clearAll(sl, e);
        }
    }
}
