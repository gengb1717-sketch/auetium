package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.IceHourglassEntity;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Серверная реализация всех 8 заклинаний Тайной Школы Времени (v0.49.0).
 * Вынесена в отдельный класс, чтобы не раздувать SpellManager.java.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class TimeSpells {

    private interface TimeTask {
        boolean tick();
    }

    private static final List<TimeTask> ACTIVE = new ArrayList<>();
    private static final List<TimeTask> PENDING = new ArrayList<>();
    private static final Map<UUID, PendulumTask> ACTIVE_PENDULUMS = new HashMap<>();
    private static final Map<UUID, LoopFrameTask> ACTIVE_LOOPS = new HashMap<>();
    private static final Map<UUID, MomentCaptureTask> ACTIVE_MOMENTS = new HashMap<>();
    private static final Map<UUID, FateGearsTask> ACTIVE_GEARS = new HashMap<>();
    private static final Map<UUID, TimeRiverTask> ACTIVE_RIVERS = new HashMap<>();
    private static final Map<UUID, ZeroSecondTask> ACTIVE_ZEROS = new HashMap<>();
    private static int nextVfxId = 1;

    private static void schedule(TimeTask task) {
        PENDING.add(task);
    }

    public static boolean tryHandleRecast(ServerLevel level, ServerPlayer player, Spell spell) {
        UUID id = player.getUUID();
        return switch (spell) {
            case TIME_PENDULUM -> {
                PendulumTask t = ACTIVE_PENDULUMS.get(id);
                yield t != null && t.triggerRewind(player);
            }
            case TIME_LOOP_FRAME -> {
                LoopFrameTask t = ACTIVE_LOOPS.get(id);
                yield t != null && t.triggerRewind(player);
            }
            case TIME_MOMENT_CAPTURE -> {
                MomentCaptureTask t = ACTIVE_MOMENTS.get(id);
                yield t != null && t.triggerShatterEarly(player);
            }
            case TIME_FATE_GEARS -> {
                FateGearsTask t = ACTIVE_GEARS.get(id);
                yield t != null && t.triggerLaunch(player);
            }
            case TIME_RIVER -> {
                TimeRiverTask t = ACTIVE_RIVERS.get(id);
                yield t != null && t.triggerReverse(player);
            }
            case TIME_ZERO_SECOND -> {
                ZeroSecondTask t = ACTIVE_ZEROS.get(id);
                yield t != null && t.triggerEndEarly(player);
            }
            default -> false;
        };
    }

    public static void castSpell(ServerLevel level, ServerPlayer player, Spell spell) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        Vec3 castOrigin = eye.add(look.scale(1.15)).add(0.0, -0.15, 0.0);

        WizardProgressionManager.recordCastOnly(player);

        float sigilScale = switch (spell) {
            case TIME_RIVER, TIME_ZERO_SECOND -> 2.1f;
            case TIME_FATE_GEARS, TIME_MOMENT_CAPTURE, TIME_CHRONOS_SHEARS, TIME_LOOP_FRAME -> 1.45f;
            default -> 1.05f;
        };
        sendVfx(level, castOrigin, 96.0, new VfxPayload(
                VfxPayload.TYPE_CAST_SIGIL_TIME,
                castOrigin.x, castOrigin.y, castOrigin.z,
                look.x, look.y, look.z, sigilScale));

        switch (spell) {
            case TIME_PENDULUM -> castPendulum(level, player, castOrigin, look);
            case TIME_ACCELERATE_DASH -> castAccelerateDash(level, player, look);
            case TIME_LOOP_FRAME -> castLoopFrame(level, player);
            case TIME_MOMENT_CAPTURE -> castMomentCapture(level, player);
            case TIME_CHRONOS_SHEARS -> castChronosShears(level, player, look);
            case TIME_FATE_GEARS -> castFateGears(level, player);
            case TIME_RIVER -> castTimeRiver(level, player, look);
            case TIME_ZERO_SECOND -> castZeroSecond(level, player);
            default -> {}
        }
    }

    // -------------------------------------------------------------------------
    // 1. МАЯТНИК СЕКУНД (Тир I)
    // -------------------------------------------------------------------------
    private static void castPendulum(ServerLevel level, ServerPlayer player, Vec3 origin, Vec3 look) {
        Vec3 flat = flatDir(look);
        int vid = nextVfxId++;
        double yaw = Math.atan2(flat.z, flat.x);
        Vec3 start = player.position().add(0.0, 1.05, 0.0).add(flat.scale(1.4));

        PendulumTask prev = ACTIVE_PENDULUMS.remove(player.getUUID());
        if (prev != null) prev.forceStop();

        PendulumTask task = new PendulumTask(level, player.getUUID(), vid, start, flat, (float) yaw);
        ACTIVE_PENDULUMS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.25f, 0.85f);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.35f);
        sendVfx(level, start, 128.0, new VfxPayload(
                VfxPayload.TYPE_TIME_PENDULUM, start.x, start.y, start.z,
                vid, 44.0, yaw, 2.2f));
    }

    private static class PendulumTask implements TimeTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 origin;
        final Vec3 dir;
        final float yaw;
        Vec3 pos;
        boolean rewinding = false;
        boolean stopped = false;
        int age = 0;
        int rewindAge = 0;
        final Set<UUID> hitOut = new HashSet<>();
        final Set<UUID> hitBack = new HashSet<>();

        PendulumTask(ServerLevel level, UUID casterId, int vfxId, Vec3 origin, Vec3 dir, float yaw) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.origin = origin;
            this.dir = dir;
            this.yaw = yaw;
            this.pos = origin;
        }

        void forceStop() {
            stopped = true;
            sendVfx(level, pos, 128.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_PENDULUM_UPDATE, pos.x, pos.y, pos.z, vfxId, 1.0, yaw, 1.0f));
        }

        boolean triggerRewind(ServerPlayer player) {
            if (stopped || rewinding || age < 3) return false;
            rewinding = true;
            rewindAge = 0;
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 1.55f);
            sendVfx(level, pos, 128.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_PENDULUM_UPDATE, pos.x, pos.y, pos.z, vfxId, 1.0, yaw, 0.0f));
            return true;
        }

        @Override
        public boolean tick() {
            if (stopped) return false;
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            if (!rewinding) {
                Vec3 next = pos.add(dir.scale(1.06));
                BlockHitResult hit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                if (hit.getType() != HitResult.Type.MISS) {
                    pos = hit.getLocation().subtract(dir.scale(0.35));
                    rewinding = true;
                    rewindAge = 0;
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.15f, 1.50f);
                } else {
                    pos = next;
                }
                for (LivingEntity e : findEnemies(level, casterId, new AABB(pos, pos).inflate(2.25, 1.6, 2.25))) {
                    if (hitOut.add(e.getUUID())) {
                        TimeManager.dealTimeDamage(level, casterId, e, 7.5f, "time_pendulum", 1, false);
                    }
                }
                if (age >= 17) {
                    rewinding = true;
                    rewindAge = 0;
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.15f, 1.50f);
                }
            } else {
                rewindAge++;
                Vec3 target = (caster != null && caster.isAlive() && caster.serverLevel() == level)
                        ? caster.position().add(0.0, 1.05, 0.0) : origin;
                Vec3 toTarget = target.subtract(pos);
                double dist = toTarget.length();
                if (dist <= 1.35 || rewindAge >= 24) {
                    ACTIVE_PENDULUMS.remove(casterId, this);
                    sendVfx(level, pos, 128.0, new VfxPayload(
                            VfxPayload.TYPE_TIME_PENDULUM_UPDATE, pos.x, pos.y, pos.z, vfxId, 1.0, yaw, 1.0f));
                    return false;
                }
                Vec3 stepDir = toTarget.scale(1.0 / dist);
                pos = pos.add(stepDir.scale(Math.min(dist, 1.38)));
                for (LivingEntity e : findEnemies(level, casterId, new AABB(pos, pos).inflate(2.45, 1.8, 2.45))) {
                    if (hitBack.add(e.getUUID())) {
                        TimeManager.dealTimeDamage(level, casterId, e, 9.5f, "time_pendulum", 2, false);
                        if (e.isAlive() && !TimeManager.isInStasis(e)) {
                            Vec3 pull = stepDir.scale(0.68).add(0.0, 0.24, 0.0);
                            e.setDeltaMovement(pull);
                            e.hurtMarked = true;
                        }
                    }
                }
            }

            sendVfx(level, pos, 128.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_PENDULUM_UPDATE, pos.x, pos.y, pos.z,
                    vfxId, rewinding ? 1.0 : 0.0, yaw, 0.0f));
            return age < 48;
        }
    }

    // -------------------------------------------------------------------------
    // 2. СТРЕЛКА УСКОРЕНИЯ (Тир I)
    // -------------------------------------------------------------------------
    private static void castAccelerateDash(ServerLevel level, ServerPlayer player, Vec3 look) {
        Vec3 dashDir = new Vec3(look.x, Math.max(-0.18, Math.min(0.45, look.y + 0.08)), look.z).normalize();
        player.setDeltaMovement(dashDir.scale(1.72));
        player.fallDistance = 0.0f;
        player.hurtMarked = true;
        TimeManager.grantFallProtection(player, 70);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));

        level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.45f);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.65f);

        schedule(new AccelerateDashTask(level, player.getUUID()));
    }

    private static class AccelerateDashTask implements TimeTask {
        final ServerLevel level;
        final UUID casterId;
        final Set<UUID> hit = new HashSet<>();
        int age = 0;

        AccelerateDashTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive() || player.serverLevel() != level) return false;
            player.fallDistance = 0.0f;

            if (age == 1 || age == 3 || age == 5 || age == 7) {
                double yawRad = Math.toRadians(player.getYRot());
                sendVfx(level, player.position(), 112.0, new VfxPayload(
                        VfxPayload.TYPE_TIME_DASH_AFTERIMAGE,
                        player.getX(), player.getY(), player.getZ(),
                        yawRad, 16.0, 0.0, 1.0f));
            }

            Vec3 mid = player.position().add(0.0, 0.9, 0.0);
            for (LivingEntity e : findEnemies(level, casterId, new AABB(mid, mid).inflate(2.2, 1.8, 2.2))) {
                if (hit.add(e.getUUID())) {
                    float bonusDot = 0.0f;
                    if (e.isOnFire()) {
                        bonusDot += 3.5f;
                        e.igniteForSeconds(4.0f);
                    }
                    if (e.hasEffect(MobEffects.POISON) || e.hasEffect(MobEffects.WITHER)) {
                        bonusDot += 4.5f;
                    }
                    TimeManager.dealTimeDamage(level, casterId, e, 8.0f + bonusDot, "time_accelerate_dash", 2, false);
                    if (hit.size() <= 3) {
                        PlayerMagicManager.reduceOtherCooldowns(player, "time_accelerate_dash", 30);
                    }
                    Vec3 ep = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
                    sendVfx(level, ep, 96.0, new VfxPayload(
                            VfxPayload.TYPE_TIME_BURST, ep.x, ep.y, ep.z, 0.0, 1.0, 0.0, 0.95f));
                }
            }
            return age < 9;
        }
    }

    // -------------------------------------------------------------------------
    // 3. ПЕТЛЯ КАДРА (Тир II)
    // -------------------------------------------------------------------------
    private static void castLoopFrame(ServerLevel level, ServerPlayer player) {
        LivingEntity target = findTargetAlongLook(level, player, 24.0, 2.6);
        if (target == null) {
            Vec3 aim = raycastGround(level, player, 24.0);
            target = findEnemies(level, player.getUUID(), new AABB(aim, aim).inflate(6.0, 4.0, 6.0))
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(aim))).orElse(null);
        }
        if (target == null) {
            PlayerMagicManager.restoreMana(player, 24.0f);
            player.displayClientMessage(Component.literal("✦ Наведите «Петлю Кадра» на врага (до 24 бл.)!")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        LoopFrameTask prev = ACTIVE_LOOPS.remove(player.getUUID());
        if (prev != null) prev.cancel();

        int vid = nextVfxId++;
        Vec3 snapPos = target.position();
        TimeManager.applyTimeDebt(level, target, 94);
        TimeManager.dealTimeDamage(level, player.getUUID(), target, 4.0f, "time_loop_frame", 1, false);

        LoopFrameTask task = new LoopFrameTask(level, player.getUUID(), target, vid, snapPos);
        ACTIVE_LOOPS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, snapPos.x, snapPos.y + 1.0, snapPos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.25f);
        level.playSound(null, snapPos.x, snapPos.y + 1.0, snapPos.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.45f);
        sendVfx(level, snapPos, 140.0, new VfxPayload(
                VfxPayload.TYPE_TIME_LOOP_ANCHOR, snapPos.x, snapPos.y, snapPos.z,
                vid, target.getId(), 90.0, 1.0f));
        player.displayClientMessage(Component.literal("⏳ ПЕТЛЯ КАДРА: цель копит Временной Долг (4.5с). 2-й [ПКМ] (0 MP) — отмотать!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class LoopFrameTask implements TimeTask {
        final ServerLevel level;
        final UUID casterId;
        final LivingEntity target;
        final int vfxId;
        final Vec3 snapPos;
        int age = 0;
        boolean done = false;

        LoopFrameTask(ServerLevel level, UUID casterId, LivingEntity target, int vfxId, Vec3 snapPos) {
            this.level = level;
            this.casterId = casterId;
            this.target = target;
            this.vfxId = vfxId;
            this.snapPos = snapPos;
        }

        void cancel() {
            done = true;
            sendVfx(level, snapPos, 140.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_LOOP_REWIND, snapPos.x, snapPos.y + 1.0, snapPos.z,
                    snapPos.x, snapPos.y + 1.0, snapPos.z, (float) vfxId));
        }

        boolean triggerRewind(ServerPlayer player) {
            if (done || age < 4) return false;
            executeRewind();
            return true;
        }

        private void executeRewind() {
            if (done) return;
            done = true;
            ACTIVE_LOOPS.remove(casterId, this);

            if (target.isAlive() && !target.isRemoved() && target.level() == level) {
                Vec3 from = target.position();
                float debt = TimeManager.consumeTimeDebt(target);
                float dmg = Math.max(8.5f, 5.0f + debt);

                if (TimeManager.isInStasis(target)) {
                    TimeManager.releaseStasis(target);
                }
                Vec3 safe = findSafePos(level, target, snapPos);
                target.teleportTo(safe.x, safe.y, safe.z);
                target.setDeltaMovement(Vec3.ZERO);
                target.fallDistance = 0.0f;
                target.hurtMarked = true;

                TimeManager.dealTimeDamage(level, casterId, target, dmg, "time_loop_frame", debt > 6.0f ? 6 : 3, false);
                if (target.isAlive()) {
                    TimeManager.applyDejaVu(level, target, casterId, 130, 5);
                }

                level.playSound(null, safe.x, safe.y + 1.0, safe.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.3f, 0.72f);
                level.playSound(null, safe.x, safe.y + 1.0, safe.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 1.15f);
                sendVfx(level, safe, 140.0, new VfxPayload(
                        VfxPayload.TYPE_TIME_LOOP_REWIND,
                        from.x, from.y + target.getBbHeight() * 0.5, from.z,
                        safe.x, safe.y + target.getBbHeight() * 0.5, safe.z, (float) vfxId));
            } else {
                cancel();
            }
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            if (!target.isAlive() || target.isRemoved() || !TimeManager.hasDebt(target)) {
                cancel();
                ACTIVE_LOOPS.remove(casterId, this);
                return false;
            }
            if (age >= 90) {
                executeRewind();
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 4. ЗАХВАТ МГНОВЕНИЯ (Тир II — купол стазиса -> треск и разлом -> «Дежавю»!)
    // -------------------------------------------------------------------------
    private static void castMomentCapture(ServerLevel level, ServerPlayer player) {
        Vec3 center = snapToSurface(level, raycastGround(level, player, 22.0));
        MomentCaptureTask prev = ACTIVE_MOMENTS.remove(player.getUUID());
        if (prev != null) prev.shatter();

        int vid = nextVfxId++;
        MomentCaptureTask task = new MomentCaptureTask(level, player.getUUID(), vid, center);
        ACTIVE_MOMENTS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.55f, 0.72f);
        level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1f, 1.55f);
        sendVfx(level, center, 160.0, new VfxPayload(
                VfxPayload.TYPE_TIME_MOMENT_DOME, center.x, center.y, center.z,
                vid, 52.0, 0.0, 4.6f));
        player.displayClientMessage(Component.literal("⏳ ЗАХВАТ МГНОВЕНИЯ (2.6с)! 2-й [ПКМ] (0 MP) — расколоть купол и повесить «Дежавю»!")
                .withStyle(ChatFormatting.AQUA), true);
    }

    private static class MomentCaptureTask implements TimeTask {
        static final double RADIUS = 4.6;
        static final int DURATION = 52;
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 center;
        final Set<LivingEntity> frozen = new HashSet<>();
        final Set<Projectile> frozenProj = new HashSet<>();
        int age = 0;
        boolean shattered = false;

        MomentCaptureTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        boolean triggerShatterEarly(ServerPlayer player) {
            if (shattered || age < 6) return false;
            shatter();
            return true;
        }

        void shatter() {
            if (shattered) return;
            shattered = true;
            ACTIVE_MOMENTS.remove(casterId, this);

            int projCount = 0;
            for (Projectile p : frozenProj) {
                if (p.isAlive() && !p.isRemoved()) {
                    p.discard();
                    projCount++;
                }
            }
            frozenProj.clear();

            float bonusFromProj = Math.min(21.0f, projCount * 3.5f);
            float dmg = 13.0f + bonusFromProj;

            Set<LivingEntity> allTargets = new HashSet<>(frozen);
            allTargets.addAll(findEnemies(level, casterId, new AABB(center, center).inflate(RADIUS + 0.4, RADIUS, RADIUS + 0.4))
                    .stream().filter(e -> e.position().distanceTo(center) <= RADIUS + 0.5).toList());

            for (LivingEntity e : allTargets) {
                TimeManager.releaseStasis(e);
                if (e.isAlive() && !e.isRemoved()) {
                    e.invulnerableTime = 0;
                    TimeManager.dealTimeDamage(level, casterId, e, dmg, "time_moment_capture", 4, false);
                    if (e.isAlive()) {
                        TimeManager.applyDejaVu(level, e, casterId, 130, 5);
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0.0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                        e.setDeltaMovement(h.x * 0.58, 0.34, h.z * 0.58);
                        e.hurtMarked = true;
                    }
                }
            }
            frozen.clear();

            level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.85f, 0.85f);
            level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.55f, 1.25f);
            sendVfx(level, center, 160.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_MOMENT_SHATTER, center.x, center.y, center.z,
                    vfxId, 1.0, 0.0, (float) RADIUS));
        }

        @Override
        public boolean tick() {
            if (shattered) return false;
            age++;
            AABB box = new AABB(center.x - RADIUS, center.y - 1.0, center.z - RADIUS,
                    center.x + RADIUS, center.y + RADIUS + 1.0, center.z + RADIUS);

            for (LivingEntity e : findEnemies(level, casterId, box)) {
                if (e.position().distanceTo(center) <= RADIUS) {
                    if (frozen.add(e) || age % 10 == 0) {
                        TimeManager.applyStasis(level, e, Math.max(4, DURATION - age + 2), false, casterId);
                    }
                }
            }
            for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, Projectile::isAlive)) {
                if (p.getOwner() != null && p.getOwner().getUUID().equals(casterId)) continue;
                if (p.position().distanceTo(center) <= RADIUS) {
                    frozenProj.add(p);
                    p.setNoGravity(true);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                }
            }

            if (age == 34 || age == 44) {
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.0f, 1.55f + (age - 34) * 0.03f);
            }

            if (age >= DURATION) {
                shatter();
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 5. НОЖНИЦЫ ХРОНОСА (Тир II — встречные гигантские 3D-стрелки, узкий линейный разрез!)
    // -------------------------------------------------------------------------
    private static void castChronosShears(ServerLevel level, ServerPlayer player, Vec3 look) {
        Vec3 flat = flatDir(look);
        Vec3 origin = player.position().add(0.0, 1.15, 0.0).add(flat.scale(1.1));
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.9f, 1.35f);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 1.1f);

        schedule(new ChronosShearsTask(level, player.getUUID(), origin, flat));
        sendVfx(level, origin, 160.0, new VfxPayload(
                VfxPayload.TYPE_TIME_CHRONOS_SHEARS, origin.x, origin.y, origin.z,
                flat.x, 19.0, flat.z, 16.0f));
    }

    private static class ChronosShearsTask implements TimeTask {
        final ServerLevel level;
        final UUID casterId;
        final Vec3 origin;
        final Vec3 dir;
        int age = 0;

        ChronosShearsTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 19) {
                Vec3 end = origin.add(dir.scale(16.0));
                Vec3 seg = end.subtract(origin);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                Vec3 mid = origin.lerp(end, 0.5);

                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.2f, 1.55f);
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.5f, 0.72f);

                for (LivingEntity e : findEnemies(level, casterId, new AABB(origin, end).inflate(2.2, 2.8, 2.2))) {
                    Vec3 ep = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
                    double t = Math.max(0.0, Math.min(1.0, ep.subtract(origin).dot(seg) / lenSq));
                    Vec3 closest = origin.add(seg.scale(t));
                    if (ep.distanceTo(closest) <= 1.95) {
                        float debt = TimeManager.consumeTimeDebt(e);
                        float total = 15.5f + debt;
                        TimeManager.dealTimeDamage(level, casterId, e, total, "time_chronos_shears", debt > 0.0f ? 6 : 3, false);
                        if (e.isAlive()) {
                            TimeManager.applyStasis(level, e, 24, false, casterId);
                        }
                        if (debt > 0.5f) {
                            sendVfx(level, ep, 128.0, new VfxPayload(
                                    VfxPayload.TYPE_DEJA_VU_RIFT, ep.x, ep.y, ep.z, 0.0, 1.0, 0.0, 1.15f));
                        }
                    }
                }
                return false;
            }
            return age < 22;
        }
    }

    // -------------------------------------------------------------------------
    // 6. ШЕСТЕРНИ СУДЬБЫ (Тир III — 2 парящие 3D-шестерни -> срываются и схлопываются!)
    // -------------------------------------------------------------------------
    private static void castFateGears(ServerLevel level, ServerPlayer player) {
        FateGearsTask prev = ACTIVE_GEARS.remove(player.getUUID());
        if (prev != null) prev.cancel();

        int vid = nextVfxId++;
        FateGearsTask task = new FateGearsTask(level, player.getUUID(), vid);
        ACTIVE_GEARS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 1.15f, 1.15f);
        level.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
        sendVfx(level, player.position(), 160.0, new VfxPayload(
                VfxPayload.TYPE_TIME_FATE_GEARS, player.getX(), player.getY(), player.getZ(),
                vid, player.getId(), 110.0, 1.45f));
        player.displayClientMessage(Component.literal("⚙ ШЕСТЕРНИ СУДЬБЫ (4с)! 2-й [ПКМ] (0 MP) — схлопнуть в точке прицела!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class FateGearsTask implements TimeTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        int age = 0;
        boolean launched = false;
        int launchAge = 0;
        Vec3 clashPos = Vec3.ZERO;
        boolean done = false;

        FateGearsTask(ServerLevel level, UUID casterId, int vfxId) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
        }

        void cancel() {
            done = true;
            ACTIVE_GEARS.remove(casterId, this);
        }

        boolean triggerLaunch(ServerPlayer player) {
            if (done || launched || age < 4) return false;
            launched = true;
            launchAge = 0;
            clashPos = snapToSurface(level, raycastGround(level, player, 24.0)).add(0.0, 1.2, 0.0);
            level.playSound(null, player.getX(), player.getY() + 1.2, player.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.35f, 0.78f);
            sendVfx(level, clashPos, 160.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_FATE_GEARS_UPDATE, clashPos.x, clashPos.y, clashPos.z,
                    vfxId, player.getId(), 0.0, 1.0f));
            return true;
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);

            if (!launched) {
                if (player == null || !player.isAlive() || player.serverLevel() != level) {
                    cancel();
                    return false;
                }
                Vec3 flat = flatDir(player.getLookAngle());
                Vec3 right = flat.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                Vec3 base = player.position().add(0.0, 1.35, 0.0);
                Vec3 leftGear = base.subtract(right.scale(2.15)).add(flat.scale(0.35));
                Vec3 rightGear = base.add(right.scale(2.15)).add(flat.scale(0.35));

                for (Vec3 gp : new Vec3[]{leftGear, rightGear}) {
                    for (Projectile p : level.getEntitiesOfClass(Projectile.class, new AABB(gp, gp).inflate(1.75), Projectile::isAlive)) {
                        if (p.getOwner() != null && p.getOwner().getUUID().equals(casterId)) continue;
                        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.7f, 1.55f);
                        p.discard();
                    }
                    if (age % 10 == 4) {
                        for (LivingEntity e : findEnemies(level, casterId, new AABB(gp, gp).inflate(1.95))) {
                            TimeManager.dealTimeDamage(level, casterId, e, 5.0f, "time_fate_gears", 1, false);
                            level.playSound(null, gp.x, gp.y, gp.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8f, 1.2f);
                        }
                    }
                }

                if (age >= 80) {
                    triggerLaunch(player);
                }
                return true;
            } else {
                launchAge++;
                if (launchAge >= 9) {
                    done = true;
                    ACTIVE_GEARS.remove(casterId, this);

                    level.playSound(null, clashPos.x, clashPos.y, clashPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.55f, 0.72f);
                    level.playSound(null, clashPos.x, clashPos.y, clashPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25f, 1.05f);
                    sendVfx(level, clashPos, 170.0, new VfxPayload(
                            VfxPayload.TYPE_TIME_FATE_GEARS_CLASH, clashPos.x, clashPos.y, clashPos.z,
                            vfxId, 1.0, 0.0, 3.8f));

                    for (LivingEntity e : findEnemies(level, casterId, new AABB(clashPos, clashPos).inflate(4.1, 3.2, 4.1))) {
                        if (e.position().distanceTo(clashPos) <= 4.3) {
                            TimeManager.dealTimeDamage(level, casterId, e, 19.5f, "time_fate_gears", 5, false);
                            if (e.isAlive() && !TimeManager.isInStasis(e)) {
                                Vec3 pull = clashPos.subtract(e.position());
                                e.setDeltaMovement(pull.x * 0.35, 0.42, pull.z * 0.35);
                                e.hurtMarked = true;
                            }
                        }
                    }
                    return false;
                }
                return true;
            }
        }
    }

    // -------------------------------------------------------------------------
    // 7. РЕКА ВРЕМЕНИ (Тир IV — извилистая 26-бл. 3D-река, 2-й [ПКМ] обращает течение!)
    // -------------------------------------------------------------------------
    public static final float RIVER_LENGTH = 26.0f;
    public static final float RIVER_HALF_WIDTH = 2.8f;

    public static Vec3 riverCenterPoint(Vec3 origin, Vec3 fwd, Vec3 right, double f) {
        double sway = Math.sin(f * Math.PI * 2.15) * 3.1;
        return origin.add(fwd.scale(f * RIVER_LENGTH)).add(right.scale(sway));
    }

    public static Vec3 riverTangent(Vec3 fwd, Vec3 right, double f) {
        double dSway = Math.cos(f * Math.PI * 2.15) * (Math.PI * 2.15) * 3.1;
        return fwd.scale(RIVER_LENGTH).add(right.scale(dSway)).normalize();
    }

    private static void castTimeRiver(ServerLevel level, ServerPlayer player, Vec3 look) {
        Vec3 flat = flatDir(look);
        Vec3 origin = snapToSurface(level, player.position().add(flat.scale(1.2)));
        TimeRiverTask prev = ACTIVE_RIVERS.remove(player.getUUID());
        if (prev != null) prev.stop();

        int vid = nextVfxId++;
        TimeRiverTask task = new TimeRiverTask(level, player.getUUID(), vid, origin, flat);
        ACTIVE_RIVERS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, origin.x, origin.y + 1.0, origin.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.35f, 1.15f);
        level.playSound(null, origin.x, origin.y + 1.0, origin.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.55f, 0.85f);
        sendVfx(level, origin, 210.0, new VfxPayload(
                VfxPayload.TYPE_TIME_RIVER, origin.x, origin.y, origin.z,
                flat.x, 140.0, flat.z, (float) vid));
        player.displayClientMessage(Component.literal("⏳ РЕКА ВРЕМЕНИ (7с)! 2-й [ПКМ] (0 MP) — обратить течение вспять (+«Дежавю»)!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class TimeRiverTask implements TimeTask {
        static final int DURATION = 140;
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 origin;
        final Vec3 fwd;
        final Vec3 right;
        final Vec3[] samples = new Vec3[27];
        final Vec3[] tangents = new Vec3[27];
        final AABB bounds;
        boolean reversed = false;
        int lastFlipAge = -20;
        int age = 0;
        boolean stopped = false;

        TimeRiverTask(ServerLevel level, UUID casterId, int vfxId, Vec3 origin, Vec3 fwd) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.origin = origin;
            this.fwd = fwd;
            this.right = fwd.cross(new Vec3(0.0, 1.0, 0.0)).normalize();

            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (int i = 0; i < samples.length; i++) {
                double f = (double) i / (samples.length - 1);
                Vec3 pt = snapToSurface(level, riverCenterPoint(origin, fwd, right, f));
                samples[i] = pt;
                tangents[i] = riverTangent(fwd, right, f);
                minX = Math.min(minX, pt.x); minY = Math.min(minY, pt.y); minZ = Math.min(minZ, pt.z);
                maxX = Math.max(maxX, pt.x); maxY = Math.max(maxY, pt.y); maxZ = Math.max(maxZ, pt.z);
            }
            this.bounds = new AABB(minX - 4.0, minY - 2.0, minZ - 4.0, maxX + 4.0, maxY + 4.0, maxZ + 4.0);
        }

        void stop() {
            stopped = true;
            ACTIVE_RIVERS.remove(casterId, this);
        }

        private int closestSampleIndex(Vec3 p) {
            int best = -1;
            double bestD2 = RIVER_HALF_WIDTH * RIVER_HALF_WIDTH + 1.0;
            for (int i = 0; i < samples.length; i++) {
                double dx = p.x - samples[i].x;
                double dz = p.z - samples[i].z;
                double dy = Math.abs(p.y - samples[i].y);
                if (dy > 3.2) continue;
                double d2 = dx * dx + dz * dz;
                if (d2 < bestD2) {
                    bestD2 = d2;
                    best = i;
                }
            }
            return best;
        }

        boolean triggerReverse(ServerPlayer player) {
            if (stopped || age - lastFlipAge < 15) return false;
            lastFlipAge = age;
            reversed = !reversed;

            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.55f, reversed ? 1.55f : 1.15f);
            level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 1.35f);
            sendVfx(level, origin, 210.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_RIVER_REVERSE, origin.x, origin.y, origin.z,
                    vfxId, reversed ? 1.0 : 0.0, 0.0, 1.0f));

            double sign = reversed ? -1.0 : 1.0;
            for (LivingEntity e : findEnemies(level, casterId, bounds)) {
                int idx = closestSampleIndex(e.position());
                if (idx >= 0) {
                    TimeManager.dealTimeDamage(level, casterId, e, 12.0f, "time_river", 4, false);
                    if (e.isAlive()) {
                        TimeManager.applyDejaVu(level, e, casterId, 120, 5);
                        if (!TimeManager.isInStasis(e)) {
                            Vec3 tang = tangents[idx].scale(sign * 1.15);
                            e.setDeltaMovement(tang.x, 0.42, tang.z);
                            e.hurtMarked = true;
                        }
                    }
                    Vec3 ep = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
                    sendVfx(level, ep, 160.0, new VfxPayload(
                            VfxPayload.TYPE_TIME_BURST, ep.x, ep.y, ep.z, 0.0, 1.0, 0.0, 1.1f));
                }
            }
            return true;
        }

        @Override
        public boolean tick() {
            if (stopped) return false;
            age++;
            double sign = reversed ? -1.0 : 1.0;

            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.serverLevel() == level) {
                int cIdx = closestSampleIndex(caster.position());
                if (cIdx >= 0) {
                    if (age % 10 == 1) {
                        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 28, 2, false, false));
                    }
                    if (age % 5 == 0) {
                        PlayerMagicManager.reduceOtherCooldowns(caster, "time_river", 4);
                    }
                }
            }

            if (age % 2 == 0) {
                for (LivingEntity e : findEnemies(level, casterId, bounds)) {
                    int idx = closestSampleIndex(e.position());
                    if (idx < 0) continue;
                    if (!TimeManager.isInStasis(e)) {
                        Vec3 push = tangents[idx].scale(sign * 0.22);
                        Vec3 cur = e.getDeltaMovement();
                        e.setDeltaMovement(cur.x * 0.65 + push.x, cur.y, cur.z * 0.65 + push.z);
                        e.hurtMarked = true;
                    }
                    if (age % 12 == 0) {
                        TimeManager.dealTimeDamage(level, casterId, e, 3.5f, "time_river", 1, false);
                    }
                }
            }

            if (age >= DURATION) {
                ACTIVE_RIVERS.remove(casterId, this);
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 8. НУЛЕВАЯ СЕКУНДА (Ульта, Тир IV — остановка времени 20 бл., накопление урона!)
    // -------------------------------------------------------------------------
    private static void castZeroSecond(ServerLevel level, ServerPlayer player) {
        Vec3 center = snapToSurface(level, player.position());
        ZeroSecondTask prev = ACTIVE_ZEROS.remove(player.getUUID());
        if (prev != null) prev.finish();

        int vid = nextVfxId++;
        ZeroSecondTask task = new ZeroSecondTask(level, player.getUUID(), vid, center);
        ACTIVE_ZEROS.put(player.getUUID(), task);
        schedule(task);

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 110, 1, false, false));
        TimeManager.grantFallProtection(player, 140);

        level.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95f, 0.58f);
        level.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.45f, 0.50f);
        level.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.75f, 0.72f);

        sendVfx(level, center, 240.0, new VfxPayload(
                VfxPayload.TYPE_TIME_ZERO_SECOND, center.x, center.y, center.z,
                vid, 100.0, 0.0, 20.0f));
        player.displayClientMessage(Component.literal("⏳ НУЛЕВАЯ СЕКУНДА (5с)! Время остановлено — весь урон копится (+35%)! 2-й [ПКМ] — обрушить!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class ZeroSecondTask implements TimeTask {
        static final double RADIUS = 20.0;
        static final int DURATION = 100;
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 center;
        final Map<Projectile, SavedProj> frozenProj = new HashMap<>();
        int age = 0;
        boolean finished = false;

        private record SavedProj(Vec3 vel, boolean wasNoGravity) {}

        ZeroSecondTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        boolean triggerEndEarly(ServerPlayer player) {
            if (finished || age < 10) return false;
            finish();
            return true;
        }

        void finish() {
            if (finished) return;
            finished = true;
            ACTIVE_ZEROS.remove(casterId, this);

            for (Map.Entry<Projectile, SavedProj> pe : frozenProj.entrySet()) {
                Projectile p = pe.getKey();
                if (p.isAlive() && !p.isRemoved()) {
                    p.setNoGravity(pe.getValue().wasNoGravity());
                    p.setDeltaMovement(pe.getValue().vel());
                    p.hurtMarked = true;
                }
            }
            frozenProj.clear();

            TimeManager.detonateZeroSecondForCaster(level, casterId, center, RADIUS, 14.0f);

            level.playSound(null, center.x, center.y + 3.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.65f, 0.68f);
            level.playSound(null, center.x, center.y + 3.0, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0f, 0.72f);
            level.playSound(null, center.x, center.y + 3.0, center.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.65f, 0.62f);

            sendVfx(level, center, 240.0, new VfxPayload(
                    VfxPayload.TYPE_TIME_ZERO_SECOND_END, center.x, center.y, center.z,
                    vfxId, 1.0, 0.0, (float) RADIUS));
        }

        @Override
        public boolean tick() {
            if (finished) return false;
            age++;
            AABB box = new AABB(center.x - RADIUS, center.y - 6.0, center.z - RADIUS,
                    center.x + RADIUS, center.y + 18.0, center.z + RADIUS);

            if (age == 1 || age % 6 == 0) {
                for (LivingEntity e : findEnemies(level, casterId, box)) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        TimeManager.applyStasis(level, e, Math.max(4, DURATION - age + 2), true, casterId);
                    }
                }
            }
            for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, Projectile::isAlive)) {
                if (p.getOwner() != null && p.getOwner().getUUID().equals(casterId)) continue;
                if (p.position().distanceTo(center) <= RADIUS) {
                    frozenProj.computeIfAbsent(p, pr -> new SavedProj(pr.getDeltaMovement(), pr.isNoGravity()));
                    p.setNoGravity(true);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                }
            }

            if (age % 20 == 0 && age < DURATION) {
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 0.65f + (age / 100.0f) * 0.45f);
            }

            if (age >= DURATION) {
                finish();
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // HELPERS & TICK LOOP
    // -------------------------------------------------------------------------
    private static void sendVfx(ServerLevel level, Vec3 pos, double range, VfxPayload payload) {
        PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, range, payload);
    }

    private static Vec3 flatDir(Vec3 look) {
        Vec3 f = new Vec3(look.x, 0.0, look.z);
        return f.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
    }

    private static List<LivingEntity> findEnemies(ServerLevel level, UUID casterId, AABB box) {
        return level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && !e.getUUID().equals(casterId) && !(e instanceof IceHourglassEntity));
    }

    private static LivingEntity findTargetAlongLook(ServerLevel level, ServerPlayer player, double maxDist, double coneRadius) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxDist));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : findEnemies(level, player.getUUID(), new AABB(eye, end).inflate(coneRadius + 1.0))) {
            Vec3 mid = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
            Vec3 toE = mid.subtract(eye);
            double proj = toE.dot(look);
            if (proj < 1.0 || proj > maxDist) continue;
            double perp = mid.distanceTo(eye.add(look.scale(proj)));
            if (perp <= coneRadius + e.getBbWidth() * 0.5) {
                double score = perp * 3.0 + proj * 0.15;
                if (score < bestScore) {
                    bestScore = score;
                    best = e;
                }
            }
        }
        return best;
    }

    private static Vec3 raycastGround(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) return hit.getLocation();
        BlockHitResult down = level.clip(new ClipContext(end, end.add(0.0, -18.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return down.getType() != HitResult.Type.MISS ? down.getLocation() : end;
    }

    private static Vec3 snapToSurface(ServerLevel level, Vec3 approx) {
        Vec3 high = new Vec3(approx.x, approx.y + 4.5, approx.z);
        Vec3 low = new Vec3(approx.x, approx.y - 7.0, approx.z);
        BlockHitResult hit = level.clip(new ClipContext(high, low, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() != HitResult.Type.MISS ? hit.getLocation() : approx;
    }

    private static Vec3 findSafePos(ServerLevel level, LivingEntity entity, Vec3 target) {
        for (int dy = 0; dy <= 4; dy++) {
            Vec3 cand = target.add(0.0, dy, 0.0);
            AABB moved = entity.getBoundingBox().move(cand.x - entity.getX(), cand.y - entity.getY(), cand.z - entity.getZ());
            if (level.noCollision(entity, moved)) return cand;
        }
        return target.add(0.0, 0.25, 0.0);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        if (ACTIVE.isEmpty()) return;
        Iterator<TimeTask> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (!it.next().tick()) {
                it.remove();
            }
        }
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.clear();
        PENDING.clear();
        ACTIVE_PENDULUMS.clear();
        ACTIVE_LOOPS.clear();
        ACTIVE_MOMENTS.clear();
        ACTIVE_GEARS.clear();
        ACTIVE_RIVERS.clear();
        ACTIVE_ZEROS.clear();
    }
}
