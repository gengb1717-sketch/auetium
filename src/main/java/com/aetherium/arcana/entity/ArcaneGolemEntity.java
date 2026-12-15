package com.aetherium.arcana.entity;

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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/**
 * Настоящий 3D-моб Арканный Голем (5 уникальных боевых моделей и стилей поведения):
 * 0 = Заводной Голем-Боец (ближний бой, мощный апперкот как у Железного Голема)
 * 1 = Голем-Артиллерист (тяжёлый конструкт с двуствольной наплечной пушкой)
 * 2 = Голем-Страж (паладин с огромным 3D-щитом и молотом, переагривает мобов и защищает хозяина)
 * 3 = Мини-Голем-Камикадзе (быстрый заводной мини-голем с крутящимся ключом на спине)
 * 4 = Титан-Колосс (4.2-метровый древний гигант с сейсмическими ударами и финальным взрывом реактора!)
 */
public class ArcaneGolemEntity extends PathfinderMob {

    public static final int VARIANT_BRAWLER = 0;
    public static final int VARIANT_ARTILLERY = 1;
    public static final int VARIANT_BULWARK = 2;
    public static final int VARIANT_KAMIKAZE = 3;
    public static final int VARIANT_COLOSSUS = 4;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(ArcaneGolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK =
            SynchedEntityData.defineId(ArcaneGolemEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_OVERDRIVE =
            SynchedEntityData.defineId(ArcaneGolemEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID ownerId;
    private int lifeTicks = 360;
    private int actionCooldown = 8;
    private int overdriveTicks = 0;
    private boolean suicideRush = false;

    public ArcaneGolemEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, VARIANT_BRAWLER);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_OVERDRIVE, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public void configure(UUID ownerId, int variant, int durationTicks) {
        this.ownerId = ownerId;
        this.lifeTicks = durationTicks;
        this.entityData.set(DATA_VARIANT, variant);
        applyVariantStats(variant);
        this.refreshDimensions();
    }

    private void applyVariantStats(int variant) {
        double maxHp = switch (variant) {
            case VARIANT_COLOSSUS -> 240.0;
            case VARIANT_BULWARK -> 140.0;
            case VARIANT_ARTILLERY -> 65.0;
            case VARIANT_KAMIKAZE -> 30.0;
            default -> 85.0;
        };
        double speed = switch (variant) {
            case VARIANT_KAMIKAZE -> 0.44;
            case VARIANT_COLOSSUS -> 0.25;
            case VARIANT_ARTILLERY -> 0.16;
            case VARIANT_BULWARK -> 0.27;
            default -> 0.33;
        };
        var hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(maxHp);
        var spdAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (spdAttr != null) spdAttr.setBaseValue(speed);
        this.setHealth((float) maxHp);
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public int getAttackTick() {
        return this.entityData.get(DATA_ATTACK_TICK);
    }

    public boolean isOverdriven() {
        return this.entityData.get(DATA_OVERDRIVE);
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    public float getVisualScale() {
        return switch (getVariant()) {
            case VARIANT_COLOSSUS -> 1.72f;
            case VARIANT_BULWARK -> 1.12f;
            case VARIANT_ARTILLERY -> 0.96f;
            case VARIANT_KAMIKAZE -> 0.56f;
            default -> 1.00f;
        };
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(getVisualScale());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_VARIANT.equals(key)) {
            this.refreshDimensions();
        }
    }

    public void activateOverdrive(int extraLife, int boostTicks) {
        this.lifeTicks += extraLife;
        this.overdriveTicks = Math.max(this.overdriveTicks, boostTicks);
        this.entityData.set(DATA_OVERDRIVE, true);
        this.setHealth(this.getMaxHealth());
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, boostTicks, 1, false, false));
        if (this.level() instanceof ServerLevel sl) {
            PacketDistributor.sendToPlayersNear(sl, null, getX(), getY() + 1.0, getZ(), 96.0,
                    new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, getX(), getY() + 1.0, getZ(), 0, 1, 0, 1.55f));
        }
    }

    public void triggerSuicideRush() {
        this.suicideRush = true;
        this.lifeTicks = Math.min(this.lifeTicks, 36);
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 2, false, false));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity att = source.getEntity();
        if (att != null && ownerId != null && att.getUUID().equals(ownerId)) {
            return false; // Хозяин не ранит своих големов!
        }
        if (att instanceof ArcaneGolemEntity other && ownerId != null && ownerId.equals(other.ownerId)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    private boolean isValidPrey(LivingEntity e) {
        if (!e.isAlive() || e == this) return false;
        if (ownerId != null && e.getUUID().equals(ownerId)) return false;
        if (e instanceof ArcaneGolemEntity other && ownerId != null && ownerId.equals(other.ownerId)) return false;
        if (e instanceof Player) return false;
        return (e instanceof Enemy) || (e instanceof Mob m && m.getTarget() != null && ownerId != null && m.getTarget().getUUID().equals(ownerId))
                || e == this.getLastHurtByMob();
    }

    @Override
    public void aiStep() {
        super.aiStep();

        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            int atk = this.entityData.get(DATA_ATTACK_TICK);
            if (atk > 0) this.entityData.set(DATA_ATTACK_TICK, atk - 1);

            if (overdriveTicks > 0) {
                overdriveTicks--;
                if (overdriveTicks == 0) this.entityData.set(DATA_OVERDRIVE, false);
            }

            if (actionCooldown > 0) {
                actionCooldown -= (overdriveTicks > 0 ? 2 : 1);
            }

            lifeTicks--;
            if (lifeTicks <= 0) {
                if (suicideRush || getVariant() == VARIANT_COLOSSUS || getVariant() == VARIANT_KAMIKAZE) {
                    detonateSelf(sl);
                } else {
                    sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.8f, 0.8f);
                    PacketDistributor.sendToPlayersNear(sl, null, getX(), getY() + 0.8, getZ(), 96.0,
                            new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, getX(), getY() + 0.8, getZ(), 0, 1, 0, 1.3f));
                }
                this.discard();
                return;
            }

            runGolemCombat(sl);
        }
    }

    private void runGolemCombat(ServerLevel sl) {
        int v = getVariant();
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;
        float mult = (owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f)
                * (overdriveTicks > 0 ? 1.50f : 1.0f);

        double searchRad = (v == VARIANT_ARTILLERY || v == VARIANT_KAMIKAZE || v == VARIANT_COLOSSUS) ? 20.0 : 16.0;
        LivingEntity prey = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(searchRad, 6.0, searchRad), this::isValidPrey)
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);

        if (prey != null) {
            this.getLookControl().setLookAt(prey, 35.0f, 35.0f);
        }

        // 1. КАМИКАДЗЕ / КОМАНДА ПОДРЫВА
        if (suicideRush || v == VARIANT_KAMIKAZE) {
            if (prey != null) {
                this.getNavigation().moveTo(prey, 1.35);
                if (this.distanceTo(prey) <= (v == VARIANT_COLOSSUS ? 4.2 : 2.35)) {
                    detonateSelf(sl);
                    this.discard();
                }
            }
            return;
        }

        // 2. ГОЛЕМ-АРТИЛЛЕРИСТ (стреляет взрывными болтами из наплечных пушек!)
        if (v == VARIANT_ARTILLERY) {
            this.getNavigation().stop();
            if (prey != null) {
                double dx = prey.getX() - this.getX();
                double dz = prey.getZ() - this.getZ();
                float targetYaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
                this.setYRot(targetYaw);
                this.yBodyRot = targetYaw;
                this.yHeadRot = targetYaw;

                if (actionCooldown <= 0) {
                    actionCooldown = 16;
                    this.entityData.set(DATA_ATTACK_TICK, 8);
                    Vec3 muzzle = this.position().add(0, 2.05 * getVisualScale(), 0);
                    Vec3 targetPt = prey.position().add(0, prey.getBbHeight() * 0.55, 0);

                    sl.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.35f);
                    PacketDistributor.sendToPlayersNear(sl, null, muzzle.x, muzzle.y, muzzle.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_GOLEM_BOLT, muzzle.x, muzzle.y, muzzle.z,
                                    targetPt.x, targetPt.y, targetPt.z, 1.15f));

                    boolean wasAlive = prey.isAlive();
                    prey.hurt(owner != null ? sl.damageSources().indirectMagic(owner, owner) : sl.damageSources().mobAttack(this), 6.5f * mult);
                    Vec3 kb = targetPt.subtract(muzzle).normalize();
                    prey.setDeltaMovement(kb.x * 0.45, 0.20, kb.z * 0.45);
                    prey.hurtMarked = true;
                    if (owner != null) {
                        WizardProgressionManager.grantCombatXp(owner, "golem_turret", prey, wasAlive && !prey.isAlive(), 1);
                    }
                }
            }
            return;
        }

        // 3. ГОЛЕМ-СТРАЖ (таунтит врагов, баффает хозяина, бьёт щитом и молотом!)
        if (v == VARIANT_BULWARK) {
            if (owner != null && owner.isAlive() && this.distanceTo(owner) <= 8.5 && this.tickCount % 20 == 0) {
                owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 38, 1, false, false));
            }
            if (this.tickCount % 12 == 0) {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(10.0, 4.5, 10.0), this::isValidPrey)) {
                    if (e instanceof Mob mob) {
                        mob.setTarget(this);
                    }
                }
            }
        }

        // 4. БОЕЦ / СТРАЖ / ТИТАН-КОЛОСС — движение к врагу (или за хозяином) + мощные удары!
        if (prey != null) {
            double reach = (v == VARIANT_COLOSSUS) ? 4.8 : (v == VARIANT_BULWARK ? 3.2 : 2.8);
            double dist = this.distanceTo(prey);
            if (dist > reach * 0.78) {
                this.getNavigation().moveTo(prey, 1.15);
            } else {
                this.getNavigation().stop();
            }

            if (dist <= reach && actionCooldown <= 0) {
                if (v == VARIANT_COLOSSUS) {
                    actionCooldown = 28;
                    this.entityData.set(DATA_ATTACK_TICK, 12);
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6f, 0.56f);
                    sl.playSound(null, getX(), getY(), getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.5f, 0.55f);
                    PacketDistributor.sendToPlayersNear(sl, null, getX(), getY() + 0.15, getZ(), 140.0,
                            new VfxPayload(VfxPayload.TYPE_GOLEM_STOMP, getX(), getY() + 0.15, getZ(), 0, 1, 0, 6.4f));

                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.4, 4.0, 6.4), this::isValidPrey)) {
                        if (e.distanceTo(this) <= 6.8) {
                            boolean wasAlive = e.isAlive();
                            e.hurt(owner != null ? sl.damageSources().indirectMagic(owner, owner) : sl.damageSources().mobAttack(this), 15.0f * mult);
                            e.setDeltaMovement(0, 0.76, 0);
                            e.hurtMarked = true;
                            if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_colossus", e, wasAlive && !e.isAlive(), 3);
                        }
                    }
                } else if (v == VARIANT_BULWARK) {
                    actionCooldown = 24;
                    this.entityData.set(DATA_ATTACK_TICK, 10);
                    sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.3f, 0.68f);
                    PacketDistributor.sendToPlayersNear(sl, null, getX(), getY() + 0.15, getZ(), 96.0,
                            new VfxPayload(VfxPayload.TYPE_GOLEM_STOMP, getX(), getY() + 0.15, getZ(), 0, 1, 0, 4.2f));
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.2, 3.0, 4.2), this::isValidPrey)) {
                        boolean wasAlive = e.isAlive();
                        e.hurt(owner != null ? sl.damageSources().indirectMagic(owner, owner) : sl.damageSources().mobAttack(this), 6.5f * mult);
                        Vec3 out = e.position().subtract(this.position());
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.15, 0.44, h.z * 1.15);
                        e.hurtMarked = true;
                        if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_bulwark", e, wasAlive && !e.isAlive(), 2);
                    }
                } else {
                    // Заводной Голем-Боец: мощный апперкот как у Железного Голема!
                    actionCooldown = 18;
                    this.entityData.set(DATA_ATTACK_TICK, 10);
                    sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.2f, 0.92f);
                    boolean wasAlive = prey.isAlive();
                    prey.hurt(owner != null ? sl.damageSources().indirectMagic(owner, owner) : sl.damageSources().mobAttack(this), 8.8f * mult);
                    Vec3 out = prey.position().subtract(this.position());
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(0, 0, 0) : h.normalize();
                    prey.setDeltaMovement(h.x * 0.48, 0.62, h.z * 0.48);
                    prey.hurtMarked = true;
                    if (owner != null) WizardProgressionManager.grantCombatXp(owner, "golem_brawler", prey, wasAlive && !prey.isAlive(), 2);
                }
            }
        } else if (owner != null && owner.isAlive() && this.distanceTo(owner) > 4.5 && this.distanceTo(owner) < 28.0) {
            this.getNavigation().moveTo(owner, 1.1);
        }
    }

    private void detonateSelf(ServerLevel sl) {
        int v = getVariant();
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;
        float mult = (owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f)
                * (overdriveTicks > 0 ? 1.35f : 1.0f);

        boolean isCol = (v == VARIANT_COLOSSUS);
        boolean isKami = (v == VARIANT_KAMIKAZE);
        double rad = isCol ? 7.8 : (isKami ? 4.4 : 5.5);
        float dmg = isCol ? 24.0f : (isKami ? 11.5f : 15.5f);
        float vfxScale = isCol ? 4.8f : (isKami ? 2.2f : 3.1f);

        sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6f, isCol ? 0.58f : 0.82f);
        sl.playSound(null, getX(), getY() + 1.0, getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.0f, 0.65f);
        PacketDistributor.sendToPlayersNear(sl, null, getX(), getY() + 0.9, getZ(), 140.0,
                new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, getX(), getY() + 0.9, getZ(), 1, 1, 0, vfxScale));

        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(this.position(), this.position()).inflate(rad, 4.5, rad), this::isValidPrey)) {
            if (e.distanceTo(this) <= rad + 0.5) {
                boolean wasAlive = e.isAlive();
                e.hurt(owner != null ? sl.damageSources().indirectMagic(owner, owner) : sl.damageSources().magic(), dmg * mult);
                Vec3 out = e.position().subtract(this.position());
                Vec3 h = new Vec3(out.x, 0, out.z);
                h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                e.setDeltaMovement(h.x * 1.05, 0.58, h.z * 1.05);
                e.hurtMarked = true;
                if (owner != null) {
                    WizardProgressionManager.grantCombatXp(owner, isCol ? "golem_colossus" : "golem_detonate", e, wasAlive && !e.isAlive(), 4);
                }
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putInt("LifeTicks", lifeTicks);
        tag.putInt("OverdriveTicks", overdriveTicks);
        tag.putBoolean("SuicideRush", suicideRush);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int v = tag.getInt("Variant");
        this.entityData.set(DATA_VARIANT, v);
        this.lifeTicks = tag.contains("LifeTicks") ? tag.getInt("LifeTicks") : 100;
        this.overdriveTicks = tag.getInt("OverdriveTicks");
        this.entityData.set(DATA_OVERDRIVE, overdriveTicks > 0);
        this.suicideRush = tag.getBoolean("SuicideRush");
        if (tag.hasUUID("Owner")) this.ownerId = tag.getUUID("Owner");
        this.refreshDimensions();
    }
}
