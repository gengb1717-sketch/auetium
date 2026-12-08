package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.GravityStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * Серверная система невесомости (Zero-G) с защитой от вечного стана:
 * после выхода из невесомости существо получает 2.5 сек иммунитета к повторному базовому подъёму
 * (мифические ультимейты и Поле Невесомости всё равно могут его поднять).
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GravityManager {

    private static final int IMMUNITY_TICKS = 50; // 2.5 сек защиты от вечного стана!

    private static final Map<UUID, ZeroGEntry> SUSPENDED = new HashMap<>();
    private static final Map<UUID, Integer> IMMUNITY = new HashMap<>();
    private static final Map<UUID, PendingSlam> SLAMS = new HashMap<>();

    private static class ZeroGEntry {
        final ServerLevel level;
        final LivingEntity entity;
        double targetY;
        int remainingTicks;
        int age = 0;
        final boolean prevNoGravity;
        boolean externalControl;

        ZeroGEntry(ServerLevel level, LivingEntity entity, double targetY, int ticks, boolean externalControl) {
            this.level = level;
            this.entity = entity;
            this.targetY = targetY;
            this.remainingTicks = ticks;
            this.prevNoGravity = entity.isNoGravity();
            this.externalControl = externalControl;
        }
    }

    private static class PendingSlam {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        final String spellId;
        final double startY;
        final float baseImpactDamage;
        final float extraPerBlock;
        int ticksLeft = 24;

        PendingSlam(ServerLevel level, LivingEntity entity, UUID casterId, String spellId,
                    double startY, float baseImpactDamage, float extraPerBlock) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.spellId = spellId;
            this.startY = startY;
            this.baseImpactDamage = baseImpactDamage;
            this.extraPerBlock = extraPerBlock;
        }
    }

    public static boolean isZeroG(LivingEntity entity) {
        return SUSPENDED.containsKey(entity.getUUID());
    }

    public static boolean isImmune(LivingEntity entity) {
        return IMMUNITY.getOrDefault(entity.getUUID(), 0) > 0;
    }

    public static void suspend(ServerLevel level, LivingEntity entity, int durationTicks, double liftBlocks, boolean externalControl) {
        suspend(level, entity, durationTicks, liftBlocks, externalControl, false);
    }

    public static void suspend(ServerLevel level, LivingEntity entity, int durationTicks, double liftBlocks,
                               boolean externalControl, boolean ignoreImmunity) {
        if (!entity.isAlive() || durationTicks <= 0) return;

        ZeroGEntry existing = SUSPENDED.get(entity.getUUID());
        if (existing != null) {
            // При повторном наложении не позволяем бесконечно обновлять базовый стан
            if (externalControl || ignoreImmunity) {
                existing.remainingTicks = Math.max(existing.remainingTicks, durationTicks);
                existing.targetY = Math.max(existing.targetY, entity.getY() + liftBlocks * 0.45);
                existing.externalControl = externalControl;
                sync(level, entity, existing.remainingTicks);
            }
            return;
        }

        if (!ignoreImmunity && isImmune(entity)) {
            return;
        }

        double hoverY = entity.getY() + liftBlocks;
        ZeroGEntry entry = new ZeroGEntry(level, entity, hoverY, durationTicks, externalControl);
        entity.setNoGravity(true);
        entity.fallDistance = 0.0f;
        SUSPENDED.put(entity.getUUID(), entry);

        sync(level, entity, durationTicks);
    }

    public static void release(LivingEntity entity) {
        ZeroGEntry entry = SUSPENDED.remove(entity.getUUID());
        if (entry == null) return;
        entity.setNoGravity(entry.prevNoGravity);
        IMMUNITY.put(entity.getUUID(), IMMUNITY_TICKS);
        sync(entry.level, entity, 0);
    }

    public static void crushDown(ServerLevel level, LivingEntity entity, UUID casterId, String spellId,
                                 double slamSpeed, float baseImpactDamage, float extraPerBlock) {
        boolean wasFloating = isZeroG(entity);
        release(entity);

        double startY = entity.getY();
        entity.setDeltaMovement(entity.getDeltaMovement().x * 0.25, -Math.abs(slamSpeed), entity.getDeltaMovement().z * 0.25);
        entity.hurtMarked = true;

        float dmg = wasFloating ? baseImpactDamage * 1.45f : baseImpactDamage;
        SLAMS.put(entity.getUUID(), new PendingSlam(level, entity, casterId, spellId, startY, dmg, extraPerBlock));
    }

    private static void sync(ServerLevel level, LivingEntity entity, int ticks) {
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new GravityStatusSyncPayload(entity.getId(), ticks));
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 0. Тикаем иммунитет к повторному подъёму в невесомость
        if (!IMMUNITY.isEmpty()) {
            Iterator<Map.Entry<UUID, Integer>> iit = IMMUNITY.entrySet().iterator();
            while (iit.hasNext()) {
                Map.Entry<UUID, Integer> e = iit.next();
                int left = e.getValue() - 1;
                if (left <= 0) iit.remove();
                else e.setValue(left);
            }
        }

        // 1. Обновление парящих существ
        if (!SUSPENDED.isEmpty()) {
            Iterator<Map.Entry<UUID, ZeroGEntry>> it = SUSPENDED.entrySet().iterator();
            while (it.hasNext()) {
                ZeroGEntry entry = it.next().getValue();
                LivingEntity e = entry.entity;

                if (!e.isAlive() || e.isRemoved()) {
                    it.remove();
                    continue;
                }

                entry.age++;
                entry.remainingTicks--;
                if (entry.remainingTicks <= 0) {
                    it.remove();
                    e.setNoGravity(entry.prevNoGravity);
                    IMMUNITY.put(e.getUUID(), IMMUNITY_TICKS);
                    sync(entry.level, e, 0);
                    continue;
                }

                e.setNoGravity(true);
                e.fallDistance = 0.0f;

                if (!entry.externalControl) {
                    double bob = Math.sin(entry.age * 0.09 + e.getId()) * 0.35;
                    double desiredY = entry.targetY + bob;
                    double dy = (desiredY - e.getY()) * 0.10;
                    dy = Math.max(-0.18, Math.min(0.24, dy));
                    Vec3 cur = e.getDeltaMovement();
                    e.setDeltaMovement(cur.x * 0.90, cur.y * 0.65 + dy, cur.z * 0.90);
                    e.hurtMarked = true;
                }

                if (entry.remainingTicks % 15 == 0) {
                    sync(entry.level, e, entry.remainingTicks);
                }
            }
        }

        // 2. Отслеживание контакта с землёй после Пресса / Инверсии
        if (!SLAMS.isEmpty()) {
            Iterator<Map.Entry<UUID, PendingSlam>> sit = SLAMS.entrySet().iterator();
            while (sit.hasNext()) {
                PendingSlam s = sit.next().getValue();
                LivingEntity e = s.entity;
                if (!e.isAlive() || e.isRemoved()) {
                    sit.remove();
                    continue;
                }
                s.ticksLeft--;
                if (e.onGround() || s.ticksLeft <= 0) {
                    sit.remove();
                    double dropHeight = Math.max(0.0, s.startY - e.getY());
                    float bonus = (float) Math.min(18.0, dropHeight * s.extraPerBlock);
                    float totalDmg = s.baseImpactDamage + bonus;

                    ServerPlayer caster = s.level.getServer().getPlayerList().getPlayer(s.casterId);
                    float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                    boolean wasAlive = e.isAlive();
                    if (caster != null) {
                        e.hurt(s.level.damageSources().indirectMagic(caster, caster), totalDmg * mult);
                        WizardProgressionManager.grantCombatXp(caster, s.spellId, e, wasAlive && !e.isAlive(),
                                dropHeight >= 3.0 ? 8 : 3);
                    } else {
                        e.hurt(s.level.damageSources().fall(), totalDmg);
                    }
                    e.fallDistance = 0.0f;

                    s.level.playSound(null, e.getX(), e.getY(), e.getZ(),
                            SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 0.72f);
                    PacketDistributor.sendToPlayersNear(s.level, null, e.getX(), e.getY() + 0.15, e.getZ(), 96.0,
                            new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, e.getX(), e.getY() + 0.15, e.getZ(),
                                    0, 1, 0, 1.3f + (float) Math.min(1.5, dropHeight * 0.12)));
                } else {
                    Vec3 dm = e.getDeltaMovement();
                    e.setDeltaMovement(dm.x * 0.85, Math.min(dm.y - 0.18, -1.35), dm.z * 0.85);
                    e.hurtMarked = true;
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        SLAMS.remove(e.getUUID());
        IMMUNITY.remove(e.getUUID());
        if (SUSPENDED.containsKey(e.getUUID())) {
            release(e);
        }
    }
}
