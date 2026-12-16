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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Настоящая 3D-сущность Армии Некроманта (v0.27.0 — 3 уникальных 3D-класса с прорисованными текстурами):
 * - 0 (Костяной Воин): рогатый тёмный шлем, рваный плащ, двуручный обсидиановый меч — быстрый боец ближнего боя.
 * - 1 (Пепельный Стрелок): глубокий капюшон, посох с пепельным кристаллом — бьёт с 18 бл. острыми костяными стрелами!
 * - 2 (Костяной Крушитель): 2.4-м бронированный гигант с щитом-черепом и секирой — переагривает врагов в 10 бл. и бьёт по площади!
 */
public class UndeadServantEntity extends PathfinderMob {

    public static final int VARIANT_KNIGHT = 0;
    public static final int VARIANT_ARCHER = 1;
    public static final int VARIANT_JUGGERNAUT = 2;

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(UndeadServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICK =
            SynchedEntityData.defineId(UndeadServantEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_RISE_TICK =
            SynchedEntityData.defineId(UndeadServantEntity.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private int lifeTicks = 600;
    private int attackCooldown = 10;
    private int tauntCooldown = 0;
    private int swingCounter = 0;

    public UndeadServantEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 38.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 9.5)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55)
                .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, VARIANT_KNIGHT);
        builder.define(DATA_ATTACK_TICK, 0);
        builder.define(DATA_RISE_TICK, 12);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
    }

    public void initServant(UUID ownerId, int variant, int durationTicks) {
        this.ownerId = ownerId;
        this.lifeTicks = durationTicks;
        this.entityData.set(DATA_VARIANT, variant);
        this.entityData.set(DATA_RISE_TICK, 12);
        applyVariantStats(variant);
        this.refreshDimensions();
    }

    private void applyVariantStats(int variant) {
        var hpAttr = this.getAttribute(Attributes.MAX_HEALTH);
        var spdAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        var armorAttr = this.getAttribute(Attributes.ARMOR);
        var kbAttr = this.getAttribute(Attributes.KNOCKBACK_RESISTANCE);

        if (variant == VARIANT_JUGGERNAUT) {
            if (hpAttr != null) hpAttr.setBaseValue(95.0);
            if (spdAttr != null) spdAttr.setBaseValue(0.28);
            if (armorAttr != null) armorAttr.setBaseValue(12.0);
            if (kbAttr != null) kbAttr.setBaseValue(0.95);
            this.setHealth(95.0f);
        } else if (variant == VARIANT_ARCHER) {
            if (hpAttr != null) hpAttr.setBaseValue(28.0);
            if (spdAttr != null) spdAttr.setBaseValue(0.32);
            if (armorAttr != null) armorAttr.setBaseValue(4.0);
            if (kbAttr != null) kbAttr.setBaseValue(0.35);
            this.setHealth(28.0f);
        } else {
            if (hpAttr != null) hpAttr.setBaseValue(40.0);
            if (spdAttr != null) spdAttr.setBaseValue(0.35);
            if (armorAttr != null) armorAttr.setBaseValue(6.0);
            if (kbAttr != null) kbAttr.setBaseValue(0.55);
            this.setHealth(40.0f);
        }
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT);
    }

    public int getAttackTick() {
        return this.entityData.get(DATA_ATTACK_TICK);
    }

    public int getRiseTick() {
        return this.entityData.get(DATA_RISE_TICK);
    }

    public float getVisualScale() {
        return switch (getVariant()) {
            case VARIANT_JUGGERNAUT -> 1.32f;
            case VARIANT_ARCHER -> 0.96f;
            default -> 1.04f;
        };
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return switch (getVariant()) {
            case VARIANT_JUGGERNAUT -> EntityDimensions.scalable(1.15f, 2.45f);
            default -> EntityDimensions.scalable(0.72f, 2.02f);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_VARIANT.equals(key)) {
            this.refreshDimensions();
        }
    }

    public UUID getOwnerId() {
        return this.ownerId;
    }

    public int getLifeTicks() {
        return this.lifeTicks;
    }

    @Override
    public boolean fireImmune() {
        return true;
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
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();

        if (this.isOnFire()) this.clearFire();

        int rise = this.entityData.get(DATA_RISE_TICK);
        if (rise > 0) {
            this.entityData.set(DATA_RISE_TICK, rise - 1);
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }

        int atk = this.entityData.get(DATA_ATTACK_TICK);
        if (atk > 0) this.entityData.set(DATA_ATTACK_TICK, atk - 1);
        if (attackCooldown > 0) attackCooldown--;
        if (tauntCooldown > 0) tauntCooldown--;

        lifeTicks--;
        if (lifeTicks <= 0) {
            Vec3 p = this.position().add(0, 1.0, 0);
            PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, p.x, p.y, p.z, 0, 1, 0, 0.85f));
            this.discard();
            return;
        }

        int variant = getVariant();
        boolean reaperAura = ownerId != null && DeathManager.hasActiveReaper(ownerId);
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;

        // Крушитель регулярно переагривает враждебных мобов в 10 бл. на себя!
        if (variant == VARIANT_JUGGERNAUT && tauntCooldown <= 0) {
            tauntCooldown = 24;
            for (Mob enemy : sl.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(10.0, 4.0, 10.0),
                    m -> m.isAlive() && m != this && !DeathManager.isFriendlyTarget(m, ownerId))) {
                enemy.setTarget(this);
            }
        }

        LivingEntity target = findTarget(sl);
        if (target != null) {
            this.setTarget(target);
            this.getLookControl().setLookAt(target, 35.0f, 35.0f);
            double dist = this.distanceTo(target);

            if (variant == VARIANT_ARCHER) {
                // Пепельный Маг-Стрелок держит дистанцию 6..18 бл. и стреляет острыми костяными стрелами!
                if (dist > 15.5) {
                    this.getNavigation().moveTo(target, reaperAura ? 1.35 : 1.15);
                } else {
                    this.getNavigation().stop();
                }
                if (dist <= 19.0 && attackCooldown <= 0 && this.hasLineOfSight(target)) {
                    fireBoneBolt(sl, owner, target, reaperAura);
                }
            } else {
                // Костяной Воин и Крушитель стремительно сближаются и рубят!
                double reach = (variant == VARIANT_JUGGERNAUT) ? 3.3 : 2.75;
                if (dist > reach - 0.35) {
                    this.getNavigation().moveTo(target, reaperAura ? 1.45 : 1.22);
                } else {
                    this.getNavigation().stop();
                }
                if (dist <= reach && attackCooldown <= 0) {
                    performMeleeStrike(sl, owner, target, variant, reaperAura);
                }
            }
        } else if (owner != null && owner.serverLevel() == sl) {
            this.setTarget(null);
            double dOwner = this.distanceTo(owner);
            if (dOwner > 26.0) {
                double a = sl.random.nextDouble() * Math.PI * 2.0;
                this.teleportTo(owner.getX() + Math.cos(a) * 2.4, owner.getY() + 0.15, owner.getZ() + Math.sin(a) * 2.4);
            } else if (dOwner > 4.6) {
                this.getNavigation().moveTo(owner, 1.18);
            }
        }
    }

    private LivingEntity findTarget(ServerLevel sl) {
        if (ownerId == null) return null;
        return sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(22.0, 8.0, 22.0),
                        e -> e.isAlive() && e != this && !DeathManager.isFriendlyTarget(e, ownerId))
                .stream()
                .sorted(Comparator.comparingInt((LivingEntity e) -> DeathManager.isCursed(e) ? 0 : (DeathManager.isDecayed(e) ? 1 : 2))
                        .thenComparingDouble(this::distanceToSqr))
                .findFirst()
                .orElse(null);
    }

    private void fireBoneBolt(ServerLevel sl, ServerPlayer owner, LivingEntity target, boolean reaperAura) {
        this.entityData.set(DATA_ATTACK_TICK, 8);
        this.attackCooldown = reaperAura ? 18 : 26;

        Vec3 from = this.getEyePosition().add(0, -0.15, 0);
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.55, 0);

        float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;
        float dmg = 7.8f * mult * (DeathManager.isDecayed(target) ? 1.25f : 1.0f);

        sl.playSound(null, from.x, from.y, from.z, SoundEvents.SKELETON_SHOOT, SoundSource.PLAYERS, 0.90f, 1.15f);
        PacketDistributor.sendToPlayersNear(sl, null, from.x, from.y, from.z, 112.0,
                new VfxPayload(VfxPayload.TYPE_BONE_DART_SHOT, from.x, from.y, from.z, to.x, to.y, to.z, 0.95f));

        boolean wasAlive = target.isAlive();
        target.hurt(sl.damageSources().magic(), dmg);
        if (owner != null) {
            WizardProgressionManager.grantCombatXp(owner, "raise_dead", target, wasAlive && !target.isAlive(), 1);
        }
    }

    private void performMeleeStrike(ServerLevel sl, ServerPlayer owner, LivingEntity target, int variant, boolean reaperAura) {
        this.entityData.set(DATA_ATTACK_TICK, 10);
        this.swingCounter++;
        this.attackCooldown = (variant == VARIANT_JUGGERNAUT)
                ? (reaperAura ? 18 : 26)
                : (reaperAura ? 13 : 19);

        float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;
        float decayBonus = DeathManager.isDecayed(target) ? 1.25f : 1.0f;

        if (variant == VARIANT_JUGGERNAUT && swingCounter % 3 == 0) {
            // Тяжёлый удар секирой Крушителя по земле (AoE 4.2 бл. + отбрасывание!)
            Vec3 p = this.position();
            sl.playSound(null, p.x, p.y + 0.6, p.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.35f, 0.58f);
            PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y + 0.1, p.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, p.x, p.y + 0.4, p.z, 0, 1, 0, 1.55f));
            List<LivingEntity> nearby = sl.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(4.2, 3.0, 4.2),
                    e -> e.isAlive() && e != this && !DeathManager.isFriendlyTarget(e, ownerId) && e.position().distanceTo(p) <= 4.3);
            for (LivingEntity e : nearby) {
                boolean wasAlive = e.isAlive();
                e.hurt(sl.damageSources().mobAttack(this), 13.0f * mult * (DeathManager.isDecayed(e) ? 1.25f : 1.0f));
                Vec3 out = e.position().subtract(p);
                Vec3 h = new Vec3(out.x, 0, out.z);
                h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                e.setDeltaMovement(h.x * 0.72, 0.42, h.z * 0.72);
                e.hurtMarked = true;
                if (owner != null) {
                    WizardProgressionManager.grantCombatXp(owner, "blood_puppet", e, wasAlive && !e.isAlive(), 2);
                }
            }
        } else {
            float base = (variant == VARIANT_JUGGERNAUT) ? 10.5f : 8.8f;
            sl.playSound(null, target.getX(), target.getY() + 0.8, target.getZ(),
                    SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.85f, 0.85f);
            boolean wasAlive = target.isAlive();
            target.hurt(sl.damageSources().mobAttack(this), base * mult * decayBonus);
            if (owner != null) {
                WizardProgressionManager.grantCombatXp(owner, "raise_dead", target, wasAlive && !target.isAlive(), 1);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("OwnerId", ownerId);
        tag.putInt("Variant", getVariant());
        tag.putInt("LifeTicks", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerId")) ownerId = tag.getUUID("OwnerId");
        if (tag.contains("Variant")) {
            int v = tag.getInt("Variant");
            this.entityData.set(DATA_VARIANT, v);
            applyVariantStats(v);
        }
        if (tag.contains("LifeTicks")) lifeTicks = tag.getInt("LifeTicks");
    }
}
