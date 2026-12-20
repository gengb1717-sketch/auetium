package com.aetherium.arcana.entity;

import com.aetherium.arcana.magic.FreezeManager;
import com.aetherium.arcana.magic.WizardProgressionManager;
import com.aetherium.arcana.network.VfxPayload;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Ледяные Песочные Часы (200 ХП, Пробужд. Школа Льда v0.40.0):
 * - Замораживает и удерживает жертву внутри прозрачных 3D песочных часов на 12 секунд (240 тиков)
 * - Можно бить мечом, стрелами и заклинаниями (200 ХП, низкая неуязвимость между ударами!)
 * - Если сломать все 200 ХП до истечения времени -> МГНОВЕННО УБИВАЕТ цель внутри!
 */
public class IceHourglassEntity extends Mob {

    public static final float HOURGLASS_MAX_HP = 200.0f;
    public static final int DEFAULT_DURATION = 240; // 12 секунд

    private static final EntityDataAccessor<Integer> LIFE_TICKS =
            SynchedEntityData.defineId(IceHourglassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(IceHourglassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HIT_FLASH =
            SynchedEntityData.defineId(IceHourglassEntity.class, EntityDataSerializers.INT);

    private @Nullable UUID ownerId;
    private @Nullable UUID trappedId;
    private @Nullable LivingEntity trappedRef;
    private boolean resolved = false;

    public IceHourglassEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noCulling = true;
        this.xpReward = 0;
        this.setCustomNameVisible(true);
        updateHpLabel();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HOURGLASS_MAX_HP)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LIFE_TICKS, DEFAULT_DURATION);
        builder.define(MAX_LIFE, DEFAULT_DURATION);
        builder.define(HIT_FLASH, 0);
    }

    @Override
    protected void registerGoals() {}

    public void initTrap(UUID ownerId, LivingEntity prisoner, int durationTicks) {
        this.ownerId = ownerId;
        this.trappedId = prisoner.getUUID();
        this.trappedRef = prisoner;
        this.entityData.set(LIFE_TICKS, durationTicks);
        this.entityData.set(MAX_LIFE, durationTicks);
        this.setHealth(HOURGLASS_MAX_HP);
        updateHpLabel();
    }

    public int getLifeTicks() { return this.entityData.get(LIFE_TICKS); }
    public int getMaxLife() { return Math.max(1, this.entityData.get(MAX_LIFE)); }
    public int getHitFlash() { return this.entityData.get(HIT_FLASH); }

    private void updateHpLabel() {
        int cur = Math.max(0, (int) Math.ceil(this.getHealth()));
        int max = (int) HOURGLASS_MAX_HP;
        ChatFormatting col = cur <= 60 ? ChatFormatting.WHITE : (cur <= 130 ? ChatFormatting.AQUA : ChatFormatting.BLUE);
        this.setCustomName(Component.literal("❄ Песочные Часы: " + cur + " / " + max + " HP ❄").withStyle(col));
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void travel(Vec3 travelVector) {
        this.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) { return false; }

    @Override
    public boolean removeWhenFarAway(double dist) { return false; }

    @Nullable
    private LivingEntity resolveTrapped(ServerLevel sl) {
        if (trappedRef != null && !trappedRef.isRemoved()) return trappedRef;
        if (trappedId != null) {
            Entity e = sl.getEntity(trappedId);
            if (e instanceof LivingEntity le) {
                trappedRef = le;
                return le;
            }
        }
        return null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || resolved) return false;
        if (source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.DROWN)
                || source.is(DamageTypes.FALL) || source.is(DamageTypes.CRAMMING)) {
            return false;
        }
        // Пленник внутри сам не может сломать часы и убить себя
        if (trappedId != null && source.getEntity() != null && trappedId.equals(source.getEntity().getUUID())) {
            return false;
        }

        // Короткое окно i-frames (2 тика), чтобы быстрые заклинания вроде Великого Обстрела отлично пробивали 200 ХП!
        this.invulnerableTime = 0;
        boolean ok = super.hurt(source, amount);
        this.invulnerableTime = 2;

        if (ok) {
            this.entityData.set(HIT_FLASH, 8);
            updateHpLabel();
            ServerLevel sl = (ServerLevel) this.level();
            sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                    SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.35f, 1.15f + (1.0f - getHealth() / HOURGLASS_MAX_HP) * 0.55f);

            int cur = Math.max(0, (int) Math.ceil(this.getHealth()));
            if (source.getEntity() instanceof ServerPlayer attacker) {
                attacker.displayClientMessage(
                        Component.literal("❄ Ледяные Песочные Часы: " + cur + " / 200 HP (разбейте для мгновенной казни!)")
                                .withStyle(cur <= 60 ? ChatFormatting.WHITE : ChatFormatting.AQUA), true);
            }
            if (this.getHealth() <= 0.0f) {
                executeAndShatter(sl);
            }
        }
        return ok;
    }

    private void executeAndShatter(ServerLevel sl) {
        if (resolved) return;
        resolved = true;
        LivingEntity victim = resolveTrapped(sl);
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;

        Vec3 mid = this.position().add(0, 2.1, 0);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.4f, 0.45f);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.85f, 0.65f);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0f, 0.55f);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.95f, 1.35f);

        PacketDistributor.sendToPlayersNear(sl, null, mid.x, mid.y, mid.z, 210.0,
                new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, this.getX(), this.getY() + 1.2, this.getZ(), 1, 1, 0, 5.2f));

        if (victim != null && victim.isAlive()) {
            FreezeManager.unfreezeEntity(victim, false);
            victim.hurt(sl.damageSources().freeze(), 99999.0f);
            if (victim.isAlive()) {
                victim.kill();
            }
            if (owner != null) {
                WizardProgressionManager.grantCombatXp(owner, "awakened_frost_guillotine", victim, true, 12);
                owner.displayClientMessage(
                        Component.literal("❄ ПЕСОЧНЫЕ ЧАСЫ РАЗБИТЫ — ЦЕЛЬ МГНОВЕННО УНИЧТОЖЕНА!")
                                .withStyle(ChatFormatting.WHITE), true);
            }
        }
        this.discard();
    }

    private void expireAndRelease(ServerLevel sl) {
        if (resolved) return;
        resolved = true;
        LivingEntity victim = resolveTrapped(sl);
        ServerPlayer owner = ownerId != null ? sl.getServer().getPlayerList().getPlayer(ownerId) : null;

        Vec3 mid = this.position().add(0, 2.0, 0);
        sl.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.55f, 0.85f);
        PacketDistributor.sendToPlayersNear(sl, null, mid.x, mid.y, mid.z, 180.0,
                new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, this.getX(), this.getY() + 1.0, this.getZ(), 1, 1, 0, 2.8f));

        if (victim != null && victim.isAlive()) {
            FreezeManager.unfreezeEntity(victim, false);
            float mult = owner != null ? WizardProgressionManager.getEffectiveDamageMultiplier(owner) : 1.0f;
            boolean wasAlive = victim.isAlive();
            victim.hurt(sl.damageSources().freeze(), 14.0f * mult);
            if (owner != null) {
                WizardProgressionManager.grantCombatXp(owner, "awakened_frost_guillotine", victim, wasAlive && !victim.isAlive(), 3);
            }
        }
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0f;

        if (this.level().isClientSide) return;
        if (resolved) {
            this.discard();
            return;
        }
        ServerLevel sl = (ServerLevel) this.level();

        int hf = getHitFlash();
        if (hf > 0) this.entityData.set(HIT_FLASH, hf - 1);

        LivingEntity victim = resolveTrapped(sl);
        if (victim == null || !victim.isAlive() || victim.isRemoved()) {
            this.discard();
            return;
        }

        int life = getLifeTicks() - 1;
        this.entityData.set(LIFE_TICKS, life);

        if (life > 0) {
            // Надёжно удерживаем и замораживаем цель строго в центре Ледяных Песочных Часов!
            if (life % 12 == 0) {
                FreezeManager.freezeEntity(sl, victim, Math.max(18, life + 2));
            }
            victim.setDeltaMovement(Vec3.ZERO);
            victim.hurtMarked = true;
            FreezeManager.moveFrozenAnchor(victim, this.getX(), this.getY() + 0.95, this.getZ());

            if (life % 20 == 0) {
                sl.playSound(null, this.getX(), this.getY() + 2.0, this.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.35f);
            }
        } else {
            expireAndRelease(sl);
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.level().isClientSide && !resolved) {
            executeAndShatter((ServerLevel) this.level());
        }
        super.die(damageSource);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        if (trappedId != null) tag.putUUID("Trapped", trappedId);
        tag.putInt("LifeTicks", getLifeTicks());
        tag.putInt("MaxLife", getMaxLife());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        if (tag.hasUUID("Trapped")) trappedId = tag.getUUID("Trapped");
        if (tag.contains("LifeTicks")) this.entityData.set(LIFE_TICKS, tag.getInt("LifeTicks"));
        if (tag.contains("MaxLife")) this.entityData.set(MAX_LIFE, tag.getInt("MaxLife"));
        updateHpLabel();
    }
}
