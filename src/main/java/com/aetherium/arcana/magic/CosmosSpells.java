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
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Серверная реализация всех 8 заклинаний Пробуждённой Школы Гравитации («Первозданный Космос», v0.50.0).
 * Все списки/карты задач защищены от ConcurrentModificationException.
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class CosmosSpells {

    private interface CosmosTask {
        boolean tick();
    }

    private static final List<CosmosTask> ACTIVE = new CopyOnWriteArrayList<>();
    private static final Map<UUID, List<MicroSingularityTask>> ACTIVE_MICRO = new ConcurrentHashMap<>();
    private static final Map<UUID, VacuumWingsTask> ACTIVE_WINGS = new ConcurrentHashMap<>();
    private static final Map<UUID, FerociousTigerTask> ACTIVE_TIGERS = new ConcurrentHashMap<>();
    private static final Map<UUID, ThreeStarsTask> ACTIVE_STARS = new ConcurrentHashMap<>();
    private static final Map<UUID, MeteorRiftTask> ACTIVE_METEORS = new ConcurrentHashMap<>();
    private static final Map<UUID, VacuumDomeTask> ACTIVE_DOMES = new ConcurrentHashMap<>();
    private static final Map<UUID, GalaxyImpactTask> ACTIVE_IMPACTS = new ConcurrentHashMap<>();
    private static final Map<UUID, GargantuaTask> ACTIVE_GARGANTUAS = new ConcurrentHashMap<>();
    private static int nextVfxId = 1;

    private static void schedule(CosmosTask task) {
        ACTIVE.add(task);
    }

    public static boolean tryHandleRecast(ServerLevel level, ServerPlayer player, Spell spell) {
        UUID id = player.getUUID();
        return switch (spell) {
            case AWAKENED_WHITE_DWARF_SHARD -> collapseAllMicro(player);
            case AWAKENED_VACUUM_WINGS -> {
                VacuumWingsTask t = ACTIVE_WINGS.get(id);
                yield t != null && t.triggerSlam(player);
            }
            case AWAKENED_FEROCIOUS_TIGER -> {
                FerociousTigerTask t = ACTIVE_TIGERS.get(id);
                yield t != null && t.triggerInvert(player);
            }
            case AWAKENED_THREE_STARS_FORGE -> {
                ThreeStarsTask t = ACTIVE_STARS.get(id);
                yield t != null && t.launchNextStar(player);
            }
            case AWAKENED_METEOR_RIFT -> {
                MeteorRiftTask t = ACTIVE_METEORS.get(id);
                yield t != null && t.triggerSplit(player);
            }
            case AWAKENED_VACUUM_DOME -> {
                VacuumDomeTask t = ACTIVE_DOMES.get(id);
                yield t != null && t.triggerCollapse(player);
            }
            case AWAKENED_GALAXY_IMPACT -> {
                GalaxyImpactTask t = ACTIVE_IMPACTS.get(id);
                yield t != null && t.triggerEarlyRelease(player);
            }
            case AWAKENED_GARGANTUA_BIRTH -> {
                GargantuaTask t = ACTIVE_GARGANTUAS.get(id);
                yield t != null && t.handleRecast(player);
            }
            default -> false;
        };
    }

    public static void castSpell(ServerLevel level, ServerPlayer player, Spell spell) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eye = player.getEyePosition();
        Vec3 castOrigin = eye.add(look.scale(1.25)).add(0.0, -0.15, 0.0);

        WizardProgressionManager.recordCastOnly(player);

        float sigilScale = switch (spell) {
            case AWAKENED_GALAXY_IMPACT, AWAKENED_GARGANTUA_BIRTH -> 2.4f;
            case AWAKENED_VACUUM_DOME, AWAKENED_METEOR_RIFT, AWAKENED_THREE_STARS_FORGE, AWAKENED_FEROCIOUS_TIGER -> 1.65f;
            default -> 1.15f;
        };
        sendVfx(level, castOrigin, 128.0, new VfxPayload(
                VfxPayload.TYPE_CAST_SIGIL_COSMOS,
                castOrigin.x, castOrigin.y, castOrigin.z,
                look.x, look.y, look.z, sigilScale));

        switch (spell) {
            case AWAKENED_WHITE_DWARF_SHARD -> castWhiteDwarfShard(level, player, castOrigin, look);
            case AWAKENED_VACUUM_WINGS -> castVacuumWings(level, player, look);
            case AWAKENED_FEROCIOUS_TIGER -> castFerociousTiger(level, player, look);
            case AWAKENED_THREE_STARS_FORGE -> castThreeStarsForge(level, player);
            case AWAKENED_METEOR_RIFT -> castMeteorRift(level, player);
            case AWAKENED_VACUUM_DOME -> castVacuumDome(level, player);
            case AWAKENED_GALAXY_IMPACT -> castGalaxyImpact(level, player);
            case AWAKENED_GARGANTUA_BIRTH -> castGargantua(level, player);
            default -> {}
        }
    }

    // -------------------------------------------------------------------------
    // 1. ОСКОЛОК БЕЛОГО КАРЛИКА (Тир I)
    // -------------------------------------------------------------------------
    private static void castWhiteDwarfShard(ServerLevel level, ServerPlayer player, Vec3 origin, Vec3 look) {
        Vec3 vel = look.scale(1.95);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.45f);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.65f);
        schedule(new WhiteDwarfProjTask(level, player.getUUID(), origin, vel));
        sendVfx(level, origin, 160.0, new VfxPayload(
                VfxPayload.TYPE_WHITE_DWARF_PROJ, origin.x, origin.y, origin.z,
                vel.x, vel.y, vel.z, 0.65f));
    }

    private static boolean collapseAllMicro(ServerPlayer player) {
        List<MicroSingularityTask> list = ACTIVE_MICRO.remove(player.getUUID());
        if (list == null || list.isEmpty()) return false;
        boolean any = false;
        for (MicroSingularityTask t : new ArrayList<>(list)) {
            if (!t.done) {
                t.collapse();
                any = true;
            }
        }
        return any;
    }

    private static void spawnMicroSingularity(ServerLevel level, UUID casterId, Vec3 pos) {
        List<MicroSingularityTask> list = ACTIVE_MICRO.computeIfAbsent(casterId, k -> new CopyOnWriteArrayList<>());
        list.removeIf(t -> t.done);
        while (list.size() >= 3) {
            MicroSingularityTask oldest = list.remove(0);
            if (!oldest.done) oldest.collapse();
        }
        int vid = nextVfxId++;
        MicroSingularityTask task = new MicroSingularityTask(level, casterId, vid, pos);
        list.add(task);
        schedule(task);
        sendVfx(level, pos, 160.0, new VfxPayload(
                VfxPayload.TYPE_MICRO_SINGULARITY, pos.x, pos.y, pos.z,
                vid, 50.0, 0.0, 4.6f));
    }

    private static class WhiteDwarfProjTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        Vec3 pos;
        final Vec3 vel;
        final Set<UUID> hit = new HashSet<>();
        int age = 0;

        WhiteDwarfProjTask(ServerLevel level, UUID casterId, Vec3 pos, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            Vec3 stop = bHit.getType() != HitResult.Type.MISS ? bHit.getLocation() : next;

            for (LivingEntity e : findEnemies(level, casterId, new AABB(pos, stop).inflate(1.15))) {
                if (hit.add(e.getUUID())) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 8.5f, 1, false, 1.2f, "awakened_white_dwarf_shard", 2);
                    Vec3 ep = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
                    sendVfx(level, ep, 128.0, new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, ep.x, ep.y, ep.z, 0.0, 1.0, 0.0, 0.9f));
                }
            }

            if (bHit.getType() != HitResult.Type.MISS || age >= 16) {
                Vec3 holePos = stop.add(0.0, 0.9, 0.0);
                spawnMicroSingularity(level, casterId, holePos);
                level.playSound(null, holePos.x, holePos.y, holePos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 0.68f);
                return false;
            }
            pos = next;
            return true;
        }
    }

    private static class MicroSingularityTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 center;
        int age = 0;
        boolean done = false;

        MicroSingularityTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        void collapse() {
            if (done) return;
            done = true;
            List<MicroSingularityTask> list = ACTIVE_MICRO.get(casterId);
            if (list != null) list.remove(this);

            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.25f);
            sendVfx(level, center, 160.0, new VfxPayload(
                    VfxPayload.TYPE_MICRO_SINGULARITY_END, center.x, center.y, center.z,
                    vfxId, 1.0, 0.0, 4.8f));

            for (LivingEntity e : findEnemies(level, casterId, new AABB(center, center).inflate(5.0))) {
                if (e.position().distanceTo(center) <= 5.2) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 12.0f, 1, false, 1.25f, "awakened_white_dwarf_shard", 3);
                    if (e.isAlive()) {
                        Vec3 pull = center.subtract(e.position());
                        e.setDeltaMovement(pull.x * 0.25, 0.62, pull.z * 0.25);
                        e.hurtMarked = true;
                    }
                }
            }
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            for (LivingEntity e : findEnemies(level, casterId, new AABB(center, center).inflate(5.2))) {
                double d = e.position().distanceTo(center);
                if (d <= 5.2 && d > 0.35) {
                    Vec3 pull = center.subtract(e.position().add(0.0, e.getBbHeight() * 0.5, 0.0)).normalize().scale(0.18);
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.75).add(pull));
                    e.hurtMarked = true;
                }
            }
            if (age >= 50) {
                collapse();
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 2. КРЫЛЬЯ ВАКУУМА (Тир I)
    // -------------------------------------------------------------------------
    private static void castVacuumWings(ServerLevel level, ServerPlayer player, Vec3 look) {
        VacuumWingsTask prev = ACTIVE_WINGS.remove(player.getUUID());
        if (prev != null) prev.done = true;

        Vec3 boost = new Vec3(look.x, Math.max(0.12, Math.min(0.68, look.y + 0.28)), look.z).normalize().scale(1.68);
        player.setDeltaMovement(boost);
        player.fallDistance = 0.0f;
        player.hurtMarked = true;
        CosmosManager.grantFallProtection(player, 140);

        int vid = nextVfxId++;
        VacuumWingsTask task = new VacuumWingsTask(level, player.getUUID(), vid);
        ACTIVE_WINGS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.65f, 1.55f);
        level.playSound(null, player.getX(), player.getY() + 1.0, player.getZ(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.15f, 0.85f);
        sendVfx(level, player.position(), 180.0, new VfxPayload(
                VfxPayload.TYPE_VACUUM_WINGS, player.getX(), player.getY(), player.getZ(),
                vid, player.getId(), 54.0, 3.6f));
        player.displayClientMessage(Component.literal("✦ КРЫЛЬЯ ВАКУУМА (2.5с)! В воздухе: 2-й [ПКМ] (0 MP) — гравитационный удар вниз!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static class VacuumWingsTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Set<UUID> lifted = new HashSet<>();
        int age = 0;
        boolean slamming = false;
        boolean done = false;

        VacuumWingsTask(ServerLevel level, UUID casterId, int vfxId) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
        }

        boolean triggerSlam(ServerPlayer player) {
            if (done || slamming || age < 4) return false;
            slamming = true;
            player.setDeltaMovement(0.0, -2.15, 0.0);
            player.hurtMarked = true;
            CosmosManager.grantFallProtection(player, 100);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.25f, 0.62f);
            return true;
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive() || player.serverLevel() != level) {
                ACTIVE_WINGS.remove(casterId, this);
                return false;
            }
            player.fallDistance = 0.0f;

            if (slamming) {
                if (player.onGround() || age >= 78) {
                    done = true;
                    ACTIVE_WINGS.remove(casterId, this);
                    Vec3 pos = snapToSurface(level, player.position());
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.65f, 0.68f);
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.45f, 0.72f);
                    sendVfx(level, pos, 180.0, new VfxPayload(
                            VfxPayload.TYPE_VACUUM_SLAM, pos.x, pos.y, pos.z,
                            vfxId, 1.0, 0.0, 7.8f));
                    for (LivingEntity e : findEnemies(level, casterId, new AABB(pos, pos).inflate(7.8, 5.0, 7.8))) {
                        if (e.position().distanceTo(pos) <= 8.0) {
                            CosmosManager.dealCosmosDamage(level, casterId, e, 15.5f, 1, false, 1.35f, "awakened_vacuum_wings", 4);
                            if (e.isAlive()) {
                                GravityManager.release(e);
                                Vec3 out = e.position().subtract(pos);
                                Vec3 h = new Vec3(out.x, 0.0, out.z);
                                h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                                e.setDeltaMovement(h.x * 1.15, 0.62, h.z * 1.15);
                                e.hurtMarked = true;
                            }
                        }
                    }
                    return false;
                }
                return true;
            }

            if (age > 8 && age <= 50) {
                Vec3 look = player.getLookAngle().normalize();
                Vec3 cur = player.getDeltaMovement();
                double targetY = player.isShiftKeyDown() ? 0.02 : Math.max(-0.08, look.y * 0.42);
                player.setDeltaMovement(cur.x * 0.68 + look.x * 0.24, cur.y * 0.5 + targetY * 0.5, cur.z * 0.68 + look.z * 0.24);
                player.hurtMarked = true;
            }

            Vec3 mid = player.position().add(0.0, 1.0, 0.0);
            for (LivingEntity e : findEnemies(level, casterId, new AABB(mid, mid).inflate(4.4))) {
                if (lifted.add(e.getUUID())) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 7.0f, 1, false, 1.15f, "awakened_vacuum_wings", 2);
                    if (e.isAlive()) {
                        GravityManager.suspend(level, e, 56, 3.0, false, true);
                    }
                }
            }

            if (age >= 52) {
                ACTIVE_WINGS.remove(casterId, this);
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 45, 0, false, false));
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 3. ЯРОСТНЫЙ ТИГР (Тир II — горизонтальный пресс 28 бл. + инверсия вниз!)
    // -------------------------------------------------------------------------
    private static void castFerociousTiger(ServerLevel level, ServerPlayer player, Vec3 look) {
        Vec3 flat = flatDir(look);
        Vec3 origin = player.position().add(0.0, 1.2, 0.0).add(flat.scale(2.0));
        int vid = nextVfxId++;

        FerociousTigerTask task = new FerociousTigerTask(level, player.getUUID(), vid, origin, flat);
        ACTIVE_TIGERS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.45f, 0.62f);
        level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.35f, 0.72f);
        sendVfx(level, origin, 210.0, new VfxPayload(
                VfxPayload.TYPE_FEROCIOUS_TIGER, origin.x, origin.y, origin.z,
                flat.x, vid, flat.z, 28.0f));
        player.displayClientMessage(Component.literal("✦ ЯРОСТНЫЙ ТИГР! 2-й [ПКМ] (0 MP) — инвертировать гравитацию и впечатать врагов вниз!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static class FerociousTigerTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 origin, dir;
        final Set<LivingEntity> caught = new HashSet<>();
        final Set<UUID> hitIds = new HashSet<>();
        boolean inverted = false;
        int age = 0;

        FerociousTigerTask(ServerLevel level, UUID casterId, int vfxId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.origin = origin;
            this.dir = dir;
        }

        boolean triggerInvert(ServerPlayer player) {
            if (inverted || age < 3 || age >= 20) return false;
            inverted = true;
            Vec3 front = origin.add(dir.scale(Math.min(28.0, age * 1.45)));
            level.playSound(null, front.x, front.y, front.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.65f, 0.58f);
            sendVfx(level, front, 200.0, new VfxPayload(
                    VfxPayload.TYPE_FEROCIOUS_TIGER_INVERT, front.x, front.y, front.z,
                    vfxId, 1.0, 0.0, 8.5f));
            for (LivingEntity e : new ArrayList<>(caught)) {
                if (e.isAlive() && !e.isRemoved()) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 9.0f, 1, false, 1.35f, "awakened_ferocious_tiger", 3);
                    GravityManager.crushDown(level, e, casterId, "awakened_ferocious_tiger", 2.25, 10.0f, 1.4f);
                }
            }
            return true;
        }

        @Override
        public boolean tick() {
            age++;
            double dist = Math.min(28.0, age * 1.45);
            double halfW = 2.6 + (dist / 28.0) * 3.0;
            Vec3 front = origin.add(dir.scale(dist));
            AABB box = new AABB(front, front).inflate(halfW, 4.2, halfW);

            for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, Projectile::isAlive)) {
                if (p.getOwner() != null && p.getOwner().getUUID().equals(casterId)) continue;
                p.discard();
            }

            for (LivingEntity e : findEnemies(level, casterId, box)) {
                caught.add(e);
                if (hitIds.add(e.getUUID())) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 16.5f, 1, false, 1.25f, "awakened_ferocious_tiger", 3);
                }
                if (e.isAlive() && !inverted) {
                    e.setDeltaMovement(dir.x * 1.45, 0.28, dir.z * 1.45);
                    e.hurtMarked = true;
                }
            }

            if (age >= 20) {
                ACTIVE_TIGERS.remove(casterId, this);
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 4. КУЗНИЦА ТРЁХ ЗВЁЗД (Тир II — Красный Гигант, Голубой Сверхгигант, Нейтронная Звезда)
    // -------------------------------------------------------------------------
    private static void castThreeStarsForge(ServerLevel level, ServerPlayer player) {
        ThreeStarsTask prev = ACTIVE_STARS.remove(player.getUUID());
        if (prev != null) prev.done = true;

        int vid = nextVfxId++;
        ThreeStarsTask task = new ThreeStarsTask(level, player.getUUID(), vid);
        ACTIVE_STARS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, player.getX(), player.getY() + 2.0, player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.45f, 1.15f);
        level.playSound(null, player.getX(), player.getY() + 2.0, player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.45f, 1.35f);
        sendVfx(level, player.position(), 190.0, new VfxPayload(
                VfxPayload.TYPE_THREE_STARS_ORBIT, player.getX(), player.getY(), player.getZ(),
                vid, player.getId(), 180.0, 1.0f));
        player.displayClientMessage(Component.literal("✦ КУЗНИЦА ТРЁХ ЗВЁЗД (9с)! Жмите [ПКМ] (0 MP) — 1: Красный, 2: Голубой, 3: Нейтронная!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class ThreeStarsTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        int nextStar = 0; // 0=Red Giant, 1=Blue Supergiant, 2=Neutron Star
        int age = 0;
        boolean done = false;

        ThreeStarsTask(ServerLevel level, UUID casterId, int vfxId) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
        }

        boolean launchNextStar(ServerPlayer player) {
            if (done || nextStar >= 3 || age < 3) return false;
            int starKind = nextStar++;
            Vec3 look = player.getLookAngle().normalize();
            double ang = (age / 20.0) * 1.4 + starKind * (Math.PI * 2.0 / 3.0);
            Vec3 start = player.position().add(Math.cos(ang) * 2.8, 3.2, Math.sin(ang) * 2.8);
            Vec3 aim = raycastGround(level, player, 36.0).add(0.0, 0.8, 0.0);
            Vec3 dir = aim.subtract(start);
            dir = dir.lengthSqr() < 1e-4 ? look : dir.normalize();
            double spd = starKind == 1 ? 2.15 : 1.65;
            Vec3 vel = dir.scale(spd);

            sendVfx(level, start, 190.0, new VfxPayload(
                    VfxPayload.TYPE_THREE_STARS_LAUNCH, start.x, start.y, start.z,
                    vfxId, starKind, 0.0, 1.0f));
            sendVfx(level, start, 200.0, new VfxPayload(
                    VfxPayload.TYPE_STELLAR_PROJ, start.x, start.y, start.z,
                    vel.x, vel.y, vel.z, (float) starKind));

            level.playSound(null, start.x, start.y, start.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.35f, 0.65f + starKind * 0.35f);
            schedule(new StellarProjTask(level, casterId, start, vel, starKind));

            if (nextStar >= 3) {
                done = true;
                ACTIVE_STARS.remove(casterId, this);
            }
            return true;
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive() || player.serverLevel() != level || age >= 180) {
                done = true;
                ACTIVE_STARS.remove(casterId, this);
                return false;
            }
            return true;
        }
    }

    private static class StellarProjTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int kind; // 0=Red, 1=Blue, 2=Neutron
        Vec3 pos;
        final Vec3 vel;
        final Set<UUID> pierced = new HashSet<>();
        int age = 0;

        StellarProjTask(ServerLevel level, UUID casterId, Vec3 pos, Vec3 vel, int kind) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.vel = vel;
            this.kind = kind;
        }

        private void detonate(Vec3 at) {
            if (kind == 0) {
                // Красный Гигант: втягивающий взрыв 14 бл.
                level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.52f);
                sendVfx(level, at, 220.0, new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, at.x, at.y, at.z, 2.0, 1.0, 0.0, 5.2f));
                for (LivingEntity e : findEnemies(level, casterId, new AABB(at, at).inflate(14.0))) {
                    if (e.position().distanceTo(at) <= 14.2) {
                        CosmosManager.dealCosmosDamage(level, casterId, e, 22.0f, 2, false, 1.35f, "awakened_three_stars_forge", 5);
                        if (e.isAlive()) {
                            Vec3 pull = at.subtract(e.position()).normalize().scale(1.15);
                            e.setDeltaMovement(pull.x, 0.55, pull.z);
                            e.hurtMarked = true;
                            e.igniteForSeconds(4.0f);
                        }
                    }
                }
            } else if (kind == 2) {
                // Нейтронная Звезда: 4.5с маяк с 2 вращающимися 20-бл. полярными джетами!
                Vec3 center = at.add(0.0, 1.8, 0.0);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.85f, 1.55f);
                sendVfx(level, center, 230.0, new VfxPayload(VfxPayload.TYPE_NEUTRON_BEACON, center.x, center.y, center.z, 0.0, 90.0, 0.0, 20.0f));
                schedule(new NeutronBeaconTask(level, casterId, center));
            }
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            Vec3 stop = bHit.getType() != HitResult.Type.MISS ? bHit.getLocation() : next;

            List<LivingEntity> hits = findEnemies(level, casterId, new AABB(pos, stop).inflate(kind == 1 ? 2.2 : 1.65));
            if (kind == 1) {
                // Голубой Сверхгигант: пронзает весь строй и кидает в Zero-G!
                for (LivingEntity e : hits) {
                    if (pierced.add(e.getUUID())) {
                        CosmosManager.dealCosmosDamage(level, casterId, e, 24.0f, 2, false, 1.35f, "awakened_three_stars_forge", 4);
                        if (e.isAlive()) {
                            GravityManager.suspend(level, e, 80, 4.5, false, true);
                        }
                    }
                }
                if (bHit.getType() != HitResult.Type.MISS || age >= 20) {
                    sendVfx(level, stop, 180.0, new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, stop.x, stop.y, stop.z, 3.0, 1.0, 0.0, 2.2f));
                    return false;
                }
            } else {
                if (!hits.isEmpty() || bHit.getType() != HitResult.Type.MISS || age >= 26) {
                    detonate(!hits.isEmpty() ? hits.get(0).position().add(0.0, 0.8, 0.0) : stop);
                    return false;
                }
            }
            pos = next;
            return true;
        }
    }

    private static class NeutronBeaconTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final Vec3 center;
        int age = 0;

        NeutronBeaconTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 4 == 0) {
                double ang = (age / 20.0) * 3.8;
                Vec3 jet = new Vec3(Math.cos(ang), 0.0, Math.sin(ang));
                AABB box = new AABB(center, center).inflate(20.5, 4.5, 20.5);
                for (LivingEntity e : findEnemies(level, casterId, box)) {
                    Vec3 rel = e.position().subtract(center);
                    double horiz = Math.hypot(rel.x, rel.z);
                    if (horiz > 20.2 || Math.abs(rel.y) > 3.8) continue;
                    double proj = rel.x * jet.x + rel.z * jet.z;
                    double perp = Math.abs(rel.x * jet.z - rel.z * jet.x);
                    if (perp <= 2.35 && Math.abs(proj) <= 20.2) {
                        CosmosManager.dealCosmosDamage(level, casterId, e, 7.5f, age % 12 == 0 ? 1 : 0, false, 1.3f, "awakened_three_stars_forge", 2);
                    }
                }
            }
            if (age % 16 == 1) {
                level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95f, 1.75f);
            }
            return age < 90;
        }
    }

    // -------------------------------------------------------------------------
    // 5. МЕТЕОРНЫЙ РАЗЛОМ (Тир II — окно в космос +30 бл. -> планетоид / раскол на 5!)
    // -------------------------------------------------------------------------
    private static void castMeteorRift(ServerLevel level, ServerPlayer player) {
        Vec3 target = snapToSurface(level, raycastGround(level, player, 34.0));
        Vec3 sky = target.add(0.0, 30.0, 0.0);
        int vid = nextVfxId++;

        MeteorRiftTask task = new MeteorRiftTask(level, player.getUUID(), vid, sky, target);
        ACTIVE_METEORS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, sky.x, sky.y, sky.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 0.72f);
        level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.35f, 0.65f);
        sendVfx(level, sky, 280.0, new VfxPayload(
                VfxPayload.TYPE_METEOR_RIFT_PORTAL, sky.x, sky.y, sky.z,
                vid, 60.0, 0.0, 12.5f));
        sendVfx(level, sky, 260.0, new VfxPayload(
                VfxPayload.TYPE_METEOR_PLANETOID, sky.x, sky.y, sky.z,
                target.x, target.y, target.z, (float) vid));
        player.displayClientMessage(Component.literal("✦ МЕТЕОРНЫЙ РАЗЛОМ! 2-й [ПКМ] (0 MP) в полёте — расколоть на 5 самонаводящихся обломков!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static class MeteorRiftTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 start, target;
        int age = 0;
        boolean done = false;

        MeteorRiftTask(ServerLevel level, UUID casterId, int vfxId, Vec3 start, Vec3 target) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.start = start;
            this.target = target;
        }

        boolean triggerSplit(ServerPlayer player) {
            if (done || age < 6 || age >= 30) return false;
            done = true;
            ACTIVE_METEORS.remove(casterId, this);
            double t = Math.pow(age / 32.0, 1.45);
            Vec3 cur = start.lerp(target, t);

            level.playSound(null, cur.x, cur.y, cur.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.75f, 1.15f);
            sendVfx(level, cur, 250.0, new VfxPayload(
                    VfxPayload.TYPE_METEOR_RIFT_SPLIT, cur.x, cur.y, cur.z,
                    vfxId, 1.0, 0.0, 1.0f));

            List<LivingEntity> prey = new ArrayList<>(findEnemies(level, casterId, new AABB(target, target).inflate(20.0, 12.0, 20.0)));
            prey.sort(Comparator.comparingDouble(e -> e.distanceToSqr(target)));

            for (int i = 0; i < 5; i++) {
                double ang = i * (Math.PI * 2.0 / 5.0);
                Vec3 land = i < prey.size()
                        ? prey.get(i).position().add(0.0, 0.5, 0.0)
                        : snapToSurface(level, target.add(Math.cos(ang) * 7.5, 0.0, Math.sin(ang) * 7.5));
                Vec3 dir = land.subtract(cur).normalize();
                Vec3 vel = dir.scale(1.85);
                sendVfx(level, cur, 220.0, new VfxPayload(VfxPayload.TYPE_STELLAR_PROJ, cur.x, cur.y, cur.z, vel.x, vel.y, vel.z, 3.0f));
                schedule(new SplitMeteorShardTask(level, casterId, cur, land));
            }
            return true;
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            if (age >= 32) {
                done = true;
                ACTIVE_METEORS.remove(casterId, this);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.50f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.75f, 0.65f);
                sendVfx(level, target, 280.0, new VfxPayload(
                        VfxPayload.TYPE_COSMOS_BURST, target.x, target.y + 0.2, target.z,
                        5.0, 1.0, 0.0, 18.0f));
                for (LivingEntity e : findEnemies(level, casterId, new AABB(target, target).inflate(18.0, 10.0, 18.0))) {
                    double d = e.position().distanceTo(target);
                    if (d <= 18.0) {
                        float falloff = (float) Math.max(0.45, 1.0 - d / 22.0);
                        CosmosManager.dealCosmosDamage(level, casterId, e, 26.0f * falloff, 2, false, 1.35f, "awakened_meteor_rift", 6);
                        if (e.isAlive()) {
                            Vec3 out = e.position().subtract(target);
                            Vec3 h = new Vec3(out.x, 0.0, out.z);
                            h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                            e.setDeltaMovement(h.x * 1.45 * falloff, 0.85 * falloff, h.z * 1.45 * falloff);
                            e.hurtMarked = true;
                        }
                    }
                }
                return false;
            }
            return true;
        }
    }

    private static class SplitMeteorShardTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final Vec3 land;
        int age = 0;
        final int hitTick;

        SplitMeteorShardTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 land) {
            this.level = level;
            this.casterId = casterId;
            this.land = land;
            this.hitTick = Math.max(5, Math.min(18, (int) Math.round(start.distanceTo(land) / 1.85)));
        }

        @Override
        public boolean tick() {
            age++;
            if (age >= hitTick) {
                level.playSound(null, land.x, land.y, land.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.05f);
                sendVfx(level, land, 190.0, new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, land.x, land.y, land.z, 1.0, 1.0, 0.0, 2.4f));
                for (LivingEntity e : findEnemies(level, casterId, new AABB(land, land).inflate(4.8))) {
                    if (e.position().distanceTo(land) <= 5.0) {
                        CosmosManager.dealCosmosDamage(level, casterId, e, 13.5f, 1, false, 1.3f, "awakened_meteor_rift", 3);
                    }
                }
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 6. КУПОЛ АБСОЛЮТНОГО ВАКУУМА (Тир III — 16 бл. купол ночного космоса днём!)
    // -------------------------------------------------------------------------
    private static void castVacuumDome(ServerLevel level, ServerPlayer player) {
        Vec3 center = snapToSurface(level, raycastGround(level, player, 22.0));
        VacuumDomeTask prev = ACTIVE_DOMES.remove(player.getUUID());
        if (prev != null) prev.collapse();

        int vid = nextVfxId++;
        VacuumDomeTask task = new VacuumDomeTask(level, player.getUUID(), vid, center);
        ACTIVE_DOMES.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 0.62f);
        level.playSound(null, center.x, center.y + 4.0, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.55f, 0.72f);
        sendVfx(level, center, 240.0, new VfxPayload(
                VfxPayload.TYPE_VACUUM_DOME, center.x, center.y, center.z,
                vid, 130.0, 0.0, 16.0f));
        player.displayClientMessage(Component.literal("✦ КУПОЛ АБСОЛЮТНОГО ВАКУУМА (16 бл., 6.5с)! 2-й [ПКМ] (0 MP) — Декомпрессия!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static class VacuumDomeTask implements CosmosTask {
        static final double RADIUS = 16.0;
        static final int DURATION = 130;
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 center;
        final Set<Projectile> trappedProj = new HashSet<>();
        int age = 0;
        boolean done = false;

        VacuumDomeTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        boolean triggerCollapse(ServerPlayer player) {
            if (done || age < 8) return false;
            collapse();
            return true;
        }

        void collapse() {
            if (done) return;
            done = true;
            ACTIVE_DOMES.remove(casterId, this);

            int projCnt = 0;
            for (Projectile p : new ArrayList<>(trappedProj)) {
                if (p.isAlive() && !p.isRemoved()) {
                    p.discard();
                    projCnt++;
                }
            }
            trappedProj.clear();

            Vec3 mid = center.add(0.0, 3.0, 0.0);
            float dmg = 24.0f + Math.min(28.0f, projCnt * 4.0f);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.55f);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.85f, 0.72f);
            sendVfx(level, center, 250.0, new VfxPayload(
                    VfxPayload.TYPE_VACUUM_DOME_COLLAPSE, center.x, center.y, center.z,
                    vfxId, 1.0, 0.0, (float) RADIUS));

            for (LivingEntity e : findEnemies(level, casterId, new AABB(center, center).inflate(RADIUS + 2.0))) {
                if (e.position().distanceTo(center) <= RADIUS + 1.8) {
                    GravityManager.release(e);
                    CosmosManager.dealCosmosDamage(level, casterId, e, dmg, 0, true, 1.35f, "awakened_vacuum_dome", 7);
                    if (e.isAlive()) {
                        Vec3 pull = mid.subtract(e.position());
                        e.setDeltaMovement(pull.scale(0.32));
                        e.hurtMarked = true;
                    }
                }
            }
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS) {
                caster.fallDistance = 0.0f;
                if (age % 12 == 1) {
                    caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 3, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false));
                }
            }

            AABB box = new AABB(center.x - RADIUS, center.y - 2.0, center.z - RADIUS,
                    center.x + RADIUS, center.y + RADIUS + 2.0, center.z + RADIUS);
            for (Projectile p : level.getEntitiesOfClass(Projectile.class, box, Projectile::isAlive)) {
                if (p.getOwner() != null && p.getOwner().getUUID().equals(casterId)) continue;
                if (p.position().distanceTo(center) <= RADIUS) {
                    trappedProj.add(p);
                    p.setNoGravity(true);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                }
            }

            List<LivingEntity> enemiesInDome = findEnemies(level, casterId, box);
            for (LivingEntity e : enemiesInDome) {
                Vec3 rel = e.position().subtract(center);
                double hd = Math.hypot(rel.x, rel.z);
                double dist3d = rel.length();
                if (dist3d > RADIUS + 0.8) continue;

                // externalControl = true -> GravityManager НЕ накручивает targetY вверх каждые 10 тиков!
                if (age == 1 || age % 10 == 0 || !GravityManager.isZeroG(e)) {
                    GravityManager.suspend(level, e, 24, 0.0, true, true);
                }

                // Максимальная высота внутри полусферы купола в этой точке (с запасом 1.8 бл. от потолка)
                double innerR = RADIUS - 1.8;
                double horizClamped = Math.min(innerR - 0.5, hd);
                double ceilingH = Math.sqrt(Math.max(2.25, innerR * innerR - horizClamped * horizClamped)) * 0.90;
                double maxY = Math.max(center.y + 1.4, center.y + ceilingH - e.getBbHeight());
                double baseFloat = center.y + 2.4 + ((Math.abs(e.getId() * 37) % 42) / 10.0);
                double bob = Math.sin(age * 0.08 + e.getId()) * 0.50;
                double desiredY = Math.min(maxY, baseFloat + bob);

                Vec3 cur = e.getDeltaMovement();
                double vx = cur.x * 0.84;
                double vz = cur.z * 0.84;
                // Мягкое удержание по горизонтали, чтобы мобы не вылетали сквозь стенку купола
                if (hd > innerR - 0.6 && hd > 0.1) {
                    double nx = -rel.x / hd;
                    double nz = -rel.z / hd;
                    double pull = Math.min(0.45, (hd - (innerR - 0.6)) * 0.22);
                    vx += nx * pull;
                    vz += nz * pull;
                } else if (hd > 0.6) {
                    // Едва заметный невесомый дрейф по орбите
                    vx += (-rel.z / hd) * 0.014;
                    vz += (rel.x / hd) * 0.014;
                }
                double vy = (desiredY - e.getY()) * 0.14;
                vy = Math.max(-0.32, Math.min(0.20, vy));
                if (e.getY() > maxY + 0.15) {
                    vy = Math.min(vy, -0.35);
                }
                e.setDeltaMovement(vx, vy, vz);
                e.fallDistance = 0.0f;
                e.hurtMarked = true;
            }

            if (age >= DURATION) {
                collapse();
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 7. ГАЛАКТИЧЕСКИЙ УДАР (Тир IV — взлёт +16 бл., заряд, 26-бл. удар-галактика!)
    // -------------------------------------------------------------------------
    private static void castGalaxyImpact(ServerLevel level, ServerPlayer player) {
        GalaxyImpactTask prev = ACTIVE_IMPACTS.remove(player.getUUID());
        if (prev != null) prev.done = true;

        int vid = nextVfxId++;
        double startY = player.getY();
        player.setDeltaMovement(0.0, 1.55, 0.0);
        player.fallDistance = 0.0f;
        player.hurtMarked = true;
        CosmosManager.grantFallProtection(player, 220);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 2, false, false));

        GalaxyImpactTask task = new GalaxyImpactTask(level, player.getUUID(), vid, startY + 15.5);
        ACTIVE_IMPACTS.put(player.getUUID(), task);
        schedule(task);

        level.playSound(null, player.getX(), player.getY() + 2.0, player.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.55f, 0.62f);
        level.playSound(null, player.getX(), player.getY() + 2.0, player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.55f, 0.78f);
        sendVfx(level, player.position(), 260.0, new VfxPayload(
                VfxPayload.TYPE_GALAXY_IMPACT_CHARGE, player.getX(), player.getY(), player.getZ(),
                vid, player.getId(), 32.0, 1.0f));
        player.displayClientMessage(Component.literal("✦ ГАЛАКТИЧЕСКИЙ УДАР! Зарядка (1.1с) — 2-й [ПКМ] (0 MP) выпустить досрочно!")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    private static class GalaxyImpactTask implements CosmosTask {
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final double hoverY;
        int age = 0;
        boolean done = false;

        GalaxyImpactTask(ServerLevel level, UUID casterId, int vfxId, double hoverY) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.hoverY = hoverY;
        }

        boolean triggerEarlyRelease(ServerPlayer player) {
            if (done || age < 10) return false;
            float chargeFrac = Math.min(1.0f, (age - 10) / 22.0f);
            release(player, chargeFrac);
            return true;
        }

        private void release(ServerPlayer player, float chargeFrac) {
            if (done) return;
            done = true;
            ACTIVE_IMPACTS.remove(casterId, this);

            Vec3 fist = player.getEyePosition().add(player.getLookAngle().scale(1.8));
            Vec3 target = snapToSurface(level, raycastGround(level, player, 36.0));
            float mult = 1.0f + 0.40f * chargeFrac;
            float baseDmg = 38.0f * mult;
            float radius = 13.0f; // 26-блоковый диаметр!

            level.playSound(null, target.x, target.y + 4.0, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.45f);
            level.playSound(null, target.x, target.y + 4.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.55f);
            level.playSound(null, target.x, target.y + 4.0, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.0f, 0.65f);

            sendVfx(level, target, 300.0, new VfxPayload(
                    VfxPayload.TYPE_GALAXY_IMPACT_STRIKE, target.x, target.y, target.z,
                    fist.x, fist.y, fist.z, radius));

            for (LivingEntity e : findEnemies(level, casterId, new AABB(target, target).inflate(radius + 2.0, 14.0, radius + 2.0))) {
                double d = e.position().distanceTo(target);
                if (d <= radius + 1.5) {
                    float falloff = (float) Math.max(0.50, 1.0 - d / (radius * 1.45));
                    CosmosManager.dealCosmosDamage(level, casterId, e, baseDmg * falloff, 0, true, 1.35f, "awakened_galaxy_impact", 10);
                    if (e.isAlive()) {
                        GravityManager.release(e);
                        Vec3 out = e.position().subtract(target);
                        Vec3 h = new Vec3(out.x, 0.0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.85 * falloff, 1.05 * falloff, h.z * 1.85 * falloff);
                        e.hurtMarked = true;
                    }
                }
            }
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive() || player.serverLevel() != level) {
                ACTIVE_IMPACTS.remove(casterId, this);
                return false;
            }
            player.fallDistance = 0.0f;

            if (age >= 10 && age < 32) {
                double dy = (hoverY - player.getY()) * 0.35;
                Vec3 cur = player.getDeltaMovement();
                player.setDeltaMovement(cur.x * 0.55, Math.max(-0.2, Math.min(0.35, dy)), cur.z * 0.55);
                player.hurtMarked = true;
                if (age % 6 == 0) {
                    level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.15f, 0.85f + (age - 10) * 0.04f);
                }
            }

            if (age >= 32) {
                release(player, 1.0f);
                return false;
            }
            return true;
        }
    }

    // -------------------------------------------------------------------------
    // 8. РОЖДЕНИЕ ГАРГАНТЮА (Ульта, Тир IV — 48-бл. галактика, 18с -> Большой Взрыв!)
    // -------------------------------------------------------------------------
    private static void castGargantua(ServerLevel level, ServerPlayer player) {
        Vec3 ground = snapToSurface(level, raycastGround(level, player, 32.0));
        GargantuaTask prev = ACTIVE_GARGANTUAS.remove(player.getUUID());
        if (prev != null) prev.bigBang();

        int vid = nextVfxId++;
        GargantuaTask task = new GargantuaTask(level, player.getUUID(), vid, ground);
        ACTIVE_GARGANTUAS.put(player.getUUID(), task);
        schedule(task);

        CosmosManager.grantFallProtection(player, 420);
        level.playSound(null, ground.x, ground.y + 18.0, ground.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.25f, 0.52f);
        level.playSound(null, ground.x, ground.y + 18.0, ground.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.75f, 0.50f);
        level.playSound(null, ground.x, ground.y + 18.0, ground.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.85f, 0.62f);

        sendVfx(level, ground, 320.0, new VfxPayload(
                VfxPayload.TYPE_GARGANTUA_ULT, ground.x, ground.y, ground.z,
                vid, 360.0, 0.0, 24.0f));
        player.displayClientMessage(Component.literal("✦ РОЖДЕНИЕ ГАРГАНТЮА (18с)! 2-й [ПКМ] (спустя 2с) — взорвать Большим Взрывом досрочно!")
                .withStyle(ChatFormatting.GOLD), true);
    }

    private static class GargantuaTask implements CosmosTask {
        static final int DURATION = 360;
        static final double PULL_RADIUS = 28.0;
        static final double BLAST_RADIUS = 32.0;
        final ServerLevel level;
        final UUID casterId;
        final int vfxId;
        final Vec3 center;
        int age = 0;
        boolean done = false;

        GargantuaTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        boolean handleRecast(ServerPlayer player) {
            if (done || age < 40) return false;
            bigBang();
            return true;
        }

        void bigBang() {
            if (done) return;
            done = true;
            ACTIVE_GARGANTUAS.remove(casterId, this);
            Vec3 core = center.add(0.0, 22.0, 0.0);

            level.playSound(null, core.x, core.y, core.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.42f);
            level.playSound(null, core.x, core.y, core.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.50f);
            level.playSound(null, core.x, core.y, core.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.35f, 1.35f);

            sendVfx(level, center, 340.0, new VfxPayload(
                    VfxPayload.TYPE_GARGANTUA_BIG_BANG, center.x, center.y, center.z,
                    vfxId, 1.0, 0.0, (float) BLAST_RADIUS));

            for (LivingEntity e : findEnemies(level, casterId, new AABB(center, center).inflate(BLAST_RADIUS, 36.0, BLAST_RADIUS))) {
                double d = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
                if (d <= BLAST_RADIUS) {
                    GravityManager.release(e);
                    float falloff = (float) Math.max(0.45, 1.0 - d / (BLAST_RADIUS * 1.35));
                    CosmosManager.dealCosmosDamage(level, casterId, e, 56.0f * falloff, 0, true, 1.35f, "awakened_gargantua_birth", 18);
                    if (e.isAlive()) {
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0.0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1.0, 0.0, 0.0) : h.normalize();
                        e.setDeltaMovement(h.x * 2.1 * falloff, 1.15 * falloff, h.z * 2.1 * falloff);
                        e.hurtMarked = true;
                    }
                }
            }
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;

            AABB box = new AABB(center.x - PULL_RADIUS, center.y - 6.0, center.z - PULL_RADIUS,
                    center.x + PULL_RADIUS, center.y + 34.0, center.z + PULL_RADIUS);
            List<LivingEntity> victims = findEnemies(level, casterId, box);

            for (LivingEntity e : victims) {
                double hd = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
                if (hd > PULL_RADIUS) continue;
                if (age == 1 || age % 12 == 0) {
                    GravityManager.suspend(level, e, 24, 5.5, true, true);
                }
                if (hd > 0.8) {
                    double nx = (center.x - e.getX()) / hd;
                    double nz = (center.z - e.getZ()) / hd;
                    double pull = 0.14 + (1.0 - hd / PULL_RADIUS) * 0.24;
                    double vx = nx * pull - nz * 0.22;
                    double vz = nz * pull + nx * 0.22;
                    double desiredY = center.y + 6.5 + Math.sin(age * 0.08 + e.getId()) * 1.4;
                    double vy = Math.max(-0.22, Math.min(0.32, (desiredY - e.getY()) * 0.12));
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.65).add(vx * 0.45, vy, vz * 0.45));
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;
                }
                if (age % 20 == 10) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 4.8f, age % 40 == 10 ? 1 : 0, false, 1.2f, "awakened_gargantua_birth", 1);
                }
            }

            // Падающие звёздные кометы каждые 16 тиков
            if (age % 16 == 8 && age < DURATION - 16) {
                Vec3 hitPos;
                if (!victims.isEmpty()) {
                    LivingEntity chosen = victims.get(level.random.nextInt(victims.size()));
                    hitPos = chosen.position().add(0.0, 0.8, 0.0);
                } else {
                    double ang = level.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(level.random.nextDouble()) * (PULL_RADIUS - 3.0);
                    hitPos = snapToSurface(level, center.add(Math.cos(ang) * r, 0.0, Math.sin(ang) * r));
                }
                Vec3 top = center.add((level.random.nextDouble() - 0.5) * 20.0, 22.0, (level.random.nextDouble() - 0.5) * 20.0);
                Vec3 dir = hitPos.subtract(top).normalize().scale(2.1);
                sendVfx(level, top, 280.0, new VfxPayload(VfxPayload.TYPE_STELLAR_PROJ, top.x, top.y, top.z, dir.x, dir.y, dir.z, 3.0f));
                sendVfx(level, hitPos, 240.0, new VfxPayload(VfxPayload.TYPE_COSMOS_BURST, hitPos.x, hitPos.y, hitPos.z, 1.0, 1.0, 0.0, 1.6f));
                for (LivingEntity e : findEnemies(level, casterId, new AABB(hitPos, hitPos).inflate(4.0))) {
                    CosmosManager.dealCosmosDamage(level, casterId, e, 7.5f, 0, false, 1.2f, "awakened_gargantua_birth", 1);
                }
            }

            if (age % 30 == 15) {
                level.playSound(null, center.x, center.y + 16.0, center.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.65f, 0.50f);
            }

            if (age >= DURATION) {
                bigBang();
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

    private static Vec3 raycastGround(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) return hit.getLocation();
        BlockHitResult down = level.clip(new ClipContext(end, end.add(0.0, -24.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return down.getType() != HitResult.Type.MISS ? down.getLocation() : end;
    }

    private static Vec3 snapToSurface(ServerLevel level, Vec3 approx) {
        Vec3 high = new Vec3(approx.x, approx.y + 5.0, approx.z);
        Vec3 low = new Vec3(approx.x, approx.y - 8.0, approx.z);
        BlockHitResult hit = level.clip(new ClipContext(high, low, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() != HitResult.Type.MISS ? hit.getLocation() : approx;
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        for (CosmosTask task : ACTIVE) {
            if (!task.tick()) {
                ACTIVE.remove(task);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.clear();
        ACTIVE_MICRO.clear();
        ACTIVE_WINGS.clear();
        ACTIVE_TIGERS.clear();
        ACTIVE_STARS.clear();
        ACTIVE_METEORS.clear();
        ACTIVE_DOMES.clear();
        ACTIVE_IMPACTS.clear();
        ACTIVE_GARGANTUAS.clear();
    }
}
