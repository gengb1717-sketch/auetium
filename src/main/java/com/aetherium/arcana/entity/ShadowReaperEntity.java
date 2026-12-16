package com.aetherium.arcana.entity;

import com.aetherium.arcana.magic.DeathManager;
import com.aetherium.arcana.magic.WizardProgressionManager;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Настоящая 3D-сущность «Теневой Жнец» (Владыка Теней — ульта Школы Смерти v0.26.0):
 * - Парящий в 3.1-м чёрно-пепельной мантии 3D-босс с прорисованной текстурой и светящейся Косой
 * - Охотится за помеченными целями мага, совершает Теневой Рывок за спину врага (blink)
 * - Наносит широкие размахи Косой по площади (с чёрно-пепельными слэшами!) и
 *   АВТОМАТИЧЕСКИ воскрешает каждого убитого им врага в Теневого Солдата!
 */
public class ShadowReaperEntity extends PathfinderMob {

    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK =
            SynchedEntityData.defineId(ShadowReaperEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FRENZY =
            SynchedEntityData.defineId(ShadowReaperEntity.class, EntityDataSerializers.BOOLEAN);

    private UUID ownerId;
    private int lifeTicks = 440; // 22 секунды
    private int slashCooldown = 14;
    private int blinkCooldown = 40;
    private int frenzyTicks = 0;

    public ShadowReaperEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.90)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_FRENZY, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
    }

    public void initReaper(UUID ownerId, int durationTicks) {
        this.ownerId = ownerId;
        this.lifeTicks = durationTicks;
        this.setHealth(this.getMaxHealth());
    }

    public UUID getOwnerId() {
        return this.ownerId;
    }

    public int getAttackTick() {
        return this.entityData.get(DATA_ATTACK_TICK);
    }

    public boolean isFrenzied() {
        return this.entityData.get(DATA_FRENZY);
    }

    public void activateFrenzy(int extraLifeTicks, int durationTicks) {
        this.lifeTicks = Math.min(720, this.lifeTicks + extraLifeTicks);
        this.frenzyTicks = Math.max(this.frenzyTicks, durationTicks);
        this.entityData.set(DATA_FRENZY, true);
        this.setHealth(this.getMaxHealth());
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (ownerId != null && entity.getUUID().equals(ownerId)) return true;
        if (ownerId != null && entity instanceof LivingEntity le && DeathManager.isFriendlyTarget(le, ownerId)) return true;
        return super.isAlliedTo(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && ownerId != null) {
            if (source.getEntity().getUUID().equals(ownerId)) return false;
            if (source.getEntity() instanceof LivingEntity le && DeathManager.isFriendlyTarget(le, ownerId)) return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();

        if (this.isOnFire()) this.clearFire();

        int atk = this.entityData.get(DATA_ATTACK_TICK);
        if (atk > 0) this.entityData.set(DATA_ATTACK_TICK, atk - 1);
        if (slashCooldown > 0) slashCooldown--;
        if (blinkCooldown > 0) blinkCooldown--;

        if (frenzyTicks > 0) {
            frenzyTicks--;
            if (frenzyTicks == 0) this.entityData.set(DATA_FRENZY, false);
        }

        lifeTicks--;
        if (lifeTicks <= 0) {
            Vec3 p = this.position().add(0, 1.4, 0);
            sl.playSound(null, p.x, p.y, p.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 0.62f);
            PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_DEATH_BURST, p.x, p.y, p.z, 0, 1, 0, 1.8f));
            this.discard();
            return;
        }

        // Поиск врага (приоритет: цель с Меткой Смерти от «Жнеца Душ» -> ближайший враг в 24 бл.!)
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;
        LivingEntity target = findBestTarget(sl);

        if (target != null) {
            this.setTarget(target);
            this.getLookControl().setLookAt(target, 35.0f, 35.0f);
            double dist = this.distanceTo(target);

            // 1. ТЕНЕВОЙ ШАГ: если враг далеко (6.5..22 бл.), Жнец мгновенно прыгает за его спину!
            if (dist > 6.5 && dist < 22.0 && blinkCooldown <= 0) {
                blinkCooldown = isFrenzied() ? 36 : 62;
                Vec3 from = this.position().add(0, 1.3, 0);
                Vec3 toEnemy = target.position().subtract(this.position());
                Vec3 flat = new Vec3(toEnemy.x, 0, toEnemy.z);
                flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
                Vec3 dest = target.position().add(flat.scale(2.1));

                this.teleportTo(dest.x, target.getY() + 0.1, dest.z);
                sl.playSound(null, dest.x, dest.y + 1.2, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95f, 0.65f);
                PacketDistributor.sendToPlayersNear(sl, null, from.x, from.y, from.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_SHADOW_EXCHANGE_LINE, from.x, from.y, from.z,
                                dest.x, target.getY() + 1.2, dest.z, 1.15f));
                slashCooldown = Math.min(slashCooldown, 4);
            } else if (dist > 3.2) {
                this.getNavigation().moveTo(target, isFrenzied() ? 1.45 : 1.22);
            } else {
                this.getNavigation().stop();
            }

            // 2. ШИРОКИЙ РАЗМАХ КОСОЙ (AoE слэш чёрного пламени по 4.8 бл. + воскрешение убитых!)
            if (dist <= 4.4 && slashCooldown <= 0) {
                performReapingCleave(sl, owner, target);
            }
        } else if (owner != null && owner.serverLevel() == sl) {
            this.setTarget(null);
            double ownerDist = this.distanceTo(owner);
            if (ownerDist > 26.0) {
                this.teleportTo(owner.getX() + 1.8, owner.getY() + 0.2, owner.getZ() + 1.8);
            } else if (ownerDist > 4.8) {
                this.getNavigation().moveTo(owner, 1.15);
            }
        }
    }

    private LivingEntity findBestTarget(ServerLevel sl) {
        if (ownerId == null) return null;
        return sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(24.0, 9.0, 24.0),
                        e -> e.isAlive() && e != this && !DeathManager.isFriendlyTarget(e, ownerId))
                .stream()
                .sorted(Comparator.comparingInt((LivingEntity e) -> DeathManager.isMarkedByOwner(e, ownerId) ? 0 : 1)
                        .thenComparingDouble(this::distanceToSqr))
                .findFirst()
                .orElse(null);
    }

    private void performReapingCleave(ServerLevel sl, ServerPlayer owner, LivingEntity primary) {
        this.entityData.set(DATA_ATTACK_TICK, 12);
        this.slashCooldown = isFrenzied() ? 15 : 22;

        Vec3 origin = this.position().add(0, 1.45, 0);
        Vec3 toTgt = primary.position().subtract(this.position());
        Vec3 flat = new Vec3(toTgt.x, 0, toTgt.z);
        flat = flat.lengthSqr() < 1e-4 ? this.getLookAngle() : flat.normalize();
        float yaw = (float) Math.atan2(-flat.x, flat.z);
        this.setYRot(yaw * (180f / (float) Math.PI));
        this.yBodyRot = this.getYRot();

        sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.45f, 0.58f);
        sl.playSound(null, origin.x, origin.y, origin.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.75f, 0.85f);
        PacketDistributor.sendToPlayersNear(sl, null, origin.x, origin.y, origin.z, 128.0,
                new VfxPayload(VfxPayload.TYPE_DEATH_CRESCENT, origin.x, origin.y, origin.z,
                        flat.x * 1.1, 0.0, flat.z * 1.1, 1.55f));

        float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;
        float baseDmg = (isFrenzied() ? 17.5f : 12.5f) * mult;

        List<LivingEntity> victims = sl.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, origin).inflate(4.8, 3.2, 4.8),
                e -> e.isAlive() && e != this && !DeathManager.isFriendlyTarget(e, ownerId)
                        && e.position().distanceTo(this.position()) <= 4.9);

        for (LivingEntity e : victims) {
            boolean wasAlive = e.isAlive();
            float dmg = DeathManager.isMarkedByOwner(e, ownerId) ? baseDmg * 1.35f : baseDmg;
            e.hurt(sl.damageSources().magic(), dmg);
            DeathManager.applySoulMark(sl, ownerId, e, 120);
            if (owner != null) {
                WizardProgressionManager.grantCombatXp(owner, "necropolis_overlord", e, wasAlive && !e.isAlive(), 2);
            }
            // Любой враг, убитый Теневым Жнецом, автоматически восстаёт Теневым Солдатом!
            if (wasAlive && !e.isAlive() && !(e instanceof ServerPlayer)) {
                DeathManager.queueShadowRise(sl, ownerId, DeathManager.ROLE_WITHER_KNIGHT, e.position(), 360, false);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("OwnerId", ownerId);
        tag.putInt("LifeTicks", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerId")) ownerId = tag.getUUID("OwnerId");
        if (tag.contains("LifeTicks")) lifeTicks = tag.getInt("LifeTicks");
    }
}
