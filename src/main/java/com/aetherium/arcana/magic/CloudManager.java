package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.CloudStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class CloudManager {
    private static final Map<UUID, SleepEntry> SLEEPING = new ConcurrentHashMap<>();
    private static final Map<UUID, SunEntry> SUN_BLESSED = new ConcurrentHashMap<>();
    private static final Map<UUID, CloudFormEntry> CLOUD_FORM = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> FALL_PROTECT = new ConcurrentHashMap<>();
    private static final List<WalkableCloudIsland> CLOUD_ISLANDS = new ArrayList<>();

    private static class SleepEntry {
        final ServerLevel level; final LivingEntity entity; final boolean prevNoAi; final boolean deepSleep;
        int ticksLeft; int graceTicks = 4;
        SleepEntry(ServerLevel level, LivingEntity entity, int ticks, boolean deepSleep) {
            this.level = level; this.entity = entity;
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.deepSleep = deepSleep; this.ticksLeft = ticks;
        }
    }
    private static class SunEntry {
        final ServerLevel level; final LivingEntity entity; int ticksLeft;
        SunEntry(ServerLevel level, LivingEntity entity, int ticks) { this.level = level; this.entity = entity; this.ticksLeft = ticks; }
    }
    private static class CloudFormEntry {
        final ServerLevel level; final ServerPlayer player; final Set<UUID> recentZapped = new HashSet<>();
        int ticksLeft; int age = 0;
        CloudFormEntry(ServerLevel level, ServerPlayer player, int ticks) { this.level = level; this.player = player; this.ticksLeft = ticks; }
    }
    private static class WalkableCloudIsland {
        final ServerLevel level; final UUID ownerId; final Vec3 center; final List<BlockPos> placedBlocks; int ticksLeft;
        WalkableCloudIsland(ServerLevel level, UUID ownerId, Vec3 center, List<BlockPos> placedBlocks, int ticks) {
            this.level = level; this.ownerId = ownerId; this.center = center; this.placedBlocks = placedBlocks; this.ticksLeft = ticks;
        }
    }

    public static boolean isSleeping(LivingEntity entity) { return SLEEPING.containsKey(entity.getUUID()); }
    public static boolean isInCloudForm(LivingEntity entity) { return CLOUD_FORM.containsKey(entity.getUUID()); }
    public static void putToSleep(ServerLevel level, LivingEntity entity, int durationTicks) { putToSleepInternal(level, entity, durationTicks, false); }
    public static void putToDeepSleep(ServerLevel level, LivingEntity entity, int durationTicks) { putToSleepInternal(level, entity, durationTicks, true); }

    private static void putToSleepInternal(ServerLevel level, LivingEntity entity, int durationTicks, boolean deepSleep) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        SleepEntry existing = SLEEPING.get(entity.getUUID());
        if (existing != null) { existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks); sync(level, entity); return; }
        SleepEntry entry = new SleepEntry(level, entity, durationTicks, deepSleep);
        if (entity instanceof Mob mob) { mob.setNoAi(true); mob.setTarget(null); mob.getNavigation().stop(); }
        else {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, deepSleep ? 3 : 2, false, true));
            entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 1, false, true));
        }
        entity.setXRot(36.0f);
        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.15));
        SLEEPING.put(entity.getUUID(), entry);
        level.playSound(null, entity.getX(), entity.getY() + 1.0, entity.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.55f);
        sync(level, entity);
    }

    public static boolean consumeSleepForCombo(ServerLevel level, LivingEntity entity) {
        SleepEntry entry = SLEEPING.remove(entity.getUUID());
        if (entry == null) return false;
        restoreSleeping(entry, true);
        return true;
    }

    public static void wakeUp(LivingEntity entity, boolean critBurst) {
        SleepEntry entry = SLEEPING.remove(entity.getUUID());
        if (entry != null) restoreSleeping(entry, critBurst);
    }

    private static void restoreSleeping(SleepEntry entry, boolean critBurst) {
        LivingEntity entity = entry.entity;
        if (entity instanceof Mob mob) mob.setNoAi(entry.prevNoAi);
        sync(entry.level, entity);
        if (critBurst) {
            Vec3 pos = entity.position().add(0, entity.getBbHeight() * 0.65, 0);
            entry.level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.95f, 1.35f);
            PacketDistributor.sendToPlayersNear(entry.level, null, pos.x, pos.y, pos.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, pos.x, pos.y, pos.z, 1, 1, 0, Math.max(1.0f, entity.getBbWidth() * 1.4f)));
        }
    }

    public static void applySunBlessing(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        SunEntry cur = SUN_BLESSED.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else SUN_BLESSED.put(entity.getUUID(), new SunEntry(level, entity, durationTicks));
        sync(level, entity);
    }

    public static void grantFallProtection(LivingEntity entity, int ticks) { FALL_PROTECT.merge(entity.getUUID(), ticks, Math::max); }

    public static void enterCloudForm(ServerLevel level, ServerPlayer player, int durationTicks) {
        if (!player.isAlive() || durationTicks <= 0) return;
        CLOUD_FORM.put(player.getUUID(), new CloudFormEntry(level, player, durationTicks));
        FALL_PROTECT.merge(player.getUUID(), durationTicks + 80, Math::max);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, durationTicks + 4, 0, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks + 4, 1, false, false));
        sync(level, player);
    }

    public static void spawnWalkableCloudIsland(ServerLevel level, UUID ownerId, BlockPos centerPos, float radius, int durationTicks) {
        List<WalkableCloudIsland> owned = new ArrayList<>();
        for (WalkableCloudIsland w : CLOUD_ISLANDS) if (w.ownerId.equals(ownerId)) owned.add(w);
        if (owned.size() >= 2) {
            owned.sort(Comparator.comparingInt(w -> w.ticksLeft));
            WalkableCloudIsland oldest = owned.get(0);
            CLOUD_ISLANDS.remove(oldest);
            dissolveIsland(oldest);
        }
        List<BlockPos> placed = new ArrayList<>();
        int rInt = (int) Math.ceil(radius);
        for (int dx = -rInt; dx <= rInt; dx++) {
            for (int dz = -rInt; dz <= rInt; dz++) {
                if (Math.hypot(dx, dz) > radius + 0.15) continue;
                BlockPos bp = centerPos.offset(dx, 0, dz);
                if (level.isInWorldBounds(bp) && level.getBlockState(bp).isAir()) {
                    level.setBlock(bp, ModBlocks.SOLID_CLOUD.get().defaultBlockState(), 3);
                    placed.add(bp);
                }
            }
        }
        Vec3 centerVec = new Vec3(centerPos.getX() + 0.5, centerPos.getY() + 0.72, centerPos.getZ() + 0.5);
        CLOUD_ISLANDS.add(new WalkableCloudIsland(level, ownerId, centerVec, placed, durationTicks));
        PacketDistributor.sendToPlayersNear(level, null, centerVec.x, centerVec.y, centerVec.z, 144.0,
                new VfxPayload(VfxPayload.TYPE_WALKABLE_CLOUD_ISLAND, centerVec.x, centerVec.y, centerVec.z, 0, durationTicks, 0, radius));
    }

    private static void dissolveIsland(WalkableCloudIsland island) {
        for (BlockPos bp : island.placedBlocks) {
            if (island.level.getBlockState(bp).is(ModBlocks.SOLID_CLOUD.get())) {
                island.level.setBlock(bp, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        for (ServerPlayer sp : island.level.getEntitiesOfClass(ServerPlayer.class, new AABB(island.center, island.center).inflate(6.0, 4.0, 6.0))) {
            grantFallProtection(sp, 65);
        }
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        SleepEntry sl = SLEEPING.get(entity.getUUID());
        SunEntry su = SUN_BLESSED.get(entity.getUUID());
        CloudFormEntry cf = CLOUD_FORM.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new CloudStatusSyncPayload(entity.getId(), sl != null ? sl.ticksLeft : 0, su != null ? su.ticksLeft : 0, cf != null ? cf.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (CLOUD_FORM.containsKey(entity.getUUID())) event.setAmount(event.getAmount() * 0.45f);
        SleepEntry entry = SLEEPING.get(entity.getUUID());
        if (entry != null && entry.graceTicks <= 0 && event.getAmount() > 0.25f) {
            if (entry.deepSleep && event.getAmount() <= 5.5f) return;
            SLEEPING.remove(entity.getUUID());
            event.setAmount(event.getAmount() * (entry.deepSleep ? 1.85f : 1.60f));
            if (entry.deepSleep && event.getSource().getEntity() instanceof LivingEntity attacker && attacker.isAlive()) attacker.heal(4.0f);
            restoreSleeping(entry, true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (FALL_PROTECT.containsKey(entity.getUUID()) || SUN_BLESSED.containsKey(entity.getUUID()) || CLOUD_FORM.containsKey(entity.getUUID())) {
            event.setDamageMultiplier(0.0f); event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        SleepEntry sl = SLEEPING.remove(entity.getUUID());
        if (sl != null) restoreSleeping(sl, false);
        SunEntry su = SUN_BLESSED.remove(entity.getUUID());
        CloudFormEntry cf = CLOUD_FORM.remove(entity.getUUID());
        if (su != null || cf != null) sync(su != null ? su.level : cf.level, entity);
        FALL_PROTECT.remove(entity.getUUID());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (WalkableCloudIsland w : new ArrayList<>(CLOUD_ISLANDS)) dissolveIsland(w);
        CLOUD_ISLANDS.clear(); SLEEPING.clear(); SUN_BLESSED.clear(); CLOUD_FORM.clear(); FALL_PROTECT.clear();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!SLEEPING.isEmpty()) {
            for (SleepEntry e : new ArrayList<>(SLEEPING.values())) {
                UUID eid = e.entity.getUUID();
                if (!SLEEPING.containsKey(eid)) continue;
                LivingEntity ent = e.entity;
                if (!ent.isAlive() || ent.isRemoved()) { SLEEPING.remove(eid); restoreSleeping(e, false); continue; }
                if (e.graceTicks > 0) e.graceTicks--;
                e.ticksLeft--;
                if (e.ticksLeft <= 0) { SLEEPING.remove(eid); restoreSleeping(e, false); continue; }
                if (ent instanceof Mob mob) {
                    mob.setTarget(null);
                    Vec3 v = ent.getDeltaMovement();
                    ent.setDeltaMovement(v.x * 0.55, Math.max(-0.18, v.y * 0.85), v.z * 0.55);
                    ent.setXRot(36.0f); ent.xRotO = 36.0f; ent.hurtMarked = true;
                }
                if (e.ticksLeft % 15 == 0) sync(e.level, ent);
            }
        }
        if (!SUN_BLESSED.isEmpty()) {
            for (SunEntry s : new ArrayList<>(SUN_BLESSED.values())) {
                UUID sid = s.entity.getUUID();
                if (!SUN_BLESSED.containsKey(sid)) continue;
                if (!s.entity.isAlive() || s.entity.isRemoved()) { SUN_BLESSED.remove(sid); continue; }
                s.ticksLeft--;
                if (s.ticksLeft <= 0) { SUN_BLESSED.remove(sid); sync(s.level, s.entity); }
                else if (s.ticksLeft % 20 == 0) sync(s.level, s.entity);
            }
        }
        if (!CLOUD_FORM.isEmpty()) {
            for (CloudFormEntry cf : new ArrayList<>(CLOUD_FORM.values())) {
                UUID pid = cf.player.getUUID();
                if (!CLOUD_FORM.containsKey(pid)) continue;
                ServerPlayer p = cf.player;
                if (!p.isAlive() || p.isRemoved()) { CLOUD_FORM.remove(pid); continue; }
                cf.ticksLeft--; cf.age++; p.fallDistance = 0.0f;
                if (cf.ticksLeft <= 0) {
                    CLOUD_FORM.remove(pid);
                    p.removeEffect(MobEffects.INVISIBILITY);
                    sync(cf.level, p);
                    Vec3 ep = p.position().add(0, 1.0, 0);
                    cf.level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.45f);
                    PacketDistributor.sendToPlayersNear(cf.level, null, ep.x, ep.y, ep.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, ep.x, ep.y, ep.z, 1, 1, 0, 1.85f));
                    continue;
                }
                if (cf.age % 12 == 0) cf.recentZapped.clear();
                if (cf.age % 4 == 0) {
                    float mult = WizardProgressionManager.getEffectiveDamageMultiplier(p);
                    Vec3 pMid = p.position().add(0, 1.0, 0);
                    for (LivingEntity e : cf.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.65, 1.0, 1.65),
                            ent -> ent.isAlive() && !ent.getUUID().equals(pid))) {
                        if (cf.recentZapped.add(e.getUUID())) {
                            boolean wasAlive = e.isAlive();
                            e.hurt(cf.level.damageSources().magic(), 6.5f * mult);
                            e.setDeltaMovement(e.getDeltaMovement().x * 0.4, 0.38, e.getDeltaMovement().z * 0.4);
                            e.hurtMarked = true;
                            Vec3 ep = e.position().add(0, e.getBbHeight() * 0.6, 0);
                            cf.level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.70f, 1.55f);
                            PacketDistributor.sendToPlayersNear(cf.level, null, ep.x, ep.y, ep.z, 112.0,
                                    new VfxPayload(VfxPayload.TYPE_MEGA_LIGHTNING_STRIKE, pMid.x, pMid.y + 1.4, pMid.z, ep.x, ep.y, ep.z, 0.55f));
                            WizardProgressionManager.grantCombatXp(p, "awakened_cloud_form", e, wasAlive && !e.isAlive(), 2);
                        }
                    }
                }
                if (cf.ticksLeft % 15 == 0) sync(cf.level, p);
            }
        }
        if (!CLOUD_ISLANDS.isEmpty()) {
            var it = CLOUD_ISLANDS.iterator();
            while (it.hasNext()) {
                WalkableCloudIsland w = it.next();
                w.ticksLeft--;
                if (w.ticksLeft <= 0) { it.remove(); dissolveIsland(w); continue; }
                if (w.ticksLeft % 14 == 0) {
                    AABB topBox = new AABB(w.center.x - 4.8, w.center.y - 0.5, w.center.z - 4.8, w.center.x + 4.8, w.center.y + 3.0, w.center.z + 4.8);
                    for (LivingEntity e : w.level.getEntitiesOfClass(LivingEntity.class, topBox, LivingEntity::isAlive)) {
                        if (e.getUUID().equals(w.ownerId)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 0, false, false));
                            e.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 1, false, false));
                        } else if (!(e instanceof ServerPlayer)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 28, 1, false, false));
                        }
                    }
                }
            }
        }
        if (!FALL_PROTECT.isEmpty()) {
            for (UUID uid : new ArrayList<>(FALL_PROTECT.keySet())) {
                int left = FALL_PROTECT.getOrDefault(uid, 0) - 1;
                if (left <= 0) FALL_PROTECT.remove(uid); else FALL_PROTECT.put(uid, left);
            }
        }
    }
}
