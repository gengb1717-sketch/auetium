package com.aetherium.arcana.entity;

import com.aetherium.arcana.magic.FreezeManager;
import com.aetherium.arcana.magic.WizardProgressionManager;
import com.aetherium.arcana.network.VfxPayload;
import com.aetherium.arcana.registry.ModAwakenedEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PlayerRideable;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Огромный живой Ледяной Дракон (Пробужд. Школа Льда v0.40.0):
 * - Парит и плавно следует за владельцем
 * - [ПКМ по дракону]: залезть на спину и полетать (W/S/A/D по взгляду + [Пробел] вверх, 0 урона от падения!)
 * - Повторный каст способности (сидя на нём ИЛИ стоя рядом): выдыхает колоссальный 26-бл. поток морозного воздуха!
 * - Когда не оседлан — сам прикрывает владельца от ближайших врагов морозным дыханием!
 */
public class FrostDragonEntity extends Mob implements PlayerRideable {

    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> LIFE_TICKS =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BREATH_TICKS =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> BREATH_TX =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BREATH_TY =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BREATH_TZ =
            SynchedEntityData.defineId(FrostDragonEntity.class, EntityDataSerializers.FLOAT);

    public static final int DEFAULT_LIFE = 900; // 45 секунд
    public static final int BREATH_DURATION = 42; // 2.1 секунды мощного морозного дыхания
    public static final int BREATH_COOLDOWN = 50; // 2.5 секунды откат дыхания

    private int breathCooldown = 0;
    private int autoDefendCooldown = 50;
    private final Map<UUID, Integer> chillStacks = new HashMap<>();
    private transient boolean clientAscend = false;

    public FrostDragonEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noCulling = true;
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 280.0)
                .add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.FLYING_SPEED, 0.58)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(LIFE_TICKS, DEFAULT_LIFE);
        builder.define(BREATH_TICKS, 0);
        builder.define(BREATH_TX, 0.0f);
        builder.define(BREATH_TY, 64.0f);
        builder.define(BREATH_TZ, 0.0f);
    }

    @Override
    protected void registerGoals() {
        // Движение полностью управляется кастомным плавным полётом и наездником!
    }

    public void setOwner(UUID uuid) {
        this.entityData.set(OWNER_UUID, Optional.ofNullable(uuid));
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(OWNER_UUID).orElse(null);
    }

    public boolean isOwner(Player player) {
        UUID ow = getOwnerUUID();
        return ow != null && player != null && ow.equals(player.getUUID());
    }

    public void setLifeTicks(int ticks) {
        this.entityData.set(LIFE_TICKS, ticks);
    }

    public int getLifeTicks() {
        return this.entityData.get(LIFE_TICKS);
    }

    public int getBreathTicks() {
        return this.entityData.get(BREATH_TICKS);
    }

    public boolean isBreathing() {
        return getBreathTicks() > 0;
    }

    public Vec3 getBreathTarget() {
        return new Vec3(this.entityData.get(BREATH_TX), this.entityData.get(BREATH_TY), this.entityData.get(BREATH_TZ));
    }

    private void setBreathTarget(Vec3 target) {
        this.entityData.set(BREATH_TX, (float) target.x);
        this.entityData.set(BREATH_TY, (float) target.y);
        this.entityData.set(BREATH_TZ, (float) target.z);
    }

    public void setClientAscend(boolean ascend) {
        this.clientAscend = ascend;
    }

    public boolean isBreathReady() {
        return this.breathCooldown <= 0 && getBreathTicks() <= 0;
    }

    public int getBreathCooldown() {
        return this.breathCooldown;
    }

    /**
     * Позиция открытой пасти гигантского дракона в мировых координатах (для луча морозного дыхания!).
     */
    public Vec3 getMouthPosition(float partialTick) {
        double x = Mth.lerp(partialTick, this.xo, this.getX());
        double y = Mth.lerp(partialTick, this.yo, this.getY());
        double z = Mth.lerp(partialTick, this.zo, this.getZ());
        float yawRad = (float) Math.toRadians(Mth.rotLerp(partialTick, this.yBodyRotO, this.yBodyRot));
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double bob = Math.sin((this.tickCount + partialTick) * 0.22) * 0.22;
        return new Vec3(x + fx * 3.85, y + 2.15 + bob, z + fz * 3.85);
    }

    /**
     * Запускает 2.1с мощного морозного дыхания (сидя на драконе или стоя рядом!).
     */
    public boolean triggerFrostBreath(ServerLevel sl, Vec3 initialTarget) {
        if (!isBreathReady()) return false;
        this.entityData.set(BREATH_TICKS, BREATH_DURATION);
        this.breathCooldown = BREATH_COOLDOWN;
        this.chillStacks.clear();
        setBreathTarget(initialTarget);
        sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.35f, 1.18f);
        sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.55f, 0.72f);
        return true;
    }

    /**
     * Поиск активного живого Ледяного Дракона данного владельца в текущем мире.
     */
    @Nullable
    public static FrostDragonEntity findOwnedDragon(ServerLevel level, UUID ownerId) {
        for (Entity e : level.getEntities(ModAwakenedEntities.FROST_DRAGON.get(), ent -> ent.isAlive() && !ent.isRemoved())) {
            if (e instanceof FrostDragonEntity fd && ownerId.equals(fd.getOwnerUUID())) {
                return fd;
            }
        }
        return null;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isOwner(player) && !player.isShiftKeyDown() && !this.isVehicle()) {
            if (!this.level().isClientSide) {
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
                player.displayClientMessage(
                        Component.literal("❄ Вы верхом на Ледяном Драконе! [W/A/S/D] по взгляду • [Пробел] вверх • [ПКМ] Гримуаром — дыхание!")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        if (first instanceof Player p && isOwner(p)) {
            return p;
        }
        return null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        float bob = (float) Math.sin((this.tickCount + partialTick) * 0.22) * 0.14f;
        return new Vec3(0.0, dimensions.height() * 0.88 + bob, 0.15);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide && passenger instanceof LivingEntity le) {
            FreezeManager.grantFallProtection(le, 120);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.FALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.FREEZE) || source.is(DamageTypes.CRAMMING)) {
            return false;
        }
        if (source.getEntity() instanceof Player p && isOwner(p)) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.isVehicle() && this.getControllingPassenger() instanceof Player rider) {
            this.setYRot(rider.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(Mth.clamp(rider.getXRot() * 0.5f, -40.0f, 40.0f));
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.yBodyRot;

            if (this.isControlledByLocalInstance()) {
                Vec3 look = rider.getLookAngle().normalize();
                Vec3 flat = new Vec3(look.x, 0.0, look.z);
                flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();

                double fwdIn = rider.zza;
                double strafeIn = -rider.xxa; // Minecraft xxa > 0 is LEFT

                double speed = 0.78;
                Vec3 targetVel = look.scale(fwdIn * speed).add(right.scale(strafeIn * speed * 0.72));
                if (this.clientAscend) {
                    targetVel = targetVel.add(0, 0.56, 0);
                } else if (Math.abs(fwdIn) < 0.05 && Math.abs(strafeIn) < 0.05) {
                    // Спокойное плавное парение в воздухе!
                    targetVel = new Vec3(0, Math.sin(this.tickCount * 0.14) * 0.03, 0);
                }

                Vec3 cur = this.getDeltaMovement();
                Vec3 next = cur.lerp(targetVel, 0.24);
                this.setDeltaMovement(next);
                this.move(MoverType.SELF, next);
                this.fallDistance = 0.0f;
            }
            return;
        }
        // Автопилот / свободный полёт (без гравитации)
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().scale(0.86));
        this.fallDistance = 0.0f;
    }

    @Override
    public void tick() {
        super.tick();
        this.fallDistance = 0.0f;
        this.setNoGravity(true);

        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();

        int life = getLifeTicks() - 1;
        setLifeTicks(life);
        if (this.breathCooldown > 0) this.breathCooldown--;
        if (this.autoDefendCooldown > 0) this.autoDefendCooldown--;

        UUID ownerId = getOwnerUUID();
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;

        // Завершение времени жизни дракона -> мягко растворяется в морозной пыли (защищая наездника!)
        if (life <= 0) {
            for (Entity p : List.copyOf(this.getPassengers())) {
                p.stopRiding();
                if (p instanceof LivingEntity le) FreezeManager.grantFallProtection(le, 120);
            }
            sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.45f);
            PacketDistributor.sendToPlayersNear(sl, null, this.getX(), this.getY() + 2.0, this.getZ(), 180.0,
                    new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, this.getX(), this.getY() + 2.0, this.getZ(), 1, 1, 0, 3.2f));
            this.discard();
            return;
        }

        // Если владелец верхом — даём ему защиту от падения
        if (this.isVehicle() && owner != null && this.hasPassenger(owner)) {
            owner.fallDistance = 0.0f;
        }

        // 1. Авто-следование за владельцем (когда НЕ оседлан!)
        if (!this.isVehicle() && owner != null && owner.isAlive() && owner.serverLevel() == sl) {
            Vec3 ownerLook = owner.getLookAngle();
            Vec3 flat = new Vec3(ownerLook.x, 0, ownerLook.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 desired = owner.position().add(flat.scale(-4.8)).add(right.scale(2.8)).add(0, 4.6 + Math.sin(this.tickCount * 0.08) * 0.65, 0);
            Vec3 diff = desired.subtract(this.position());
            double dist = diff.length();
            if (dist > 48.0) {
                this.teleportTo(desired.x, desired.y, desired.z);
                this.setDeltaMovement(Vec3.ZERO);
            } else if (dist > 0.45) {
                double maxSpd = Math.min(0.95, 0.24 + dist * 0.045);
                this.setDeltaMovement(this.getDeltaMovement().lerp(diff.normalize().scale(maxSpd), 0.16));
            } else {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.80));
            }

            // Поворот корпуса: к цели дыхания (если дышит), иначе в сторону движения/взгляда владельца
            Vec3 lookGoal = isBreathing() ? getBreathTarget() : (dist > 2.0 ? desired : owner.position().add(flat.scale(10.0)));
            Vec3 toGoal = lookGoal.subtract(this.position());
            if (Math.hypot(toGoal.x, toGoal.z) > 0.2) {
                float targetYaw = (float) (Math.toDegrees(Math.atan2(-toGoal.x, toGoal.z)));
                float nextYaw = Mth.rotLerp(0.18f, this.yBodyRot, targetYaw);
                this.setYRot(nextYaw);
                this.yBodyRot = nextYaw;
                this.yHeadRot = nextYaw;
            }

            // 2. Авто-защита владельца от ближайших враждебных мобов (если сейчас не дышит)
            if (!isBreathing() && isBreathReady() && this.autoDefendCooldown <= 0 && this.tickCount % 16 == 0) {
                LivingEntity threat = sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(16.0, 10.0, 16.0),
                                e -> e.isAlive() && e != this && e != owner && e instanceof Enemy)
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(this))).orElse(null);
                if (threat != null) {
                    this.autoDefendCooldown = 90;
                    triggerFrostBreath(sl, threat.position().add(0, threat.getBbHeight() * 0.55, 0));
                }
            }
        }

        // 3. Активное морозное дыхание (2.1с -> мощный 26-бл. конус!)
        int bt = getBreathTicks();
        if (bt > 0) {
            this.entityData.set(BREATH_TICKS, bt - 1);
            // Если владелец рядом/верхом — обновляем цель дыхания по его прицелу (чтобы можно было водить дыханием!)
            if (owner != null && owner.isAlive() && owner.serverLevel() == sl && (this.hasPassenger(owner) || this.distanceTo(owner) <= 28.0)) {
                Vec3 eye = owner.getEyePosition();
                Vec3 end = eye.add(owner.getLookAngle().normalize().scale(26.0));
                BlockHitResult bHit = sl.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
                Vec3 aim = bHit.getType() == HitResult.Type.MISS ? end : bHit.getLocation();
                setBreathTarget(getBreathTarget().lerp(aim, 0.35));
            }

            if (bt % 4 == 2) {
                applyFrostBreathDamage(sl, owner);
            }
        }
    }

    private void applyFrostBreathDamage(ServerLevel sl, @Nullable ServerPlayer owner) {
        Vec3 mouth = getMouthPosition(1.0f);
        Vec3 target = getBreathTarget();
        Vec3 dir = target.subtract(mouth);
        dir = dir.lengthSqr() < 1e-4 ? this.getLookAngle().normalize() : dir.normalize();
        double range = 26.0;
        double cosHalf = Math.cos(Math.toRadians(22.0));
        float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;

        sl.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.85f, 0.90f);

        Vec3 endPt = mouth.add(dir.scale(range));
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, endPt).inflate(4.5),
                ent -> ent.isAlive() && ent != this && (owner == null || !ent.getUUID().equals(owner.getUUID())))) {
            if (e instanceof FrostDragonEntity || this.hasPassenger(e)) continue;
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(mouth);
            double dist = to.length();
            if (dist < 0.5 || dist > range) continue;
            if (to.scale(1.0 / dist).dot(dir) >= cosHalf) {
                boolean wasAlive = e.isAlive();
                e.hurt(sl.damageSources().freeze(), 5.8f * mult);
                if (e.isAlive()) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 46, 2, false, false));
                    int st = chillStacks.merge(e.getUUID(), 1, Integer::sum);
                    if (st >= 3) {
                        chillStacks.put(e.getUUID(), 0);
                        FreezeManager.freezeEntity(sl, e, 60);
                    }
                }
                if (owner != null) {
                    WizardProgressionManager.grantCombatXp(owner, "awakened_iceberg_drop", e, wasAlive && !e.isAlive(), 1);
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        UUID ow = getOwnerUUID();
        if (ow != null) tag.putUUID("Owner", ow);
        tag.putInt("LifeTicks", getLifeTicks());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) setOwner(tag.getUUID("Owner"));
        if (tag.contains("LifeTicks")) setLifeTicks(tag.getInt("LifeTicks"));
    }
}
