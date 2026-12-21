package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.TimeStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class TimeManager {

    private static final Map<UUID, TimeEntry> ENTRIES = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> FALL_SAFE = new ConcurrentHashMap<>();
    private static boolean internalDamage = false;

    public static class TimeEntry {
        final ServerLevel level;
        final LivingEntity entity;
        double x, y, z;
        float yRot, xRot, yHeadRot, yBodyRot;
        boolean noAiModified = false;

        int stasisTicks = 0;
        boolean zeroSecond = false;
        UUID zeroCasterId = null;
        float storedZeroDamage = 0.0f;
        Vec3 zeroKnockDir = Vec3.ZERO;

        int dejaVuTicks = 0;
        long dejaVuReadyTick = 0L;
        UUID dejaVuCasterId = null;

        int debtTicks = 0;
        float storedDebt = 0.0f;

        int syncCounter = 0;

        TimeEntry(ServerLevel level, LivingEntity entity) {
            this.level = level;
            this.entity = entity;
            capturePose(entity);
        }

        void capturePose(LivingEntity e) {
            this.x = e.getX();
            this.y = e.getY();
            this.z = e.getZ();
            this.yRot = e.getYRot();
            this.xRot = e.getXRot();
            this.yHeadRot = e.yHeadRot;
            this.yBodyRot = e.yBodyRot;
        }

        boolean isEmpty() {
            return stasisTicks <= 0 && dejaVuTicks <= 0 && debtTicks <= 0;
        }
    }

    private static TimeEntry getOrCreate(ServerLevel level, LivingEntity entity) {
        return ENTRIES.computeIfAbsent(entity.getUUID(), id -> new TimeEntry(level, entity));
    }

    public static boolean isInStasis(LivingEntity entity) {
        TimeEntry e = ENTRIES.get(entity.getUUID());
        return e != null && e.stasisTicks > 0;
    }

    public static boolean isInZeroSecond(LivingEntity entity) {
        TimeEntry e = ENTRIES.get(entity.getUUID());
        return e != null && e.stasisTicks > 0 && e.zeroSecond;
    }

    public static boolean hasDejaVu(LivingEntity entity) {
        TimeEntry e = ENTRIES.get(entity.getUUID());
        return e != null && e.dejaVuTicks > 0;
    }

    public static boolean hasDebt(LivingEntity entity) {
        TimeEntry e = ENTRIES.get(entity.getUUID());
        return e != null && e.debtTicks > 0;
    }

    public static void grantFallProtection(LivingEntity entity, int ticks) {
        if (ticks > 0) {
            FALL_SAFE.merge(entity.getUUID(), ticks, Math::max);
        }
    }

    public static void applyStasis(ServerLevel level, LivingEntity entity, int ticks, boolean zeroSecond, UUID casterId) {
        if (!entity.isAlive() || ticks <= 0) return;
        TimeEntry entry = getOrCreate(level, entity);
        if (entry.stasisTicks <= 0) {
            entry.capturePose(entity);
            if (entity instanceof Mob mob && !mob.isNoAi()) {
                mob.setNoAi(true);
                mob.getNavigation().stop();
                entry.noAiModified = true;
            }
        }
        entry.stasisTicks = Math.max(entry.stasisTicks, ticks);
        if (zeroSecond) {
            entry.zeroSecond = true;
            entry.zeroCasterId = casterId;
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.fallDistance = 0.0f;
        entity.hurtMarked = true;
        sync(entry);
    }

    public static void releaseStasis(LivingEntity entity) {
        TimeEntry entry = ENTRIES.get(entity.getUUID());
        if (entry == null || entry.stasisTicks <= 0) return;
        entry.stasisTicks = 0;
        entry.zeroSecond = false;
        restoreAiIfNeeded(entry);
        if (entry.isEmpty()) {
            ENTRIES.remove(entity.getUUID());
            syncClear(entry.level, entity);
        } else {
            sync(entry);
        }
    }

    public static void applyDejaVu(ServerLevel level, LivingEntity entity, UUID casterId, int ticks, int delayTicks) {
        if (!entity.isAlive() || ticks <= 0) return;
        TimeEntry entry = getOrCreate(level, entity);
        entry.dejaVuTicks = Math.max(entry.dejaVuTicks, ticks);
        entry.dejaVuReadyTick = level.getGameTime() + Math.max(1, delayTicks);
        entry.dejaVuCasterId = casterId;
        sync(entry);
    }

    public static void applyTimeDebt(ServerLevel level, LivingEntity entity, int ticks) {
        if (!entity.isAlive() || ticks <= 0) return;
        TimeEntry entry = getOrCreate(level, entity);
        if (entry.debtTicks <= 0) {
            entry.storedDebt = 0.0f;
        }
        entry.debtTicks = Math.max(entry.debtTicks, ticks);
        sync(entry);
    }

    public static float consumeTimeDebt(LivingEntity entity) {
        TimeEntry entry = ENTRIES.get(entity.getUUID());
        if (entry == null || entry.debtTicks <= 0) return 0.0f;
        float val = entry.storedDebt;
        entry.debtTicks = 0;
        entry.storedDebt = 0.0f;
        if (entry.isEmpty()) {
            ENTRIES.remove(entity.getUUID());
            syncClear(entry.level, entity);
        } else {
            sync(entry);
        }
        return val;
    }

    public static void detonateZeroSecondForCaster(ServerLevel level, UUID casterId, Vec3 center, double radius, float baseBonusDamage) {
        List<TimeEntry> snapshot = new ArrayList<>(ENTRIES.values());
        for (TimeEntry entry : snapshot) {
            if (entry.level != level || !entry.zeroSecond || entry.stasisTicks <= 0) continue;
            if (casterId != null && entry.zeroCasterId != null && !casterId.equals(entry.zeroCasterId)) continue;
            LivingEntity entity = entry.entity;
            if (!entity.isAlive() || entity.isRemoved()) {
                restoreAiIfNeeded(entry);
                ENTRIES.remove(entity.getUUID(), entry);
                syncClear(entry.level, entity);
                continue;
            }
            if (entity.position().distanceTo(center) > radius + 3.5) continue;
            releaseAndDetonateZero(entry, baseBonusDamage, center);
        }
    }

    private static void releaseAndDetonateZero(TimeEntry entry, float baseBonusDamage, Vec3 blastCenter) {
        LivingEntity entity = entry.entity;
        float stored = entry.storedZeroDamage;
        UUID casterId = entry.zeroCasterId;
        Vec3 knockDir = entry.zeroKnockDir;

        entry.stasisTicks = 0;
        entry.zeroSecond = false;
        entry.storedZeroDamage = 0.0f;
        entry.zeroCasterId = null;
        entry.zeroKnockDir = Vec3.ZERO;
        restoreAiIfNeeded(entry);

        if (entity.isAlive() && !entity.isRemoved()) {
            float totalDmg = baseBonusDamage + stored * 1.35f;
            if (totalDmg > 0.1f) {
                entity.invulnerableTime = 0;
                dealTimeDamage(entry.level, casterId, entity, totalDmg, "time_zero_second", stored > 0.0f ? 10 : 4, true);
            }
            if (entity.isAlive()) {
                Vec3 out = knockDir.lengthSqr() > 1e-4 ? knockDir : entity.position().subtract(blastCenter);
                Vec3 h = new Vec3(out.x, 0.0, out.z);
                h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                double power = 0.85 + Math.min(1.0, stored * 0.025);
                entity.setDeltaMovement(h.x * power, 0.45 + Math.min(0.45, stored * 0.012), h.z * power);
                entity.hurtMarked = true;

                entry.dejaVuTicks = Math.max(entry.dejaVuTicks, 130);
                entry.dejaVuReadyTick = entry.level.getGameTime() + 6L;
                entry.dejaVuCasterId = casterId;
            }
            Vec3 mid = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0);
            PacketDistributor.sendToPlayersNear(entry.level, null, mid.x, mid.y, mid.z, 160.0,
                    new VfxPayload(VfxPayload.TYPE_DEJA_VU_RIFT, mid.x, mid.y, mid.z, 0.0, 1.0, 0.0, 1.35f + Math.min(0.9f, stored * 0.02f)));
        }

        if (!entity.isAlive() || entity.isRemoved() || entry.isEmpty()) {
            ENTRIES.remove(entity.getUUID(), entry);
            syncClear(entry.level, entity);
        } else {
            sync(entry);
        }
    }

    public static void dealTimeDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                      String spellId, int extraComboXp, boolean bypassEvents) {
        if (!target.isAlive() || baseAmount <= 0.0f) return;
        ServerPlayer caster = casterId != null ? level.getServer().getPlayerList().getPlayer(casterId) : null;
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean prev = internalDamage;
        if (bypassEvents) internalDamage = true;
        try {
            boolean wasAlive = target.isAlive();
            if (caster != null) {
                target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
                WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
            } else {
                target.hurt(level.damageSources().magic(), dmg);
            }
        } finally {
            internalDamage = prev;
        }
    }

    private static boolean isTriggerableSource(DamageSource source) {
        String id = source.getMsgId();
        return !id.equals("onFire") && !id.equals("inFire") && !id.equals("cramming")
                && !id.equals("drown") && !id.equals("starve") && !id.equals("fall")
                && !id.equals("dryOut") && !id.equals("outOfWorld");
    }

    private static void restoreAiIfNeeded(TimeEntry entry) {
        if (entry.noAiModified && entry.entity instanceof Mob mob) {
            if (!FreezeManager.isFrozen(entry.entity)) {
                mob.setNoAi(false);
            }
            entry.noAiModified = false;
        }
    }

    private static void sync(TimeEntry entry) {
        LivingEntity e = entry.entity;
        PacketDistributor.sendToPlayersNear(entry.level, null, e.getX(), e.getY(), e.getZ(), 128.0,
                new TimeStatusSyncPayload(e.getId(), entry.stasisTicks, entry.zeroSecond,
                        entry.dejaVuTicks, entry.debtTicks,
                        entry.zeroSecond ? entry.storedZeroDamage : entry.storedDebt,
                        entry.yRot, entry.xRot, entry.yHeadRot, entry.yBodyRot));
    }

    private static void syncClear(ServerLevel level, LivingEntity e) {
        PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY(), e.getZ(), 128.0,
                new TimeStatusSyncPayload(e.getId(), 0, false, 0, 0, 0.0f, 0f, 0f, 0f, 0f));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (internalDamage) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity.level() instanceof ServerLevel level)) return;

        TimeEntry entry = ENTRIES.get(entity.getUUID());
        if (entry == null) return;

        // 1. Дежавю: при попадании любым другим навыком/ударом -> красивый разлом времени + доп. урон!
        if (entry.dejaVuTicks > 0 && level.getGameTime() >= entry.dejaVuReadyTick
                && event.getAmount() >= 2.0f && isTriggerableSource(event.getSource())) {
            entry.dejaVuTicks = 0;
            UUID dvCaster = entry.dejaVuCasterId;
            entry.dejaVuCasterId = null;

            float bonus = Math.min(26.0f, Math.max(7.5f, event.getAmount() * 0.35f));
            event.setAmount(event.getAmount() + bonus);

            Vec3 mid = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.35f, 1.35f);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.30f, 0.92f);
            PacketDistributor.sendToPlayersNear(level, null, mid.x, mid.y, mid.z, 128.0,
                    new VfxPayload(VfxPayload.TYPE_DEJA_VU_RIFT, mid.x, mid.y, mid.z, 0.0, 1.0, 0.0, 1.25f));

            if (dvCaster != null) {
                ServerPlayer sp = level.getServer().getPlayerList().getPlayer(dvCaster);
                if (sp != null) {
                    WizardProgressionManager.grantCombatXp(sp, "time_moment_capture", entity, false, 6);
                }
            }
            if (entry.isEmpty()) {
                ENTRIES.remove(entity.getUUID());
                syncClear(level, entity);
            } else {
                sync(entry);
            }
        }

        // 2. Временной Долг: записываем 45% входящего урона
        if (entry.debtTicks > 0 && event.getAmount() > 0.0f) {
            entry.storedDebt = Math.min(60.0f, entry.storedDebt + event.getAmount() * 0.45f);
            sync(entry);
        }

        // 3. Нулевая Секунда: копим весь урон без отбрасывания и прерывания стазиса!
        if (entry.stasisTicks > 0 && entry.zeroSecond && event.getAmount() > 0.0f) {
            entry.storedZeroDamage = Math.min(180.0f, entry.storedZeroDamage + event.getAmount());
            if (event.getSource().getEntity() != null) {
                Vec3 from = event.getSource().getEntity().position();
                Vec3 dir = entity.position().subtract(from);
                if (dir.lengthSqr() > 1e-4) {
                    entry.zeroKnockDir = dir.normalize();
                }
            }
            event.setCanceled(true);
            Vec3 mid = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0);
            float pitch = Math.min(1.9f, 0.95f + entry.storedZeroDamage * 0.015f);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, pitch);
            PacketDistributor.sendToPlayersNear(level, null, mid.x, mid.y, mid.z, 128.0,
                    new VfxPayload(VfxPayload.TYPE_TIME_BURST, mid.x, mid.y, mid.z, 0.0, 1.0, 0.0, 0.72f));
            sync(entry);
        }
    }

    @SubscribeEvent
    public static void onKnockBack(LivingKnockBackEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        TimeEntry entry = ENTRIES.get(event.getEntity().getUUID());
        if (entry != null && entry.stasisTicks > 0) {
            event.setStrength(0.0f);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (FALL_SAFE.containsKey(event.getEntity().getUUID())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        UUID id = event.getEntity().getUUID();
        FALL_SAFE.remove(id);
        TimeEntry entry = ENTRIES.remove(id);
        if (entry != null) {
            restoreAiIfNeeded(entry);
            syncClear(entry.level, event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ENTRIES.clear();
        FALL_SAFE.clear();
        internalDamage = false;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!FALL_SAFE.isEmpty()) {
            for (Map.Entry<UUID, Integer> e : new ArrayList<>(FALL_SAFE.entrySet())) {
                int left = e.getValue() - 1;
                if (left <= 0) FALL_SAFE.remove(e.getKey(), e.getValue());
                else FALL_SAFE.replace(e.getKey(), e.getValue(), left);
            }
        }

        if (ENTRIES.isEmpty()) return;
        List<TimeEntry> toDetonate = null;
        for (TimeEntry entry : new ArrayList<>(ENTRIES.values())) {
            LivingEntity entity = entry.entity;
            if (!entity.isAlive() || entity.isRemoved()) {
                restoreAiIfNeeded(entry);
                ENTRIES.remove(entity.getUUID(), entry);
                syncClear(entry.level, entity);
                continue;
            }

            if (entry.dejaVuTicks > 0) entry.dejaVuTicks--;
            if (entry.debtTicks > 0) {
                entry.debtTicks--;
                if (entry.debtTicks <= 0) entry.storedDebt = 0.0f;
            }

            if (entry.stasisTicks > 0) {
                entry.stasisTicks--;
                if (entry.stasisTicks <= 0) {
                    if (entry.zeroSecond) {
                        if (toDetonate == null) toDetonate = new ArrayList<>();
                        toDetonate.add(entry);
                        continue;
                    } else {
                        restoreAiIfNeeded(entry);
                        sync(entry);
                    }
                } else {
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.fallDistance = 0.0f;
                    if (entity.distanceToSqr(entry.x, entry.y, entry.z) > 1e-4) {
                        entity.setPos(entry.x, entry.y, entry.z);
                    }
                    entity.setYRot(entry.yRot);
                    entity.yRotO = entry.yRot;
                    entity.setXRot(entry.xRot);
                    entity.xRotO = entry.xRot;
                    entity.setYHeadRot(entry.yHeadRot);
                    entity.yHeadRotO = entry.yHeadRot;
                    entity.setYBodyRot(entry.yBodyRot);
                    entity.yBodyRotO = entry.yBodyRot;
                    entity.hurtMarked = true;
                }
            }

            if (entry.isEmpty()) {
                ENTRIES.remove(entity.getUUID(), entry);
                syncClear(entry.level, entity);
            } else {
                entry.syncCounter++;
                if (entry.syncCounter >= 10) {
                    entry.syncCounter = 0;
                    sync(entry);
                }
            }
        }

        if (toDetonate != null) {
            for (TimeEntry entry : toDetonate) {
                if (entry.zeroSecond) {
                    releaseAndDetonateZero(entry, 14.0f, entry.entity.position());
                }
            }
        }
    }
}
