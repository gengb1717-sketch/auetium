package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class SpellManager {

    private static final List<ActiveSpellInstance> ACTIVE = new ArrayList<>();

    public static void castSpell(ServerLevel level, ServerPlayer player, Spell spell) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eyePos = player.getEyePosition();
        Vec3 castOrigin = eyePos.add(look.scale(1.15)).add(0, -0.15, 0);

        // Начисляем опыт Волшебника за применение магии
        WizardProgressionManager.grantXp(player, spell.getCastWizardXp(), true);

        // Вспышка рунической печати перед заклинателем (огненная или ледяная)
        float sigilScale = switch (spell) {
            case INFERNO_VORTEX, PILLARS_OF_GEHENNA, PERMAFROST_SPIRES, FROST_PRISON -> 1.45f;
            case METEOR_CATACLYSM, SOLAR_CROWN, ABSOLUTE_ZERO, BOREAL_COMET -> 1.75f;
            case SUPERNOVA_RING, CRYO_NOVA -> 1.35f;
            default -> 1.0f;
        };
        int sigilType = spell.getSchool() == MagicSchool.ICE
                ? VfxPayload.TYPE_CAST_SIGIL_ICE
                : VfxPayload.TYPE_CAST_SIGIL;
        PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 80.0,
                new VfxPayload(sigilType, castOrigin.x, castOrigin.y, castOrigin.z,
                        look.x, look.y, look.z, sigilScale));

        switch (spell) {
            // ==================== FIRE SPELLS ====================
            case SOLAR_LANCE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 0.85f);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8f, 1.2f);
                Vec3 velocity = look.scale(1.55);
                ACTIVE.add(new SolarLanceTask(level, player.getUUID(), castOrigin, velocity));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_LANCE, castOrigin.x, castOrigin.y, castOrigin.z,
                                velocity.x, velocity.y, velocity.z, 1.0f));
            }
            case PHOENIX_FAN -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.1f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.45f);
                ACTIVE.add(new PhoenixFanTask(level, player.getUUID(), castOrigin, look));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_PHOENIX_FAN, castOrigin.x, castOrigin.y, castOrigin.z,
                                look.x, look.y, look.z, 1.0f));
            }
            case INFERNO_VORTEX -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.7f, 1.4f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 1.4f, 0.7f);
                ACTIVE.add(new InfernoVortexTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_INFERNO_VORTEX, target.x, target.y, target.z, 0, 1, 0, 1.0f));
            }
            case SUPERNOVA_RING -> {
                Vec3 center = player.position().add(0, 0.25, 0);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 0, false, true));
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25f, 0.9f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.35f);
                ACTIVE.add(new SupernovaRingTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SUPERNOVA_RING, center.x, center.y, center.z, 0, 1, 0, 1.0f));
            }
            case BLAZING_DASH -> {
                Vec3 dashVel = new Vec3(look.x, Math.max(-0.15, Math.min(0.62, look.y + 0.14)), look.z)
                        .normalize().scale(1.65);
                player.setDeltaMovement(dashVel);
                player.hurtMarked = true;
                player.fallDistance = 0.0f;
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2f, 0.85f);
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.0f, 1.3f);
                ACTIVE.add(new BlazingDashTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.9, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_BLAZING_DASH, player.getX(), player.getY() + 0.9, player.getZ(),
                                player.getId(), 14, 0, 1.0f));
            }
            case PILLARS_OF_GEHENNA -> {
                Vec3 flatDir = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 0.9f, 0.75f);
                ACTIVE.add(new PillarsOfGehennaTask(level, player.getUUID(), player.position(), flatDir));
            }
            case METEOR_CATACLYSM -> {
                Vec3 target = raycastGround(level, player, 26.0);
                Vec3 skyOffset = new Vec3(-look.x * 11.0 + 4.0, 23.0, -look.z * 11.0 + 3.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.1f, 0.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.0f, 0.65f);
                ACTIVE.add(new MeteorCataclysmTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_METEOR_CALL, target.x, target.y, target.z,
                                skyOffset.x, skyOffset.y, skyOffset.z, 1.0f));
            }
            case SOLAR_CROWN -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.15f);
                ACTIVE.add(new SolarCrownTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.2, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_CROWN_AURA, player.getX(), player.getY() + 1.2, player.getZ(),
                                player.getId(), 200, 0, 1.0f));
            }

            // ==================== ICE SPELLS ====================
            case FROST_SPEAR -> {
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.9f, 1.4f);
                Vec3 velocity = look.scale(1.65);
                ACTIVE.add(new FrostSpearTask(level, player.getUUID(), castOrigin, velocity));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SPEAR, castOrigin.x, castOrigin.y, castOrigin.z,
                                velocity.x, velocity.y, velocity.z, 1.0f));
            }
            case ICICLE_BARRAGE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.6f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.1f, 1.3f);
                ACTIVE.add(new IcicleBarrageTask(level, player.getUUID(), castOrigin, look));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ICICLE_BARRAGE, castOrigin.x, castOrigin.y, castOrigin.z,
                                look.x, look.y, look.z, 1.0f));
            }
            case CRYO_NOVA -> {
                Vec3 center = player.position().add(0, 0.25, 0);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.4f, 0.7f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 0.9f);
                ACTIVE.add(new CryoNovaTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_CRYO_NOVA, center.x, center.y, center.z, 0, 1, 0, 1.0f));
            }
            case GLACIAL_DASH -> {
                Vec3 dashVel = new Vec3(look.x, Math.max(-0.15, Math.min(0.62, look.y + 0.14)), look.z)
                        .normalize().scale(1.68);
                player.setDeltaMovement(dashVel);
                player.hurtMarked = true;
                player.fallDistance = 0.0f;
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.5f);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 0.9f, 1.3f);
                ACTIVE.add(new GlacialDashTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.9, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_GLACIAL_DASH, player.getX(), player.getY() + 0.9, player.getZ(),
                                player.getId(), 14, 0, 1.0f));
            }
            case FROST_PRISON -> {
                Vec3 target = raycastGround(level, player, 20.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.4f, 0.75f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 0.8f);
                ACTIVE.add(new FrostPrisonTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_PRISON, target.x, target.y, target.z, 0, 1, 0, 1.0f));
            }
            case PERMAFROST_SPIRES -> {
                Vec3 flatDir = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, 0.75f);
                ACTIVE.add(new PermafrostSpiresTask(level, player.getUUID(), player.position(), flatDir));
            }
            case ABSOLUTE_ZERO -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 0.65f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.4f, 0.6f);
                ACTIVE.add(new AbsoluteZeroTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ABSOLUTE_ZERO, target.x, target.y, target.z, 0, 1, 0, 1.0f));
            }
            case BOREAL_COMET -> {
                Vec3 target = raycastGround(level, player, 26.0);
                Vec3 skyOffset = new Vec3(-look.x * 11.0 + 4.0, 23.0, -look.z * 11.0 + 3.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 0.6f);
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.9f, 1.35f);
                ACTIVE.add(new BorealCometTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BOREAL_COMET_CALL, target.x, target.y, target.z,
                                skyOffset.x, skyOffset.y, skyOffset.z, 1.0f));
            }
        }
    }

    private static Vec3 flatDirection(Vec3 look) {
        Vec3 flat = new Vec3(look.x, 0, look.z);
        return flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    private static Vec3 raycastGround(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eyePos.add(look.scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS) {
            return hit.getLocation();
        }
        BlockHitResult down = level.clip(new ClipContext(end, end.add(0, -18.0, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return down.getType() != HitResult.Type.MISS ? down.getLocation() : end;
    }

    private static Vec3 snapToSurface(ServerLevel level, Vec3 approxPos) {
        Vec3 high = new Vec3(approxPos.x, approxPos.y + 4.5, approxPos.z);
        Vec3 low = new Vec3(approxPos.x, approxPos.y - 7.0, approxPos.z);
        BlockHitResult hit = level.clip(new ClipContext(high, low,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() != HitResult.Type.MISS ? hit.getLocation() : approxPos;
    }

    private static void dealFireMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount, float fireSeconds) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.get(caster).getDamageMultiplier() : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantXp(caster, wasAlive && !target.isAlive() ? 22 : 5, false);
        } else {
            target.hurt(level.damageSources().onFire(), dmg);
        }
        target.igniteForSeconds(fireSeconds);
    }

    private static void dealIceMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount, int freezeTicks) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.get(caster).getDamageMultiplier() : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().freeze(), dmg);
            WizardProgressionManager.grantXp(caster, wasAlive && !target.isAlive() ? 24 : 5, false);
        } else {
            target.hurt(level.damageSources().freeze(), dmg);
        }
        if (target.isAlive() && freezeTicks > 0) {
            FreezeManager.freezeEntity(level, target, freezeTicks);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (ACTIVE.isEmpty()) return;
        Iterator<ActiveSpellInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (!it.next().tick()) {
                it.remove();
            }
        }
    }

    private interface ActiveSpellInstance {
        boolean tick();
    }

    // =========================================================================
    // FIRE SPELL TASKS (1..8)
    // =========================================================================

    private static class SolarLanceTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 velocity;
        private int age = 0;

        SolarLanceTask(ServerLevel level, UUID casterId, Vec3 pos, Vec3 velocity) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.velocity = velocity;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(velocity);
            BlockHitResult blockHit = level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            boolean impacted = blockHit.getType() != HitResult.Type.MISS;
            Vec3 impactPos = impacted ? blockHit.getLocation() : next;

            AABB sweepBox = new AABB(pos, next).inflate(0.65);
            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, sweepBox,
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!entities.isEmpty()) {
                impacted = true;
                impactPos = entities.get(0).position().add(0, entities.get(0).getBbHeight() * 0.5, 0);
            }
            if (impacted || age >= 45) {
                detonate(impactPos);
                return false;
            }
            pos = next;
            return true;
        }

        private void detonate(Vec3 center) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.PLAYERS, 1.15f, 1.1f);
            AABB blast = new AABB(center, center).inflate(3.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, blast,
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= 3.6) {
                    float falloff = (float) Math.max(0.45, 1.0 - (dist / 4.2));
                    dealFireMagicDamage(level, casterId, target, 11.0f * falloff, 5.0f);
                    Vec3 push = target.position().subtract(center).normalize().scale(0.55 * falloff);
                    target.push(push.x, 0.28, push.z);
                }
            }
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, center.x, center.y, center.z, 0, 1, 0, 1.2f));
        }
    }

    private static class PhoenixFanTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin;
        private final List<Vec3> dirs = new ArrayList<>();
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        PhoenixFanTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 look) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
            for (double a : new double[]{-0.52, -0.26, 0.0, 0.26, 0.52}) {
                dirs.add(look.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize());
            }
        }

        @Override
        public boolean tick() {
            age++;
            double prevDist = (age - 1) * 1.15;
            double curDist = age * 1.15;
            for (Vec3 dir : dirs) {
                Vec3 p0 = origin.add(dir.scale(prevDist));
                Vec3 p1 = origin.add(dir.scale(curDist));
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(p0, p1).inflate(0.9),
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (hitEntities.add(target.getUUID())) {
                        dealFireMagicDamage(level, casterId, target, 8.5f, 4.5f);
                        target.push(dir.x * 0.55, 0.24, dir.z * 0.55);
                        target.hurtMarked = true;
                    }
                }
            }
            return age < 15;
        }
    }

    private static class InfernoVortexTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;

        InfernoVortexTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB area = new AABB(center.x - 4.6, center.y - 1.0, center.z - 4.6,
                    center.x + 4.6, center.y + 7.5, center.z + 4.6);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                Vec3 toCenter = new Vec3(center.x - target.getX(), 0, center.z - target.getZ());
                double horizDist = toCenter.length();
                if (horizDist < 4.8) {
                    Vec3 radial = horizDist > 0.2 ? toCenter.normalize() : Vec3.ZERO;
                    Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
                    Vec3 pull = radial.scale(0.11).add(tangent.scale(0.14));
                    double lift = target.getY() < center.y + 3.2 ? 0.08 : -0.02;
                    target.setDeltaMovement(target.getDeltaMovement().scale(0.75).add(pull.x, lift, pull.z));
                    target.hurtMarked = true;
                    if (age % 10 == 0) {
                        dealFireMagicDamage(level, casterId, target, 3.8f, 4.0f);
                    }
                }
            }
            if (age % 15 == 0) {
                level.playSound(null, center.x, center.y + 1.5, center.z,
                        SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.9f, 0.75f);
            }
            return age < 80;
        }
    }

    private static class SupernovaRingTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        SupernovaRingTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            double radius = (age / 12.0) * 7.8;
            AABB area = new AABB(center, center).inflate(radius + 0.5, 3.5, radius + 0.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= radius + 0.6 && hitEntities.add(target.getUUID())) {
                    float falloff = (float) Math.max(0.55, 1.0 - (dist / 10.5));
                    dealFireMagicDamage(level, casterId, target, 12.5f * falloff, 6.0f);
                    Vec3 push = target.position().subtract(center);
                    Vec3 horiz = new Vec3(push.x, 0, push.z);
                    horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                    target.setDeltaMovement(horiz.x * 1.15 * falloff, 0.55, horiz.z * 1.15 * falloff);
                    target.hurtMarked = true;
                }
            }
            return age < 12;
        }
    }

    private static class BlazingDashTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        BlazingDashTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;
            player.fallDistance = 0.0f;
            Vec3 pos = player.position().add(0, 0.8, 0);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(2.2),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                if (hitEntities.add(target.getUUID())) {
                    dealFireMagicDamage(level, casterId, target, 9.0f, 5.0f);
                    Vec3 knock = target.position().subtract(pos).normalize().scale(0.65);
                    target.push(knock.x, 0.35, knock.z);
                    target.hurtMarked = true;
                }
            }
            if (age >= 14) {
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.95f);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 80.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, pos.x, pos.y, pos.z, 0, 1, 0, 0.95f));
                return false;
            }
            return true;
        }
    }

    private static class PillarsOfGehennaTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 startPos;
        private final Vec3 dir;
        private int age = 0;
        private final List<PillarPoint> pillars = new ArrayList<>();

        private record PillarPoint(Vec3 pos, int spawnTick) {}

        PillarsOfGehennaTask(ServerLevel level, UUID casterId, Vec3 startPos, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.startPos = startPos;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= 20 && (age - 1) % 4 == 0) {
                int idx = (age - 1) / 4;
                Vec3 ground = snapToSurface(level, startPos.add(dir.scale(3.0 + idx * 3.1)));
                pillars.add(new PillarPoint(ground, age));
                level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.9f, 0.8f + idx * 0.08f);
                PacketDistributor.sendToPlayersNear(level, null, ground.x, ground.y, ground.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FIRE_PILLAR, ground.x, ground.y, ground.z, 0, 1, 0, 1.0f));
            }
            for (PillarPoint pp : pillars) {
                int localAge = age - pp.spawnTick;
                if (localAge == 8) {
                    level.playSound(null, pp.pos.x, pp.pos.y + 1.0, pp.pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.25f);
                }
                if (localAge == 8 || localAge == 14) {
                    AABB col = new AABB(pp.pos.x - 1.9, pp.pos.y - 0.5, pp.pos.z - 1.9,
                            pp.pos.x + 1.9, pp.pos.y + 8.5, pp.pos.z + 1.9);
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, col,
                            e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                        dealFireMagicDamage(level, casterId, target, localAge == 8 ? 9.5f : 4.5f, 5.0f);
                        if (localAge == 8) {
                            target.setDeltaMovement(target.getDeltaMovement().x * 0.3, 0.82, target.getDeltaMovement().z * 0.3);
                            target.hurtMarked = true;
                        }
                    }
                }
            }
            return age < 48;
        }
    }

    private static class MeteorCataclysmTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 target;
        private int age = 0;

        MeteorCataclysmTask(ServerLevel level, UUID casterId, Vec3 target) {
            this.level = level;
            this.casterId = casterId;
            this.target = target;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 22) {
                level.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.65f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.4f, 0.8f);
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 0.3, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_METEOR_IMPACT, target.x, target.y + 0.3, target.z, 0, 1, 0, 1.85f));
                AABB blast = new AABB(target, target).inflate(6.8, 5.5, 6.8);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, blast,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    double dist = e.position().distanceTo(target);
                    if (dist <= 6.8) {
                        float falloff = (float) Math.max(0.45, 1.0 - (dist / 8.5));
                        dealFireMagicDamage(level, casterId, e, 19.0f * falloff, 8.0f);
                        Vec3 push = e.position().subtract(target);
                        Vec3 horiz = new Vec3(push.x, 0, push.z);
                        horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                        e.setDeltaMovement(horiz.x * 1.15 * falloff, 0.78 * falloff, horiz.z * 1.15 * falloff);
                        e.hurtMarked = true;
                    }
                }
            } else if (age > 22 && age % 10 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(target, target).inflate(4.8, 2.5, 4.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealFireMagicDamage(level, casterId, e, 3.0f, 4.0f);
                }
            }
            return age < 62;
        }
    }

    private static class SolarCrownTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private int orbIndex = 0;

        SolarCrownTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;
            if (age % 14 == 0) {
                Vec3 center = player.position().add(0, 1.35, 0);
                List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(14.5),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && player.hasLineOfSight(e));
                if (!candidates.isEmpty()) {
                    LivingEntity target = candidates.stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(candidates.get(0));
                    double angle = (age / 20.0) * 2.4 + (orbIndex * Math.PI * 0.5);
                    orbIndex = (orbIndex + 1) % 4;
                    Vec3 orbPos = center.add(Math.cos(angle) * 1.45, 0.35 + Math.sin(age * 0.15 + orbIndex) * 0.22, Math.sin(angle) * 1.45);
                    Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
                    dealFireMagicDamage(level, casterId, target, 6.5f, 4.0f);
                    level.playSound(null, orbPos.x, orbPos.y, orbPos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.75f, 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, orbPos.x, orbPos.y, orbPos.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_SOLAR_BEAM, orbPos.x, orbPos.y, orbPos.z, hitPos.x, hitPos.y, hitPos.z, 1.0f));
                }
            }
            return age < 200;
        }
    }

    // =========================================================================
    // ICE SPELL TASKS (9..16)
    // =========================================================================

    // 9. ЛЕДЯНОЕ КОПЬЁ
    private static class FrostSpearTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 velocity;
        private int age = 0;

        FrostSpearTask(ServerLevel level, UUID casterId, Vec3 pos, Vec3 velocity) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
            this.velocity = velocity;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(velocity);
            BlockHitResult blockHit = level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            boolean impacted = blockHit.getType() != HitResult.Type.MISS;
            Vec3 impactPos = impacted ? blockHit.getLocation() : next;

            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.7),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!entities.isEmpty()) {
                impacted = true;
                impactPos = entities.get(0).position().add(0, entities.get(0).getBbHeight() * 0.5, 0);
            }

            if (impacted || age >= 42) {
                level.playSound(null, impactPos.x, impactPos.y, impactPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.15f);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(impactPos, impactPos).inflate(2.8),
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    double dist = target.position().distanceTo(impactPos);
                    if (dist <= 3.0) {
                        dealIceMagicDamage(level, casterId, target, 9.5f, 50); // 2.5 сек полной заморозки
                    }
                }
                PacketDistributor.sendToPlayersNear(level, null, impactPos.x, impactPos.y, impactPos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, impactPos.x, impactPos.y, impactPos.z, 0, 1, 0, 1.35f));
                return false;
            }
            pos = next;
            return true;
        }
    }

    // 10. ВЕЕР СОСУЛЕК
    private static class IcicleBarrageTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin;
        private final List<Vec3> dirs = new ArrayList<>();
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        IcicleBarrageTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 look) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            Vec3 right = look.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
            for (double a : new double[]{-0.48, -0.24, 0.0, 0.24, 0.48}) {
                dirs.add(look.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize());
            }
        }

        @Override
        public boolean tick() {
            age++;
            double prevDist = (age - 1) * 1.25;
            double curDist = age * 1.25;
            for (Vec3 dir : dirs) {
                Vec3 p0 = origin.add(dir.scale(prevDist));
                Vec3 p1 = origin.add(dir.scale(curDist));
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(p0, p1).inflate(0.85),
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (hitEntities.add(target.getUUID())) {
                        dealIceMagicDamage(level, casterId, target, 8.0f, 40); // 2.0 сек полной заморозки
                    }
                }
            }
            return age < 15;
        }
    }

    // 11. КРИО-НОВА
    private static class CryoNovaTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        CryoNovaTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            double radius = (age / 12.0) * 7.5;
            AABB area = new AABB(center, center).inflate(radius + 0.5, 3.5, radius + 0.5);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= radius + 0.6 && hitEntities.add(target.getUUID())) {
                    dealIceMagicDamage(level, casterId, target, 10.5f, 70); // 3.5 сек полной заморозки
                }
            }
            return age < 12;
        }
    }

    // 12. ЛЕДЯНОЙ РЫВОК
    private static class GlacialDashTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Set<UUID> hitEntities = new HashSet<>();
        private int age = 0;

        GlacialDashTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;
            player.fallDistance = 0.0f;
            Vec3 pos = player.position().add(0, 0.8, 0);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(2.4),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                if (hitEntities.add(target.getUUID())) {
                    dealIceMagicDamage(level, casterId, target, 8.5f, 50); // 2.5 сек заморозки
                }
            }
            if (age >= 14) {
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.3f);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 80.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, pos.x, pos.y, pos.z, 0, 1, 0, 1.15f));
                return false;
            }
            return true;
        }
    }

    // 13. ХРУСТАЛЬНАЯ ТЮРЬМА
    private static class FrostPrisonTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;

        FrostPrisonTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 4) {
                AABB area = new AABB(center, center).inflate(3.8, 4.0, 3.8);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (target.position().distanceTo(center) <= 4.0) {
                        dealIceMagicDamage(level, casterId, target, 9.0f, 100); // 5.0 сек полной заморозки!
                    }
                }
            } else if (age == 60) {
                // Финальный кристаллический хруст-раскол по замороженным целям
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.3f, 0.85f);
                AABB area = new AABB(center, center).inflate(4.2, 4.0, 4.2);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    float bonus = FreezeManager.isFrozen(target) ? 7.5f : 3.5f;
                    dealIceMagicDamage(level, casterId, target, bonus, 0);
                }
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.0, center.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, center.x, center.y + 1.0, center.z, 0, 1, 0, 2.2f));
                return false;
            }
            return true;
        }
    }

    // 14. ШПИЛИ ВЕЧНОЙ МЕРЗЛОТЫ
    private static class PermafrostSpiresTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 startPos;
        private final Vec3 dir;
        private int age = 0;
        private final List<SpirePoint> spires = new ArrayList<>();

        private record SpirePoint(Vec3 pos, int spawnTick) {}

        PermafrostSpiresTask(ServerLevel level, UUID casterId, Vec3 startPos, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.startPos = startPos;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= 20 && (age - 1) % 4 == 0) {
                int idx = (age - 1) / 4;
                Vec3 ground = snapToSurface(level, startPos.add(dir.scale(3.0 + idx * 3.1)));
                spires.add(new SpirePoint(ground, age));
                level.playSound(null, ground.x, ground.y, ground.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                        SoundSource.PLAYERS, 1.0f, 0.9f + idx * 0.1f);
                PacketDistributor.sendToPlayersNear(level, null, ground.x, ground.y, ground.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_SPIRE, ground.x, ground.y, ground.z, 0, 1, 0, 1.0f));
            }
            for (SpirePoint sp : spires) {
                int localAge = age - sp.spawnTick;
                if (localAge == 7) {
                    level.playSound(null, sp.pos.x, sp.pos.y + 1.0, sp.pos.z,
                            SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 0.85f);
                    AABB col = new AABB(sp.pos.x - 1.9, sp.pos.y - 0.5, sp.pos.z - 1.9,
                            sp.pos.x + 1.9, sp.pos.y + 8.0, sp.pos.z + 1.9);
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, col,
                            e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                        dealIceMagicDamage(level, casterId, target, 11.5f, 70); // 3.5 сек полной заморозки
                    }
                }
            }
            return age < 48;
        }
    }

    // 15. АБСОЛЮТНЫЙ НОЛЬ (буран + тотальная заморозка + финальный раскол)
    private static class AbsoluteZeroTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 90;

        AbsoluteZeroTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB area = new AABB(center.x - 5.8, center.y - 1.0, center.z - 5.8,
                    center.x + 5.8, center.y + 8.0, center.z + 5.8);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId));

            if (age % 12 == 0) {
                level.playSound(null, center.x, center.y + 2.0, center.z,
                        SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.0f, 0.8f);
                for (LivingEntity t : targets) {
                    if (t.position().distanceTo(center) <= 6.0) {
                        dealIceMagicDamage(level, casterId, t, 4.0f, 60);
                    }
                }
            }

            if (age >= DURATION) {
                // Финальный кристаллический взрыв-раскол всех замороженных целей
                level.playSound(null, center.x, center.y + 1.0, center.z,
                        SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8f, 0.65f);
                level.playSound(null, center.x, center.y + 1.0, center.z,
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.1f, 1.4f);
                for (LivingEntity t : targets) {
                    if (t.position().distanceTo(center) <= 6.5) {
                        float shatterBonus = FreezeManager.isFrozen(t) ? 14.0f : 7.0f;
                        dealIceMagicDamage(level, casterId, t, shatterBonus, 0);
                        FreezeManager.unfreezeEntity(t, true);
                    }
                }
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.2, center.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, center.x, center.y + 1.2, center.z, 0, 1, 0, 3.2f));
                return false;
            }
            return true;
        }
    }

    // 16. БОРЕАЛЬНАЯ КОМЕТА
    private static class BorealCometTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 target;
        private int age = 0;

        BorealCometTask(ServerLevel level, UUID casterId, Vec3 target) {
            this.level = level;
            this.casterId = casterId;
            this.target = target;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 22) {
                level.playSound(null, target.x, target.y, target.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0f, 0.6f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.5f, 1.1f);
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 0.3, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BOREAL_COMET_IMPACT, target.x, target.y + 0.3, target.z, 0, 1, 0, 1.9f));

                AABB blast = new AABB(target, target).inflate(7.0, 5.5, 7.0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, blast,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    double dist = e.position().distanceTo(target);
                    if (dist <= 7.0) {
                        float falloff = (float) Math.max(0.5, 1.0 - (dist / 9.0));
                        dealIceMagicDamage(level, casterId, e, 18.5f * falloff, 100); // 5.0 сек полной заморозки!
                    }
                }
                return false;
            }
            return true;
        }
    }
}
