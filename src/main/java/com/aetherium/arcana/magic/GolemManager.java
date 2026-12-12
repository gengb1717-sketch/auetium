package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.GolemStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Серверный движок конструктов Тайной Школы Големостроения:
 * Управляет живыми автономными 3D-големами (Боец, Артиллерист, Страж, Камикадзе, Титан-Колосс),
 * разгоном («Ядро Разгона»), подрывом («Подрыв Конструктов») и Экзо-Бронёй Голема!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GolemManager {

    // Типы 3D-конструктов (синхронизируются в VfxPayload)
    public static final int KIND_BRAWLER = 0;
    public static final int KIND_TURRET = 1;
    public static final int KIND_BULWARK = 2;
    public static final int KIND_KAMIKAZE = 3;
    public static final int KIND_COLOSSUS = 4;

    private static final List<ActiveConstruct> CONSTRUCTS = new ArrayList<>();
    private static final List<ActiveConstruct> PENDING_CONSTRUCTS = new ArrayList<>();
    private static final Map<UUID, ExoEntry> EXO_ARMOR = new HashMap<>();
    private static int nextConstructId = 1;

    private static class ExoEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        ExoEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static class ActiveConstruct {
        public final int id;
        public final int kind;
        public final ServerLevel level;
        public final UUID ownerId;
        public Vec3 pos;
        public float yaw;
        public int ticksLeft;
        public int attackCd = 8;
        public int overdriveTicks = 0;
        public boolean suicideRush = false;

        ActiveConstruct(int id, int kind, ServerLevel level, UUID ownerId, Vec3 pos, float yaw, int duration) {
            this.id = id;
            this.kind = kind;
            this.level = level;
            this.ownerId = ownerId;
            this.pos = pos;
            this.yaw = yaw;
            this.ticksLeft = duration;
        }
    }

    public static int spawnConstruct(ServerLevel level, UUID ownerId, int kind, Vec3 pos, float yaw, int durationTicks) {
        // Ограничиваем число обычных бойцов/турелей/стражей, чтобы не заспамить арену
        if (kind == KIND_BRAWLER || kind == KIND_TURRET) {
            int cnt = 0;
            ActiveConstruct oldest = null;
            for (ActiveConstruct c : CONSTRUCTS) {
                if (c.ownerId.equals(ownerId) && c.kind == kind) {
                    cnt++;
                    if (oldest == null) oldest = c;
                }
            }
            if (cnt >= 2 && oldest != null) {
                oldest.ticksLeft = 1;
            }
        }
        int id = nextConstructId++;
        ActiveConstruct c = new ActiveConstruct(id, kind, level, ownerId, pos, yaw, durationTicks);
        PENDING_CONSTRUCTS.add(c);
        broadcastConstruct(c, false);
        return id;
    }

    public static int overdriveOwnerConstructs(UUID ownerId, int extraDuration, int boostTicks) {
        int count = 0;
        for (ActiveConstruct c : CONSTRUCTS) {
            if (c.ownerId.equals(ownerId) && c.ticksLeft > 2) {
                c.ticksLeft += extraDuration;
                c.overdriveTicks = Math.max(c.overdriveTicks, boostTicks);
                count++;
                PacketDistributor.sendToPlayersNear(c.level, null, c.pos.x, c.pos.y + 1.0, c.pos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, c.pos.x, c.pos.y + 1.0, c.pos.z, 0, 1, 0, 1.45f));
            }
        }
        return count;
    }

    public static int triggerDetonateAll(UUID ownerId) {
        int count = 0;
        for (ActiveConstruct c : CONSTRUCTS) {
            if (c.ownerId.equals(ownerId) && c.ticksLeft > 2) {
                c.suicideRush = true;
                c.ticksLeft = Math.min(c.ticksLeft, 24);
                count++;
            }
        }
        return count;
    }

    public static void applyExoArmor(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        ExoEntry cur = EXO_ARMOR.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else EXO_ARMOR.put(entity.getUUID(), new ExoEntry(level, entity, durationTicks));
        syncExo(level, entity);
    }

    private static void syncExo(ServerLevel level, LivingEntity entity) {
        ExoEntry e = EXO_ARMOR.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new GolemStatusSyncPayload(entity.getId(), e != null ? e.ticksLeft : 0));
    }

    private static void broadcastConstruct(ActiveConstruct c, boolean attacking) {
        // Кодируем kind + overdrive + attacking в dx, id в dy, yaw в dz, оставшееся время (или 0 для удаления) в scale
        int packedFlags = c.kind + (c.overdriveTicks > 0 ? 16 : 0) + (attacking ? 32 : 0);
        PacketDistributor.sendToPlayersNear(c.level, null, c.pos.x, c.pos.y, c.pos.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_GOLEM_CONSTRUCT_SYNC,
                        c.pos.x, c.pos.y, c.pos.z,
                        packedFlags, c.id, c.yaw, Math.max(0, c.ticksLeft)));
    }

    private static Vec3 snapSurface(ServerLevel level, Vec3 approx) {
        BlockHitResult hit = level.clip(new ClipContext(
                new Vec3(approx.x, approx.y + 3.5, approx.z),
                new Vec3(approx.x, approx.y - 5.5, approx.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() != HitResult.Type.MISS ? hit.getLocation() : approx;
    }

    private static void explodeConstruct(ActiveConstruct c, float baseDmg, double radius, float vfxScale) {
        ServerPlayer owner = c.level.getServer().getPlayerList().getPlayer(c.ownerId);
        float mult = (owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f)
                * (c.overdriveTicks > 0 ? 1.35f : 1.0f);

        c.level.playSound(null, c.pos.x, c.pos.y + 1.0, c.pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.72f);
        c.level.playSound(null, c.pos.x, c.pos.y + 1.0, c.pos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9f, 0.65f);
        PacketDistributor.sendToPlayersNear(c.level, null, c.pos.x, c.pos.y + 0.9, c.pos.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, c.pos.x, c.pos.y + 0.9, c.pos.z, 1, 1, 0, vfxScale));

        for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos, c.pos).inflate(radius, 4.5, radius),
                ent -> ent.isAlive() && !ent.getUUID().equals(c.ownerId))) {
            if (e.position().distanceTo(c.pos) <= radius + 0.4) {
                boolean wasAlive = e.isAlive();
                e.hurt(owner != null ? c.level.damageSources().indirectMagic(owner, owner) : c.level.damageSources().magic(), baseDmg * mult);
                Vec3 out = e.position().subtract(c.pos);
                Vec3 h = new Vec3(out.x, 0, out.z);
                h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                e.setDeltaMovement(h.x * 0.95, 0.55, h.z * 0.95);
                e.hurtMarked = true;
                if (owner != null) {
                    WizardProgressionManager.grantCombatXp(owner, "golem_detonate", e, wasAlive && !e.isAlive(), 4);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (EXO_ARMOR.containsKey(event.getEntity().getUUID())) {
            event.setAmount(event.getAmount() * 0.65f);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        ExoEntry rem = EXO_ARMOR.remove(event.getEntity().getUUID());
        if (rem != null) syncExo(rem.level, event.getEntity());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Тик Экзо-Брони Голема
        if (!EXO_ARMOR.isEmpty()) {
            Iterator<Map.Entry<UUID, ExoEntry>> eit = EXO_ARMOR.entrySet().iterator();
            while (eit.hasNext()) {
                ExoEntry e = eit.next().getValue();
                if (!e.entity.isAlive() || e.entity.isRemoved()) {
                    eit.remove();
                    continue;
                }
                e.ticksLeft--;
                if (e.ticksLeft <= 0) {
                    eit.remove();
                    syncExo(e.level, e.entity);
                } else if (e.ticksLeft % 20 == 0) {
                    syncExo(e.level, e.entity);
                }
            }
        }

        // 2. Тик всех активных 3D-Конструктов
        if (!PENDING_CONSTRUCTS.isEmpty()) {
            CONSTRUCTS.addAll(PENDING_CONSTRUCTS);
            PENDING_CONSTRUCTS.clear();
        }
        if (CONSTRUCTS.isEmpty()) return;

        List<ActiveConstruct> toExplode = null;
        Iterator<ActiveConstruct> it = CONSTRUCTS.iterator();
        while (it.hasNext()) {
            ActiveConstruct c = it.next();
            c.ticksLeft--;
            if (c.overdriveTicks > 0) c.overdriveTicks--;
            if (c.attackCd > 0) c.attackCd -= (c.overdriveTicks > 0 ? 2 : 1);

            if (c.ticksLeft <= 0) {
                c.ticksLeft = 0;
                broadcastConstruct(c, false);
                it.remove();
                if (c.suicideRush || c.kind == KIND_COLOSSUS || c.kind == KIND_KAMIKAZE) {
                    if (toExplode == null) toExplode = new ArrayList<>();
                    toExplode.add(c);
                }
                continue;
            }

            ServerPlayer owner = c.level.getServer().getPlayerList().getPlayer(c.ownerId);
            float mult = (owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f)
                    * (c.overdriveTicks > 0 ? 1.25f : 1.0f);

            double searchRad = switch (c.kind) {
                case KIND_TURRET -> 16.0;
                case KIND_COLOSSUS -> 18.0;
                case KIND_KAMIKAZE -> 18.0;
                case KIND_BULWARK -> 9.5;
                default -> 14.0;
            };

            LivingEntity prey = c.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos, c.pos).inflate(searchRad, 6.0, searchRad),
                            e -> e.isAlive() && !e.getUUID().equals(c.ownerId))
                    .stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(c.pos)))
                    .orElse(null);

            boolean didAttack = false;

            if (c.suicideRush || c.kind == KIND_KAMIKAZE) {
                // Стремительный бег к цели и подрыв!
                if (prey != null) {
                    Vec3 diff = prey.position().subtract(c.pos);
                    double dist = Math.hypot(diff.x, diff.z);
                    c.yaw = (float) Math.atan2(diff.z, diff.x);
                    if (dist <= 2.2) {
                        c.ticksLeft = 0;
                        broadcastConstruct(c, true);
                        it.remove();
                        if (toExplode == null) toExplode = new ArrayList<>();
                        toExplode.add(c);
                        continue;
                    }
                    double spd = c.overdriveTicks > 0 ? 0.56 : 0.42;
                    c.pos = snapSurface(c.level, c.pos.add((diff.x / dist) * spd, 0, (diff.z / dist) * spd));
                }
            } else if (c.kind == KIND_BRAWLER || c.kind == KIND_COLOSSUS) {
                boolean isCol = (c.kind == KIND_COLOSSUS);
                double moveSpd = (isCol ? 0.22 : 0.30) * (c.overdriveTicks > 0 ? 1.45 : 1.0);
                double reach = isCol ? 4.4 : 2.5;
                if (prey != null) {
                    Vec3 diff = prey.position().subtract(c.pos);
                    double dist = Math.hypot(diff.x, diff.z);
                    c.yaw = (float) Math.atan2(diff.z, diff.x);
                    if (dist > reach * 0.78) {
                        c.pos = snapSurface(c.level, c.pos.add((diff.x / dist) * moveSpd, 0, (diff.z / dist) * moveSpd));
                    }
                    if (dist <= reach && c.attackCd <= 0) {
                        didAttack = true;
                        c.attackCd = isCol ? 28 : 20;
                        if (isCol) {
                            // Сейсмический удар Колосса по площади 6 бл.!
                            c.level.playSound(null, c.pos.x, c.pos.y, c.pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.55f, 0.58f);
                            c.level.playSound(null, c.pos.x, c.pos.y, c.pos.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.4f, 0.55f);
                            PacketDistributor.sendToPlayersNear(c.level, null, c.pos.x, c.pos.y + 0.15, c.pos.z, 128.0,
                                    new VfxPayload(VfxPayload.TYPE_GOLEM_STOMP, c.pos.x, c.pos.y + 0.15, c.pos.z, 0, 1, 0, 5.8f));
                            for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos, c.pos).inflate(6.0, 4.0, 6.0),
                                    ent -> ent.isAlive() && !ent.getUUID().equals(c.ownerId))) {
                                if (e.position().distanceTo(c.pos) <= 6.2) {
                                    boolean wasAlive = e.isAlive();
                                    e.hurt(owner != null ? c.level.damageSources().indirectMagic(owner, owner) : c.level.damageSources().magic(), 13.5f * mult);
                                    e.setDeltaMovement(0, 0.72, 0);
                                    e.hurtMarked = true;
                                    if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_colossus", e, wasAlive && !e.isAlive(), 3);
                                }
                            }
                        } else {
                            // Апперкот Заводного Голема-Бойца (подбрасывает как Железный Голем!)
                            c.level.playSound(null, c.pos.x, c.pos.y + 1.0, c.pos.z, SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.15f, 0.92f);
                            boolean wasAlive = prey.isAlive();
                            prey.hurt(owner != null ? c.level.damageSources().indirectMagic(owner, owner) : c.level.damageSources().magic(), 7.4f * mult);
                            prey.setDeltaMovement(Math.cos(c.yaw) * 0.45, 0.58, Math.sin(c.yaw) * 0.45);
                            prey.hurtMarked = true;
                            if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_brawler", prey, wasAlive && !prey.isAlive(), 2);
                        }
                    }
                } else if (owner != null && owner.isAlive() && owner.position().distanceTo(c.pos) > 5.0) {
                    // Если врагов нет — голем верно следует за хозяином!
                    Vec3 toOwner = owner.position().subtract(c.pos);
                    double dist = Math.hypot(toOwner.x, toOwner.z);
                    if (dist > 3.5 && dist < 28.0) {
                        c.yaw = (float) Math.atan2(toOwner.z, toOwner.x);
                        c.pos = snapSurface(c.level, c.pos.add((toOwner.x / dist) * moveSpd, 0, (toOwner.z / dist) * moveSpd));
                    }
                }
            } else if (c.kind == KIND_TURRET) {
                if (prey != null) {
                    Vec3 diff = prey.position().subtract(c.pos);
                    c.yaw = (float) Math.atan2(diff.z, diff.x);
                    if (c.attackCd <= 0) {
                        didAttack = true;
                        c.attackCd = 16;
                        Vec3 muzzle = c.pos.add(Math.cos(c.yaw) * 0.8, 1.65, Math.sin(c.yaw) * 0.8);
                        Vec3 targetPt = prey.position().add(0, prey.getBbHeight() * 0.55, 0);
                        c.level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.85f, 1.45f);
                        PacketDistributor.sendToPlayersNear(c.level, null, muzzle.x, muzzle.y, muzzle.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_GOLEM_BOLT, muzzle.x, muzzle.y, muzzle.z,
                                        targetPt.x, targetPt.y, targetPt.z, 1.0f));
                        boolean wasAlive = prey.isAlive();
                        prey.hurt(owner != null ? c.level.damageSources().indirectMagic(owner, owner) : c.level.damageSources().magic(), 5.8f * mult);
                        Vec3 kb = targetPt.subtract(muzzle).normalize();
                        prey.setDeltaMovement(kb.x * 0.45, 0.18, kb.z * 0.45);
                        prey.hurtMarked = true;
                        if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_turret", prey, wasAlive && !prey.isAlive(), 1);
                    }
                }
            } else if (c.kind == KIND_BULWARK) {
                // Голем-Страж даёт магу Сопротивление II, переагривает мобов и бьёт отталкивающим импульсом!
                if (owner != null && owner.isAlive() && owner.position().distanceTo(c.pos) <= 7.5 && c.ticksLeft % 20 == 0) {
                    owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 35, 1, false, false));
                }
                if (c.ticksLeft % 10 == 0) {
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos, c.pos).inflate(9.0, 4.5, 9.0),
                            ent -> ent.isAlive() && !ent.getUUID().equals(c.ownerId))) {
                        if (e instanceof Mob mob) {
                            mob.setTarget(null);
                            mob.getNavigation().moveTo(c.pos.x, c.pos.y, c.pos.z, 1.1);
                        }
                    }
                }
                if (prey != null && prey.position().distanceTo(c.pos) <= 4.0 && c.attackCd <= 0) {
                    didAttack = true;
                    c.attackCd = 28;
                    c.level.playSound(null, c.pos.x, c.pos.y + 1.0, c.pos.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.25f, 0.65f);
                    PacketDistributor.sendToPlayersNear(c.level, null, c.pos.x, c.pos.y + 0.2, c.pos.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_GOLEM_STOMP, c.pos.x, c.pos.y + 0.2, c.pos.z, 0, 1, 0, 4.2f));
                    for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(c.pos, c.pos).inflate(4.2, 3.0, 4.2),
                            ent -> ent.isAlive() && !ent.getUUID().equals(c.ownerId))) {
                        e.hurt(owner != null ? c.level.damageSources().indirectMagic(owner, owner) : c.level.damageSources().magic(), 5.0f * mult);
                        Vec3 out = e.position().subtract(c.pos);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.1, 0.42, h.z * 1.1);
                        e.hurtMarked = true;
                    }
                }
            }

            if (didAttack || c.ticksLeft % 3 == 0) {
                broadcastConstruct(c, didAttack);
            }
        }

        if (toExplode != null) {
            for (ActiveConstruct c : toExplode) {
                boolean isCol = (c.kind == KIND_COLOSSUS);
                boolean isKami = (c.kind == KIND_KAMIKAZE);
                explodeConstruct(c, isCol ? 22.0f : (isKami ? 10.5f : 14.5f),
                        isCol ? 7.2 : (isKami ? 4.2 : 5.2),
                        isCol ? 4.4f : (isKami ? 2.2f : 3.0f));
            }
        }
    }
}
