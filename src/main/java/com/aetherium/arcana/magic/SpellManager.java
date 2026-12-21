package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.IceHourglassEntity;
import com.aetherium.arcana.entity.UndeadServantEntity;
import com.aetherium.arcana.registry.ModAwakenedEntities;
import com.aetherium.arcana.item.SealingDiamondItem;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class SpellManager {

    private static final List<ActiveSpellInstance> ACTIVE = new ArrayList<>();
    private static final List<ActiveSpellInstance> PENDING_ADD = new ArrayList<>();

    private static void scheduleTask(ActiveSpellInstance task) {
        PENDING_ADD.add(task);
    }
    private static int nextCloudVfxId = 1;
    private static int nextStarVfxId = 1;
    private static int nextIceVfxId = 1;
    private static int nextFireVfxId = 1;
    private static int nextRuneVfxId = 1;
    private static int nextIllusionVfxId = 1;
    private static int nextVoodooGroupId = 1;
    private static int nextSolarBeamId = 1;
    private static int nextSolarApocalypseId = 1;
    private static final List<TeslaPylonTask> ACTIVE_PYLONS = new ArrayList<>();
    private static final Map<UUID, FrostLotusTask> ACTIVE_FROST_LOTUSES = new HashMap<>();
    private static final Map<UUID, MoltenBoulderTask> ACTIVE_MOLTEN_BOULDERS = new HashMap<>();
    private static final Map<UUID, KitsuneTagTask> ACTIVE_KITSUNE_TAGS = new HashMap<>();
    private static final Map<UUID, VulnMark> KITSUNE_VULN_MARKS = new HashMap<>();
    private static final Map<UUID, PhoenixFlightTask> ACTIVE_PHOENIX_FLIGHTS = new HashMap<>();
    private static final Map<UUID, TwinInfernoPortalsTask> ACTIVE_INFERNO_PORTALS = new HashMap<>();

    private record VulnMark(UUID casterId, long expireGameTime) {}

    public static void castSpell(ServerLevel level, ServerPlayer player, Spell spell) {
        Vec3 look = player.getLookAngle().normalize();
        Vec3 eyePos = player.getEyePosition();
        Vec3 castOrigin = eyePos.add(look.scale(1.15)).add(0, -0.15, 0);

        WizardProgressionManager.recordCastOnly(player);

        float sigilScale = switch (spell) {
            case INFERNO_VORTEX, PILLARS_OF_GEHENNA, STALACTITE_HAIL, SHATTER_RESONANCE -> 1.45f;
            case METEOR_CATACLYSM, SOLAR_CROWN, GLACIAL_RIFT, WINTERS_DOMAIN, SWARM_OF_LEECHES, GELATINOUS_TITAN, SINGULARITY_WELL, SKY_INVERSION, PYROCLASTIC_FALL, ASHEN_REBIRTH, STARRY_SLUMBER, SUPERCELL_TEMPEST, EARTHQUAKE_FAULT, MONOLITH_CATACLYSM, RIFT_STORM, REALITY_COLLAPSE, CELESTIAL_ORRERY, SUPERNOVA_CONSTELLATION, RUNE_SANCTUM, RUNE_WORD_OF_POWER, GOLEM_FACTORY, GOLEM_COLOSSUS, JUDGMENT_SPEARS, THUNDER_DRAGON_WRATH, MIND_SHATTER, MIRROR_LABYRINTH, HEMORRHAGE_NOVA, NECROPOLIS_OVERLORD, AWAKENED_TEMPEST_FURY, AWAKENED_SOLAR_APOCALYPSE, AWAKENED_FROST_GARDEN, AWAKENED_AGE_OF_WINTER, AWAKENED_PHOENIX_DESCENT, AWAKENED_FALLING_SUN -> 2.0f;
            case SUPERNOVA_RING, GLACIAL_BASTION, CRYO_TETHER, VISCOUS_EMBRACE, ADHESIVE_MIRE, ELASTIC_TRAMPOLINE, ORBITAL_TETHER, ZERO_G_SANCTUARY, GRAVITY_CRUSH, SATURN_RINGS, ASHEN_VEIL, SUFFOCATING_FOG, ASHEN_DECOY, LULLABY_DRIFT, THUNDERHEAD, SUNBREAK_BLESSING, CLOUD_ANVIL, STONE_AEGIS, EARTHEN_RAMPART, BURROW_SURGE, GAIA_HAMMER, DIMENSIONAL_EXILE, NULL_MIRROR, RIFT_TURRET, ANNIHILATION_RAY, CONSTELLATION_BIND, POLARIS_BEACON, ASTRAL_SHIFT, STELLAR_AEGIS, ZODIAC_ALIGNMENT, RUNE_SILENCE, RUNE_WAYPOINT, RUNE_OVERCHARGE, RUNE_RESONANCE, GOLEM_BULWARK, GOLEM_OVERDRIVE, GOLEM_DETONATE, GOLEM_TITAN_PUNCH, TESLA_PYLON, RAILGUN_SURGE, MAGNETIC_POLARITY, BALL_LIGHTNING, MIND_FOG, HYPNOTIC_SLUMBER, PSYCHIC_CAGE, PHANTOM_TROUPE, CURSE_OF_AGONY, CRIMSON_SPEARS, BLOOD_PUPPET, BONE_CATACOMB, AWAKENED_CLOUD_FORM, AWAKENED_THUNDERHEAD, AWAKENED_LULLABY_MIST, AWAKENED_SOLAR_BEAM, AWAKENED_CRYO_PRISMS, AWAKENED_GLACIER_WAVE, AWAKENED_ICEBERG_DROP, AWAKENED_FROST_GUILLOTINE, AWAKENED_EARTH_ERUPTION, AWAKENED_FOX_DASH, AWAKENED_PHOENIX_REBIRTH, AWAKENED_SOLAR_FLARES -> 1.50f;
            default -> 1.0f;
        };
        int sigilType = switch (spell.getSchool()) {
            case ICE -> VfxPayload.TYPE_CAST_SIGIL_ICE;
            case SLIME -> VfxPayload.TYPE_CAST_SIGIL_SLIME;
            case GRAVITY -> VfxPayload.TYPE_CAST_SIGIL_GRAVITY;
            case ASH -> VfxPayload.TYPE_CAST_SIGIL_ASH;
            case CLOUD -> VfxPayload.TYPE_CAST_SIGIL_CLOUD;
            case EARTH -> VfxPayload.TYPE_CAST_SIGIL_EARTH;
            case VOID -> VfxPayload.TYPE_CAST_SIGIL_VOID;
            case STARS -> VfxPayload.TYPE_CAST_SIGIL_STARS;
            case RUNES -> VfxPayload.TYPE_CAST_SIGIL_RUNES;
            case GOLEM -> VfxPayload.TYPE_CAST_SIGIL_GOLEM;
            case LIGHTNING -> VfxPayload.TYPE_CAST_SIGIL_LIGHTNING;
            case ILLUSION -> VfxPayload.TYPE_CAST_SIGIL_ILLUSION;
            case DEATH -> VfxPayload.TYPE_CAST_SIGIL_DEATH;
            case CLOUD_AWAKENED -> VfxPayload.TYPE_CAST_SIGIL_CLOUD_AWAKENED;
            case ICE_AWAKENED -> VfxPayload.TYPE_CAST_SIGIL_ICE_AWAKENED;
            case FIRE_AWAKENED -> VfxPayload.TYPE_CAST_SIGIL_FIRE_AWAKENED;
            default -> VfxPayload.TYPE_CAST_SIGIL;
        };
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

            // ==================== ICE SCHOOL v0.17.1 (8 ORIGINAL MECHANICS) ====================
            case RICOCHET_SHARD -> {
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.15f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.10f, 1.55f);
                scheduleTask(new IceBreathTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_BREATH, castOrigin.x, castOrigin.y, castOrigin.z,
                                player.getId(), 44, 0, 10.5f));
            }
            case FROST_BEACON -> {
                // Вариация под себя срабатывает, когда маг смотрит себе под ноги (look.y < -0.52) или в радиусе 3.2 бл. от себя!
                Vec3 rawAim = raycastGround(level, player, 18.0);
                boolean selfTower = (look.y < -0.52) || (rawAim.distanceTo(player.position()) <= 3.2);
                Vec3 base;
                if (selfTower) {
                    base = snapToSurface(level, player.position());
                } else {
                    Vec3 aim = snapToSurface(level, rawAim);
                    LivingEntity snapEnemy = level.getEntitiesOfClass(LivingEntity.class,
                                    new AABB(aim, aim).inflate(3.2, 3.0, 3.2),
                                    e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(aim)))
                            .orElse(null);
                    base = snapEnemy != null ? snapToSurface(level, snapEnemy.position()) : aim;
                }
                int baseBlockY = (int) Math.floor(base.y);
                int topBlockY = baseBlockY + 4;
                double topSurfaceY = topBlockY + 1.0;
                float height = (float) Math.max(3.5, topSurfaceY - base.y);
                int dur = selfTower ? 120 : 85;

                level.playSound(null, base.x, base.y + 1.0, base.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.45f, 0.72f);
                level.playSound(null, base.x, base.y + 2.0, base.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.18f);
                scheduleTask(new IcePedestalTask(level, player.getUUID(), base, baseBlockY, topBlockY, topSurfaceY, height, dur, selfTower));
                PacketDistributor.sendToPlayersNear(level, null, base.x, base.y, base.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_BEACON, base.x, base.y, base.z,
                                selfTower ? 1.0 : 0.0, dur, height, 1.0f));
            }
            case GLACIAL_BASTION -> {
                Vec3 flatDir = flatDirection(look);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 75, 0, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 75, 0, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.25f, 0.85f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.40f, 1.05f);
                scheduleTask(new FrostHalberdTask(level, player.getUUID(), player.position(), flatDir));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_HALBERD_SWEEP, player.getX(), player.getY() + 0.95, player.getZ(),
                                flatDir.x, 16, flatDir.z, 5.4f));
            }
            case STALACTITE_HAIL -> {
                // «Ледяной Обстрел»: 7 вращающихся магических кругов за спиной выпускают залп из 14 сосулек!
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.55f);
                scheduleTask(new IceBarrageTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.4, player.getZ(), 128.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_BARRAGE_PORTALS, player.getX(), player.getY() + 1.4, player.getZ(),
                                player.getId(), 38, 0, 1.0f));
            }
            case CRYO_TETHER -> {
                Vec3 flatDir = flatDirection(look);
                double pitchSlope = Math.max(-0.34, Math.min(0.34, look.y));
                Vec3 bridgeDir = new Vec3(flatDir.x, pitchSlope, flatDir.z).normalize();
                Vec3 bridgeStart = player.position().add(flatDir.scale(1.6)).add(0, -0.05, 0);
                FreezeManager.grantFallProtection(player, 180);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.35f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.30f, 1.45f);
                scheduleTask(new FrostBridgeTask(level, player.getUUID(), bridgeStart, bridgeDir));
                PacketDistributor.sendToPlayersNear(level, null, bridgeStart.x, bridgeStart.y, bridgeStart.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_BRIDGE, bridgeStart.x, bridgeStart.y, bridgeStart.z,
                                bridgeDir.x, bridgeDir.y, bridgeDir.z, 140.0f));
            }
            case SHATTER_RESONANCE -> {
                Vec3 flatDir = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.45f, 1.42f);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.50f);
                scheduleTask(new FrostDominoTask(level, player.getUUID(), player.position().add(0, 0.85, 0), flatDir));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.85, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_SHATTER_WAVE, player.getX(), player.getY() + 0.85, player.getZ(),
                                flatDir.x, flatDir.y, flatDir.z, 1.15f));
            }
            case GLACIAL_RIFT -> {
                Vec3 flatDir = flatDirection(look);
                Vec3 start = snapToSurface(level, player.position().add(flatDir.scale(2.0)));
                level.playSound(null, start.x, start.y, start.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.55f, 0.62f);
                level.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.45f, 0.68f);
                scheduleTask(new GlacialRiftTask(level, player.getUUID(), start, flatDir));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_GLACIAL_RIFT, start.x, start.y, start.z,
                                flatDir.x, flatDir.y, flatDir.z, 16.0f));
            }
            case WINTERS_DOMAIN -> {
                Vec3 center = snapToSurface(level, player.position());
                level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.65f, 0.72f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.65f, 0.78f);
                scheduleTask(new AbsoluteZeroTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_WINTERS_DOMAIN, center.x, center.y, center.z, 0, 112, 0, 9.5f));
            }
            // ==================== EPIC SLIME SPELLS ====================
            case STICKY_GLOB -> {
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.15f, 1.1f);
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 0.85f, 1.3f);
                Vec3 vel = look.scale(1.15).add(0, 0.22, 0);
                ACTIVE.add(new StickyGlobTask(level, player.getUUID(), castOrigin, vel));
            }
            case SLIME_GLIDE -> {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 95, 2, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 1.4f);
                ACTIVE.add(new SlimeGlideTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.2, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_GLIDE_TRAIL, player.getX(), player.getY() + 0.2, player.getZ(),
                                player.getId(), 90, 0, 1.0f));
            }
            case PARASITE_OOZE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.3f, 1.15f);
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.0f, 1.2f);
                ACTIVE.add(new ParasiteSwarmTask(level, player.getUUID(), castOrigin, 3, 14.0, 100, false));
            }
            case ADHESIVE_MIRE -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.4f, 0.7f);
                ACTIVE.add(new AdhesiveMireTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_MIRE, target.x, target.y, target.z, 0, 110, 0, 5.8f));
            }
            case ELASTIC_TRAMPOLINE -> {
                Vec3 target = raycastGround(level, player, 14.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.4f, 0.9f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.2f, 0.8f);
                ACTIVE.add(new ElasticTrampolineTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_TRAMPOLINE, target.x, target.y, target.z, 0, 140, 0, 2.8f));
            }
            case VISCOUS_EMBRACE -> {
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 75, 1, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.4f, 0.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.3f, 0.85f);
                ACTIVE.add(new ViscousEmbraceTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_VISCOUS_EMBRACE, player.getX(), player.getY() + 1.0, player.getZ(),
                                player.getId(), 70, 0, 3.3f));
            }
            case SWARM_OF_LEECHES -> {
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.6f, 0.75f);
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.3f, 0.9f);
                ACTIVE.add(new ParasiteSwarmTask(level, player.getUUID(), player.position().add(0, 1.1, 0), 7, 16.5, 120, true));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.8, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, player.getX(), player.getY() + 0.8, player.getZ(), 0, 1, 0, 1.7f));
            }
            case GELATINOUS_TITAN -> {
                Vec3 target = raycastGround(level, player, 20.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.8f, 0.55f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.6f, 0.6f);
                ACTIVE.add(new GelatinousTitanTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_GELATINOUS_TITAN, target.x, target.y, target.z, 0, 100, 0, 7.5f));
            }
            // ==================== MYTHIC GRAVITY SPELLS ====================
            case GRAV_PULSE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.55f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, 0.7f);
                ACTIVE.add(new GravPulseTask(level, player.getUUID(), castOrigin, look));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_GRAV_PULSE_WAVE, castOrigin.x, castOrigin.y, castOrigin.z,
                                look.x, look.y, look.z, 1.0f));
            }
            case ZERO_G_DRIFT -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.4f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 0.8f);
                ACTIVE.add(new ZeroGDriftTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.9, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_ZERO_G_DRIFT_TRAIL, player.getX(), player.getY() + 0.9, player.getZ(),
                                player.getId(), 100, 0, 1.0f));
            }
            case ORBITAL_TETHER -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 0.75f);
                ACTIVE.add(new OrbitalTetherTask(level, player.getUUID()));
            }
            case ZERO_G_SANCTUARY -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 0.85f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5f, 0.65f);
                ACTIVE.add(new ZeroGSanctuaryTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_ZERO_G_SANCTUARY, target.x, target.y, target.z, 0, 130, 0, 6.5f));
            }
            case GRAVITY_CRUSH -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y + 4.0, target.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.1f, 0.55f);
                ACTIVE.add(new GravityCrushTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_GRAVITY_CRUSH, target.x, target.y, target.z, 0, 22, 0, 6.2f));
            }
            case SATURN_RINGS -> {
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 1.1f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 0.9f);
                ACTIVE.add(new SaturnRingsTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.1, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_SATURN_RINGS, player.getX(), player.getY() + 1.1, player.getZ(),
                                player.getId(), 120, 0, 5.4f));
            }
            case SINGULARITY_WELL -> {
                Vec3 target = raycastGround(level, player, 24.0).add(0, 3.2, 0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 0.65f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 0.55f);
                ACTIVE.add(new SingularityWellTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_BLACK_HOLE, target.x, target.y, target.z, 0, 100, 0, 1.0f));
            }
            case SKY_INVERSION -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.8f, 1.15f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5f, 0.6f);
                ACTIVE.add(new SkyInversionTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_SKY_INVERSION, target.x, target.y, target.z, 0, 96, 0, 10.0f));
            }
            // ==================== ASH SCHOOL SPELLS ====================
            case CINDER_MARK -> {
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 1.5f);
                level.playSound(null, player.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 1.2f, 1.1f);
                Vec3 end = eyePos.add(look.scale(15.0));
                BlockHitResult bHit = level.clip(new ClipContext(eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 tip = bHit.getType() == HitResult.Type.MISS ? end : bHit.getLocation();

                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_CINDER_STREAM, castOrigin.x, castOrigin.y, castOrigin.z,
                                tip.x, tip.y, tip.z, 1.0f));
                ACTIVE.add(new CinderMarkTask(level, player.getUUID(), castOrigin, tip));
            }
            case ASHEN_VEIL -> {
                Vec3 center = player.position();
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 95, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 95, 1, false, true));
                level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.1f, 0.85f);
                ACTIVE.add(new AshCloudTask(level, player.getUUID(), center, 5.2, 90, false));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_CLOUD, center.x, center.y, center.z, 0, 90, 0, 5.2f));
            }
            case SMOLDER_SURGE -> {
                Vec3 start = player.position().add(0, 0.9, 0);
                Vec3 rawDest = eyePos.add(look.scale(9.2));
                BlockHitResult hit = level.clip(new ClipContext(eyePos, rawDest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 dest = hit.getType() == HitResult.Type.MISS ? rawDest : hit.getLocation().subtract(look.scale(0.85));
                Vec3 safeGround = snapToSurface(level, dest);
                if (Math.abs(safeGround.y - dest.y) <= 3.0) dest = safeGround.add(0, 0.15, 0);

                // Пробиваем и помечаем всех врагов на линии блинка!
                Vec3 delta = dest.subtract(start);
                int steps = Math.max(4, (int) Math.ceil(delta.length()));
                Set<UUID> hitIds = new HashSet<>();
                for (int i = 0; i <= steps; i++) {
                    Vec3 pt = start.lerp(dest.add(0, 0.9, 0), (double) i / steps);
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(2.0),
                            ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
                        if (hitIds.add(e.getUUID())) {
                            dealAshMagicDamage(level, player.getUUID(), e, 7.0f, true, true, "smolder_surge", 3);
                        }
                    }
                }

                player.teleportTo(dest.x, dest.y, dest.z);
                player.fallDistance = 0.0f;
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, false, false));
                level.playSound(null, start.x, start.y, start.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 1.1f);
                level.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.7f);

                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SMOLDER_BLINK, start.x, start.y, start.z, dest.x, dest.y + 0.9, dest.z, 1.0f));
            }
            case CINDER_DETONATE -> {
                Vec3 center = player.position().add(0, 0.9, 0);
                List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(14.5),
                        e -> e.isAlive() && !e.getUUID().equals(player.getUUID()));
                int popped = 0;
                for (LivingEntity e : nearby) {
                    if (AshManager.consumeCinderMark(level, e)) {
                        popped++;
                        Vec3 ePos = e.position();
                        dealAshMagicDamage(level, player.getUUID(), e, 13.5f, false, true, "cinder_detonate", 12);
                        e.igniteForSeconds(3.0f);
                        level.playSound(null, ePos.x, ePos.y + 0.8, ePos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 1.25f);
                        PacketDistributor.sendToPlayersNear(level, null, ePos.x, ePos.y, ePos.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_CINDER_PILLAR, ePos.x, ePos.y, ePos.z, 0, 1, 0, 1.35f));

                        // Слепота и урон по соседям в 3.8 бл.
                        for (LivingEntity splash : level.getEntitiesOfClass(LivingEntity.class, new AABB(ePos, ePos).inflate(3.8),
                                ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()) && !ent.getUUID().equals(e.getUUID()))) {
                            dealAshMagicDamage(level, player.getUUID(), splash, 5.0f, false, true, "cinder_detonate", 2);
                        }
                    }
                }
                if (popped == 0) {
                    // Если меток не было — накладываем Тлеющие Метки вокруг мага на 7 бл.!
                    level.playSound(null, center.x, center.y, center.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.95f);
                    PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 80.0,
                            new VfxPayload(VfxPayload.TYPE_ASH_BURST, center.x, center.y, center.z, 0, 1, 0, 1.6f));
                    for (LivingEntity e : nearby) {
                        if (e.position().distanceTo(center) <= 7.2) {
                            dealAshMagicDamage(level, player.getUUID(), e, 4.5f, true, false, "cinder_detonate", 1);
                        }
                    }
                }
            }
            case SUFFOCATING_FOG -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.3f, 0.65f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 1.4f, 0.8f);
                ACTIVE.add(new AshCloudTask(level, player.getUUID(), target, 6.5, 120, true));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_CLOUD, target.x, target.y, target.z, 0, 120, 0, 6.5f));
            }
            case ASHEN_DECOY -> {
                Vec3 decoyPos = player.position();
                Vec3 backDir = new Vec3(-look.x, 0, -look.z);
                backDir = backDir.lengthSqr() < 1e-4 ? new Vec3(0, 0, -1) : backDir.normalize();
                player.setDeltaMovement(backDir.x * 1.15, 0.35, backDir.z * 1.15);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 80, 0, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true));

                level.playSound(null, decoyPos.x, decoyPos.y, decoyPos.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.1f, 1.2f);
                ACTIVE.add(new AshenDecoyTask(level, player.getUUID(), decoyPos));
                PacketDistributor.sendToPlayersNear(level, null, decoyPos.x, decoyPos.y, decoyPos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_DECOY, decoyPos.x, decoyPos.y, decoyPos.z, 0, 100, 0, 1.0f));
            }
            case PYROCLASTIC_FALL -> {
                Vec3 target = raycastGround(level, player, 24.0);
                level.playSound(null, target.x, target.y + 6.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.1f, 0.6f);
                level.playSound(null, target.x, target.y + 4.0, target.z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 1.6f, 0.7f);
                ACTIVE.add(new PyroclasticFallTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_PYROCLASTIC_FALL, target.x, target.y, target.z, 0, 110, 0, 9.0f));
            }
            case ASHEN_REBIRTH -> {
                AshManager.activateRebirth(level, player, 160); // 8.0 сек защиты от смерти!
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 170, 0, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.15f);
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.0f, 0.85f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.8, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_BURST, player.getX(), player.getY() + 0.8, player.getZ(), 0, 1, 0, 1.5f));
            }

            // ==================== RARE CLOUD SCHOOL SPELLS ====================
            case CUMULUS_STRIKE -> {
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.2f, 0.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.65f, 1.55f);
                Vec3 velocity = look.scale(1.38);
                ACTIVE.add(new CumulusStrikeTask(level, player.getUUID(), castOrigin, velocity));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_CUMULUS_STRIKE, castOrigin.x, castOrigin.y, castOrigin.z,
                                velocity.x, velocity.y, velocity.z, 1.0f));
            }
            case LULLABY_DRIFT -> {
                Vec3 target = raycastGround(level, player, 16.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.35f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.15f);
                ACTIVE.add(new LullabyDriftTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_LULLABY_CLOUD, target.x, target.y, target.z, 0, 100, 0, 5.2f));
            }
            case NIMBUS_RIDE -> {
                CloudManager.grantFallProtection(player, 190);
                Vec3 launchPos = player.position();
                Vec3 flat = flatDirection(look);
                // Мощный высокий прыжок вверх на сжатой облачной подушке (~6.5 бл. в высоту!)
                player.setDeltaMovement(flat.x * 0.25, 1.18, flat.z * 0.25);
                player.fallDistance = 0.0f;
                player.hurtMarked = true;

                // Лёгкая воздушная волна при отталкивании отодвигает врагов вплотную
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(launchPos, launchPos).inflate(3.5, 2.5, 3.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
                    Vec3 out = e.position().subtract(launchPos);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? flat : h.normalize();
                    e.setDeltaMovement(h.x * 0.75, 0.35, h.z * 0.75);
                    e.hurtMarked = true;
                }

                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.75f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.2f, 0.62f);
                ACTIVE.add(new NimbusRideTask(level, player.getUUID(), launchPos.y));
                PacketDistributor.sendToPlayersNear(level, null, launchPos.x, launchPos.y, launchPos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_NIMBUS_RIDE, launchPos.x, launchPos.y, launchPos.z,
                                player.getId(), 66, 0, 1.0f));
            }
            case THUNDERHEAD -> {
                Vec3 target = raycastGround(level, player, 18.0);
                Vec3 cloudPos = target.add(0, 6.4, 0);
                int cid = nextCloudVfxId++;
                level.playSound(null, cloudPos.x, cloudPos.y, cloudPos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.95f, 1.15f);
                ACTIVE.add(new ThunderheadTask(level, player.getUUID(), cloudPos, cid));
                PacketDistributor.sendToPlayersNear(level, null, cloudPos.x, cloudPos.y, cloudPos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_THUNDERHEAD, cloudPos.x, cloudPos.y, cloudPos.z, cid, 140, 0, 1.0f));
            }
            case SUNBREAK_BLESSING -> {
                CloudManager.applySunBlessing(level, player, 115);
                CloudManager.grantFallProtection(player, 130);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.DARKNESS);
                player.heal(5.0f);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 115, 1, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.15f);
                ACTIVE.add(new SunbreakBlessingTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY(), player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_SUNBREAK_BLESSING, player.getX(), player.getY(), player.getZ(),
                                player.getId(), 110, 0, 4.2f));
            }
            case CLOUD_ANVIL -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y + 6.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 0.72f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.0f, 0.75f);
                ACTIVE.add(new CloudAnvilTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_ANVIL, target.x, target.y, target.z, 0, 44, 0, 5.5f));
            }
            case STARRY_SLUMBER -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4f, 1.1f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.55f);
                ACTIVE.add(new StarrySlumberTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_STARRY_SLUMBER, target.x, target.y, target.z, 0, 130, 0, 9.5f));
            }
            case SUPERCELL_TEMPEST -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y + 6.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.6f, 0.78f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.85f, 1.25f);
                ACTIVE.add(new SupercellTempestTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_SUPERCELL_TEMPEST, target.x, target.y, target.z, 0, 130, 0, 11.0f));
            }

            // ==================== COMMON EARTH SCHOOL SPELLS ====================
            case BOULDER_TOSS -> {
                level.playSound(null, player.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.2f, 0.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.9f, 0.75f);
                Vec3 vel = new Vec3(look.x * 1.12, Math.max(-0.25, look.y * 0.95 + 0.24), look.z * 1.12);
                ACTIVE.add(new BoulderTossTask(level, player.getUUID(), castOrigin, vel));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_BOULDER, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, 0.88f));
            }
            case TECTONIC_SPIKE -> {
                Vec3 flatDir = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.2f, 0.68f);
                level.playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.9f, 0.72f);
                ACTIVE.add(new TectonicSpikeTask(level, player.getUUID(), player.position(), flatDir));
            }
            case STONE_AEGIS -> {
                EarthManager.applyAegis(level, player, 130); // 6.5 сек (-40% урона, анти-кб, сейсмический контрудар)
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 130, 1, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.85f, 0.75f);
                level.playSound(null, player.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.25f, 0.65f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 0.3, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, player.getX(), player.getY() + 0.3, player.getZ(), 0, 1, 0, 1.65f));
            }
            case EARTHEN_RAMPART -> {
                Vec3 flatDir = flatDirection(look);
                Vec3 wallCenter = snapToSurface(level, player.position().add(flatDir.scale(3.6)));
                level.playSound(null, wallCenter.x, wallCenter.y, wallCenter.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.35f, 0.58f);
                level.playSound(null, wallCenter.x, wallCenter.y, wallCenter.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.9f, 0.62f);
                ACTIVE.add(new EarthenRampartTask(level, player.getUUID(), wallCenter, flatDir));
                PacketDistributor.sendToPlayersNear(level, null, wallCenter.x, wallCenter.y, wallCenter.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_RAMPART, wallCenter.x, wallCenter.y, wallCenter.z,
                                flatDir.x, 110, flatDir.z, 1.0f));
            }
            case BURROW_SURGE -> {
                Vec3 flatDir = flatDirection(look);
                EarthManager.setBurrowing(level, player, 22);
                level.playSound(null, player.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.35f, 0.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.2f, 0.60f);
                ACTIVE.add(new BurrowSurgeTask(level, player.getUUID(), flatDir));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY(), player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_BURROW, player.getX(), player.getY(), player.getZ(),
                                player.getId(), 22, 0, 1.0f));
            }
            case GAIA_HAMMER -> {
                Vec3 flatDir = flatDirection(look);
                Vec3 impact = snapToSurface(level, player.position().add(flatDir.scale(4.6)));
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.25f, 0.58f);
                level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.2f, 0.55f);
                ACTIVE.add(new GaiaHammerTask(level, player.getUUID(), player.position(), impact, flatDir));
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_GAIA_HAMMER, impact.x, impact.y, impact.z,
                                flatDir.x, 28, flatDir.z, 1.0f));
            }
            case EARTHQUAKE_FAULT -> {
                Vec3 target = raycastGround(level, player, 18.0);
                EarthManager.applyAegis(level, player, 120);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.15f, 0.62f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.35f, 0.55f);
                ACTIVE.add(new EarthquakeFaultTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_EARTHQUAKE_FAULT, target.x, target.y, target.z, 0, 120, 0, 10.5f));
            }
            case MONOLITH_CATACLYSM -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.25f, 0.55f);
                level.playSound(null, target.x, target.y, target.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.5f, 0.50f);
                ACTIVE.add(new MonolithCataclysmTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_MONOLITH_CATACLYSM, target.x, target.y, target.z, 0, 130, 0, 9.5f));
            }

            // ==================== MYTHIC VOID SCHOOL SPELLS ====================
            case RIFT_SLASH -> {
                Vec3 start = castOrigin.add(look.scale(0.6));
                Vec3 end = start.add(look.scale(11.5));
                BlockHitResult blockHit = level.clip(new ClipContext(eyePos, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (blockHit.getType() != HitResult.Type.MISS) {
                    end = blockHit.getLocation();
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.1f, 1.55f);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 0.65f);
                ACTIVE.add(new RiftSlashTask(level, player.getUUID(), start, end));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_RIFT_SLASH, start.x, start.y, start.z, end.x, end.y, end.z, 1.0f));
            }
            case VOID_BLINK -> {
                // Если игрок УЖЕ в Измерении Пустоты — повторный каст сразу открывает Портал Выхода!
                if (VoidManager.isInVoidRealm(player) || level.dimension().equals(VoidManager.VOID_REALM_KEY)) {
                    VoidManager.requestExitVoidRealm(player.getUUID());
                    break;
                }

                Vec3 flat = flatDirection(look);
                Vec3 gateGround = snapToSurface(level, player.position().add(flat.scale(2.55)));
                Vec3 entryPortalPos = gateGround.add(0, 1.55, 0);

                level.playSound(null, entryPortalPos.x, entryPortalPos.y, entryPortalPos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.65f, 1.38f);
                level.playSound(null, entryPortalPos.x, entryPortalPos.y, entryPortalPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.15f, 0.68f);

                player.displayClientMessage(
                        Component.literal("✦ Проход в Разлом Пустоты открыт — шагните внутрь!")
                                .withStyle(ChatFormatting.LIGHT_PURPLE), true);

                // Ставим высокий 3D-проход в Разлом прямо перед игроком (ждёт до 7 сек., пока вы в него зайдёте!)
                PacketDistributor.sendToPlayersNear(level, null, entryPortalPos.x, entryPortalPos.y, entryPortalPos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_PORTAL_GATE,
                                entryPortalPos.x, entryPortalPos.y, entryPortalPos.z,
                                flat.x, 140, flat.z, 1.15f));

                scheduleTask(new VoidDimensionWalkTask(level, player.getUUID(), entryPortalPos, flat));
            }
            case DIMENSIONAL_EXILE -> {
                Vec3 target = raycastGround(level, player, 18.0);
                level.playSound(null, target.x, target.y + 0.8, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.55f, 1.45f);
                level.playSound(null, target.x, target.y + 0.8, target.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 0.55f);
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 0.6, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BURST, target.x, target.y + 0.6, target.z, 0, 1, 0, 2.5f));

                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(4.5, 3.5, 4.5),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && e.position().distanceTo(target) <= 4.7)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                        .limit(4)
                        .toList();
                for (LivingEntity v : victims) {
                    VoidManager.exileEntity(level, v, player.getUUID(), 70);
                    WizardProgressionManager.grantCombatXp(player, "dimensional_exile", v, false, 3);
                }
            }
            case NULL_MIRROR -> {
                VoidManager.applyNullMirror(level, player, 110); // 5.5 сек чёрной отражающей призмы!
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.55f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.2f, 0.68f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BURST, player.getX(), player.getY() + 1.0, player.getZ(), 0, 1, 0, 1.45f));
            }
            case RIFT_TURRET -> {
                Vec3 center = raycastGround(level, player, 16.0);
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 0.65f);
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 0.72f);
                ACTIVE.add(new RiftTurretTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_RIFT_TURRET, center.x, center.y, center.z, 0, 120, 0, 1.0f));
            }
            case ANNIHILATION_RAY -> {
                Vec3 rayStart = eyePos.add(look.scale(1.6)).add(0, -0.1, 0);
                Vec3 rayEnd = rayStart.add(look.scale(18.0));
                BlockHitResult blockHit = level.clip(new ClipContext(eyePos, rayEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (blockHit.getType() != HitResult.Type.MISS) {
                    rayEnd = blockHit.getLocation();
                }
                level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.75f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.4f, 0.62f);
                ACTIVE.add(new AnnihilationRayTask(level, player.getUUID(), rayStart, rayEnd));
                PacketDistributor.sendToPlayersNear(level, null, rayStart.x, rayStart.y, rayStart.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_ANNIHILATION_RAY, rayStart.x, rayStart.y, rayStart.z,
                                rayEnd.x, rayEnd.y, rayEnd.z, 1.0f));
            }
            case RIFT_STORM -> {
                Vec3 target = snapToSurface(level, raycastGround(level, player, 20.0));
                level.playSound(null, target.x, target.y + 0.5, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.90f, 0.72f);
                level.playSound(null, target.x, target.y + 0.5, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.15f, 0.65f);
                level.playSound(null, target.x, target.y + 0.5, target.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4f, 0.55f);

                scheduleTask(new VoidEruptionTask(level, player.getUUID(), target, player.position(), flatDirection(look)));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_ERUPTION, target.x, target.y, target.z, 0, 62, 0, 5.5f));
            }
            case REALITY_COLLAPSE -> {
                Vec3 target = raycastGround(level, player, 22.0);
                level.playSound(null, target.x, target.y + 2.0, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.2f, 0.65f);
                level.playSound(null, target.x, target.y + 2.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.3f, 0.55f);
                ACTIVE.add(new RealityCollapseTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_REALITY_COLLAPSE, target.x, target.y, target.z, 0, 116, 0, 11.0f));
            }

            // ==================== EPIC STAR SCHOOL SPELLS (v0.14.1 FULL REDESIGN) ====================
            case STAR_MARK_DART -> {
                // «Лук Стрельца»: перед игроком материализуется 3D-лук, 3 раза натягивающий тетиву и стреляющий по прицелу!
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, 1.55f);
                scheduleTask(new CelestialBowTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.2, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_CELESTIAL_BOW, player.getX(), player.getY() + 1.2, player.getZ(),
                                player.getId(), 38, 0, 1.0f));
            }
            case CONSTELLATION_BIND -> {
                // «Звёздная Туманность»: дрейфующее вперёд космическое облако-инкубатор, гасящее снаряды и рождающее звёзды!
                Vec3 flat = flatDirection(look);
                Vec3 startPos = snapToSurface(level, player.position().add(flat.scale(3.0))).add(0, 1.6, 0);
                Vec3 driftVel = flat.scale(0.085);
                level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.45f);
                level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.15f);
                scheduleTask(new StarNebulaTask(level, player.getUUID(), startPos, driftVel));
                PacketDistributor.sendToPlayersNear(level, null, startPos.x, startPos.y, startPos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_NEBULA, startPos.x, startPos.y, startPos.z,
                                driftVel.x, 100, driftVel.z, 4.4f));
            }
            case POLARIS_BEACON -> {
                // «Нить Судьбы»: связывает 2 врагов упругой Нитью Созвездия (поводок + 55% зеркальный перенос урона!)
                Vec3 aim = raycastGround(level, player, 18.0);
                List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, new AABB(aim, aim).inflate(9.5, 6.0, 9.5),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(aim)))
                        .toList();

                if (candidates.size() >= 2) {
                    LivingEntity a = candidates.get(0);
                    LivingEntity b = candidates.get(1);
                    StarManager.linkFateTether(level, a, b, player.getUUID(), 110);
                    Vec3 pa = a.position().add(0, a.getBbHeight() * 0.55, 0);
                    Vec3 pb = b.position().add(0, b.getBbHeight() * 0.55, 0);
                    level.playSound(null, pa.x, pa.y, pa.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 1.45f);
                    PacketDistributor.sendToPlayersNear(level, null, pa.x, pa.y, pa.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_STAR_LINK_PULSE, pa.x, pa.y, pa.z, pb.x, pb.y, pb.z, 1.45f));
                    dealStarMagicDamage(level, player.getUUID(), a, 5.5f, true, false, "polaris_beacon", 3);
                    dealStarMagicDamage(level, player.getUUID(), b, 5.5f, true, false, "polaris_beacon", 3);
                } else if (candidates.size() == 1) {
                    // Если враг один — приковываем его к Звёздному Якорю на 3с и вешаем Метку!
                    LivingEntity solo = candidates.get(0);
                    StarManager.applyConstellationBind(level, solo, 60);
                    Vec3 ps = solo.position().add(0, solo.getBbHeight() * 0.55, 0);
                    level.playSound(null, ps.x, ps.y, ps.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.35f);
                    PacketDistributor.sendToPlayersNear(level, null, ps.x, ps.y, ps.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_STAR_BURST, ps.x, ps.y, ps.z, 0, 1, 0, 1.85f));
                    dealStarMagicDamage(level, player.getUUID(), solo, 9.5f, true, true, "polaris_beacon", 3);
                } else {
                    player.displayClientMessage(Component.literal("✦ Наведите Нить Судьбы ближе к врагам!").withStyle(ChatFormatting.YELLOW), true);
                }
            }
            case ASTRAL_SHIFT -> {
                // «Астральная Рокировка»: мгновенный обмен местами с целью под прицелом (до 22 бл.)!
                LivingEntity swapTarget = findEntityAlongLook(level, player, 22.0, 2.4);
                Vec3 playerOld = player.position();
                if (swapTarget != null) {
                    Vec3 enemyOld = swapTarget.position();
                    Vec3 safeForPlayer = findGuaranteedSafePos(level, player, enemyOld.x, enemyOld.y, enemyOld.z);
                    Vec3 safeForEnemy = findGuaranteedSafePos(level, swapTarget, playerOld.x, playerOld.y, playerOld.z);

                    StarManager.grantSwapInvuln(player, 18); // 0.9 сек неуязвимости!
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, true));
                    player.teleportTo(safeForPlayer.x, safeForPlayer.y, safeForPlayer.z);
                    player.fallDistance = 0.0f;
                    player.hurtMarked = true;

                    swapTarget.teleportTo(safeForEnemy.x, safeForEnemy.y, safeForEnemy.z);
                    swapTarget.fallDistance = 0.0f;
                    swapTarget.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1, false, false));
                    StarManager.applyConstellationBind(level, swapTarget, 50);
                    dealStarMagicDamage(level, player.getUUID(), swapTarget, 6.5f, true, true, "astral_shift", 4);
                    // Оставляем Звёздное Эхо на вашем старом месте: через 0.6 сек. взрывается прямо на враге!
                    scheduleTask(new AstralEchoDetonateTask(level, player.getUUID(), safeForEnemy.add(0, 0.9, 0)));

                    level.playSound(null, safeForPlayer.x, safeForPlayer.y + 1.0, safeForPlayer.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 1.45f);
                    level.playSound(null, safeForEnemy.x, safeForEnemy.y + 1.0, safeForEnemy.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.3f, 1.35f);
                    PacketDistributor.sendToPlayersNear(level, null, safeForPlayer.x, safeForPlayer.y + 1.0, safeForPlayer.z, 128.0,
                            new VfxPayload(VfxPayload.TYPE_ASTRAL_SWAP,
                                    playerOld.x, playerOld.y + 1.0, playerOld.z,
                                    enemyOld.x, enemyOld.y + 1.0, enemyOld.z, 1.0f));
                } else {
                    // Запасной режим, если под прицелом нет моба: астральный рывок на 10 бл. + оглушающая звезда позади!
                    Vec3 dest = findSafeBlinkTarget(level, player, 10.0);
                    StarManager.grantSwapInvuln(player, 16);
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 1, false, true));
                    player.teleportTo(dest.x, dest.y, dest.z);
                    player.fallDistance = 0.0f;
                    player.hurtMarked = true;

                    level.playSound(null, dest.x, dest.y + 1.0, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.15f, 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, dest.x, dest.y + 1.0, dest.z, 128.0,
                            new VfxPayload(VfxPayload.TYPE_ASTRAL_SWAP,
                                    playerOld.x, playerOld.y + 1.0, playerOld.z,
                                    dest.x, dest.y + 1.0, dest.z, 0.9f));
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(playerOld, playerOld).inflate(4.5, 3.0, 4.5),
                            ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
                        StarManager.applyConstellationBind(level, e, 40);
                        dealStarMagicDamage(level, player.getUUID(), e, 6.0f, true, true, "astral_shift", 2);
                    }
                }
            }
            case STELLAR_AEGIS -> {
                // «Созвездие-Ловушка»: чертит лазерный 3-звёздный треугольник, не пускающий врагов наружу, и смыкает вершины в финале!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 18.0));
                float yaw = (float) Math.atan2(look.z, look.x);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.25f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.95f, 1.55f);
                scheduleTask(new ConstellationCageTask(level, player.getUUID(), center, yaw));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CONSTELLATION_CAGE, center.x, center.y, center.z,
                                yaw, 90, 0, 6.2f));
            }
            case ZODIAC_ALIGNMENT -> {
                // «Двойная Звезда»: Голубой Гигант и Золотой Карлик летят за вашим прицелом и сталкиваются в Килоновой ([Shift] или финал)!
                int vfxId = nextStarVfxId++;
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.55f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.35f);
                scheduleTask(new BinaryStarTask(level, player.getUUID(), castOrigin, vfxId));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BINARY_STAR_UPDATE, castOrigin.x, castOrigin.y, castOrigin.z,
                                vfxId, 74, 0, 1.0f));
            }
            case CELESTIAL_ORRERY -> {
                // «Звездопад Судьбы»: ПОЛНОСТЬЮ УПРАВЛЯЕМЫЙ ИГРОКОМ ЗВЕЗДОПАД НА 5.5 СЕК. (води прицелом по карте до 32 бл.!)
                int vfxId = nextStarVfxId++;
                Vec3 startCursor = snapToSurface(level, raycastGround(level, player, 32.0));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.4f, 1.35f);
                level.playSound(null, startCursor.x, startCursor.y + 1.0, startCursor.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.25f);
                scheduleTask(new StarfallControllerTask(level, player.getUUID(), startCursor, vfxId));
                PacketDistributor.sendToPlayersNear(level, null, startCursor.x, startCursor.y, startCursor.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_STARFALL_CURSOR, startCursor.x, startCursor.y, startCursor.z,
                                vfxId, 114, 0, 3.6f));
            }
            case SUPERNOVA_CONSTELLATION -> {
                // «Пульсар-Маяк»: Нейтронная Звезда в туманности с 4 вращающимися 14-бл. лучами + финальный квазар в точку взгляда!
                Vec3 target = snapToSurface(level, raycastGround(level, player, 22.0));
                level.playSound(null, target.x, target.y + 2.0, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95f, 1.45f);
                level.playSound(null, target.x, target.y + 2.0, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.45f, 1.15f);
                scheduleTask(new PulsarBeaconTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_PULSAR, target.x, target.y, target.z, 0, 108, 0, 14.0f));
            }

            // ==================== SECRET RUNE SCHOOL SPELLS (v0.16.1 FULL OVERHAUL) ====================
            case RUNE_MINE -> {
                // 1. «Рунный Топор»: крутящийся 3D-топор со случайной руной: 0=Огненный, 1=Ледяной, 2=Бритвенный!
                int variant = level.random.nextInt(3);
                double speed = (variant == 2) ? 2.10 : 1.58;
                Vec3 vel = look.scale(speed);
                if (variant == 0) {
                    level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.05f, 1.15f);
                    player.displayClientMessage(Component.literal("✦ Рунный Топор: 🔥 Огненная Руна!").withStyle(ChatFormatting.GOLD), true);
                } else if (variant == 1) {
                    level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.15f, 1.45f);
                    player.displayClientMessage(Component.literal("✦ Рунный Топор: ❄ Ледяная Руна!").withStyle(ChatFormatting.AQUA), true);
                } else {
                    level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.85f, 1.75f);
                    player.displayClientMessage(Component.literal("✦ Рунный Топор: ⚔ Невероятная Острота!").withStyle(ChatFormatting.GREEN), true);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.05f, 0.90f);
                scheduleTask(new RuneAxeTask(level, player.getUUID(), castOrigin, vel, variant));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_AXE, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, (float) variant));
            }
            case RUNE_WARD -> {
                // 2. «Руна Оцепенения»: 3D-рунические цепи намертво сковывают до 4 врагов на 3.5 сек.!
                Vec3 target = snapToSurface(level, raycastGround(level, player, 20.0));
                level.playSound(null, target.x, target.y + 0.5, target.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.95f, 1.45f);
                level.playSound(null, target.x, target.y + 0.5, target.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 1.15f);

                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(5.8, 4.0, 5.8),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && e.position().distanceTo(target) <= 6.0)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(target)))
                        .limit(4)
                        .toList();

                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_CHAINS, target.x, target.y, target.z, 0, 70, 0, 5.5f));

                for (LivingEntity v : victims) {
                    RuneManager.applyPetrifyChains(level, v, 70);
                    dealRuneMagicDamage(level, player.getUUID(), v, 5.0f, true, "rune_ward", 3);
                    Vec3 vp = v.position().add(0, v.getBbHeight() * 0.5, 0);
                    PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_BEAM, target.x, target.y + 0.3, target.z, vp.x, vp.y, vp.z, 1.0f));
                }
            }
            case RUNE_SILENCE -> {
                // 3. «Руна Зеркала»: 3D-Рунический Щит 5.5 сек. движется прямо перед взглядом мага, отражая снаряды x2!
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.25f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.55f);
                scheduleTask(new RuneMirrorShieldTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.2, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_MIRROR_FOLLOW, player.getX(), player.getY() + 1.2, player.getZ(),
                                player.getId(), 110, 0, 1.0f));
            }
            case RUNE_WAYPOINT -> {
                // 4. «Руна Возврата»: Обелиск-Якорь (14с) + возврат с восстановлением ХП и сжигающей дугой!
                RuneManager.WaypointEntry wp = RuneManager.consumeWaypoint(player.getUUID());
                if (wp != null && wp.level == level) {
                    Vec3 oldPos = player.position();
                    Vec3 safe = findGuaranteedSafePos(level, player, wp.pos.x, wp.pos.y, wp.pos.z);
                    player.teleportTo(safe.x, safe.y, safe.z);
                    player.fallDistance = 0.0f;
                    player.hurtMarked = true;
                    float healAmt = Math.min(10.0f, Math.max(3.0f, wp.savedHealth - player.getHealth() + 3.0f));
                    player.heal(healAmt);

                    level.playSound(null, safe.x, safe.y + 1.0, safe.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25f, 1.35f);
                    level.playSound(null, safe.x, safe.y + 1.0, safe.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.25f);
                    PacketDistributor.sendToPlayersNear(level, null, safe.x, safe.y + 0.9, safe.z, 128.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_BEAM, oldPos.x, oldPos.y + 1.0, oldPos.z, safe.x, safe.y + 1.0, safe.z, 1.45f));
                    PacketDistributor.sendToPlayersNear(level, null, safe.x, safe.y + 0.6, safe.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_BURST, safe.x, safe.y + 0.6, safe.z, 1, 1, 0, 2.6f));

                    // Обжигает врагов вдоль линии телепорта и вокруг обелиска!
                    Vec3 seg = safe.subtract(oldPos);
                    double lenSq = Math.max(1e-4, seg.lengthSqr());
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(oldPos, safe).inflate(3.8),
                            ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
                        Vec3 ep = e.position();
                        double t = Math.max(0.0, Math.min(1.0, ep.subtract(oldPos).dot(seg) / lenSq));
                        if (ep.distanceTo(oldPos.add(seg.scale(t))) <= 3.0 || ep.distanceTo(safe) <= 4.5) {
                            dealRuneMagicDamage(level, player.getUUID(), e, 10.5f, true, "rune_waypoint", 3);
                        }
                    }
                    player.displayClientMessage(Component.literal("✦ Возврат на Рунический Обелиск!").withStyle(ChatFormatting.GREEN), true);
                } else {
                    Vec3 spot = snapToSurface(level, player.position());
                    int wid = RuneManager.setWaypoint(level, player, spot);
                    level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.95f, 1.45f);
                    PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y, spot.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_WAYPOINT, spot.x, spot.y, spot.z, wid, 280, 0, 1.6f));
                    player.displayClientMessage(Component.literal("✦ Рунический Обелиск установлен (14с) — нажмите снова для возврата!")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
            case RUNE_OVERCHARGE -> {
                // 5. «Руна Смерти»: выжигает Багровую Руну Смерти на цели под прицелом (2.8с -> 3D-Гильотина, 20+ урон, казнь!)
                LivingEntity target = findEntityAlongLook(level, player, 22.0, 2.8);
                if (target == null) {
                    Vec3 aim = raycastGround(level, player, 22.0);
                    target = level.getEntitiesOfClass(LivingEntity.class, new AABB(aim, aim).inflate(5.0, 4.0, 5.0),
                                    e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(aim)))
                            .orElse(null);
                }
                if (target != null) {
                    RuneManager.applyRuneOfDeath(level, target, player.getUUID(), 56);
                    Vec3 tp = target.position().add(0, target.getBbHeight() * 0.6, 0);
                    level.playSound(null, tp.x, tp.y, tp.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.0f, 0.72f);
                    level.playSound(null, tp.x, tp.y, tp.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 0.65f);
                    PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y, tp.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_BEAM, castOrigin.x, castOrigin.y, castOrigin.z, tp.x, tp.y, tp.z, 1.15f));
                    dealRuneMagicDamage(level, player.getUUID(), target, 5.5f, true, "rune_overcharge", 3);
                } else {
                    player.displayClientMessage(Component.literal("✦ Наведите Руну Смерти на врага!").withStyle(ChatFormatting.RED), true);
                }
            }
            case RUNE_RESONANCE -> {
                // 6. «Руна Великана»: на 12 сек. увеличивает рост игрока в 2.8x (Attributes.SCALE +1.8!), ХП, урон и удар шагами!
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.05f, 0.62f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.25f, 0.85f);
                RuneManager.applyGiantForm(level, player, 240);
                player.displayClientMessage(Component.literal("✦ РУНА ВЕЛИКАНА! Вы выросли до исполинских размеров (12с)!")
                        .withStyle(ChatFormatting.GREEN), true);
            }
            case RUNE_SANCTUM -> {
                // 7. «Руна Клятвы Крови»: привязывает 3D-цепями до 6 врагов к парящему над магом Глифу (6с вампиризм + молнии)!
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 1.25f);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 120, 2, false, true));
                scheduleTask(new RuneBloodPactTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY(), player.getZ(), 128.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_SANCTUM, player.getX(), player.getY(), player.getZ(), player.getId(), 120, 0, 9.0f));
            }
            case RUNE_WORD_OF_POWER -> {
                // 8. «Руническое Запечатывание» (D&D Imprisonment): 1 Алмаз + 20 ур. XP + 60-секундный ритуал!
                boolean creative = player.isCreative();
                if (!creative) {
                    if (ArcaneForgeRecipes.countItem(player.getInventory(), Items.DIAMOND) < 1) {
                        player.displayClientMessage(
                                Component.literal("✦ Для Рунического Запечатывания нужен 1 Алмаз в инвентаре!")
                                        .withStyle(ChatFormatting.RED), true);
                        break;
                    }
                    if (player.experienceLevel < 20) {
                        player.displayClientMessage(
                                Component.literal("✦ Для Рунического Запечатывания нужно 20 уровней опыта! (у вас " + player.experienceLevel + ")")
                                        .withStyle(ChatFormatting.RED), true);
                        break;
                    }
                }

                // Ищем цель под прицелом (приоритет игрокам в радиусе 18 бл., либо любой моб для теста в одиночке!)
                LivingEntity target = findEntityAlongLook(level, player, 18.0, 2.8);
                if (target == null) {
                    Vec3 aim = raycastGround(level, player, 18.0);
                    target = level.getEntitiesOfClass(LivingEntity.class, new AABB(aim, aim).inflate(5.0, 4.0, 5.0),
                                    e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                            .stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(aim)))
                            .orElse(null);
                }

                if (target == null) {
                    player.displayClientMessage(Component.literal("✦ Наведите Руническое Запечатывание на игрока или существо (до 18 бл.)!")
                            .withStyle(ChatFormatting.YELLOW), true);
                    break;
                }
                if (target instanceof ServerPlayer tp && RuneManager.isImprisoned(tp.getUUID())) {
                    player.displayClientMessage(Component.literal("✦ Эта цель уже запечатана!").withStyle(ChatFormatting.RED), true);
                    break;
                }

                int rid = nextRuneVfxId++;
                level.playSound(null, target.getX(), target.getY() + 1.0, target.getZ(),
                        SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.90f, 1.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.2f, 1.25f);

                player.sendSystemMessage(Component.literal("✦ Начат 60-секундный ритуал Рунического Запечатывания: ")
                        .withStyle(ChatFormatting.AQUA)
                        .append(Component.literal(target.getDisplayName().getString()).withStyle(ChatFormatting.YELLOW))
                        .append(Component.literal(" (держитесь в пределах 22 бл.!)").withStyle(ChatFormatting.GRAY)));
                if (target instanceof ServerPlayer tp) {
                    tp.sendSystemMessage(Component.literal("⚠ Маг " + player.getName().getString()
                            + " начал 60-секундный ритуал вашего ЗАПЕЧАТЫВАНИЯ! Разорвите дистанцию >22 бл. или прервите его!")
                            .withStyle(ChatFormatting.RED));
                }

                scheduleTask(new RuneSealingRitualTask(level, player.getUUID(), target, rid));
                PacketDistributor.sendToPlayersNear(level, null, target.getX(), target.getY(), target.getZ(), 140.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_SEAL_RITUAL,
                                target.getX(), target.getY(), target.getZ(),
                                rid, target.getId(), player.getId(), 0.01f));
            }

            // ==================== SECRET GOLEMANCY SCHOOL SPELLS (ANCIENT STONE GOLEMS!) ====================
            case GOLEM_BRAWLER -> {
                Vec3 spot = snapToSurface(level, player.position().add(flatDirection(look).scale(2.8)));
                GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_BRAWLER, spot, player.getYRot(), 400);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.35f, 0.65f);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.3f, 0.72f);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.8, spot.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, spot.x, spot.y + 0.8, spot.z, 0, 1, 0, 1.5f));
            }
            case GOLEM_TURRET -> {
                Vec3 spot = snapToSurface(level, raycastGround(level, player, 16.0));
                GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_TURRET, spot, player.getYRot(), 320);
                level.playSound(null, spot.x, spot.y + 0.8, spot.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 0.88f);
                level.playSound(null, spot.x, spot.y + 0.8, spot.z, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.25f, 0.78f);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.7, spot.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, spot.x, spot.y + 0.7, spot.z, 0, 1, 0, 1.4f));
            }
            case GOLEM_BULWARK -> {
                Vec3 spot = snapToSurface(level, player.position().add(flatDirection(look).scale(3.0)));
                GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_BULWARK, spot, player.getYRot(), 320);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.25f, 0.62f);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.35f, 0.58f);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.8, spot.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, spot.x, spot.y + 0.8, spot.z, 0, 1, 0, 1.8f));
            }
            case GOLEM_OVERDRIVE -> {
                int boosted = GolemManager.overdriveOwnerGolems(level, player.getUUID(), player.position(), 160, 160);
                GolemManager.applyExoArmor(level, player, 100);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1, false, true));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 1.10f);
                if (boosted > 0) {
                    player.displayClientMessage(Component.literal("✦ Пробуждение Рун! Усилено каменных големов: " + boosted + " (+8с, +50% урона, 2x скорость)")
                            .withStyle(ChatFormatting.GOLD), true);
                } else {
                    Vec3 spot = snapToSurface(level, player.position().add(flatDirection(look).scale(2.8)));
                    var g = GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_BRAWLER, spot, player.getYRot(), 360);
                    if (g != null) g.activateOverdrive(60, 160);
                    player.displayClientMessage(Component.literal("✦ Из камня высечен пробуждённый Голем!").withStyle(ChatFormatting.GOLD), true);
                }
            }
            case GOLEM_DETONATE -> {
                int count = GolemManager.triggerDetonateAll(level, player.getUUID(), player.position());
                if (count > 0) {
                    level.playSound(null, player.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4f, 0.72f);
                    player.displayClientMessage(Component.literal("✦ РАСКОЛ ГОЛЕМОВ! В натиск бросились: " + count)
                            .withStyle(ChatFormatting.GOLD), true);
                } else {
                    Vec3 flat = flatDirection(look);
                    Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 spot = snapToSurface(level, player.position().add(flat.scale(2.2)).add(right.scale(s * 1.2)));
                        GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_KAMIKAZE, spot, player.getYRot(), 140);
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.3f, 0.85f);
                }
            }
            case GOLEM_TITAN_PUNCH -> {
                GolemManager.applyExoArmor(level, player, 120);
                Vec3 flat = flatDirection(look);
                player.setDeltaMovement(flat.x * 1.15, 0.24, flat.z * 1.15);
                player.fallDistance = 0.0f;
                player.hurtMarked = true;
                Vec3 end = castOrigin.add(flat.scale(9.0));
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 1.5f, 0.62f);
                level.playSound(null, player.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.5f, 0.58f);
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_TITAN_PUNCH, castOrigin.x, castOrigin.y, castOrigin.z,
                                end.x, end.y, end.z, 1.45f));

                Vec3 seg = end.subtract(castOrigin);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(castOrigin, end).inflate(2.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    double t = Math.max(0.0, Math.min(1.0, ep.subtract(castOrigin).dot(seg) / lenSq));
                    if (ep.distanceTo(castOrigin.add(seg.scale(t))) <= 2.5) {
                        dealGolemMagicDamage(level, player.getUUID(), e, 17.0f, "golem_titan_punch", 5);
                        e.setDeltaMovement(flat.x * 1.5, 0.74, flat.z * 1.5);
                        e.hurtMarked = true;
                    }
                }
            }
            case GOLEM_FACTORY -> {
                Vec3 spot = snapToSurface(level, raycastGround(level, player, 18.0));
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.5f, 0.56f);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.1f, 0.92f);
                scheduleTask(new GolemFactoryTask(level, player.getUUID(), spot));
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y, spot.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_FACTORY, spot.x, spot.y, spot.z, 0, 220, 0, 1.0f));
            }
            case GOLEM_COLOSSUS -> {
                Vec3 spot = snapToSurface(level, raycastGround(level, player, 20.0));
                GolemManager.spawnRealGolem(level, player.getUUID(), GolemManager.KIND_COLOSSUS, spot, player.getYRot(), 360);
                level.playSound(null, spot.x, spot.y + 2.0, spot.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.25f, 0.58f);
                level.playSound(null, spot.x, spot.y + 2.0, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.7f, 0.48f);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.2, spot.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_STOMP, spot.x, spot.y + 0.2, spot.z, 0, 1, 0, 7.2f));
            }

            // ==================== RARE LIGHTNING SCHOOL SPELLS (v0.19.0 — 8 ORIGINAL SKILLS!) ====================
            case THUNDER_JAVELIN -> {
                // 1. «Громовое Копьё»: 3D-копьё молнии (24 бл.), вонзается как Громоотвод на 4с!
                level.playSound(null, player.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.75f, 1.65f);
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.15f, 1.25f);
                Vec3 vel = look.scale(2.15);
                scheduleTask(new ThunderJavelinTask(level, player.getUUID(), castOrigin, vel));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_THUNDER_JAVELIN, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, 1.0f));
            }
            case VOLT_STEP -> {
                // 2. «Шаг Молнии»: мгновенный зигзаг-рывок молнией на 11 бл. + 2.5с электрическая стена-след!
                Vec3 start = player.position();
                Vec3 dest = findSafeBlinkTarget(level, player, 11.2);
                LightningManager.grantVoltInvuln(player, 14);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));

                player.teleportTo(dest.x, dest.y, dest.z);
                player.fallDistance = 0.0f;
                player.hurtMarked = true;

                level.playSound(null, start.x, start.y + 1.0, start.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.85f, 1.55f);
                level.playSound(null, dest.x, dest.y + 1.0, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95f, 1.45f);

                scheduleTask(new VoltStepWallTask(level, player.getUUID(), start.add(0, 0.9, 0), dest.add(0, 0.9, 0)));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y + 0.9, start.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_VOLT_STEP_TRAIL,
                                start.x, start.y + 0.9, start.z,
                                dest.x, dest.y + 0.9, dest.z, 52.0f));
            }
            case TESLA_PYLON -> {
                // 3. «Катушка Теслы»: парящий 3D-пилон-резонатор (6.5с), связывается дугами с другими пилонами и заряженными врагами!
                Vec3 spot = snapToSurface(level, raycastGround(level, player, 18.0));
                level.playSound(null, spot.x, spot.y + 1.5, spot.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.05f, 1.55f);
                level.playSound(null, spot.x, spot.y + 1.5, spot.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.70f, 1.45f);
                TeslaPylonTask pylon = new TeslaPylonTask(level, player.getUUID(), spot);
                ACTIVE_PYLONS.add(pylon);
                scheduleTask(pylon);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y, spot.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_TESLA_PYLON, spot.x, spot.y, spot.z, 0, 130, 0, 1.0f));
            }
            case RAILGUN_SURGE -> {
                // 4. «Рельсотрон»: 5 магнитных колец зарядки (0.4с) -> гиперзвуковой пробивающий 24-бл. луч молнии!
                Vec3 start = eyePos.add(look.scale(1.35)).add(0, -0.10, 0);
                Vec3 rawEnd = start.add(look.scale(24.0));
                BlockHitResult bHit = level.clip(new ClipContext(eyePos, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 end = bHit.getType() != HitResult.Type.MISS ? bHit.getLocation() : rawEnd;

                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.75f);
                scheduleTask(new RailgunSurgeTask(level, player.getUUID(), start, end));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_RAILGUN_SURGE, start.x, start.y, start.z, end.x, end.y, end.z, 1.0f));
            }
            case MAGNETIC_POLARITY -> {
                // 5. «Магнитный Полюс»: разноимённые заряды (+) и (−) с огромной силой сталкивают врагов лбами!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 18.0));
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 1.45f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.9f, 1.35f);
                scheduleTask(new MagneticPolarityTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_MAGNETIC_POLARITY, center.x, center.y, center.z, 0, 26, 0, 7.2f));
            }
            case BALL_LIGHTNING -> {
                // 6. «Шаровая Молния»: плывущая нестабильная сфера (4.5с) — жжёт снаряды, бьёт дугами в 6.5 бл. и взрывается ЭМИ!
                Vec3 vel = flatDirection(look).scale(0.18).add(0, Math.max(-0.08, Math.min(0.10, look.y * 0.14)), 0);
                Vec3 start = castOrigin.add(look.scale(1.0));
                level.playSound(null, start.x, start.y, start.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.65f);
                scheduleTask(new BallLightningTask(level, player.getUUID(), start, vel));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BALL_LIGHTNING, start.x, start.y, start.z, vel.x, vel.y, vel.z, 90.0f));
            }
            case JUDGMENT_SPEARS -> {
                // 7. «Суд Громовержца»: 7 гигантских Копий Молнии падают по очереди и замыкают единую цепь тока с общим взрывом!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 22.0));
                level.playSound(null, center.x, center.y + 5.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.55f, 0.88f);
                scheduleTask(new JudgmentSpearsTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_JUDGMENT_SPEARS, center.x, center.y, center.z, 0, 76, 0, 9.0f));
            }
            case THUNDER_DRAGON_WRATH -> {
                // 8. Ульта «Гнев Грозового Дракона»: колоссальный 3D-Дракон из чистой молнии пикирует с неба в точку взгляда!
                Vec3 target = snapToSurface(level, raycastGround(level, player, 26.0));
                Vec3 flat = flatDirection(look);
                level.playSound(null, target.x, target.y + 8.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.45f, 1.25f);
                level.playSound(null, target.x, target.y + 8.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.85f, 0.72f);
                scheduleTask(new ThunderDragonTask(level, player.getUUID(), target, flat));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 160.0,
                        new VfxPayload(VfxPayload.TYPE_THUNDER_DRAGON, target.x, target.y, target.z,
                                flat.x, 56, flat.z, 11.0f));
            }

            // ==================== EPIC ILLUSION SCHOOL SPELLS (v0.22.0 — 8 ORIGINAL SKILLS!) ====================
            case PSYCHIC_LANCE -> {
                // 1. «Психический Клинок»: 3D-лезвие призматического стекла сквозь броню + x1.75 Кошмарный Крит по спящим!
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.55f);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.90f, 1.65f);
                Vec3 vel = look.scale(1.95);
                scheduleTask(new PsychicLanceTask(level, player.getUUID(), castOrigin, vel));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_PSYCHIC_LANCE, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, 1.0f));
            }
            case MIRROR_CLONE -> {
                // 2. «Призрачный Двойник»: Невидимость + Скорость II (4с) и бегущий вперёд 3D-Клон-приманка!
                Vec3 flat = flatDirection(look);
                Vec3 cloneStart = snapToSurface(level, player.position().add(flat.scale(1.2)));
                int cid = nextIllusionVfxId++;

                IllusionManager.applyStealth(level, player, 80);
                // Лёгкий шаг назад в тень для мгновенного разрыва дистанции
                player.setDeltaMovement(flat.x * -0.42, 0.14, flat.z * -0.42);
                player.hurtMarked = true;

                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.20f, 1.55f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_STEALTH_PUFF, player.getX(), player.getY() + 1.0, player.getZ(), 0, 1, 0, 1.4f));

                scheduleTask(new PhantomCloneTask(level, player.getUUID(), cloneStart, flat, cid, 80, false));
                PacketDistributor.sendToPlayersNear(level, null, cloneStart.x, cloneStart.y, cloneStart.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_PHANTOM_CLONE_SPAWN, cloneStart.x, cloneStart.y, cloneStart.z,
                                cid, 80, Math.atan2(-flat.x, flat.z), 1.0f));
            }
            case MIND_FOG -> {
                // 3. «Туман Разума»: 6с дурманящего тумана (0 урона!) — враги слепнут, качаются и дерутся друг с другом!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 18.0));
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.35f, 1.45f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.30f, 1.15f);
                scheduleTask(new MindFogTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_MIND_FOG, center.x, center.y, center.z, 0, 120, 0, 6.8f));
            }
            case HYPNOTIC_SLUMBER -> {
                // 4. «Гипнотический Сон»: в небе раскрывается гигантское Всевидящее Око Иллюзий и усыпляет врагов на 5с!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 20.0));
                level.playSound(null, center.x, center.y + 3.5, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.20f, 1.65f);
                level.playSound(null, center.x, center.y + 3.5, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.45f, 1.35f);
                scheduleTask(new HypnoticSlumberTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_HYPNOTIC_EYE, center.x, center.y, center.z, 0, 56, 0, 5.5f));
            }
            case PSYCHIC_CAGE -> {
                // 5. «Психическая Клетка»: запирает до 3 врагов в вращающиеся 3D-Клетки из зеркального стекла (4.5с)!
                Vec3 aim = snapToSurface(level, raycastGround(level, player, 20.0));
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                                new AABB(aim, aim).inflate(5.8, 4.0, 5.8),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()))
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(aim)))
                        .limit(3)
                        .toList();

                level.playSound(null, aim.x, aim.y + 1.0, aim.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.45f, 1.25f);
                level.playSound(null, aim.x, aim.y + 1.0, aim.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.45f);
                for (LivingEntity v : victims) {
                    IllusionManager.applyPsychicCage(level, v, player.getUUID(), 90);
                    dealIllusionMagicDamage(level, player.getUUID(), v, 5.5f, true, false, "psychic_cage", 2);
                    Vec3 vp = v.position().add(0, v.getBbHeight() * 0.55, 0);
                    PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, vp.x, vp.y, vp.z, 0, 1, 0, 1.35f));
                }
                if (victims.isEmpty()) {
                    PacketDistributor.sendToPlayersNear(level, null, aim.x, aim.y + 1.2, aim.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, aim.x, aim.y + 1.2, aim.z, 0, 1, 0, 1.6f));
                }
            }
            case PHANTOM_TROUPE -> {
                // 6. «Зеркальный Блиц»: краткая невидимость (2.5с) + 5 фантомов в мантии 3 раза перекрёстно прорезают зону!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 18.0));
                IllusionManager.applyStealth(level, player, 50);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.05f, 1.45f);
                level.playSound(null, center.x, center.y + 1.2, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.45f, 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 112.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_STEALTH_PUFF, player.getX(), player.getY() + 1.0, player.getZ(), 0, 1, 0, 1.9f));
                scheduleTask(new PhantomBlitzTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 136.0,
                        new VfxPayload(VfxPayload.TYPE_PHANTOM_BLITZ, center.x, center.y, center.z, 0, 48, 0, 5.6f));
            }
            case MIND_SHATTER -> {
                // 7. «Раскол Сознания»: позади каждого затуманенного/спящего/запертого врага в 11 бл. взрывается гигантское зеркало!
                Vec3 origin = player.position();
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class,
                                new AABB(origin, origin).inflate(11.5, 6.0, 11.5),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && e.position().distanceTo(origin) <= 11.5)
                        .stream()
                        .sorted(Comparator.comparingInt((LivingEntity e) -> IllusionManager.isAfflicted(e) ? 0 : 1)
                                .thenComparingDouble(e -> e.distanceToSqr(origin)))
                        .limit(8)
                        .toList();

                level.playSound(null, origin.x, origin.y + 1.2, origin.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.75f, 0.85f);
                level.playSound(null, origin.x, origin.y + 1.2, origin.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.55f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y + 1.0, origin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, origin.x, origin.y + 1.0, origin.z, 1, 1, 0, 3.0f));

                for (LivingEntity t : targets) {
                    boolean afflicted = IllusionManager.isAfflicted(t);
                    Vec3 tp = t.position().add(0, t.getBbHeight() * 0.55, 0);
                    Vec3 dirTo = tp.subtract(castOrigin);
                    dirTo = dirTo.lengthSqr() < 1e-4 ? look : dirTo.normalize();

                    PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y, tp.z, 128.0,
                            new VfxPayload(VfxPayload.TYPE_MIND_SHATTER_MIRROR, tp.x, tp.y, tp.z,
                                    dirTo.x, dirTo.y, dirTo.z, afflicted ? 1.55f : 1.05f));
                    dealIllusionMagicDamage(level, player.getUUID(), t, afflicted ? 19.5f : 11.0f, true, true, "mind_shatter", afflicted ? 6 : 2);
                    if (t.isAlive() && afflicted) {
                        IllusionManager.applyMindMadness(level, t, player.getUUID(), 70);
                    }
                }
            }
            case MIRROR_LABYRINTH -> {
                // 8. Ульта «Парадокс Тессеракта»: над головой мага 7.5с вращается 4D-куб без граней (11 бл.) —
                //    у всех врагов рядом меняется управление, их качает из стороны в сторону и голова сама поворачивается!
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.65f, 1.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.75f, 0.92f);
                level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.75f, 1.55f);
                scheduleTask(new TesseractParadoxTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 2.5, player.getZ(), 150.0,
                        new VfxPayload(VfxPayload.TYPE_TESSERACT_PARADOX, player.getX(), player.getY() + 2.5, player.getZ(),
                                player.getId(), 150, 0, 11.0f));
            }

            // ==================== MYTHIC DEATH SCHOOL SPELLS (v0.27.0 — ZERO VORTEXES, CLEAR 3D NECROMANCY!) ====================
            case BLOOD_SCYTHE -> {
                // 1. «Костяное Копьё»: быстрое 3D-копьё из кости (24 бл., пробивает до 4 врагов, 10.5 урона + Разложение)!
                Vec3 vel = look.scale(2.20);
                level.playSound(null, player.blockPosition(), SoundEvents.SKELETON_SHOOT, SoundSource.PLAYERS, 1.15f, 0.85f);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.85f, 1.25f);
                scheduleTask(new BoneSpearTask(level, player.getUUID(), castOrigin, vel));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SPEAR_PROJ, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, 1.0f));
            }
            case RAISE_DEAD -> {
                // 2. «Призыв Скелетов»: поднимает из земли 2 3D Костяных Воина + 1 Пепельного Стрелка (+1 бонус от павших душ)!
                Vec3 flat = flatDirection(look);
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 center = snapToSurface(level, raycastGround(level, player, 14.0));
                float yaw = (float) Math.atan2(-flat.x, flat.z) * (180f / (float) Math.PI);

                int bonusCorpse = DeathManager.consumeCorpsesCount(level, center, 15.0, 1);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_KNIGHT,
                        snapToSurface(level, center.add(right.scale(1.65))), yaw, 600);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_KNIGHT,
                        snapToSurface(level, center.subtract(right.scale(1.65))), yaw, 600);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_ARCHER,
                        snapToSurface(level, center.subtract(flat.scale(1.4))), yaw, 600);
                if (bonusCorpse > 0) {
                    DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_KNIGHT,
                            snapToSurface(level, center.add(flat.scale(1.5))), yaw, 600);
                }

                level.playSound(null, center.x, center.y + 0.6, center.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.25f, 0.60f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.1, center.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, center.x, center.y + 0.15, center.z, 0, 1, 0, 1.15f));
                player.displayClientMessage(Component.literal("✦ Призвано: 2 Костяных Воина и Пепельный Стрелок"
                        + (bonusCorpse > 0 ? " (+1 Воин из павшей души!)" : "!")).withStyle(ChatFormatting.GRAY), true);
            }
            case CURSE_OF_AGONY -> {
                // 3. «Костяной Шип»: 7 острых костяных шипов по очереди вырываются из земли вперёд на 14 бл.!
                Vec3 flat = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.20f, 0.68f);
                scheduleTask(new BoneSpikesLineTask(level, player.getUUID(), player.position(), flat));
            }
            case CRIMSON_SPEARS -> {
                // 4. «Печать Смерти»: проклинает врагов в 6.5 бл. (+35% урона по ним, -30% их урона, при смерти взрыв + Воин)!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 20.0));
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 1.05f, 0.68f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CURSE_CROSS_MARK, center.x, center.y, center.z, 0, 22, 0, 6.5f));

                int cursedCount = 0;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(6.6, 4.5, 6.6),
                        ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, player.getUUID()) && ent.position().distanceTo(center) <= 6.7)) {
                    DeathManager.applyCurse(level, player.getUUID(), e, 160);
                    dealDeathMagicDamage(level, player.getUUID(), e, 4.0f, true, 0.0f, "crimson_spears", 1);
                    cursedCount++;
                }
                if (cursedCount > 0) {
                    player.displayClientMessage(Component.literal("✦ Печать Смерти наложена на врагов: " + cursedCount + " (+35% урона, взрыв при гибели)")
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            case BLOOD_PUPPET -> {
                // 5. «Костяной Крушитель»: призывает 2.4-м бронированного 3D-танка с башенным щитом и секирой (95 ХП, 28с)!
                Vec3 flat = flatDirection(look);
                Vec3 spot = snapToSurface(level, raycastGround(level, player, 14.0));
                float yaw = (float) Math.atan2(-flat.x, flat.z) * (180f / (float) Math.PI);

                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_JUGGERNAUT, spot, yaw, 560);
                level.playSound(null, spot.x, spot.y + 1.0, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.55f, 0.50f);
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.2, spot.z, 120.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, spot.x, spot.y + 0.25, spot.z, 0, 1, 0, 1.65f));
                player.displayClientMessage(Component.literal("✦ Из праха восстал Костяной Крушитель (95 ХП, провокация врагов)!")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            case BONE_CATACOMB -> {
                // 6. «Жатва Косой»: рывок вперёд на 5 бл. + широкий 180° чёрно-серебряный разрез (15.5 урона / 24 по <40% ХП + хил армии)!
                Vec3 flat = flatDirection(look);
                Vec3 from = player.position();
                Vec3 dest = findSafeBlinkTarget(level, player, 5.2);
                player.teleportTo(dest.x, dest.y, dest.z);
                player.fallDistance = 0.0f;
                player.hurtMarked = true;

                Vec3 slashOrigin = dest.add(0, 1.15, 0);
                level.playSound(null, slashOrigin.x, slashOrigin.y, slashOrigin.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.65f, 0.58f);
                level.playSound(null, slashOrigin.x, slashOrigin.y, slashOrigin.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.75f, 0.72f);

                PacketDistributor.sendToPlayersNear(level, null, from.x, from.y + 1.0, from.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_SHADOW_BLINK_WISPS, from.x, from.y + 1.0, from.z,
                                dest.x, dest.y + 1.0, dest.z, 1.0f));
                PacketDistributor.sendToPlayersNear(level, null, slashOrigin.x, slashOrigin.y, slashOrigin.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_DEATH_CRESCENT, slashOrigin.x, slashOrigin.y, slashOrigin.z,
                                flat.x * 0.95, 0.0, flat.z * 0.95, 2.05f));

                int hitCount = 0;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(slashOrigin, slashOrigin).inflate(7.5, 3.5, 7.5),
                        ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, player.getUUID()))) {
                    Vec3 toE = new Vec3(e.getX() - dest.x, 0, e.getZ() - dest.z);
                    double dist = toE.length();
                    if (dist > 7.6) continue;
                    if (dist < 1.8 || toE.normalize().dot(flat) >= 0.05) {
                        hitCount++;
                        boolean lowHp = (e.getHealth() / Math.max(1f, e.getMaxHealth())) <= 0.40f;
                        dealDeathMagicDamage(level, player.getUUID(), e, lowHp ? 24.0f : 15.5f, true, 3.0f, "bone_catacomb", lowHp ? 5 : 2);
                        Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                        PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_SOUL_HARVEST_BOLT, ep.x, ep.y, ep.z,
                                        slashOrigin.x, slashOrigin.y, slashOrigin.z, 1.0f));
                    }
                }
                if (hitCount > 0) {
                    DeathManager.healAllAlliedUndead(level, player.getUUID(), dest, 20.0, 6.0f * hitCount);
                }
            }
            case HEMORRHAGE_NOVA -> {
                // 7. «Взрыв Трупов»: мгновенный взрыв всех павших душ (18 бл.) и проклятых врагов (14 бл.) на 22 урона (или жертва старейшего скелета на 26)!
                Vec3 origin = player.position();
                List<Vec3> blastPoints = new ArrayList<>(DeathManager.consumeNearbyCorpses(level, origin, 18.0, 6));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(origin, origin).inflate(14.5, 6.0, 14.5),
                        ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, player.getUUID())
                                && DeathManager.isCursed(ent) && ent.position().distanceTo(origin) <= 14.5)) {
                    if (blastPoints.size() < 7) blastPoints.add(e.position());
                }

                boolean sacrificed = false;
                if (blastPoints.isEmpty()) {
                    Vec3 minionPos = DeathManager.sacrificeOldestServantPos(level, player.getUUID(), origin, 22.0);
                    if (minionPos != null) {
                        blastPoints.add(minionPos);
                        sacrificed = true;
                    } else {
                        player.displayClientMessage(Component.literal("✦ Нет трупов, проклятых врагов или скелетов для Взрыва Трупов!")
                                .withStyle(ChatFormatting.YELLOW), true);
                        break;
                    }
                }

                float dmg = sacrificed ? 26.0f : 22.0f;
                for (Vec3 pt : blastPoints) {
                    level.playSound(null, pt.x, pt.y + 0.8, pt.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 0.72f);
                    level.playSound(null, pt.x, pt.y + 0.8, pt.z, SoundEvents.SKELETON_DEATH, SoundSource.PLAYERS, 1.35f, 0.65f);
                    PacketDistributor.sendToPlayersNear(level, null, pt.x, pt.y + 0.5, pt.z, 136.0,
                            new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, pt.x, pt.y + 0.5, pt.z, 1, 1, 0, 2.35f));

                    for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(5.0, 4.5, 5.0),
                            ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, player.getUUID()) && ent.position().distanceTo(pt) <= 5.2)) {
                        dealDeathMagicDamage(level, player.getUUID(), victim, dmg, true, 1.5f, "hemorrhage_nova", 4);
                    }
                }
                player.displayClientMessage(Component.literal(sacrificed
                        ? "✦ Скелет принесён в жертву — Взрыв Трупов (26 урона)!"
                        : "✦ Взрыв Трупов: сдетонировано душ — " + blastPoints.size() + "!")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            case NECROPOLIS_OVERLORD -> {
                // 8. Ульта «Призыв Жнеца»: призывает 3.2-м 3D-босса Теневого Жнеца (180 ХП, 25с) + 2 Костяных Воинов + 2 Стрелков!
                Vec3 flat = flatDirection(look);
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 spot = snapToSurface(level, player.position().add(flat.scale(3.4)));
                float yaw = (float) Math.atan2(-flat.x, flat.z) * (180f / (float) Math.PI);

                level.playSound(null, spot.x, spot.y + 1.5, spot.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.15f, 0.55f);
                level.playSound(null, spot.x, spot.y + 1.5, spot.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.55f, 0.50f);

                DeathManager.spawnShadowReaper(level, player.getUUID(), spot, yaw, 500);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_KNIGHT,
                        snapToSurface(level, spot.add(right.scale(2.4))), yaw, 500);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_KNIGHT,
                        snapToSurface(level, spot.subtract(right.scale(2.4))), yaw, 500);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_ARCHER,
                        snapToSurface(level, spot.subtract(flat.scale(1.8)).add(right.scale(1.8))), yaw, 500);
                DeathManager.spawnServant(level, player.getUUID(), UndeadServantEntity.VARIANT_ARCHER,
                        snapToSurface(level, spot.subtract(flat.scale(1.8)).subtract(right.scale(1.8))), yaw, 500);

                // Чёткий разлом земли и всплеск осколков кости — НОЛЬ вихрей и столбов!
                PacketDistributor.sendToPlayersNear(level, null, spot.x, spot.y + 0.3, spot.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, spot.x, spot.y + 0.3, spot.z, 1, 1, 0, 2.65f));
                player.displayClientMessage(Component.literal("✦ ПРИЗЫВ ЖНЕЦА! Восстал Теневой Жнец (180 ХП) и 4 воина — армия ускорена на +40%!")
                        .withStyle(ChatFormatting.WHITE), true);
            }

            // ==================== AWAKENED CLOUD SCHOOL (v0.34.0 — SUN DEITY & TEMPEST!) ====================
            case AWAKENED_CLOUD_BARRAGE -> {
                // 1. «Град Облачных Ударов»: 10 скоростных 3D-Кулаков Грозовых Облаков по живому прицелу!
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.25f, 1.20f);
                scheduleTask(new AwakenedCloudBarrageTask(level, player.getUUID()));
            }
            case AWAKENED_SKY_PLATFORM -> {
                // 2. «Небесный Остров»: ИСПОЛИНСКИЙ неровный 3D-Остров Облаков (~23×23 бл., 24с) с холмами и впадинами!
                BlockPos centerPos;
                boolean underFeet = !player.onGround() || player.isShiftKeyDown();
                if (underFeet) {
                    centerPos = BlockPos.containing(player.getX(), Math.floor(player.getY() - 2.0), player.getZ());
                } else {
                    Vec3 aim = raycastGround(level, player, 16.0);
                    centerPos = BlockPos.containing(aim.x, Math.floor(aim.y + 2.0), aim.z);
                }
                CloudManager.grantFallProtection(player, 160);
                int centerDy = CloudManager.spawnWalkableCloudIsland(level, player.getUUID(), centerPos, 11.0f, 480);
                if (underFeet) {
                    double safeY = centerPos.getY() + centerDy + 1.15;
                    if (player.getY() < safeY) {
                        player.teleportTo(player.getX(), safeY, player.getZ());
                    }
                    player.setDeltaMovement(player.getDeltaMovement().x, Math.max(0.24, player.getDeltaMovement().y), player.getDeltaMovement().z);
                    player.fallDistance = 0.0f;
                    player.hurtMarked = true;
                }
                level.playSound(null, centerPos.getX() + 0.5, centerPos.getY() + 1.5, centerPos.getZ() + 0.5,
                        SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1.65f, 0.65f);
                level.playSound(null, centerPos.getX() + 0.5, centerPos.getY() + 1.5, centerPos.getZ() + 0.5,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.25f);
                player.displayClientMessage(Component.literal("☁ Исполинский Небесный Остров (~23×23) с облачными холмами создан на 24с!")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            case AWAKENED_CLOUD_FORM -> {
                // 3. «Облачная Форма»: 5.5с полёта в форме живого солнечно-грозового облака (-55% урона + удар током при пролёте!)
                CloudManager.enterCloudForm(level, player, 110);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.15f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.30f);
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.0, player.getZ(), 120.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, player.getX(), player.getY() + 1.0, player.getZ(), 1, 1, 0, 2.1f));
                player.displayClientMessage(Component.literal("☁ ОБЛАЧНАЯ ФОРМА (5.5с): [Пробел] вверх • [Shift] вниз • пролёт бьёт молнией!")
                        .withStyle(ChatFormatting.YELLOW), true);
            }
            case AWAKENED_THUNDERHEAD -> {
                // 4. «Грозовая Туча Суда»: ВЫСОКО В НЕБЕ (+25 бл.) колоссальная 30-бл. туча (10с) + титанические молнии, которые можно СХВАТИТЬ и МЕТНУТЬ!
                Vec3 ground = snapToSurface(level, raycastGround(level, player, 26.0));
                level.playSound(null, ground.x, ground.y + 18.0, ground.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.68f);
                scheduleTask(new AwakenedThunderheadTask(level, player.getUUID(), ground));
                PacketDistributor.sendToPlayersNear(level, null, ground.x, ground.y + 25.0, ground.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_THUNDERHEAD_STORM, ground.x, ground.y + 25.0, ground.z, 0, 200, 0, 15.0f));
                player.displayClientMessage(Component.literal("⚡ ГРОЗОВАЯ ТУЧА СУДА поднялась в небеса! Когда падает молния: [Shift] или [ПКМ] — СХВАТИТЬ!")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            case AWAKENED_LULLABY_MIST -> {
                // 5. «Колыбель Тумана»: плывущая 6.5-бл. сонная облачная гряда (6.5с) -> Глубокий Сон (x1.85 крит + хил)!
                Vec3 flat = flatDirection(look);
                Vec3 start = snapToSurface(level, player.position().add(flat.scale(2.8)));
                level.playSound(null, start.x, start.y + 1.0, start.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, 1.25f);
                scheduleTask(new AwakenedLullabyMistTask(level, player.getUUID(), start, flat));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_LULLABY_MIST_BANK, start.x, start.y, start.z, flat.x, 130, flat.z, 6.5f));
            }
            case AWAKENED_SOLAR_BEAM -> {
                // 6. «Луч Бога Солнца» (v0.35.1): единый непрерывный 3.8с исполинский 9-бл. Солнечный Луч, плавно скользящий за прицелом!
                Vec3 firstAim = snapToSurface(level, raycastGround(level, player, 28.0));
                int beamId = nextSolarBeamId++;
                level.playSound(null, firstAim.x, firstAim.y + 8.0, firstAim.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.75f, 1.20f);
                level.playSound(null, firstAim.x, firstAim.y + 12.0, firstAim.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15f, 1.15f);
                PacketDistributor.sendToPlayersNear(level, null, firstAim.x, firstAim.y + 6.0, firstAim.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_DEITY_BEAM, firstAim.x, firstAim.y, firstAim.z,
                                beamId, 76, 0, 4.5f));
                scheduleTask(new AwakenedSolarBeamTask(level, player.getUUID(), beamId, firstAim));
            }
            case AWAKENED_TEMPEST_FURY -> {
                // 7. «Шквал Тысячи Кулаков»: 6 небесных врат над зоной 9 бл. -> 18 гигантских облачных кулаков с молниями!
                Vec3 center = snapToSurface(level, raycastGround(level, player, 22.0));
                level.playSound(null, center.x, center.y + 6.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.45f, 0.95f);
                scheduleTask(new AwakenedTempestFuryTask(level, player.getUUID(), center));
            }
            case AWAKENED_SOLAR_APOCALYPSE -> {
                // 8. Ульта «Гнев Бога Солнца» (v0.36.0): 12с исполинского Солнца, медленно плывущего за игроком!
                //    Вокруг клубятся десятки золотых и грозовых туч и плавает стая 3D облачных рыб, разлетающихся в разные стороны!
                Vec3 flat = flatDirection(look);
                Vec3 sunStart = player.position().add(-flat.x * 4.5, 17.5, -flat.z * 4.5);
                int sunId = nextSolarApocalypseId++;
                CloudManager.grantFallProtection(player, 600);

                level.playSound(null, sunStart.x, sunStart.y - 6.0, sunStart.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95f, 1.18f);
                level.playSound(null, sunStart.x, sunStart.y - 6.0, sunStart.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.75f, 0.68f);
                level.playSound(null, sunStart.x, sunStart.y - 6.0, sunStart.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.65f, 1.25f);

                scheduleTask(new AwakenedSolarApocalypseTask(level, player.getUUID(), sunId, sunStart));
                PacketDistributor.sendToPlayersNear(level, null, sunStart.x, sunStart.y, sunStart.z, 240.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_APOCALYPSE, sunStart.x, sunStart.y, sunStart.z,
                                sunId, 560, 0, 6.4f));

                player.displayClientMessage(Component.literal("☀ ГНЕВ БОГА СОЛНЦА! Исполинское Солнце, тучи и облачные рыбы плывут за вами (28с)!")
                        .withStyle(ChatFormatting.GOLD), true);
            }

            // ==================== AWAKENED ICE SCHOOL (v0.38.0 — COLOSSAL ICE AGE!) ====================
            case AWAKENED_FROST_SEAL -> {
                // 1. «Печать Холода»: хрустальное копьё (28 бл.) -> 12 прозрачных пик и 10-м Ледяное Древо (4.5с) -> раскол!
                Vec3 vel = look.scale(2.25);
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.15f, 0.72f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 1.55f);
                scheduleTask(new FrostSealSpearTask(level, player.getUUID(), castOrigin, vel));
                PacketDistributor.sendToPlayersNear(level, null, castOrigin.x, castOrigin.y, castOrigin.z, 170.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SEAL_SPEAR, castOrigin.x, castOrigin.y, castOrigin.z,
                                vel.x, vel.y, vel.z, 1.35f));
            }
            case AWAKENED_GLACIAL_LEVIATHAN -> {
                // 2. «Хребет Ледника» (v0.39.0): ОГРОМНЫЙ разветвляющийся хребет из 16 пик (до 20 м, 30 бл. + 4 ответвления!)
                Vec3 flat = flatDirection(look);
                Vec3 origin = snapToSurface(level, player.position().add(flat.scale(2.8)));
                level.playSound(null, origin.x, origin.y + 2.0, origin.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.75f, 0.48f);
                level.playSound(null, origin.x, origin.y + 2.0, origin.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.55f, 0.62f);
                scheduleTask(new BranchingGlacierRidgeTask(level, player.getUUID(), origin, flat));
            }
            case AWAKENED_CRYO_PRISMS -> {
                // 3. «Конус Холода» (v0.39.0): широкий 72° конус (19 бл.), земля покрывается льдом (5с), враги вмораживаются ногами!
                Vec3 flat = flatDirection(look);
                Vec3 origin = snapToSurface(level, player.position().add(flat.scale(0.6)));
                level.playSound(null, origin.x, origin.y + 1.5, origin.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.55f, 0.72f);
                level.playSound(null, origin.x, origin.y + 1.5, origin.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.65f, 0.65f);
                level.playSound(null, origin.x, origin.y + 1.5, origin.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.45f, 0.68f);
                scheduleTask(new ConeOfColdTask(level, player.getUUID(), origin, flat));
                PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y + 1.5, origin.z, 220.0,
                        new VfxPayload(VfxPayload.TYPE_CRYO_PRISM_TRIANGLE, origin.x, origin.y, origin.z,
                                flat.x, 130, flat.z, 26.0f));
            }
            case AWAKENED_GLACIER_WAVE -> {
                // 4. «Снежный Смерч» (v0.41.0): исполинский 28-м снежный торнадо (14с), очень медленно ползущий за взглядом игрока!
                int vfxId = nextIceVfxId++;
                Vec3 flat = flatDirection(look);
                Vec3 startPos = snapToSurface(level, player.position().add(flat.scale(6.5)));
                FreezeManager.grantFallProtection(player, 320);

                level.playSound(null, startPos.x, startPos.y + 4.0, startPos.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.85f, 0.55f);
                level.playSound(null, startPos.x, startPos.y + 4.0, startPos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.95f, 0.42f);
                level.playSound(null, startPos.x, startPos.y + 4.0, startPos.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.55f, 0.72f);

                PacketDistributor.sendToPlayersNear(level, null, startPos.x, startPos.y + 8.0, startPos.z, 260.0,
                        new VfxPayload(VfxPayload.TYPE_GLACIER_WAVE_DASH, startPos.x, startPos.y, startPos.z,
                                vfxId, 280, 0, 28.0f));
                scheduleTask(new BlizzardTornadoTask(level, player.getUUID(), vfxId, startPos));

                player.displayClientMessage(
                        Component.literal("❄ СНЕЖНЫЙ СМЕРЧ (14с)! Наведите взгляд — исполинский торнадо медленно поплывёт туда!")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            case AWAKENED_ICEBERG_DROP -> {
                // 5. «Ледяной Лотос» (v0.44.0): исполинский 13-бл. 3D хрустальный лотос (24 лепестка, 3.8с) -> захлопывание и раскол!
                FrostLotusTask prev = ACTIVE_FROST_LOTUSES.get(player.getUUID());
                if (prev != null && prev.requestEarlySnap()) {
                    break;
                }
                Vec3 center = snapToSurface(level, raycastGround(level, player, 26.0));
                int vfxId = nextIceVfxId++;
                float yaw = level.random.nextFloat() * 6.28318f;

                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.65f, 1.35f);
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.55f, 0.78f);

                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 2.0, center.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_LOTUS, center.x, center.y, center.z,
                                vfxId, 78, yaw, 6.5f));
                FrostLotusTask task = new FrostLotusTask(level, player.getUUID(), vfxId, center);
                ACTIVE_FROST_LOTUSES.put(player.getUUID(), task);
                scheduleTask(task);

                player.displayClientMessage(
                        Component.literal("❄ ЛЕДЯНОЙ ЛОТОС расцветает! Повторный [ПКМ] (0 MP) — захлопнуть досрочно!")
                                .withStyle(ChatFormatting.AQUA), true);
            }
            case AWAKENED_FROST_GUILLOTINE -> {
                // 6. «Песочные Часы Холода» (v0.40.0): 12с заморозки в прозрачных 3D Ледяных Песочных Часах (200 ХП -> сломать = МГНОВЕННАЯ СМЕРТЬ!)
                Vec3 aim = raycastGround(level, player, 28.0);
                // Ищем ближайшую живую цель вдоль взгляда или рядом с точкой прицела (до 5.5 бл.)
                LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, new AABB(aim, aim).inflate(5.5, 4.5, 5.5),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID())
                                        && !(e instanceof IceHourglassEntity))
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(aim))).orElse(null);

                if (target == null) {
                    // Фоллбэк: ищем цель прямо перед взглядом мага (узкий конус 28 бл.)
                    Vec3 eye = player.getEyePosition();
                    Vec3 dir = look.normalize();
                    target = level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, eye.add(dir.scale(28.0))).inflate(3.5),
                                    e -> e.isAlive() && !e.getUUID().equals(player.getUUID())
                                            && !(e instanceof IceHourglassEntity))
                            .stream()
                            .filter(e -> e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye).normalize().dot(dir) >= 0.90)
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(eye))).orElse(null);
                }

                if (target == null) {
                    player.displayClientMessage(Component.literal("❄ Наведите прицел на существо (до 28 бл.), чтобы заточить его в Песочные Часы!")
                            .withStyle(ChatFormatting.GRAY), true);
                    break;
                }

                Vec3 base = snapToSurface(level, target.position());
                IceHourglassEntity hourglass = ModAwakenedEntities.ICE_HOURGLASS.get().create(level);
                if (hourglass != null) {
                    hourglass.moveTo(base.x, base.y, base.z, 0.0f, 0.0f);
                    hourglass.initTrap(player.getUUID(), target, IceHourglassEntity.DEFAULT_DURATION);
                    level.addFreshEntity(hourglass);
                    FreezeManager.freezeEntity(level, target, IceHourglassEntity.DEFAULT_DURATION);
                    FreezeManager.moveFrozenAnchor(target, base.x, base.y + 0.95, base.z);

                    level.playSound(null, base.x, base.y + 2.0, base.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.85f, 0.58f);
                    level.playSound(null, base.x, base.y + 2.0, base.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.75f, 0.78f);
                    level.playSound(null, base.x, base.y + 2.0, base.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.25f, 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, base.x, base.y + 1.5, base.z, 190.0,
                            new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, base.x, base.y + 1.0, base.z, 0, 1, 0, 1.6f));
                    player.displayClientMessage(
                            Component.literal("❄ ЦЕЛЬ ЗАТОЧЕНА В ПЕСОЧНЫЕ ЧАСЫ (12с, 200 ХП)! Разбейте часы для мгновенной казни!")
                                    .withStyle(ChatFormatting.AQUA), true);
                }
            }
            case AWAKENED_FROST_GARDEN -> {
                // 7. «Великий Ледяной Обстрел» (v0.39.0): 15 порталов в 2-ярусном веере за спиной (5.5с) -> 36 копий + финальный залп 15!
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.65f, 1.45f);
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.25f, 1.65f);
                scheduleTask(new ImperialIceBarrageTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 2.0, player.getZ(), 190.0,
                        new VfxPayload(VfxPayload.TYPE_ETERNAL_FROST_GARDEN, player.getX(), player.getY(), player.getZ(),
                                player.getId(), 112, 0, 1.0f));
            }
            case AWAKENED_AGE_OF_WINTER -> {
                // 8. Ульта «Корона Северного Сияния» (v0.39.0): 14с Северного Сияния + волна заморозки ВСЕГО вокруг на 28 блоков!
                Vec3 center = snapToSurface(level, player.position());
                FreezeManager.grantFallProtection(player, 320);
                level.playSound(null, center.x, center.y + 10.0, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.90f, 1.60f);
                level.playSound(null, center.x, center.y + 10.0, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2.0f, 1.15f);
                level.playSound(null, center.x, center.y + 10.0, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.85f, 1.45f);
                scheduleTask(new AuroraBorealisUltTask(level, player.getUUID(), center));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 10.0, center.z, 280.0,
                        new VfxPayload(VfxPayload.TYPE_AGE_OF_WINTER_ULT, center.x, center.y, center.z,
                                0, 280, 0, 28.0f));
                player.displayClientMessage(Component.literal("❄ КОРОНА СЕВЕРНОГО СИЯНИЯ! Всё вокруг (28 бл.) сковано полярным холодом (14с)!")
                        .withStyle(ChatFormatting.AQUA), true);
            }

            // ==================== AWAKENED FIRE SCHOOL (v0.45.0 — PRIMORDIAL FLAME!) ====================
            case AWAKENED_PHOENIX_WINGS -> {
                // 1. «Росчерк Феникса» (v0.46.0): 3 широких объёмных 3D огненных полумесяца (горизонтальный + X-удар!)
                Vec3 flat = flatDirection(look);
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.45f, 0.85f);
                scheduleTask(new PhoenixTripleSlashTask(level, player.getUUID(), flat));
            }
            case AWAKENED_FOX_TAILS -> {
                // 2. «Огни Кицунэ» (v0.46.0): 9 пышных 3D-хвостов пламени + 9 парящих лисьих огоньков (4.5с)!
                level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.45f, 1.05f);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 1.45f);
                scheduleTask(new KitsuneWispsTask(level, player.getUUID()));
                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.2, player.getZ(), 200.0,
                        new VfxPayload(VfxPayload.TYPE_FOX_NINE_TAILS, player.getX(), player.getY(), player.getZ(),
                                player.getId(), 90, 0, 1.0f));
            }
            case AWAKENED_EARTH_ERUPTION -> {
                // 3. «Сердце Вулкана» (v0.48.0): вырывает базальтовую магмовую глыбу -> парит у плеча -> бросок с 4 рикошетящими кусками магмы!
                if (tryLaunchMoltenBoulder(level, player)) {
                    break;
                }
                Vec3 flat = flatDirection(look);
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 ripSpot = snapToSurface(level, raycastGround(level, player, 18.0));
                int vfxId = nextFireVfxId++;

                // Если прямо под прицелом стоит враг — узкий одиночный шип вырывает глыбу прямо из-под него и подбрасывает!
                LivingEntity under = level.getEntitiesOfClass(LivingEntity.class, new AABB(ripSpot, ripSpot).inflate(2.6, 3.0, 2.6),
                                e -> e.isAlive() && !e.getUUID().equals(player.getUUID()) && !(e instanceof IceHourglassEntity))
                        .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(ripSpot))).orElse(null);
                Vec3 originGround = under != null ? snapToSurface(level, under.position()) : snapToSurface(level, player.position().add(flat.scale(2.8)).add(right.scale(1.6)));

                if (under != null) {
                    dealFireMagicDamage(level, player.getUUID(), under, 11.0f, 4.0f, "awakened_earth_eruption", 2);
                    if (under.isAlive()) {
                        under.setDeltaMovement(under.getDeltaMovement().x * 0.35, 0.95, under.getDeltaMovement().z * 0.35);
                        under.hurtMarked = true;
                    }
                    PacketDistributor.sendToPlayersNear(level, null, originGround.x, originGround.y + 1.5, originGround.z, 190.0,
                            new VfxPayload(VfxPayload.TYPE_EARTH_ERUPTION, originGround.x, originGround.y, originGround.z,
                                    level.random.nextFloat() * 6.28318f, 18, 0, 1.0f));
                }

                level.playSound(null, originGround.x, originGround.y + 1.2, originGround.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.75f, 0.52f);
                level.playSound(null, originGround.x, originGround.y + 1.2, originGround.z, SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 1.25f, 0.72f);

                MoltenBoulderTask prev = ACTIVE_MOLTEN_BOULDERS.remove(player.getUUID());
                if (prev != null) prev.cancel();
                MoltenBoulderTask task = new MoltenBoulderTask(level, player.getUUID(), vfxId, originGround.add(0.0, 1.2, 0.0));
                ACTIVE_MOLTEN_BOULDERS.put(player.getUUID(), task);
                scheduleTask(task);

                PacketDistributor.sendToPlayersNear(level, null, originGround.x, originGround.y + 1.8, originGround.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER, originGround.x, originGround.y + 1.2, originGround.z,
                                vfxId, 160, level.random.nextFloat() * 6.28318f, 1.32f));
                player.displayClientMessage(
                        Component.literal("🔥 СЕРДЦЕ ВУЛКАНА! Наведите прицел и нажмите [ПКМ] (0 MP) — метнуть глыбу!")
                                .withStyle(ChatFormatting.GOLD), true);
            }
            case AWAKENED_FOX_DASH -> {
                // 4. «Обмен Кицунэ» (v0.48.0): талисман-стрела метит цель А -> второй [ПКМ] меняет А↔В или ВАС↔А (0 AoE!)
                if (tryTriggerKitsuneSwap(level, player)) {
                    break;
                }
                Vec3 start = player.getEyePosition().add(look.scale(0.9)).add(0.0, -0.1, 0.0);
                Vec3 vel = look.normalize().scale(2.65);

                level.playSound(null, start.x, start.y, start.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.55f);
                level.playSound(null, start.x, start.y, start.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.15f, 1.28f);

                KitsuneTagTask prev = ACTIVE_KITSUNE_TAGS.remove(player.getUUID());
                if (prev != null) prev.cancel();
                KitsuneTagTask task = new KitsuneTagTask(level, player.getUUID(), start, vel);
                ACTIVE_KITSUNE_TAGS.put(player.getUUID(), task);
                scheduleTask(task);

                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_KITSUNE_DART, start.x, start.y, start.z,
                                vel.x, vel.y, vel.z, 1.0f));
            }
            case AWAKENED_PHOENIX_REBIRTH -> {
                // 5. «Полёт Феникса» (v0.48.0): очищение + +8 HP + 3.5с управляемого полёта по взгляду -> второй [ПКМ] рывок-стрела!
                if (tryTriggerPhoenixSwoop(level, player)) {
                    break;
                }
                CloudManager.grantFallProtection(player, 180);
                FreezeManager.grantFallProtection(player, 180);
                player.heal(8.0f);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.WEAKNESS);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, true));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 72, 0, false, false));

                level.playSound(null, player.getX(), player.getY() + 1.4, player.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.72f, 1.32f);
                level.playSound(null, player.getX(), player.getY() + 1.4, player.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.35f, 0.92f);

                PhoenixFlightTask prev = ACTIVE_PHOENIX_FLIGHTS.remove(player.getUUID());
                if (prev != null) prev.cancel();
                int vfxId = nextFireVfxId++;
                PhoenixFlightTask task = new PhoenixFlightTask(level, player.getUUID(), vfxId);
                ACTIVE_PHOENIX_FLIGHTS.put(player.getUUID(), task);
                scheduleTask(task);

                PacketDistributor.sendToPlayersNear(level, null, player.getX(), player.getY() + 1.4, player.getZ(), 200.0,
                        new VfxPayload(VfxPayload.TYPE_PHOENIX_REBIRTH, player.getX(), player.getY(), player.getZ(),
                                player.getId(), 84, vfxId, 6.0f));
                player.displayClientMessage(
                        Component.literal("🔥 ПОЛЁТ ФЕНИКСА (3.5с): управляйте взглядом • Повторный [ПКМ] (0 MP) — пронзающий рывок-стрела!")
                                .withStyle(ChatFormatting.GOLD), true);
            }
            case AWAKENED_SOLAR_FLARES -> {
                // 6. «Врата Пекла» (v0.47.0): Парные 7.5-м обсидианово-огненные портальные арки (телепорт + выброс врагов + клон снарядов!)
                if (tryPlaceSecondInfernoGate(level, player)) {
                    break;
                }
                Vec3 gatePos = snapToSurface(level, raycastGround(level, player, 26.0));
                Vec3 facing = flatDirection(player.position().subtract(gatePos));
                if (facing.lengthSqr() < 1e-4) facing = flatDirection(look).scale(-1.0);
                int portalPairId = nextFireVfxId++;

                TwinInfernoPortalsTask prev = ACTIVE_INFERNO_PORTALS.get(player.getUUID());
                if (prev != null) prev.closeNow();

                TwinInfernoPortalsTask task = new TwinInfernoPortalsTask(level, player.getUUID(), portalPairId, gatePos, facing);
                ACTIVE_INFERNO_PORTALS.put(player.getUUID(), task);
                scheduleTask(task);

                level.playSound(null, gatePos.x, gatePos.y + 3.0, gatePos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.72f, 0.85f);
                level.playSound(null, gatePos.x, gatePos.y + 3.0, gatePos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.55f, 0.72f);
                PacketDistributor.sendToPlayersNear(level, null, gatePos.x, gatePos.y + 3.0, gatePos.z, 220.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_FLARES, gatePos.x, gatePos.y, gatePos.z,
                                facing.x, 280, facing.z, 1.0f));
                player.displayClientMessage(
                        Component.literal("🔥 ВРАТА I ОТКРЫТЫ! Нажмите [ПКМ] ещё раз (0 MP), чтобы поставить Врата II (до 38 бл.)!")
                                .withStyle(ChatFormatting.GOLD), true);
            }
            case AWAKENED_PHOENIX_DESCENT -> {
                // 7. «Пикирование Феникса» (v0.47.0): Единый плавный полёт БЕЗ остановок и Т-поз (круг -> спираль на +27 бл. -> ускоряющееся пикирование!)
                Vec3 target = snapToSurface(level, raycastGround(level, player, 28.0));
                Vec3 flat = flatDirection(look);
                level.playSound(null, target.x, target.y + 6.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.45f, 1.55f);
                level.playSound(null, target.x, target.y + 6.0, target.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.75f, 0.78f);
                scheduleTask(new PhoenixDescentTask(level, player.getUUID(), target, flat));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 10.0, target.z, 250.0,
                        new VfxPayload(VfxPayload.TYPE_PHOENIX_DESCENT, target.x, target.y, target.z,
                                flat.x, 108, flat.z, 11.5f));
            }
            case AWAKENED_FALLING_SUN -> {
                // 8. Ульта «Падение Солнца»: 2.6с разгорается 17-бл. Солнце (+28 бл.) -> 1.6с медленно падает -> катаклизм 24 бл. + 10с лавы!
                Vec3 target = snapToSurface(level, raycastGround(level, player, 28.0));
                FreezeManager.grantFallProtection(player, 260);
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0, false, true));
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.95f, 0.85f);
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.95f, 0.78f);
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.85f, 0.62f);

                scheduleTask(new FallingSunUltTask(level, player.getUUID(), target));
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 14.0, target.z, 280.0,
                        new VfxPayload(VfxPayload.TYPE_FALLING_SUN_ULT, target.x, target.y, target.z,
                                0, 284, 0, 8.5f));
                player.displayClientMessage(
                        Component.literal("☀ ПАДЕНИЕ СОЛНЦА! Исполинское светило сходит с небес (24 бл.)!")
                                .withStyle(ChatFormatting.GOLD), true);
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
        dealFireMagicDamage(level, casterId, target, baseAmount, fireSeconds, "fire_generic", 0);
    }

    private static void dealFireMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                            float fireSeconds, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().onFire(), dmg);
        }
        target.igniteForSeconds(fireSeconds);
    }

    private static void dealIceMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount, int freezeTicks) {
        dealIceMagicDamage(level, casterId, target, baseAmount, freezeTicks, "ice_generic", 0);
    }

    private static void dealIceMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                           int freezeTicks, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().freeze(), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().freeze(), dmg);
        }
        if (target.isAlive() && freezeTicks > 0) {
            FreezeManager.freezeEntity(level, target, freezeTicks);
        }
    }
    private static void dealSlimeMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                             int glueTicks, String spellId, int extraComboXp, float healCasterAmount) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
            if (healCasterAmount > 0.0f && caster.isAlive()) {
                caster.heal(healCasterAmount);
            }
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && glueTicks > 0) {
            StickyManager.glueToGround(level, target, glueTicks);
        }
    }
    private static void dealGravityMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                               int zeroGTicks, double liftBlocks, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && zeroGTicks > 0) {
            GravityManager.suspend(level, target, zeroGTicks, liftBlocks, false);
        }
    }
    private static void dealAshMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                           boolean applyMark, boolean applyBlind, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive()) {
            if (applyMark) AshManager.applyCinderMark(level, target, 120);
            if (applyBlind) target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 55, 0, false, false));
        }
    }

    private static boolean dealCloudMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                                float sleepCritMult, boolean lightningType, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        boolean wokeCrit = sleepCritMult > 1.0f && CloudManager.consumeSleepForCombo(level, target);
        float dmg = baseAmount * mult * (wokeCrit ? sleepCritMult : 1.0f);

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(lightningType ? level.damageSources().lightningBolt() : level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (wokeCrit ? 5 : 0));
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        return wokeCrit;
    }

    private static boolean dealEarthMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                                boolean applySunder, float sunderMult, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        boolean wasSundered = EarthManager.isSundered(target);
        float dmg = baseAmount * mult * (wasSundered ? sunderMult : 1.0f);

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (wasSundered && sunderMult > 1.3f ? 3 : 0));
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && applySunder) {
            EarthManager.applySunder(level, target, 110);
        }
        return wasSundered;
    }

    private static Vec3 findSafeBlinkTarget(ServerLevel level, ServerPlayer player, double maxDist) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxDist));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 raw = (hit.getType() != HitResult.Type.MISS)
                ? hit.getLocation().subtract(look.scale(0.85))
                : end;
        Vec3 grounded = snapToSurface(level, raw);
        // Если точка в воздухе (игрок блинкнулся вверх), оставляем выше без резкого сброса
        if (Math.abs(grounded.y - raw.y) > 4.5 && raw.y > player.getY() + 1.0) {
            return new Vec3(raw.x, raw.y - 1.2, raw.z);
        }
        return grounded.add(0, 0.15, 0);
    }

    /**
     * Гарантированно безопасный поиск позиции для игрока или выброшенного моба:
     * проверяет реальный хитбокс существа через level.noCollision(...) — НИКОГДА не закинет в блоки!
     */
    private static Vec3 findGuaranteedSafePos(ServerLevel level, LivingEntity entity, double x, double refY, double z) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        // Убеждаемся, что чанк загружен для корректной проверки блоков
        level.getChunk(bx >> 4, bz >> 4);

        int minY = level.getMinBuildHeight() + 2;
        int maxY = level.getMaxBuildHeight() - 3;
        int startY = Math.max(minY, Math.min(maxY, (int) Math.floor(refY)));

        // 1. Сначала ищем ближайшую твёрдую опору с чистым хитбоксом рядом с refY (вверх и вниз до ±16 бл.)
        for (int dy = 0; dy <= 16; dy++) {
            int[] ys = (dy == 0) ? new int[]{startY} : new int[]{startY + dy, startY - dy};
            for (int cy : ys) {
                if (cy < minY || cy > maxY) continue;
                Vec3 cand = checkCandidateAt(level, entity, x, cy, z);
                if (cand != null) return cand;
            }
        }

        // 2. Если рядом сплошная скала/гора — берём чистую поверхность через Heightmap!
        int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        for (int dy = 0; dy <= 6; dy++) {
            Vec3 cand = checkCandidateAt(level, entity, x, Math.min(maxY, topY + dy), z);
            if (cand != null) return cand;
        }
        return new Vec3(x, Math.max(minY + 1, topY + 0.5), z);
    }

    private static Vec3 checkCandidateAt(ServerLevel level, LivingEntity entity, double x, int footY, double z) {
        BlockPos feet = BlockPos.containing(x, footY, z);
        BlockPos below = feet.below();
        // Под ногами должна быть опора (или вода, но не лава), а на уровне тела не должно быть твёрдых блоков
        if (!level.getBlockState(below).blocksMotion() && level.getFluidState(below).isEmpty()) {
            return null;
        }
        if (!level.getFluidState(feet).isEmpty() && level.getFluidState(feet).isSource()) {
            // Не ставим прямо в лаву
            if (level.getBlockState(feet).is(net.minecraft.world.level.block.Blocks.LAVA)) return null;
        }
        if (level.getBlockState(feet).blocksMotion() || level.getBlockState(feet.above()).blocksMotion()) {
            return null;
        }
        Vec3 target = new Vec3(x, footY + 0.08, z);
        AABB movedBox = entity.getBoundingBox().move(target.x - entity.getX(), target.y - entity.getY(), target.z - entity.getZ());
        if (level.noCollision(entity, movedBox)) {
            return target;
        }
        return null;
    }

    private static Vec3 findSafeEjectNearCaster(ServerLevel level, LivingEntity victim, Vec3 casterPos, Vec3 casterLook, int idx, int total) {
        Vec3 flat = flatDirection(casterLook);
        double baseAng = Math.atan2(flat.z, flat.x);
        double spread = total <= 1 ? 0.0 : ((double) idx / (total - 1) - 0.5) * 1.65;

        // Перебираем кольца радиусом 3.4, 4.5, 2.5, 5.4 бл. вокруг/перед магом
        double[] radii = {3.5, 4.6, 2.6, 5.5};
        for (double rad : radii) {
            for (int attempt = 0; attempt < 8; attempt++) {
                double ang = baseAng + spread + (attempt == 0 ? 0.0 : ((attempt % 2 == 0 ? 1 : -1) * ((attempt + 1) / 2) * 0.42));
                double tx = casterPos.x + Math.cos(ang) * rad;
                double tz = casterPos.z + Math.sin(ang) * rad;
                for (int dy = 0; dy <= 4; dy++) {
                    int[] ys = (dy == 0) ? new int[]{(int) Math.floor(casterPos.y)} : new int[]{(int) Math.floor(casterPos.y) + dy, (int) Math.floor(casterPos.y) - dy};
                    for (int cy : ys) {
                        Vec3 cand = checkCandidateAt(level, victim, tx, cy, tz);
                        if (cand != null) return cand;
                    }
                }
            }
        }
        // Последний 100% безопасный запас — ровно в открытом пространстве у самого мага (где стоит сам игрок!)
        Vec3 atCaster = casterPos.add(0, 0.35, 0);
        AABB boxAtCaster = victim.getBoundingBox().move(atCaster.x - victim.getX(), atCaster.y - victim.getY(), atCaster.z - victim.getZ());
        if (level.noCollision(victim, boxAtCaster)) {
            return atCaster;
        }
        return findGuaranteedSafePos(level, victim, casterPos.x, casterPos.y + 1.0, casterPos.z);
    }

    private static int dealVoidMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                           int addErosionStacks, boolean consumeErosion, boolean executeLowHp,
                                           String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        int stacks = consumeErosion ? VoidManager.consumeAllErosion(level, target) : VoidManager.getErosionStacks(target);
        float erosionBonus = consumeErosion ? (1.0f + stacks * 0.30f) : (1.0f + stacks * 0.18f);
        float dmg = baseAmount * mult * erosionBonus;

        // Казнь «Стирания»: если у врага осталось <18% ХП (и это не сверх-босс >150 ХП) — мгновенное стирание!
        if (executeLowHp && target.isAlive() && target.getMaxHealth() <= 150.0f && (target.getHealth() / target.getMaxHealth()) < 0.18f) {
            dmg = Math.max(dmg, target.getHealth() + 20.0f);
        }

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            // Истинный урон Пустоты (magic() пробивает броню!)
            target.hurt(level.damageSources().magic(), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (consumeErosion && stacks > 0 ? stacks * 2 : 0));
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && addErosionStacks > 0) {
            VoidManager.addErosion(level, target, addErosionStacks, 120);
        }
        return stacks;
    }

    private static void dealStarMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                            boolean applyMark, boolean shareConstellation, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        boolean alreadyMarked = StarManager.isMarked(target);
        float dmg = baseAmount * mult * (alreadyMarked ? 1.15f : 1.0f);

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (alreadyMarked ? 1 : 0));
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && applyMark) {
            StarManager.applyStarMark(level, target, 160);
        }
        if (shareConstellation) {
            StarManager.propagateConstellationDamage(level, casterId, target, dmg, spellId);
        }
    }

    private static void dealRuneMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                            boolean applyBrand, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().magic(), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
        if (target.isAlive() && applyBrand) {
            RuneManager.applyBrand(level, target, 160);
        }
    }

    private static void dealDeathMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                             boolean applyDecay, float healCasterAmount,
                                             String spellId, int extraComboXp) {
        if (DeathManager.isFriendlyTarget(target, casterId)) return;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        target.hurt(level.damageSources().magic(), dmg);
        if (target.isAlive() && applyDecay) {
            DeathManager.applyDecay(level, target, 80);
        }
        if (caster != null) {
            if (healCasterAmount > 0.0f && caster.isAlive()) {
                caster.heal(healCasterAmount);
            }
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        }
    }

    private static boolean dealIllusionMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                                   boolean applyHaze, boolean allowNightmareCrit, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        boolean ambush = caster != null && IllusionManager.consumeStealthAmbush(level, caster);
        boolean sleeping = allowNightmareCrit && IllusionManager.consumeDreamForNightmareCrit(level, target);
        boolean hazed = IllusionManager.isHazed(target);

        float bonus = 1.0f;
        if (hazed) bonus *= 1.30f;
        if (sleeping) bonus *= 1.75f;
        if (ambush) bonus *= 1.40f;

        boolean wasAlive = target.isAlive();
        target.hurt(level.damageSources().magic(), baseAmount * mult * bonus);
        if (target.isAlive() && applyHaze) {
            IllusionManager.applyMindHaze(level, target, 100);
        }
        if (caster != null) {
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (sleeping ? 4 : 0) + (ambush ? 2 : 0));
        }
        return sleeping;
    }

    private static boolean dealLightningMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                                    int addChargeStacks, boolean consumeCharges, String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        int consumed = consumeCharges ? LightningManager.consumeAllCharges(level, target) : 0;
        float bonusMult = consumeCharges ? (1.0f + consumed * 0.32f) : 1.0f;
        float dmg = baseAmount * mult * bonusMult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().lightningBolt(), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(),
                    extraComboXp + (consumed > 0 ? consumed * 2 : 0));
        } else {
            target.hurt(level.damageSources().lightningBolt(), dmg);
        }
        if (target.isAlive() && addChargeStacks > 0) {
            return LightningManager.addStaticCharge(level, casterId, target, addChargeStacks, 120);
        }
        return false;
    }

    private static void dealGolemMagicDamage(ServerLevel level, UUID casterId, LivingEntity target, float baseAmount,
                                             String spellId, int extraComboXp) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
        float dmg = baseAmount * mult;

        boolean wasAlive = target.isAlive();
        if (caster != null) {
            target.hurt(level.damageSources().indirectMagic(caster, caster), dmg);
            WizardProgressionManager.grantCombatXp(caster, spellId, target, wasAlive && !target.isAlive(), extraComboXp);
        } else {
            target.hurt(level.damageSources().magic(), dmg);
        }
    }

    private static LivingEntity findEntityAlongLook(ServerLevel level, ServerPlayer player, double maxDist, double coneRadius) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 end = eye.add(look.scale(maxDist));
        AABB box = new AABB(eye, end).inflate(coneRadius + 1.0);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                ent -> ent.isAlive() && !ent.getUUID().equals(player.getUUID()))) {
            Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
            double proj = toE.dot(look);
            if (proj < 1.2 || proj > maxDist) continue;
            Vec3 closest = eye.add(look.scale(proj));
            double perp = e.position().add(0, e.getBbHeight() * 0.5, 0).distanceTo(closest);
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




    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (!PENDING_ADD.isEmpty()) {
            ACTIVE.addAll(PENDING_ADD);
            PENDING_ADD.clear();
        }
        if (ACTIVE.isEmpty()) return;
        Iterator<ActiveSpellInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            if (!it.next().tick()) {
                it.remove();
            }
        }
        if (!PENDING_ADD.isEmpty()) {
            ACTIVE.addAll(PENDING_ADD);
            PENDING_ADD.clear();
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

            List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.65),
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
            level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.1f);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(3.5),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= 3.6) {
                    float falloff = (float) Math.max(0.45, 1.0 - (dist / 4.2));
                    dealFireMagicDamage(level, casterId, target, 11.0f * falloff, 5.0f, "solar_lance", 0);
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
            double prevDist = (age - 1) * 1.15, curDist = age * 1.15;
            for (Vec3 dir : dirs) {
                Vec3 p0 = origin.add(dir.scale(prevDist)), p1 = origin.add(dir.scale(curDist));
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(p0, p1).inflate(0.9),
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (hitEntities.add(target.getUUID())) {
                        dealFireMagicDamage(level, casterId, target, 8.5f, 4.5f, "phoenix_fan", 0);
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
            AABB area = new AABB(center.x - 4.6, center.y - 1.0, center.z - 4.6, center.x + 4.6, center.y + 7.5, center.z + 4.6);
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
                    if (age % 10 == 0) dealFireMagicDamage(level, casterId, target, 3.8f, 4.0f, "inferno_vortex", 0);
                }
            }
            if (age % 15 == 0) {
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.9f, 0.75f);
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
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(radius + 0.5, 3.5, radius + 0.5),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                double dist = target.position().distanceTo(center);
                if (dist <= radius + 0.6 && hitEntities.add(target.getUUID())) {
                    float falloff = (float) Math.max(0.55, 1.0 - (dist / 10.5));
                    dealFireMagicDamage(level, casterId, target, 12.5f * falloff, 6.0f, "supernova_ring", 0);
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
                    dealFireMagicDamage(level, casterId, target, 9.0f, 5.0f, "blazing_dash", 0);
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
        private final Vec3 startPos, dir;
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
                    AABB col = new AABB(pp.pos.x - 1.9, pp.pos.y - 0.5, pp.pos.z - 1.9, pp.pos.x + 1.9, pp.pos.y + 8.5, pp.pos.z + 1.9);
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, col,
                            e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                        dealFireMagicDamage(level, casterId, target, localAge == 8 ? 9.5f : 4.5f, 5.0f, "pillars_of_gehenna", 0);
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
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(6.8, 5.5, 6.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    double dist = e.position().distanceTo(target);
                    if (dist <= 6.8) {
                        float falloff = (float) Math.max(0.45, 1.0 - (dist / 8.5));
                        dealFireMagicDamage(level, casterId, e, 19.0f * falloff, 8.0f, "meteor_cataclysm", 6);
                        Vec3 push = e.position().subtract(target);
                        Vec3 horiz = new Vec3(push.x, 0, push.z);
                        horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                        e.setDeltaMovement(horiz.x * 1.15 * falloff, 0.78 * falloff, horiz.z * 1.15 * falloff);
                        e.hurtMarked = true;
                    }
                }
            } else if (age > 22 && age % 10 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(4.8, 2.5, 4.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealFireMagicDamage(level, casterId, e, 3.0f, 4.0f, "meteor_cataclysm", 0);
                }
            }
            return age < 62;
        }
    }

    private static class SolarCrownTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0, orbIndex = 0;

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
                    dealFireMagicDamage(level, casterId, target, 6.5f, 4.0f, "solar_crown", 0);
                    level.playSound(null, orbPos.x, orbPos.y, orbPos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.75f, 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, orbPos.x, orbPos.y, orbPos.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_SOLAR_BEAM, orbPos.x, orbPos.y, orbPos.z, hitPos.x, hitPos.y, hitPos.z, 1.0f));
                }
            }
            return age < 200;
        }
    }

    // =========================================================================
    // ICE SCHOOL v0.17.1 TASKS (SOLID WALKABLE BRIDGE/PEDESTAL + ICE BARRAGE!)
    // =========================================================================

    private static class IceBreathTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Map<UUID, Integer> chillStacks = new HashMap<>();
        private int age = 0;
        private static final int DURATION = 44;
        private static final double RANGE = 10.5;

        IceBreathTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            Vec3 eye = caster.getEyePosition().add(0, -0.15, 0);
            Vec3 look = caster.getLookAngle().normalize();
            Vec3 coneEnd = eye.add(look.scale(RANGE));
            AABB search = new AABB(eye, coneEnd).inflate(3.5);

            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, search, Projectile::isAlive)) {
                if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                Vec3 toP = proj.position().subtract(eye);
                double dist = toP.length();
                if (dist > 0.4 && dist <= RANGE && toP.normalize().dot(look) >= 0.80) {
                    Vec3 pp = proj.position();
                    PacketDistributor.sendToPlayersNear(level, null, pp.x, pp.y, pp.z, 80.0,
                            new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, pp.x, pp.y, pp.z, 0, 1, 0, 0.55f));
                    level.playSound(null, pp.x, pp.y, pp.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7f, 1.75f);
                    proj.discard();
                }
            }

            if (age % 4 == 1) {
                if (age % 12 == 1) {
                    level.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_HURT_FREEZE,
                            SoundSource.PLAYERS, 0.75f, 1.35f + (age / 120.0f));
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, search,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 center = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    Vec3 toE = center.subtract(eye);
                    double dist = toE.length();
                    if (dist < 0.4 || dist > RANGE) continue;
                    if (toE.normalize().dot(look) < 0.82) continue;

                    int stacks = chillStacks.merge(e.getUUID(), 1, Integer::sum);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 2, false, false));
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 140));

                    if (stacks == 3) {
                        dealIceMagicDamage(level, casterId, e, 5.2f, 56, "ricochet_shard", 4);
                        level.playSound(null, center.x, center.y, center.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.15f, 1.35f);
                        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, center.x, center.y, center.z, 0, 1, 0, 1.15f));
                    } else {
                        dealIceMagicDamage(level, casterId, e, 2.6f, 0, "ricochet_shard", 1);
                        if (!FreezeManager.isFrozen(e)) {
                            e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(look.x * 0.16, 0.04, look.z * 0.16));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
            return age < DURATION;
        }
    }

    // 10. ЛЕДЯНОЙ ПЬЕДЕСТАЛ (с реальной коллизией вершины + срабатывает под себя при взгляде вниз!)
    private static class IcePedestalTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 base;
        private final int baseBlockY;
        private final int topBlockY;
        private final double topSurfaceY;
        private final int duration;
        private final boolean selfTower;
        private final List<BlockPos> placedBarriers = new ArrayList<>();
        private int age = 0;

        IcePedestalTask(ServerLevel level, UUID casterId, Vec3 base, int baseBlockY, int topBlockY,
                        double topSurfaceY, float height, int duration, boolean selfTower) {
            this.level = level;
            this.casterId = casterId;
            this.base = base;
            this.baseBlockY = baseBlockY;
            this.topBlockY = topBlockY;
            this.topSurfaceY = topSurfaceY;
            this.duration = duration;
            this.selfTower = selfTower;
        }

        @Override
        public boolean tick() {
            age++;

            if (age == 1) {
                int bx = (int) Math.floor(base.x);
                int bz = (int) Math.floor(base.z);
                // Ставим твёрдую опору на вершине шпиля (3x3 площадка на topBlockY) + стержень
                for (int y = baseBlockY; y <= topBlockY; y++) {
                    BlockPos col = new BlockPos(bx, y, bz);
                    if (FreezeManager.placeTemporaryBarrier(level, col)) placedBarriers.add(col);
                }
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos plat = new BlockPos(bx + dx, topBlockY, bz + dz);
                        if (FreezeManager.placeTemporaryBarrier(level, plat)) placedBarriers.add(plat);
                    }
                }

                if (selfTower) {
                    ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                    if (caster != null && caster.isAlive()) {
                        FreezeManager.grantFallProtection(caster, duration + 100);
                        caster.teleportTo(bx + 0.5, topSurfaceY + 0.05, bz + 0.5);
                        caster.setDeltaMovement(0, 0.12, 0);
                        caster.fallDistance = 0.0f;
                        caster.hurtMarked = true;
                    }
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(base, base).inflate(3.4, 3.0, 3.4),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        Vec3 out = e.position().subtract(base);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.15, 0.50, h.z * 1.15);
                        e.hurtMarked = true;
                        dealIceMagicDamage(level, casterId, e, 5.5f, 32, "frost_beacon", 2);
                    }
                } else {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(base, base).inflate(2.9, 3.5, 2.9),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        double nx = bx + 0.5 + (e.getX() - (bx + 0.5)) * 0.35;
                        double nz = bz + 0.5 + (e.getZ() - (bz + 0.5)) * 0.35;
                        e.setPos(nx, topSurfaceY + 0.05, nz);
                        e.fallDistance = 0.0f;
                        dealIceMagicDamage(level, casterId, e, 8.5f, 64, "frost_beacon", 3);
                        FreezeManager.moveFrozenAnchor(e, nx, topSurfaceY + 0.05, nz);
                    }
                }
            }

            if (age >= duration) {
                FreezeManager.clearTemporaryBarriers(level, placedBarriers);
                level.playSound(null, base.x, topSurfaceY, base.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.15f);
                PacketDistributor.sendToPlayersNear(level, null, base.x, topSurfaceY, base.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, base.x, topSurfaceY, base.z, 0, 1, 0, 1.45f));
                return false;
            }
            return true;
        }
    }

    // 11. ХРУСТАЛЬНАЯ СЕКИРА
    private static class FrostHalberdTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin;
        private final Vec3 flatDir;
        private final Vec3 right;
        private final Set<UUID> swept = new HashSet<>();
        private final List<LivingEntity> gathered = new ArrayList<>();
        private int age = 0;

        FrostHalberdTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 flatDir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.flatDir = flatDir.normalize();
            this.right = this.flatDir.cross(new Vec3(0, 1, 0)).normalize();
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            Vec3 pivot = (caster != null && caster.isAlive()) ? caster.position() : origin;
            Vec3 gatherPoint = pivot.add(flatDir.scale(3.6));

            if (age >= 2 && age <= 9) {
                float frac = (age - 2) / 7.0f;
                double sweepAngle = (-1.65) + frac * 3.30;
                Vec3 bladeDir = flatDir.scale(Math.cos(sweepAngle)).add(right.scale(Math.sin(sweepAngle))).normalize();

                AABB box = new AABB(pivot, pivot).inflate(6.0, 3.2, 6.0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 toE = new Vec3(e.getX() - pivot.x, 0, e.getZ() - pivot.z);
                    double dist = toE.length();
                    if (dist < 0.3 || dist > 5.9) continue;
                    if (toE.normalize().dot(bladeDir) >= 0.62 && swept.add(e.getUUID())) {
                        if (FreezeManager.isFrozen(e)) FreezeManager.unfreezeEntity(e, false);
                        dealIceMagicDamage(level, casterId, e, 11.5f, 0, "glacial_bastion", 3);
                        gathered.add(e);
                        Vec3 pull = gatherPoint.subtract(e.position());
                        e.setDeltaMovement(pull.x * 0.38, 0.28, pull.z * 0.38);
                        e.hurtMarked = true;
                        level.playSound(null, e.getX(), e.getY() + 0.8, e.getZ(),
                                SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.95f, 1.35f);
                    }
                }
            }

            if (age == 10) {
                if (!gathered.isEmpty()) {
                    level.playSound(null, gatherPoint.x, gatherPoint.y + 0.8, gatherPoint.z,
                            SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.3f, 1.25f);
                    PacketDistributor.sendToPlayersNear(level, null, gatherPoint.x, gatherPoint.y + 0.8, gatherPoint.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, gatherPoint.x, gatherPoint.y + 0.8, gatherPoint.z, 0, 1, 0, 1.55f));
                    for (LivingEntity e : gathered) {
                        if (e.isAlive()) {
                            FreezeManager.freezeEntity(level, e, 52);
                        }
                    }
                }
                return false;
            }
            return age < 12;
        }
    }

    // 12. ЛЕДЯНОЙ ОБСТРЕЛ (7 вращающихся крио-порталов за спиной выпускают 14 сосулек по прицелу!)
    private static class IceBarrageTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Map<UUID, Integer> hitStacks = new HashMap<>();
        private int age = 0;
        private int shotIndex = 0;
        private static final int TOTAL_SHOTS = 14;
        private static final int DURATION = 38;

        // 7 позиций магических кругов дугой за спиной и над плечами мага: (rightOffset, upOffset, backOffset)
        private static final double[][] PORTAL_OFFSETS = {
                {-1.55, 0.35, -0.75},
                { 1.55, 0.35, -0.75},
                {-2.10, 1.25, -0.95},
                { 2.10, 1.25, -0.95},
                {-1.25, 2.05, -1.15},
                { 1.25, 2.05, -1.15},
                { 0.00, 2.35, -1.25}
        };

        IceBarrageTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            // Залпы каждые 2 тика с 4-го по 30-й тик (ровно 14 сосулек из 7 порталов!)
            if (shotIndex < TOTAL_SHOTS && age >= 4 && (age - 4) % 2 == 0) {
                int portalIdx = shotIndex % PORTAL_OFFSETS.length;
                shotIndex++;

                Vec3 look = caster.getLookAngle().normalize();
                Vec3 flat = flatDirection(look);
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 basePos = caster.position().add(0, 1.15, 0);

                double[] off = PORTAL_OFFSETS[portalIdx];
                Vec3 spawnOrigin = basePos
                        .add(right.scale(off[0]))
                        .add(0, off[1], 0)
                        .add(flat.scale(off[2]));

                // Определяем цель по прицелу игрока (или ближайшего врага в конусе взгляда)
                Vec3 aimPoint = raycastGround(level, caster, 24.0).add(0, 0.55, 0);
                LivingEntity coneTarget = findEntityAlongLook(level, caster, 24.0, 2.6);
                if (coneTarget != null) {
                    aimPoint = coneTarget.position().add(0, coneTarget.getBbHeight() * 0.55, 0);
                }

                Vec3 shotDir = aimPoint.subtract(spawnOrigin);
                shotDir = shotDir.lengthSqr() < 1e-4 ? look : shotDir.normalize();

                level.playSound(null, spawnOrigin.x, spawnOrigin.y, spawnOrigin.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.78f, 1.45f + (portalIdx * 0.06f));
                level.playSound(null, spawnOrigin.x, spawnOrigin.y, spawnOrigin.z,
                        SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.75f, 1.35f);

                scheduleTask(new BarrageIcicleTask(level, casterId, spawnOrigin, shotDir.scale(1.85), hitStacks));
            }
            return age < DURATION;
        }
    }

    private static class BarrageIcicleTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Map<UUID, Integer> hitStacks;
        private Vec3 pos;
        private Vec3 vel;
        private int age = 0;

        BarrageIcicleTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel, Map<UUID, Integer> hitStacks) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
            this.hitStacks = hitStacks;
        }

        @Override
        public boolean tick() {
            age++;
            // Мягкое донаведение сосульки на ближайшего врага вдоль траектории
            Vec3 dir = vel.normalize();
            LivingEntity best = null;
            double bestDist = Double.MAX_VALUE;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(5.5, 3.5, 5.5),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(pos);
                double d = toE.length();
                if (d > 0.3 && toE.normalize().dot(dir) >= 0.72 && d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
            if (best != null) {
                Vec3 desired = best.position().add(0, best.getBbHeight() * 0.5, 0).subtract(pos).normalize().scale(vel.length());
                vel = vel.lerp(desired, 0.24);
            }

            Vec3 next = pos.add(vel);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.75),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity target = hits.get(0);
                Vec3 hitPos = target.position().add(0, target.getBbHeight() * 0.55, 0);
                int cnt = hitStacks.merge(target.getUUID(), 1, Integer::sum);
                boolean freezeNow = (cnt % 2 == 0) || FreezeManager.isFrozen(target);

                dealIceMagicDamage(level, casterId, target, 4.6f, freezeNow ? 46 : 0, "stalactite_hail", freezeNow ? 3 : 1);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));

                level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.85f, 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, hitPos.x, hitPos.y, hitPos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, hitPos.x, hitPos.y, hitPos.z, 0, 1, 0, freezeNow ? 1.05f : 0.65f));
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, loc.x, loc.y, loc.z, 0, 1, 0, 0.55f));
                return false;
            }

            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_ICE_SPEAR_DART, pos.x, pos.y, pos.z, next.x, next.y, next.z, 0.82f));
            pos = next;
            return age < 22;
        }
    }

    // 13. ИНЕЕВЫЙ МОСТ (с настоящими твёрдыми невидимыми блоками опоры под каждой шестигранной плитой!)
    private static class FrostBridgeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3[] tileCenters = new Vec3[7];
        private final int[] supportBlockYs = new int[7];
        private final List<BlockPos> placedBarriers = new ArrayList<>();
        private int builtCount = 0;
        private int age = 0;
        private static final int DURATION = 140;

        FrostBridgeTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            for (int i = 0; i < 7; i++) {
                Vec3 raw = start.add(dir.scale(i * 2.15));
                int blockY = (int) Math.floor(raw.y - 0.55);
                supportBlockYs[i] = blockY;
                // Визуальная шестигранная плита ложится идеально вровень с верхней гранью твёрдого блока!
                tileCenters[i] = new Vec3(raw.x, blockY + 1.02, raw.z);
            }
        }

        private void buildTileCollision(int idx) {
            Vec3 tc = tileCenters[idx];
            int by = supportBlockYs[idx];
            int cx = (int) Math.floor(tc.x);
            int cz = (int) Math.floor(tc.z);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos bp = new BlockPos(cx + dx, by, cz + dz);
                    if (FreezeManager.placeTemporaryBarrier(level, bp)) {
                        placedBarriers.add(bp);
                    }
                }
            }
        }

        @Override
        public boolean tick() {
            age++;
            int targetBuilt = Math.min(7, 1 + age / 2);
            while (builtCount < targetBuilt) {
                buildTileCollision(builtCount);
                builtCount++;
            }

            // Лёгкое ускорение при беге по мосту + защита от падения
            if (age % 10 == 1) {
                for (int i = 0; i < builtCount; i++) {
                    Vec3 tc = tileCenters[i];
                    AABB pad = new AABB(tc.x - 1.9, tc.y - 0.5, tc.z - 1.9, tc.x + 1.9, tc.y + 1.5, tc.z + 1.9);
                    for (ServerPlayer pl : level.getEntitiesOfClass(ServerPlayer.class, pad, LivingEntity::isAlive)) {
                        FreezeManager.grantFallProtection(pl, 90);
                        pl.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 30, 1, false, false));
                    }
                }
            }

            // Каждые 16 тиков со дна плит срываются сосульки во врагов снизу
            if (age >= 12 && age < DURATION - 6 && age % 16 == 12) {
                int drops = 0;
                for (int i = 0; i < builtCount && drops < 2; i++) {
                    Vec3 tc = tileCenters[(i + age / 16) % builtCount];
                    AABB below = new AABB(tc.x - 2.6, tc.y - 12.0, tc.z - 2.6, tc.x + 2.6, tc.y - 0.2, tc.z + 2.6);
                    List<LivingEntity> prey = level.getEntitiesOfClass(LivingEntity.class, below,
                            e -> e.isAlive() && !e.getUUID().equals(casterId));
                    if (!prey.isEmpty()) {
                        LivingEntity target = prey.get(0);
                        Vec3 dropStart = tc.add(0, -0.45, 0);
                        Vec3 impact = target.position().add(0, 0.35, 0);
                        drops++;
                        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.45f);
                        PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_STALACTITE_DROP,
                                        dropStart.x, dropStart.y, dropStart.z,
                                        impact.x, impact.y, impact.z, 0.85f));
                        dealIceMagicDamage(level, casterId, target, 6.5f, 44, "cryo_tether", 2);
                    }
                }
            }

            if (age >= DURATION) {
                FreezeManager.clearTemporaryBarriers(level, placedBarriers);
                Vec3 mid = tileCenters[3];
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 1.35f);
                return false;
            }
            return true;
        }
    }

    // 14. МОРОЗНОЕ ДОМИНО
    private static class FrostDominoTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin, dir;
        private final Set<UUID> waveHit = new HashSet<>();
        private final Set<UUID> detonated = new HashSet<>();
        private final List<PendingDomino> queue = new ArrayList<>();
        private boolean anyTriggered = false;
        private int age = 0;

        private record PendingDomino(LivingEntity target, int chainWave, int triggerTick) {}

        FrostDominoTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.dir = dir.normalize();
        }

        @Override
        public boolean tick() {
            age++;

            if (age <= 11) {
                Vec3 wavePos = origin.add(dir.scale(age * 1.45));
                AABB box = new AABB(wavePos, wavePos).inflate(2.5, 2.4, 2.5);
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (!waveHit.add(t.getUUID())) continue;

                    if (FreezeManager.isFrozen(t)) {
                        anyTriggered = true;
                        detonateStatue(t, 1);
                    } else if (!anyTriggered) {
                        anyTriggered = true;
                        dealIceMagicDamage(level, casterId, t, 6.0f, 50, "shatter_resonance", 2);
                        queue.add(new PendingDomino(t, 1, age + 7));
                    } else {
                        dealIceMagicDamage(level, casterId, t, 6.5f, 48, "shatter_resonance", 0);
                    }
                }
            }

            if (!queue.isEmpty()) {
                List<PendingDomino> ready = null;
                Iterator<PendingDomino> it = queue.iterator();
                while (it.hasNext()) {
                    PendingDomino pd = it.next();
                    if (age >= pd.triggerTick) {
                        it.remove();
                        if (ready == null) ready = new ArrayList<>();
                        ready.add(pd);
                    }
                }
                if (ready != null) {
                    for (PendingDomino pd : ready) {
                        if (pd.target.isAlive() && !pd.target.isRemoved()) {
                            detonateStatue(pd.target, pd.chainWave);
                        }
                    }
                }
            }

            return age < 12 || !queue.isEmpty();
        }

        private void detonateStatue(LivingEntity target, int chainWave) {
            if (!detonated.add(target.getUUID())) return;
            Vec3 tPos = target.position().add(0, target.getBbHeight() * 0.52, 0);
            Vec3 tFloor = target.position();

            FreezeManager.unfreezeEntity(target, false);
            float dmg = Math.max(11.0f, 21.0f - (chainWave - 1) * 3.0f);
            dealIceMagicDamage(level, casterId, target, dmg, 0, "shatter_resonance", 6 + chainWave * 3);

            level.playSound(null, tPos.x, tPos.y, tPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.55f, 0.78f + chainWave * 0.14f);
            level.playSound(null, tPos.x, tPos.y, tPos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.3f, 1.15f + chainWave * 0.12f);
            PacketDistributor.sendToPlayersNear(level, null, tPos.x, tPos.y, tPos.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, tPos.x, tPos.y, tPos.z, 0, 1, 0, 2.25f));

            if (chainWave >= 4) return;

            List<LivingEntity> nextTargets = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(tPos, tPos).inflate(6.8, 3.5, 6.8),
                            e -> e.isAlive() && !e.getUUID().equals(casterId) && !detonated.contains(e.getUUID()))
                    .stream()
                    .filter(e -> e.position().distanceTo(tFloor) <= 6.8)
                    .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(tFloor)))
                    .limit(3)
                    .toList();

            for (LivingEntity next : nextTargets) {
                Vec3 nFloor = next.position();
                PacketDistributor.sendToPlayersNear(level, null, tFloor.x, tFloor.y, tFloor.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_DOMINO_VEIN,
                                tFloor.x, tFloor.y + 0.08, tFloor.z,
                                nFloor.x, nFloor.y + 0.08, nFloor.z, 1.0f));
                dealIceMagicDamage(level, casterId, next, 6.5f, 52, "shatter_resonance", 3);
                queue.add(new PendingDomino(next, chainWave + 1, age + 7));
            }
        }
    }

    // 15. ЧЕЛЮСТИ ФЬОРДА
    private static class GlacialRiftTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, dir, right;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        GlacialRiftTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.dir = dir.normalize();
            this.right = this.dir.cross(new Vec3(0, 1, 0)).normalize();
        }

        @Override
        public boolean tick() {
            age++;
            if (age >= 8 && age <= 15) {
                int pairIdx = age - 8;
                double dist = 1.6 + pairIdx * 1.95;
                Vec3 centerPt = snapToSurface(level, start.add(dir.scale(dist)));

                if (pairIdx % 2 == 0) {
                    level.playSound(null, centerPt.x, centerPt.y + 1.0, centerPt.z,
                            SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.55f, 0.62f + pairIdx * 0.04f);
                }
                if (pairIdx == 3) {
                    level.playSound(null, centerPt.x, centerPt.y + 1.0, centerPt.z,
                            SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15f, 1.35f);
                }

                AABB slice = new AABB(centerPt, centerPt).inflate(3.1, 4.0, 3.1);
                for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, slice,
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (hit.add(t.getUUID())) {
                        double lateral = t.position().subtract(centerPt).dot(right);
                        Vec3 snapIn = right.scale(-lateral * 0.65);
                        t.setPos(t.getX() + snapIn.x, t.getY() + 0.18, t.getZ() + snapIn.z);
                        dealIceMagicDamage(level, casterId, t, 19.5f, 90, "glacial_rift", 6);
                        PacketDistributor.sendToPlayersNear(level, null, t.getX(), t.getY() + 0.8, t.getZ(), 112.0,
                                new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, t.getX(), t.getY() + 0.8, t.getZ(), 0, 1, 0, 1.35f));
                    }
                }
            }
            return age < 17;
        }
    }

    // 16. УЛЬТА «АБСОЛЮТНЫЙ НОЛЬ»
    private static class AbsoluteZeroTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<Projectile> stasisProjectiles = new HashSet<>();
        private int age = 0;
        private static final int BLADE_SLAM_TICK = 96;
        private static final int DURATION = 112;
        private static final double RADIUS = 9.5;

        AbsoluteZeroTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS) {
                if (age % 15 == 1) {
                    caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 32, 1, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 32, 1, false, false));
                }
            }

            AABB arenaBox = new AABB(center.x - RADIUS, center.y - 2.0, center.z - RADIUS,
                    center.x + RADIUS, center.y + RADIUS + 2.0, center.z + RADIUS);

            if (age < BLADE_SLAM_TICK) {
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, arenaBox, Projectile::isAlive)) {
                    if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                    if (proj.position().distanceTo(center) <= RADIUS) {
                        stasisProjectiles.add(proj);
                        proj.setNoGravity(true);
                        proj.setDeltaMovement(Vec3.ZERO);
                        proj.hurtMarked = true;
                    }
                }
            }

            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, arenaBox,
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= RADIUS);

            if (age == 3 || (age < BLADE_SLAM_TICK - 4 && age % 18 == 0)) {
                for (LivingEntity e : inside) {
                    FreezeManager.freezeEntity(level, e, 44);
                }
            }

            if (age == 28 || age == 52 || age == 76) {
                level.playSound(null, center.x, center.y + 3.0, center.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.15f + age * 0.004f);
                for (LivingEntity e : inside) {
                    dealIceMagicDamage(level, casterId, e, 4.2f, 44, "winters_domain", 1);
                }
            }

            if (age == BLADE_SLAM_TICK) {
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.0f, 0.50f);
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.65f, 0.95f);
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.75f, 0.80f);

                for (Projectile p : stasisProjectiles) {
                    if (p.isAlive()) {
                        Vec3 pp = p.position();
                        PacketDistributor.sendToPlayersNear(level, null, pp.x, pp.y, pp.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, pp.x, pp.y, pp.z, 0, 1, 0, 0.65f));
                        p.discard();
                    }
                }
                stasisProjectiles.clear();

                for (LivingEntity e : inside) {
                    boolean wasFrozen = FreezeManager.isFrozen(e);
                    FreezeManager.unfreezeEntity(e, false);
                    dealIceMagicDamage(level, casterId, e, wasFrozen ? 24.0f : 14.0f, 0, "winters_domain", 12);
                    Vec3 out = e.position().subtract(center);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 1.25, 0.62, h.z * 1.25);
                    e.hurtMarked = true;
                }

                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.5, center.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, center.x, center.y + 1.5, center.z, 0, 1, 0, 4.4f));
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // EPIC SLIME SPELL TASKS (17..24 — 8 UNIQUE GELATINOUS MECHANICS)
    // =========================================================================

    // 17. ЛИПКИЙ КОМ (упругий прыгающий сгусток, до 2 отскоков -> приклеивает врагов к земле!)
    private static class StickyGlobTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private Vec3 vel;
        private int bouncesLeft = 2;
        private int age = 0;

        StickyGlobTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 initialVel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = start;
            this.vel = initialVel;
        }

        @Override
        public boolean tick() {
            age++;
            vel = vel.add(0, -0.055, 0); // упругая дуга падения
            Vec3 next = pos.add(vel);

            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.85),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                splat(hits.get(0).position().add(0, 0.4, 0));
                return false;
            }

            BlockHitResult blockHit = level.clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (blockHit.getType() != HitResult.Type.MISS) {
                Vec3 hitLoc = blockHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, hitLoc.x, hitLoc.y, hitLoc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, hitLoc.x, hitLoc.y + 0.1, hitLoc.z, 0, 1, 0, 0.8f));
                level.playSound(null, hitLoc.x, hitLoc.y, hitLoc.z, SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, 1.15f);

                if (bouncesLeft > 0) {
                    bouncesLeft--;
                    Vec3 n = Vec3.atLowerCornerOf(blockHit.getDirection().getNormal());
                    vel = vel.subtract(n.scale(1.85 * vel.dot(n)));
                    if (n.y > 0.5 && vel.y < 0.35) vel = new Vec3(vel.x, 0.42, vel.z);
                    pos = hitLoc.add(n.scale(0.18));
                    return true;
                } else {
                    splat(hitLoc);
                    return false;
                }
            }

            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_SLIME_GLOB_STEP, pos.x, pos.y, pos.z, next.x, next.y, next.z, 0.42f));
            pos = next;
            return age < 55;
        }

        private void splat(Vec3 center) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.3f, 0.8f);
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, center.x, center.y, center.z, 0, 1, 0, 1.45f));
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(3.2),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                if (target.position().distanceTo(center) <= 3.3) {
                    dealSlimeMagicDamage(level, casterId, target, 6.0f, 60, "sticky_glob", 2, 0.0f);
                }
            }
        }
    }

    // 18. СКОЛЬЖЕНИЕ СЛИЗИ (4.5 сек сверхскольжения по слизи + приклеивающий след за магом)
    private static class SlimeGlideTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final List<TrailNode> trail = new ArrayList<>();
        private final Map<UUID, Integer> lastHit = new HashMap<>();
        private int age = 0;

        private record TrailNode(Vec3 pos, int expireTick) {}

        SlimeGlideTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player != null && player.isAlive() && age <= 90) {
                player.fallDistance = 0.0f;
                // Плавный импульс скольжения вперёд по направлению взгляда
                Vec3 look = player.getLookAngle();
                Vec3 flat = new Vec3(look.x, 0, look.z);
                if (flat.lengthSqr() > 1e-4) {
                    flat = flat.normalize();
                    Vec3 cur = player.getDeltaMovement();
                    double targetSpd = 0.56;
                    Vec3 blended = new Vec3(cur.x * 0.55 + flat.x * targetSpd * 0.45,
                            cur.y,
                            cur.z * 0.55 + flat.z * targetSpd * 0.45);
                    player.setDeltaMovement(blended);
                    player.hurtMarked = true;
                }
                if (age % 3 == 0) {
                    trail.add(new TrailNode(player.position(), age + 55));
                }
                if (age % 14 == 0) {
                    level.playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL,
                            SoundSource.PLAYERS, 0.65f, 1.3f);
                }
            }

            // След слизи приклеивает преследователей к земле и наносит разъедающий урон
            trail.removeIf(n -> age > n.expireTick);
            if (age % 4 == 0) {
                for (TrailNode node : trail) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(node.pos, node.pos).inflate(1.45, 1.2, 1.45),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        int cd = lastHit.getOrDefault(e.getUUID(), 0);
                        if (age >= cd) {
                            lastHit.put(e.getUUID(), age + 24);
                            dealSlimeMagicDamage(level, casterId, e, 2.5f, 50, "slime_glide", 2, 0.4f);
                        }
                    }
                }
            }
            return age < 145 && (!trail.isEmpty() || age <= 90);
        }
    }

    // 19 & 23. ПАРАЗИТНАЯ СЛИЗЬ / РОЙ ПОГЛОТИТЕЛЕЙ (прыгают на врагов, цепляются, разъедают и регенят мага!)
    private static class ParasiteSwarmTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final List<Parasite> parasites = new ArrayList<>();
        private final int maxAge;
        private final boolean explodeOnEnd;
        private int age = 0;

        private static class Parasite {
            Vec3 pos;
            LivingEntity host;
            int ticksSinceAttach = 0;
            boolean alive = true;

            Parasite(Vec3 start, LivingEntity initialHost) {
                this.pos = start;
                this.host = initialHost;
            }
        }

        ParasiteSwarmTask(ServerLevel level, UUID casterId, Vec3 origin, int count, double searchRadius,
                          int duration, boolean explodeOnEnd) {
            this.level = level;
            this.casterId = casterId;
            this.maxAge = duration;
            this.explodeOnEnd = explodeOnEnd;

            List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(origin, origin).inflate(searchRadius),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(origin)));

            for (int i = 0; i < count; i++) {
                double ang = (Math.PI * 2.0 * i) / count;
                Vec3 start = origin.add(Math.cos(ang) * 0.9, 0.25, Math.sin(ang) * 0.9);
                LivingEntity target = found.isEmpty() ? null : found.get(i % found.size());
                parasites.add(new Parasite(start, target));
            }
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            Vec3 casterCenter = caster != null ? caster.position().add(0, 1.1, 0) : null;

            boolean anyAlive = false;
            for (Parasite p : parasites) {
                if (!p.alive) continue;
                anyAlive = true;

                // Если хозяин погиб — паразит взрывается (в ульте) или ищет новую жертву!
                if (p.host == null || !p.host.isAlive()) {
                    if (explodeOnEnd && p.ticksSinceAttach > 0) {
                        burstParasite(p.pos);
                    }
                    List<LivingEntity> nextList = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(p.pos, p.pos).inflate(13.0),
                            e -> e.isAlive() && !e.getUUID().equals(casterId));
                    p.host = nextList.isEmpty() ? null : nextList.stream()
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(p.pos))).orElse(null);
                    p.ticksSinceAttach = 0;
                    if (p.host == null) continue;
                }

                Vec3 hostCenter = p.host.position().add(0, p.host.getBbHeight() * 0.55, 0);
                double dist = p.pos.distanceTo(hostCenter);

                if (dist > 1.15 && p.ticksSinceAttach == 0) {
                    // Паразит прыжком стремится к врагу
                    Vec3 step = hostCenter.subtract(p.pos).normalize().scale(Math.min(dist, 1.35));
                    Vec3 next = p.pos.add(step);
                    PacketDistributor.sendToPlayersNear(level, null, p.pos.x, p.pos.y, p.pos.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_SLIME_GLOB_STEP, p.pos.x, p.pos.y, p.pos.z,
                                    next.x, next.y, next.z, explodeOnEnd ? 0.42f : 0.34f));
                    p.pos = next;
                } else {
                    // ВЦЕПИЛСЯ! Разъедает врага и перекачивает здоровье обратно к магу!
                    p.pos = hostCenter;
                    if (p.ticksSinceAttach == 0) {
                        StickyManager.setParasiteVisual(level, p.host, maxAge - age, 1);
                        level.playSound(null, hostCenter.x, hostCenter.y, hostCenter.z,
                                SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 0.9f, 1.35f);
                    }
                    p.ticksSinceAttach++;

                    int interval = explodeOnEnd ? 14 : 16;
                    if (p.ticksSinceAttach % interval == 1) {
                        float dmg = explodeOnEnd ? 2.8f : 2.1f;
                        float heal = explodeOnEnd ? 1.4f : 1.0f;
                        String spId = explodeOnEnd ? "swarm_of_leeches" : "parasite_ooze";
                        dealSlimeMagicDamage(level, casterId, p.host, dmg, 0, spId, 2, heal);
                        p.host.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 35, 0, false, false));
                        p.host.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 1, false, false));

                        if (explodeOnEnd && caster != null && caster.isAlive() && caster.getHealth() >= caster.getMaxHealth()) {
                            caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 60, 0, false, false));
                        }

                        // Зелёный светящийся поток высасывания жизни от врага к магу!
                        if (casterCenter != null) {
                            PacketDistributor.sendToPlayersNear(level, null, hostCenter.x, hostCenter.y, hostCenter.z, 96.0,
                                    new VfxPayload(VfxPayload.TYPE_SLIME_SIPHON_BEAM,
                                            hostCenter.x, hostCenter.y, hostCenter.z,
                                            casterCenter.x, casterCenter.y, casterCenter.z, 0.20f));
                        }
                    }
                }
            }

            if (age >= maxAge) {
                if (explodeOnEnd) {
                    for (Parasite p : parasites) {
                        if (p.ticksSinceAttach > 0) burstParasite(p.pos);
                    }
                }
                return false;
            }
            return anyAlive;
        }

        private void burstParasite(Vec3 center) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.7f);
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, center.x, center.y, center.z, 0, 1, 0, 1.5f));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(3.4),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                dealSlimeMagicDamage(level, casterId, e, 5.5f, 55, "swarm_of_leeches", 4, 0.6f);
            }
        }
    }

    // 20. КЛЕЙКОЕ БОЛОТО (6-блоковая зона, намертво приклеивающая к земле и разъедающая врагов)
    private static class AdhesiveMireTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 110;

        AdhesiveMireTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB area = new AABB(center.x - 5.8, center.y - 1.2, center.z - 5.8,
                    center.x + 5.8, center.y + 2.8, center.z + 5.8);
            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 6.0);

            if (age == 2 || age % 15 == 0) {
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                for (LivingEntity t : inside) {
                    boolean newlyGlued = !StickyManager.isGlued(t);
                    StickyManager.glueToGround(level, t, 45);
                    t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 45, 0, false, false));
                    if (newlyGlued && caster != null) {
                        WizardProgressionManager.grantXp(caster, 4, false);
                    }
                }
                if (!inside.isEmpty()) {
                    level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_SQUISH_SMALL,
                            SoundSource.PLAYERS, 0.8f, 0.75f);
                }
            }
            return age < DURATION;
        }
    }

    // 21. УПРУГИЙ БАТУТ (подбрасывает мага без урона от падения; швыряет и приклеивает врагов!)
    private static class ElasticTrampolineTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Map<UUID, Integer> bounceCd = new HashMap<>();
        private int age = 0;
        private static final int DURATION = 140;

        ElasticTrampolineTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB pad = new AABB(center.x - 2.9, center.y - 0.6, center.z - 2.9,
                    center.x + 2.9, center.y + 1.8, center.z + 2.9);

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, pad, LivingEntity::isAlive)) {
                int readyAt = bounceCd.getOrDefault(e.getUUID(), 0);
                if (age < readyAt) continue;

                if (e.getUUID().equals(casterId)) {
                    bounceCd.put(e.getUUID(), age + 18);
                    Vec3 look = e.getLookAngle();
                    e.setDeltaMovement(look.x * 0.75, 1.28, look.z * 0.75);
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;
                    e.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0, false, false));
                    level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.3f, 0.9f);
                    PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.3, center.z, 80.0,
                            new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, center.x, center.y + 0.3, center.z, 0, 1, 0, 1.15f));
                } else {
                    bounceCd.put(e.getUUID(), age + 24);
                    Vec3 out = e.position().subtract(center);
                    Vec3 horiz = new Vec3(out.x, 0, out.z);
                    horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                    e.setDeltaMovement(horiz.x * 1.15, 1.05, horiz.z * 1.15);
                    e.hurtMarked = true;
                    dealSlimeMagicDamage(level, casterId, e, 6.0f, 45, "elastic_trampoline", 4, 0.0f);
                    level.playSound(null, center.x, center.y, center.z, SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS, 1.2f, 0.8f);
                    PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.5, center.z, 80.0,
                            new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, center.x, center.y + 0.5, center.z, 0, 1, 0, 1.3f));
                }
            }
            return age < DURATION;
        }
    }

    // 22. ВЯЗКОЕ ОБЪЯТИЕ (кокон слизи вокруг мага -> приклеивает врагов к себе -> мощный взрыв слизи!)
    private static class ViscousEmbraceTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final List<StuckVictim> stuck = new ArrayList<>();
        private final Set<UUID> stuckIds = new HashSet<>();
        private int age = 0;
        private static final int DURATION = 70; // 3.5 сек

        private record StuckVictim(LivingEntity entity, double orbitAngle, double heightOffset) {}

        ViscousEmbraceTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;

            Vec3 pCenter = player.position().add(0, 1.0, 0);

            // Захватываем и приклеиваем к кокону всех врагов в радиусе 6.5 блоков
            if (age < DURATION - 8 && age % 3 == 1) {
                for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(pCenter, pCenter).inflate(6.5, 4.0, 6.5),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && !stuckIds.contains(e.getUUID()))) {
                    if (near.position().distanceTo(pCenter) <= 6.5) {
                        stuckIds.add(near.getUUID());
                        double ang = Math.atan2(near.getZ() - pCenter.z, near.getX() - pCenter.x);
                        stuck.add(new StuckVictim(near, ang, 0.25 + (stuck.size() % 3) * 0.35));
                        level.playSound(null, near.getX(), near.getY(), near.getZ(),
                                SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0f, 1.1f);
                    }
                }
            }

            // Держим приклеенных врагов прямо на внешней поверхности сферы слизи вокруг мага!
            for (StuckVictim sv : stuck) {
                LivingEntity v = sv.entity;
                if (!v.isAlive()) continue;
                double ang = sv.orbitAngle + age * 0.08;
                double shellRad = 2.65;
                Vec3 anchor = new Vec3(
                        player.getX() + Math.cos(ang) * shellRad,
                        player.getY() + sv.heightOffset,
                        player.getZ() + Math.sin(ang) * shellRad
                );
                Vec3 toAnchor = anchor.subtract(v.position());
                v.setDeltaMovement(toAnchor.scale(0.55));
                v.fallDistance = 0.0f;
                v.hurtMarked = true;

                if (age % 14 == 0) {
                    dealSlimeMagicDamage(level, casterId, v, 1.5f, 0, "viscous_embrace", 1, 0.5f);
                }
            }

            // ФИНАЛЬНЫЙ ВЗРЫВ КОКОНА СЛИЗИ!
            if (age >= DURATION) {
                level.playSound(null, pCenter.x, pCenter.y, pCenter.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.3f, 1.15f);
                level.playSound(null, pCenter.x, pCenter.y, pCenter.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.8f, 0.55f);
                PacketDistributor.sendToPlayersNear(level, null, pCenter.x, pCenter.y, pCenter.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, pCenter.x, pCenter.y, pCenter.z, 0, 1, 0, 3.0f));

                Set<UUID> blasted = new HashSet<>();
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(pCenter, pCenter).inflate(7.0, 4.5, 7.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                    if (blasted.add(target.getUUID())) {
                        boolean wasStuck = stuckIds.contains(target.getUUID());
                        Vec3 out = target.position().subtract(pCenter);
                        Vec3 horiz = new Vec3(out.x, 0, out.z);
                        horiz = horiz.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : horiz.normalize();
                        target.setDeltaMovement(horiz.x * 1.25, 0.65, horiz.z * 1.25);
                        target.hurtMarked = true;
                        dealSlimeMagicDamage(level, casterId, target, wasStuck ? 12.0f : 8.0f, 65,
                                "viscous_embrace", wasStuck ? 10 : 3, 0.0f);
                    }
                }
                return false;
            }
            return true;
        }
    }

    // 24. ВЯЗКИЙ КАТАКЛИЗМ (гигантский 7.5-блоковый купол живой слизи: невесомость, высасывание жизни, взрыв + приклеивание!)
    private static class GelatinousTitanTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 100;
        private static final double RADIUS = 7.5;

        GelatinousTitanTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            Vec3 casterCenter = caster != null ? caster.position().add(0, 1.1, 0) : null;

            AABB dome = new AABB(center.x - RADIUS, center.y - 1.5, center.z - RADIUS,
                    center.x + RADIUS, center.y + RADIUS, center.z + RADIUS);
            List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, dome,
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= RADIUS);

            // Подвешиваем всех врагов внутри гигантского желе в вязкой невесомости и медленно тянем к центру!
            for (LivingEntity e : inside) {
                Vec3 toMid = center.add(0, 2.3, 0).subtract(e.position());
                e.setDeltaMovement(toMid.scale(0.08));
                e.fallDistance = 0.0f;
                e.hurtMarked = true;
            }

            // Каждые 16 тиков разъедание и перекачка здоровья в мага
            if (age % 16 == 4 && !inside.isEmpty()) {
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.2f, 0.7f);
                for (LivingEntity e : inside) {
                    dealSlimeMagicDamage(level, casterId, e, 2.8f, 0, "gelatinous_titan", 2, 0.85f);
                    if (casterCenter != null) {
                        Vec3 ePos = e.position().add(0, e.getBbHeight() * 0.5, 0);
                        PacketDistributor.sendToPlayersNear(level, null, ePos.x, ePos.y, ePos.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_SLIME_SIPHON_BEAM,
                                        ePos.x, ePos.y, ePos.z,
                                        casterCenter.x, casterCenter.y, casterCenter.z, 0.24f));
                    }
                }
            }

            // ФИНАЛЬНЫЙ ВЗРЫВ ГИГАНТСКОГО КУПОЛА СЛИЗИ: впечатывает всех в землю и приклеивает на 4.5 сек!
            if (age >= DURATION) {
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.8f, 0.75f);
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 2.0f, 0.5f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.5, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_SLIME_SPLASH, center.x, center.y + 1.5, center.z, 0, 1, 0, 3.8f));

                for (LivingEntity e : inside) {
                    e.setDeltaMovement(0, -1.25, 0);
                    e.hurtMarked = true;
                    dealSlimeMagicDamage(level, casterId, e, 11.5f, 90, "gelatinous_titan", 10, 0.0f);
                }
                return false;
            }
            return true;
        }
    }

    // =========================================================================
    // MYTHIC GRAVITY SPELL TASKS (25..32 — ZERO-G, ORBITS, BLACK HOLE, INVERSION)
    // =========================================================================

    // 25. ГРАВИ-ИМПУЛЬС (поднимает врагов в невесомость 3.5 сек; уже парящих — мощно отшвыривает!)
    private static class GravPulseTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin, dir;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        GravPulseTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.dir = dir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 p = origin.add(dir.scale(age * 1.45));
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(1.9),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                if (!hit.add(t.getUUID())) continue;
                if (GravityManager.isZeroG(t)) {
                    // КОМБО по парящему: срываем невесомость (без вечного стана!) и мощно отшвыриваем назад!
                    GravityManager.release(t);
                    dealGravityMagicDamage(level, casterId, t, 10.5f, 0, 0.0, "grav_pulse", 6);
                    t.setDeltaMovement(dir.x * 1.60, 0.45, dir.z * 1.60);
                    t.hurtMarked = true;
                    PacketDistributor.sendToPlayersNear(level, null, t.getX(), t.getY() + 0.8, t.getZ(), 96.0,
                            new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, t.getX(), t.getY() + 0.8, t.getZ(), 0, 1, 0, 1.3f));
                } else {
                    // Поднимаем в плавное парение на 2.1 сек (учитывает 2.5 сек иммунитет после выхода)
                    dealGravityMagicDamage(level, casterId, t, 5.5f, 42, 2.6, "grav_pulse", 2);
                    if (GravityManager.isZeroG(t)) {
                        t.setDeltaMovement(dir.x * 0.22, 0.34, dir.z * 0.22);
                        t.hurtMarked = true;
                    }
                }
            }
            return age < 12;
        }
    }

    // 26. НЕВЕСОМЫЙ ПОЛЁТ (5 сек парения мага в космо-дрейфе + подъём всех встречных врагов в Zero-G!)
    private static class ZeroGDriftTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Set<UUID> lifted = new HashSet<>();
        private int age = 0;

        ZeroGDriftTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;

            if (age <= 100) {
                player.fallDistance = 0.0f;
                Vec3 look = player.getLookAngle().normalize();
                Vec3 targetVel = look.scale(0.58);
                // Если зажат Shift — мягко зависаем на месте в невесомости!
                if (player.isShiftKeyDown()) {
                    targetVel = new Vec3(0, 0.02, 0);
                }
                player.setDeltaMovement(player.getDeltaMovement().scale(0.60).add(targetVel.scale(0.40)));
                player.hurtMarked = true;

                // Поднимаем в невесомость всех врагов, мимо которых пролетает маг
                Vec3 p = player.position().add(0, 0.9, 0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(4.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (lifted.add(e.getUUID())) {
                        dealGravityMagicDamage(level, casterId, e, 4.5f, 65, 3.2, "zero_g_drift", 3);
                        level.playSound(null, e.getX(), e.getY(), e.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.3f);
                    }
                }
                return true;
            }
            // Мягкое приземление после завершения невесомости
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            return false;
        }
    }

    // 27. ОРБИТАЛЬНЫЙ ЗАХВАТ (5 врагов плавно кружат по орбите вокруг мага в невесомости, затем катапультируются!)
    private static class OrbitalTetherTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final List<LivingEntity> captured = new ArrayList<>();
        private int age = 0;
        private static final int DURATION = 70; // 3.5 сек орбиты

        OrbitalTetherTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player != null) {
                Vec3 center = player.position().add(0, 1.2, 0);
                List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(10.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId));
                found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
                for (int i = 0; i < Math.min(5, found.size()); i++) {
                    LivingEntity t = found.get(i);
                    captured.add(t);
                    GravityManager.suspend(level, t, DURATION + 10, 2.5, true);
                }
            }
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive() || captured.isEmpty()) {
                for (LivingEntity e : captured) GravityManager.release(e);
                return false;
            }

            Vec3 pCenter = player.position().add(0, 1.3, 0);

            if (age < DURATION) {
                for (int i = 0; i < captured.size(); i++) {
                    LivingEntity e = captured.get(i);
                    if (!e.isAlive()) continue;
                    double ang = (age * 0.11) + (Math.PI * 2.0 * i) / captured.size();
                    double h = 2.3 + Math.sin(age * 0.12 + i * 1.5) * 0.65;
                    Vec3 orbitPos = new Vec3(
                            player.getX() + Math.cos(ang) * 4.2,
                            player.getY() + h,
                            player.getZ() + Math.sin(ang) * 4.2
                    );
                    Vec3 pull = orbitPos.subtract(e.position()).scale(0.32);
                    e.setDeltaMovement(pull);
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;

                    if (age % 4 == 1) {
                        Vec3 ePos = e.position().add(0, e.getBbHeight() * 0.5, 0);
                        PacketDistributor.sendToPlayersNear(level, null, pCenter.x, pCenter.y, pCenter.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_GRAV_TETHER_BEAM,
                                        pCenter.x, pCenter.y, pCenter.z, ePos.x, ePos.y, ePos.z, 0.16f));
                    }
                }
                return true;
            }

            // ФИНАЛ: Катапультируем всю орбиту вперёд по направлению взгляда мага!
            Vec3 launchDir = player.getLookAngle().normalize();
            level.playSound(null, pCenter.x, pCenter.y, pCenter.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.1f, 1.25f);
            for (LivingEntity e : captured) {
                if (!e.isAlive()) continue;
                GravityManager.release(e);
                dealGravityMagicDamage(level, casterId, e, 10.5f, 35, 1.0, "orbital_tether", 5);
                e.setDeltaMovement(launchDir.x * 1.85, Math.max(0.45, launchDir.y * 1.45 + 0.35), launchDir.z * 1.85);
                e.hurtMarked = true;
                PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY() + 0.6, e.getZ(), 96.0,
                        new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, e.getX(), e.getY() + 0.6, e.getZ(), 0, 1, 0, 1.1f));
            }
            return false;
        }
    }

    // 28. ПОЛЕ НЕВЕСОМОСТИ (6.5-бл. космический купол абсолютной невесомости на 6.5 сек!)
    private static class ZeroGSanctuaryTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> xpAwarded = new HashSet<>();
        private int age = 0;
        private static final int DURATION = 130;
        private static final double RADIUS = 6.5;

        ZeroGSanctuaryTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            // Игрок внутри поля получает «лунную» лёгкость: высокие плавные прыжки и 0 урона от падения!
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS) {
                caster.fallDistance = 0.0f;
                if (age % 10 == 1) {
                    caster.addEffect(new MobEffectInstance(MobEffects.JUMP, 25, 2, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false));
                }
            }

            // Все существа внутри купола плавно парят и дрейфуют в настоящей невесомости!
            AABB area = new AABB(center.x - RADIUS, center.y - 1.0, center.z - RADIUS,
                    center.x + RADIUS, center.y + RADIUS + 1.5, center.z + RADIUS);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                if (age == 2 || age % 12 == 0) {
                    GravityManager.suspend(level, e, 30, 3.2, false, true);
                    if (caster != null && xpAwarded.add(e.getUUID())) {
                        WizardProgressionManager.grantXp(caster, 6, false);
                    }
                }
            }
            return age < DURATION;
        }
    }

    // 29. ГРАВИТАЦИОННЫЙ ПРЕСС (комбо-удар: обрушивает всех парящих с огромным бонусным уроном!)
    private static class GravityCrushTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;

        GravityCrushTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 8) {
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5f, 0.6f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.1f, 0.7f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.2, center.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, center.x, center.y + 0.2, center.z, 0, 1, 0, 2.6f));

                AABB column = new AABB(center.x - 6.2, center.y - 1.5, center.z - 6.2,
                        center.x + 6.2, center.y + 16.0, center.z + 6.2);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, column,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    double horizDist = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
                    if (horizDist <= 6.4) {
                        GravityManager.crushDown(level, e, casterId, "gravity_crush", 1.95, 9.5f, 1.6f);
                    }
                }
                return false;
            }
            return age < 12;
        }
    }

    // 30. КОЛЬЦА САТУРНА (наклонные планетные кольца и 6 лун вокруг мага: закручивают врагов в невесомую орбиту!)
    private static class SaturnRingsTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private static final int DURATION = 120;

        SaturnRingsTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(casterId);
            if (player == null || !player.isAlive()) return false;

            Vec3 center = player.position().add(0, 1.1, 0);
            AABB area = new AABB(center, center).inflate(6.0, 4.0, 6.0);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                double dist = e.position().distanceTo(center);
                if (dist >= 1.5 && dist <= 5.8) {
                    if (!GravityManager.isZeroG(e)) {
                        GravityManager.suspend(level, e, 36, 1.8, false);
                    }
                    Vec3 radial = new Vec3(e.getX() - center.x, 0, e.getZ() - center.z);
                    if (radial.lengthSqr() > 0.05) {
                        radial = radial.normalize();
                        Vec3 tangent = new Vec3(-radial.z, 0, radial.x);
                        // Поддерживаем врагов прямо в потоке вращающихся колец Сатурна
                        double idealRad = 4.6;
                        Vec3 ringCorrection = radial.scale((idealRad - dist) * 0.14);
                        e.setDeltaMovement(tangent.scale(0.32).add(ringCorrection.x, 0.04, ringCorrection.z));
                        e.hurtMarked = true;
                    }
                    if (age % 16 == 0) {
                        dealGravityMagicDamage(level, casterId, e, 4.5f, 36, 1.4, "saturn_rings", 2);
                        level.playSound(null, e.getX(), e.getY(), e.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.25f);
                    }
                }
            }
            return age < DURATION;
        }
    }

    // 31. ЧЁРНАЯ ДЫРА (5-сек. сингулярность с горизонтом событий: спиральная невесомость в 11 бл. + взрыв Сверхновой!)
    private static class SingularityWellTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> trapped = new HashSet<>();
        private int age = 0;
        private static final int DURATION = 100;

        SingularityWellTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB pullBox = new AABB(center, center).inflate(11.5);
            List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, pullBox,
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 11.5);

            for (LivingEntity e : victims) {
                trapped.add(e.getUUID());
                GravityManager.suspend(level, e, 24, 0.5, true, true);

                Vec3 toHole = center.subtract(e.position().add(0, e.getBbHeight() * 0.5, 0));
                double dist = toHole.length();
                if (dist > 0.45) {
                    Vec3 dirIn = toHole.normalize();
                    Vec3 tangent = new Vec3(-dirIn.z, 0.15, dirIn.x).normalize();
                    double pullStrength = Math.min(0.65, 0.18 + (1.0 - dist / 12.0) * 0.42);
                    Vec3 spiralVel = dirIn.scale(pullStrength).add(tangent.scale(0.28));
                    e.setDeltaMovement(e.getDeltaMovement().scale(0.55).add(spiralVel.scale(0.65)));
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;
                } else {
                    e.setDeltaMovement(Vec3.ZERO);
                    e.hurtMarked = true;
                }

                if (age % 14 == 0 && dist <= 5.5) {
                    dealGravityMagicDamage(level, casterId, e, 4.2f, 0, 0, "singularity_well", 2);
                }
            }

            if (age % 20 == 10) {
                level.playSound(null, center.x, center.y, center.z, SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1.3f, 0.5f);
            }

            // ФИНАЛЬНЫЙ КОЛЛАПС ХОКИНГА: ослепительный взрыв сингулярности!
            if (age >= DURATION) {
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.55f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.5f, 0.7f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, center.x, center.y, center.z, 0, 1, 0, 4.2f));

                for (LivingEntity e : victims) {
                    GravityManager.release(e);
                    Vec3 out = e.position().subtract(center);
                    out = out.lengthSqr() < 1e-4 ? new Vec3(0, 1, 0) : out.normalize();
                    e.setDeltaMovement(out.x * 1.45, Math.max(0.55, out.y * 1.1), out.z * 1.45);
                    e.hurtMarked = true;
                    dealGravityMagicDamage(level, casterId, e, 16.5f, 0, 0, "singularity_well", 14);
                }
                return false;
            }
            return true;
        }
    }

    // 32. ИНВЕРСИЯ НЕБА (обращает гравитацию в 10 бл.: уносит всех в небо в невесомость -> впечатывает с 10x силой!)
    private static class SkyInversionTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> inverted = new HashSet<>();
        private int age = 0;
        private static final int SLAM_TICK = 64; // 3.2 сек парения под небесным порталом

        SkyInversionTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            AABB box = new AABB(center.x - 10.2, center.y - 2.0, center.z - 10.2,
                    center.x + 10.2, center.y + 18.0, center.z + 10.2);
            List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e.isAlive() && !e.getUUID().equals(casterId)
                            && Math.hypot(e.getX() - center.x, e.getZ() - center.z) <= 10.2);

            if (age < SLAM_TICK) {
                for (LivingEntity e : targets) {
                    inverted.add(e.getUUID());
                    GravityManager.suspend(level, e, 25, 0.0, true, true);
                    double desiredSkyY = center.y + 8.8 + Math.sin(age * 0.10 + e.getId()) * 0.65;
                    double dy = Math.max(-0.20, Math.min(0.45, (desiredSkyY - e.getY()) * 0.14));
                    Vec3 cur = e.getDeltaMovement();
                    e.setDeltaMovement(cur.x * 0.85, cur.y * 0.5 + dy, cur.z * 0.85);
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;

                    if (age % 12 == 2) {
                        Vec3 ePos = e.position().add(0, e.getBbHeight() * 0.5, 0);
                        PacketDistributor.sendToPlayersNear(level, null, ePos.x, ePos.y, ePos.z, 128.0,
                                new VfxPayload(VfxPayload.TYPE_GRAV_TETHER_BEAM,
                                        ePos.x, center.y + 12.2, ePos.z, ePos.x, ePos.y, ePos.z, 0.18f));
                    }
                }
                return true;
            }

            // ГРАВИТАЦИЯ ВОЗВРАЩАЕТСЯ С 10-КРАТНОЙ СИЛОЙ!
            if (age == SLAM_TICK) {
                level.playSound(null, center.x, center.y + 3.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.8f, 0.6f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.55f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.2, center.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_GRAV_SHOCKWAVE, center.x, center.y + 0.2, center.z, 0, 1, 0, 4.5f));

                for (LivingEntity e : targets) {
                    GravityManager.crushDown(level, e, casterId, "sky_inversion", 2.35, 11.5f, 1.45f);
                }
                return false;
            }
            return false;
        }
    }

    // =========================================================================
    // ASH SCHOOL SPELL TASKS (Cinder Mark, Ash Clouds, Decoy, Pyroclastic Fall)
    // =========================================================================

    private static class CinderMarkTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, end;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        CinderMarkTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 end) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean tick() {
            age++;
            double f0 = (age - 1) / 6.0;
            double f1 = age / 6.0;
            Vec3 p0 = start.lerp(end, f0);
            Vec3 p1 = start.lerp(end, f1);
            for (LivingEntity t : level.getEntitiesOfClass(LivingEntity.class, new AABB(p0, p1).inflate(1.25),
                    e -> e.isAlive() && !e.getUUID().equals(casterId))) {
                if (hit.add(t.getUUID())) {
                    dealAshMagicDamage(level, casterId, t, 6.5f, true, false, "cinder_mark", 2);
                }
            }
            return age < 6;
        }
    }

    private static class AshCloudTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final double radius;
        private final int duration;
        private final boolean suffocating;
        private int age = 0;

        AshCloudTask(ServerLevel level, UUID casterId, Vec3 center, double radius, int duration, boolean suffocating) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
            this.radius = radius;
            this.duration = duration;
            this.suffocating = suffocating;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= radius) {
                if (age % 12 == 1) {
                    caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 28, 0, false, false));
                    if (suffocating) {
                        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 28, 0, false, false));
                    }
                }
            }

            if (age % 15 == 2) {
                AABB area = new AABB(center.x - radius, center.y - 1.0, center.z - radius,
                        center.x + radius, center.y + 4.5, center.z + radius);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= radius)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0, false, false));
                    if (suffocating) {
                        // Удушье сквозь броню + периодическая Тлеющая Метка
                        dealAshMagicDamage(level, casterId, e, 3.2f, age % 30 == 2, true, "suffocating_fog", 1);
                    } else if (age == 2) {
                        AshManager.applyCinderMark(level, e, 100);
                    }
                }
            }
            return age < duration;
        }
    }

    private static class AshenDecoyTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 decoyPos;
        private int age = 0;
        private static final int MAX_AGE = 100;

        AshenDecoyTask(ServerLevel level, UUID casterId, Vec3 decoyPos) {
            this.level = level;
            this.casterId = casterId;
            this.decoyPos = decoyPos;
        }

        @Override
        public boolean tick() {
            age++;
            // Переагриваем ближайших мобов: сбрасываем их цель с мага и тянем к фантому!
            AABB area = new AABB(decoyPos, decoyPos).inflate(9.5, 4.5, 9.5);
            List<LivingEntity> mobs = level.getEntitiesOfClass(LivingEntity.class, area,
                    e -> e.isAlive() && !e.getUUID().equals(casterId));

            boolean enemyTouched = false;
            for (LivingEntity e : mobs) {
                if (e instanceof Mob mob && age % 8 == 1) {
                    mob.setTarget(null);
                    mob.getNavigation().moveTo(decoyPos.x, decoyPos.y, decoyPos.z, 1.15);
                }
                if (age >= 16 && e.position().distanceTo(decoyPos) <= 1.8) {
                    enemyTouched = true;
                }
            }

            if (enemyTouched || age >= MAX_AGE) {
                level.playSound(null, decoyPos.x, decoyPos.y + 0.8, decoyPos.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25f, 0.9f);
                PacketDistributor.sendToPlayersNear(level, null, decoyPos.x, decoyPos.y + 0.9, decoyPos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_BURST, decoyPos.x, decoyPos.y + 0.9, decoyPos.z, 0, 1, 0, 2.3f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(decoyPos, decoyPos).inflate(5.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(decoyPos) <= 5.4) {
                        dealAshMagicDamage(level, casterId, e, 14.0f, true, true, "ashen_decoy", 7);
                        e.igniteForSeconds(4.0f);
                    }
                }
                return false;
            }
            return true;
        }
    }

    private static class PyroclasticFallTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 110;
        private static final double RADIUS = 9.0;

        PyroclasticFallTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // Каждые 10 тиков с вулканической тучи падает раскалённый столб пепла и углей
            if (age % 10 == 4 && age < DURATION - 8) {
                double ang = level.random.nextDouble() * Math.PI * 2.0;
                double r = Math.sqrt(level.random.nextDouble()) * (RADIUS - 1.2);
                Vec3 hit = snapToSurface(level, center.add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                level.playSound(null, hit.x, hit.y, hit.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.85f, 0.8f);
                PacketDistributor.sendToPlayersNear(level, null, hit.x, hit.y, hit.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_CINDER_PILLAR, hit.x, hit.y, hit.z, 0, 1, 0, 1.4f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hit, hit).inflate(2.8, 3.5, 2.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealAshMagicDamage(level, casterId, e, 6.5f, true, true, "pyroclastic_fall", 2);
                }
            }

            // Финальная пирокластическая волна по всей зоне 9 бл.!
            if (age >= DURATION) {
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.8f, 0.65f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.8, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_ASH_BURST, center.x, center.y + 0.8, center.z, 0, 1, 0, 4.0f));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 5.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        boolean marked = AshManager.consumeCinderMark(level, e);
                        dealAshMagicDamage(level, casterId, e, marked ? 17.5f : 11.0f, false, true, "pyroclastic_fall", marked ? 10 : 4);
                        e.igniteForSeconds(5.0f);
                    }
                }
                return false;
            }
            return true;
        }
    }

    // =========================================================================
    // RARE CLOUD SCHOOL TASKS (8 ОРИГИНАЛЬНЫХ ЗАКЛИНАНИЙ)
    // =========================================================================

    private static class CumulusStrikeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        CumulusStrikeTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult blockHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (blockHit.getType() != HitResult.Type.MISS) {
                detonate(blockHit.getLocation(), false);
                return false;
            }
            AABB box = new AABB(pos, next).inflate(1.35);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    boolean woke = dealCloudMagicDamage(level, casterId, e, 8.5f, 1.85f, false, "cumulus_strike", 2);
                    Vec3 kb = vel.normalize();
                    e.setDeltaMovement(kb.x * (woke ? 1.55 : 1.15), woke ? 0.55 : 0.38, kb.z * (woke ? 1.55 : 1.15));
                    e.hurtMarked = true;
                    detonate(e.position().add(0, e.getBbHeight() * 0.5, 0), woke);
                    if (hit.size() >= 4) return false;
                }
            }
            pos = next;
            return age < 22;
        }

        private void detonate(Vec3 at, boolean starryCrit) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, starryCrit ? 1.35f : 1.15f);
            PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, at.x, at.y, at.z, starryCrit ? 1 : 0, 1, 0, starryCrit ? 1.9f : 1.35f));
        }
    }

    private static class LullabyDriftTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 100;
        private static final double RADIUS = 5.2;

        LullabyDriftTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS && age % 20 == 2) {
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 35, 0, false, false));
            }
            if (age == 3 || age % 14 == 4) {
                AABB area = new AABB(center.x - RADIUS, center.y - 1.2, center.z - RADIUS,
                        center.x + RADIUS, center.y + 4.2, center.z + RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                    if (!CloudManager.isSleeping(e)) {
                        CloudManager.putToSleep(level, e, 90);
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "lullaby_drift", e, false, 2);
                    }
                }
            }
            return age < DURATION;
        }
    }

    /**
     * «Небесный Град Кулаков»:
     * Фаза 1 (тики 1..9) — высокий прыжок вверх на плотном облаке.
     * Фаза 2 (тики 10..62) — зависание в воздухе + 6 сокрушительных ударов гигантскими облачными кулаками
     *        в землю по прицелу мага (5 быстрых чередующихся кулаков + 6-й гигантский финишер)!
     * Фаза 3 (тик 63+) — безопасный плавный спуск без урона от падения.
     */
    private static class NimbusRideTask implements ActiveSpellInstance {
        private static final int[] PUNCH_TICKS = {14, 22, 30, 38, 46, 56};
        private static final int DURATION = 66;

        private final ServerLevel level;
        private final UUID casterId;
        private final double startY;
        private double hoverY;
        private boolean hoverLocked = false;
        private int punchIndex = 0;
        private int age = 0;
        private final List<PendingFist> pendingFists = new ArrayList<>();

        private static class PendingFist {
            final Vec3 impact;
            final boolean finisher;
            int ticksLeft;

            PendingFist(Vec3 impact, boolean finisher, int delayTicks) {
                this.impact = impact;
                this.finisher = finisher;
                this.ticksLeft = delayTicks;
            }
        }

        NimbusRideTask(ServerLevel level, UUID casterId, double startY) {
            this.level = level;
            this.casterId = casterId;
            this.startY = startY;
            this.hoverY = startY + 6.5;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            // Обрабатываем приземление запущенных облачных кулаков (точно в момент визуального удара!)
            if (!pendingFists.isEmpty()) {
                Iterator<PendingFist> pit = pendingFists.iterator();
                while (pit.hasNext()) {
                    PendingFist pf = pit.next();
                    pf.ticksLeft--;
                    if (pf.ticksLeft <= 0) {
                        pit.remove();
                        detonateFist(pf.impact, pf.finisher);
                    }
                }
            }

            if (caster == null || !caster.isAlive() || caster.isRemoved()) {
                return !pendingFists.isEmpty();
            }

            caster.fallDistance = 0.0f;
            CloudManager.grantFallProtection(caster, 90);

            // Фаза 2: Зависание в воздухе (тики 10..62)
            if (age >= 10 && age <= 62) {
                if (!hoverLocked) {
                    hoverY = Math.max(caster.getY(), startY + 5.8);
                    hoverLocked = true;
                }
                double bobY = hoverY + Math.sin((age - 10) * 0.20) * 0.16;
                double dy = (bobY - caster.getY()) * 0.38;
                Vec3 curV = caster.getDeltaMovement();
                caster.setDeltaMovement(curV.x * 0.72, Math.max(-0.22, Math.min(0.28, dy)), curV.z * 0.72);
                caster.hurtMarked = true;
            }

            // 6 чередующихся ударов облачными кулаками в точку взгляда на земле!
            if (punchIndex < PUNCH_TICKS.length && age == PUNCH_TICKS[punchIndex]) {
                boolean isFinisher = (punchIndex == PUNCH_TICKS.length - 1);
                boolean isRight = (punchIndex % 2 == 1);
                launchCloudFist(caster, isRight, isFinisher);
                punchIndex++;
            }

            // Финал: мягкий безопасный спуск
            if (age == 63) {
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, false));
                CloudManager.grantFallProtection(caster, 110);
            }

            return age < DURATION || !pendingFists.isEmpty();
        }

        private void launchCloudFist(ServerPlayer caster, boolean rightSide, boolean finisher) {
            Vec3 look = caster.getLookAngle().normalize();
            Vec3 flat = flatDirection(look);
            Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();

            // Ищем точку удара на земле: куда смотрит игрок (до 24 бл.), либо прямо вниз-вперёд под собой
            Vec3 target;
            if (look.y > 0.25) {
                // Если игрок смотрит в небо — бьём вниз в землю в 5 бл. перед ним
                target = snapToSurface(level, caster.position().add(flat.scale(5.0)));
            } else {
                target = raycastGround(level, caster, 24.0);
                // Если луч не долетел до блока (ушёл вдаль), опускаем к поверхности
                target = snapToSurface(level, target);
            }

            // Лёгкий естественный разброс для первых 5 кулаков, а 6-й финишер — строго в центр!
            if (!finisher) {
                double sx = (level.random.nextDouble() - 0.5) * 1.4;
                double sz = (level.random.nextDouble() - 0.5) * 1.4;
                target = snapToSurface(level, target.add(sx, 0, sz));
            }

            Vec3 fistStart = caster.position()
                    .add(0, 1.15, 0)
                    .add(right.scale(finisher ? 0.0 : (rightSide ? 1.45 : -1.45)))
                    .add(flat.scale(1.1));

            level.playSound(null, fistStart.x, fistStart.y, fistStart.z,
                    SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, finisher ? 1.3f : 0.95f, finisher ? 0.52f : (rightSide ? 0.72f : 0.84f));

            PacketDistributor.sendToPlayersNear(level, null, target.x, target.y, target.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_CLOUD_FIST_SLAM,
                            fistStart.x, fistStart.y, fistStart.z,
                            target.x, target.y, target.z,
                            finisher ? 1.60f : 1.05f));

            // Урон срабатывает ровно через 3 тика — в кадр сокрушительного удара кулака в землю!
            pendingFists.add(new PendingFist(target, finisher, 3));
        }

        private void detonateFist(Vec3 impact, boolean finisher) {
            double rad = finisher ? 4.6 : 3.0;
            float baseDmg = finisher ? 11.5f : 5.4f;
            float sleepCrit = finisher ? 1.90f : 1.75f;

            level.playSound(null, impact.x, impact.y, impact.z,
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                    finisher ? 1.65f : 0.95f, finisher ? 0.65f : (0.95f + level.random.nextFloat() * 0.25f));
            if (finisher) {
                level.playSound(null, impact.x, impact.y, impact.z,
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.1f, 0.92f);
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y + 0.4, impact.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, impact.x, impact.y + 0.4, impact.z, 0, 1, 0, 2.85f));
            }

            AABB area = new AABB(impact, impact).inflate(rad, 3.2, rad);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(impact) <= rad + 0.4) {
                    boolean woke = dealCloudMagicDamage(level, casterId, e, baseDmg, sleepCrit, false, "nimbus_ride", finisher ? 5 : 1);
                    Vec3 out = e.position().subtract(impact);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(0, 0, 0) : h.normalize();
                    if (finisher) {
                        e.setDeltaMovement(h.x * (woke ? 1.30 : 0.95), woke ? 0.70 : 0.54, h.z * (woke ? 1.30 : 0.95));
                    } else {
                        // Лёгкое подбрасывание-жонглирование внутри серии ударов!
                        e.setDeltaMovement(h.x * 0.28, 0.34, h.z * 0.28);
                    }
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static class ThunderheadTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 cloudPos;
        private final int cloudVfxId;
        private int age = 0;
        private static final int DURATION = 140;

        ThunderheadTask(ServerLevel level, UUID casterId, Vec3 startPos, int cloudVfxId) {
            this.level = level;
            this.casterId = casterId;
            this.cloudPos = startPos;
            this.cloudVfxId = cloudVfxId;
        }

        @Override
        public boolean tick() {
            age++;
            AABB search = new AABB(cloudPos.x - 11, cloudPos.y - 12, cloudPos.z - 11,
                    cloudPos.x + 11, cloudPos.y + 4, cloudPos.z + 11);
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, search,
                            e -> e.isAlive() && !e.getUUID().equals(casterId))
                    .stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(cloudPos.x, e.getY(), cloudPos.z)))
                    .orElse(null);

            if (prey != null) {
                Vec3 goal = new Vec3(prey.getX(), prey.getY() + 6.2, prey.getZ());
                Vec3 delta = goal.subtract(cloudPos);
                double len = delta.length();
                if (len > 0.15) cloudPos = cloudPos.add(delta.scale(Math.min(0.28, len) / len));
            }

            if (age % 5 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, cloudPos.x, cloudPos.y, cloudPos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_THUNDERHEAD_MOVE, cloudPos.x, cloudPos.y, cloudPos.z,
                                cloudVfxId, DURATION - age, 0, 1.0f));
            }

            if (age % 22 == 10) {
                Vec3 strikePos = prey != null
                        ? prey.position().add(0, prey.getBbHeight() * 0.5, 0)
                        : snapToSurface(level, new Vec3(cloudPos.x, cloudPos.y - 5.5, cloudPos.z));

                level.playSound(null, strikePos.x, strikePos.y, strikePos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15f, 1.25f);
                level.playSound(null, strikePos.x, strikePos.y, strikePos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.65f);

                PacketDistributor.sendToPlayersNear(level, null, strikePos.x, strikePos.y, strikePos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_STRIKE, cloudPos.x, cloudPos.y - 0.6, cloudPos.z,
                                strikePos.x, strikePos.y, strikePos.z, 1.15f));

                boolean anyWoke = false;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(strikePos, strikePos).inflate(2.6, 3.0, 2.6),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (dealCloudMagicDamage(level, casterId, e, 8.0f, 1.90f, true, "thunderhead", 3)) anyWoke = true;
                }
                if (anyWoke) {
                    for (LivingEntity neighbor : level.getEntitiesOfClass(LivingEntity.class, new AABB(strikePos, strikePos).inflate(4.2),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        if (neighbor.position().distanceTo(strikePos) > 2.2) {
                            Vec3 np = neighbor.position().add(0, neighbor.getBbHeight() * 0.5, 0);
                            PacketDistributor.sendToPlayersNear(level, null, np.x, np.y, np.z, 96.0,
                                    new VfxPayload(VfxPayload.TYPE_LIGHTNING_STRIKE, strikePos.x, strikePos.y, strikePos.z,
                                            np.x, np.y, np.z, 0.75f));
                            dealCloudMagicDamage(level, casterId, neighbor, 5.5f, 1.5f, true, "thunderhead", 2);
                        }
                    }
                }
            }
            return age < DURATION;
        }
    }

    private static class SunbreakBlessingTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private static final int DURATION = 110;

        SunbreakBlessingTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            if (age >= 12 && age % 12 == 0) {
                caster.heal(2.4f);
                PlayerMagicManager.restoreMana(caster, 2.5f);
                if (age % 24 == 0) {
                    level.playSound(null, caster.getX(), caster.getY() + 1.0, caster.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.45f);
                }

                Vec3 center = caster.position();
                AABB beam = new AABB(center.x - 4.2, center.y - 1.0, center.z - 4.2,
                        center.x + 4.2, center.y + 5.5, center.z + 4.2);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, beam,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e instanceof ServerPlayer ally) {
                        ally.heal(2.0f);
                        ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 0, false, true));
                    } else {
                        dealCloudMagicDamage(level, casterId, e, 3.2f, 1.5f, false, "sunbreak_blessing", 1);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 0.45, 0.16, h.z * 0.45);
                        e.hurtMarked = true;
                    }
                }
            }
            return age < DURATION;
        }
    }

    private static class CloudAnvilTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final double RADIUS = 5.5;

        CloudAnvilTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= 15 && age % 3 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS + 1.5, 4.0, RADIUS + 1.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (!CloudManager.isSleeping(e)) {
                        Vec3 pull = center.subtract(e.position());
                        Vec3 h = new Vec3(pull.x, 0, pull.z);
                        if (h.lengthSqr() > 0.25) {
                            h = h.normalize().scale(0.18);
                            e.setDeltaMovement(e.getDeltaMovement().add(h.x, 0, h.z));
                            e.hurtMarked = true;
                        }
                    }
                }
            }

            if (age == 19) {
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.7f, 0.62f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.2f, 0.85f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.5, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, center.x, center.y + 0.5, center.z, 0, 1, 0, 3.8f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 4.5, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        boolean woke = dealCloudMagicDamage(level, casterId, e, 16.0f, 1.90f, false, "cloud_anvil", 6);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, true));
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * (woke ? 1.35 : 0.95), woke ? 0.68 : 0.48, h.z * (woke ? 1.35 : 0.95));
                        e.hurtMarked = true;
                    }
                }
                return false;
            }
            return age < 22;
        }
    }

    private static class StarrySlumberTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 130;
        private static final double RADIUS = 9.5;

        StarrySlumberTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS && age % 18 == 1) {
                caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 35, 1, false, false));
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 35, 0, false, false));
            }

            if (age <= 104 && age % 8 == 2) {
                AABB area = new AABB(center, center).inflate(RADIUS, 5.5, RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                    if (!CloudManager.isSleeping(e)) {
                        CloudManager.putToSleep(level, e, 120);
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "starry_slumber", e, false, 3);
                    }
                    double hoverY = center.y + 1.15 + Math.sin(age * 0.14 + e.getId()) * 0.35;
                    double dy = (hoverY - e.getY()) * 0.25;
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.4, Math.max(-0.1, Math.min(0.24, dy)), e.getDeltaMovement().z * 0.4);
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;
                }
            }

            if (age == 114) {
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5f, 0.95f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.6f, 1.05f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.2, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, center.x, center.y + 1.2, center.z, 1, 1, 0, 4.6f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 6.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                    dealCloudMagicDamage(level, casterId, e, 14.5f, 1.85f, false, "starry_slumber", 9);
                    Vec3 out = e.position().subtract(center);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 1.1, 0.62, h.z * 1.1);
                    e.hurtMarked = true;
                }
            }
            return age < DURATION;
        }
    }

    private static class SupercellTempestTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 130;
        private static final double RADIUS = 11.0;

        SupercellTempestTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < 118 && age % 3 == 0) {
                AABB area = new AABB(center, center).inflate(RADIUS, 7.0, RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 rel = e.position().subtract(center);
                    double dist = Math.hypot(rel.x, rel.z);
                    if (dist <= RADIUS && dist > 0.35) {
                        double nx = rel.x / dist, nz = rel.z / dist;
                        double vx = (-nz * 0.22) - nx * 0.14;
                        double vz = (nx * 0.22) - nz * 0.14;
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.65).add(vx, 0.06, vz));
                        e.hurtMarked = true;
                    }
                }
            }

            if (age % 9 == 4 && age <= 112) {
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 6.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS);

                Vec3 hitPos;
                if (!targets.isEmpty()) {
                    LivingEntity chosen = targets.get(level.random.nextInt(targets.size()));
                    hitPos = chosen.position().add(0, chosen.getBbHeight() * 0.5, 0);
                } else {
                    double ang = level.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(level.random.nextDouble()) * (RADIUS - 1.5);
                    hitPos = snapToSurface(level, center.add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                }
                Vec3 cloudTop = new Vec3(hitPos.x + (level.random.nextDouble() - 0.5) * 3.0, center.y + 9.2, hitPos.z + (level.random.nextDouble() - 0.5) * 3.0);

                level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.05f, 1.15f + level.random.nextFloat() * 0.25f);
                PacketDistributor.sendToPlayersNear(level, null, hitPos.x, hitPos.y, hitPos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_STRIKE, cloudTop.x, cloudTop.y, cloudTop.z,
                                hitPos.x, hitPos.y, hitPos.z, 1.25f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(3.0, 3.5, 3.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealCloudMagicDamage(level, casterId, e, 7.5f, 1.80f, true, "supercell_tempest", 2);
                }
            }

            if (age == 122) {
                Vec3 megaTop = center.add(0, 10.5, 0);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.65f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.9f, 0.68f);

                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_STRIKE, megaTop.x, megaTop.y, megaTop.z,
                                center.x, center.y + 0.4, center.z, 2.4f));
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.6, center.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, center.x, center.y + 0.6, center.z, 0, 1, 0, 4.8f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 6.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                    dealCloudMagicDamage(level, casterId, e, 20.0f, 1.85f, true, "supercell_tempest", 10);
                    Vec3 out = e.position().subtract(center);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 1.45, 0.72, h.z * 1.45);
                    e.hurtMarked = true;
                }
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // COMMON EARTH SCHOOL TASKS (8 ОРИГИНАЛЬНЫХ ЗАКЛИНАНИЙ)
    // =========================================================================

    private static class BoulderTossTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private Vec3 vel;
        private int bounces = 0;
        private int age = 0;
        private final Set<UUID> recentHit = new HashSet<>();

        BoulderTossTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            vel = vel.add(0, -0.075, 0);
            Vec3 next = pos.add(vel);

            BlockHitResult hit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 hitLoc = hit.getLocation();
                if (bounces == 0 && hit.getDirection().getAxis().isVertical()) {
                    bounces++;
                    pos = hitLoc.add(0, 0.35, 0);
                    vel = new Vec3(vel.x * 0.85, Math.abs(vel.y) * 0.58 + 0.22, vel.z * 0.85);
                    recentHit.clear();
                    impactQuake(hitLoc, false);
                    return true;
                } else {
                    impactQuake(hitLoc, true);
                    return false;
                }
            }

            AABB box = new AABB(pos, next).inflate(1.15);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (recentHit.add(e.getUUID())) {
                    dealEarthMagicDamage(level, casterId, e, 7.8f, true, 1.35f, "boulder_toss", 2);
                    Vec3 kb = flatDirection(vel);
                    e.setDeltaMovement(kb.x * 0.95, 0.36, kb.z * 0.95);
                    e.hurtMarked = true;
                    if (bounces >= 1) {
                        impactQuake(e.position().add(0, 0.5, 0), true);
                        return false;
                    }
                }
            }

            pos = next;
            if (age >= 36) {
                impactQuake(pos, true);
                return false;
            }
            return true;
        }

        private void impactQuake(Vec3 at, boolean shatterShrapnel) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.3f, shatterShrapnel ? 0.62f : 0.78f);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, shatterShrapnel ? 0.95f : 0.65f, 0.85f);
            PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, at.x, at.y, at.z, shatterShrapnel ? 1 : 0, 1, 0, shatterShrapnel ? 2.25f : 1.45f));

            double rad = shatterShrapnel ? 3.8 : 2.6;
            float dmg = shatterShrapnel ? 6.8f : 4.5f;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(rad, 2.5, rad),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(at) <= rad) {
                    dealEarthMagicDamage(level, casterId, e, dmg, true, 1.35f, "boulder_toss", shatterShrapnel ? 2 : 1);
                    Vec3 out = e.position().subtract(at);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 0.65, 0.32, h.z * 0.65);
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static class TectonicSpikeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin;
        private final Vec3 dir;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;
        private int spawned = 0;

        TectonicSpikeTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            // 5 остроконечных базальтовых клыков бегут вперёд на 14 блоков (тики 2, 4, 6, 8, 10)
            if (age >= 2 && age <= 10 && age % 2 == 0) {
                spawned++;
                double dist = 1.6 + spawned * 2.55;
                Vec3 pt = snapToSurface(level, origin.add(dir.scale(dist)));
                float scale = 0.85f + spawned * 0.16f;

                level.playSound(null, pt.x, pt.y, pt.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.15f, 0.82f - spawned * 0.05f);
                level.playSound(null, pt.x, pt.y, pt.z, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.0f, 0.66f);

                PacketDistributor.sendToPlayersNear(level, null, pt.x, pt.y, pt.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_SPIKE, pt.x, pt.y, pt.z, dir.x, 1.0, dir.z, scale));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(2.2, 3.5, 2.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (hit.add(e.getUUID())) {
                        boolean sunderBonus = dealEarthMagicDamage(level, casterId, e, 8.2f, true, 1.50f, "tectonic_spike", 2);
                        e.setDeltaMovement(dir.x * 0.45, sunderBonus ? 0.82 : 0.62, dir.z * 0.45);
                        e.hurtMarked = true;
                        if (sunderBonus) {
                            PacketDistributor.sendToPlayersNear(level, null, pt.x, pt.y + 0.2, pt.z, 96.0,
                                    new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, pt.x, pt.y + 0.2, pt.z, 1, 1, 0, 1.7f));
                        }
                    }
                }
            }
            return age < 13;
        }
    }

    private static class EarthenRampartTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Vec3 normal;
        private final Vec3 right;
        private int age = 0;
        private static final int DURATION = 110;

        EarthenRampartTask(ServerLevel level, UUID casterId, Vec3 center, Vec3 normal) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
            this.normal = normal;
            this.right = normal.cross(new Vec3(0, 1, 0)).normalize();
        }

        @Override
        public boolean tick() {
            age++;

            // Активный барьер: физически не пускает врагов сквозь изогнутую стену 5 плит!
            if (age < DURATION - 4 && age % 2 == 0) {
                AABB wallBox = new AABB(center, center).inflate(4.4, 3.6, 4.4);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, wallBox,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 rel = e.position().subtract(center);
                    double sideProj = rel.dot(right);
                    double fwdProj = rel.dot(normal);
                    if (Math.abs(sideProj) <= 3.6 && Math.abs(fwdProj) <= 1.35 && rel.y >= -0.8 && rel.y <= 3.3) {
                        double pushSign = fwdProj >= -0.15 ? 1.0 : -1.0;
                        e.setDeltaMovement(normal.x * pushSign * 0.72, Math.max(0.18, e.getDeltaMovement().y), normal.z * pushSign * 0.72);
                        e.hurtMarked = true;
                        if (age == 2) {
                            dealEarthMagicDamage(level, casterId, e, 5.0f, true, 1.35f, "earthen_rampart", 2);
                        }
                    }
                }
            }

            // Финал: стена рушится вперёд, давя врагов обвалом камня!
            if (age >= DURATION) {
                Vec3 crushCenter = center.add(normal.scale(2.6));
                level.playSound(null, crushCenter.x, crushCenter.y, crushCenter.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 1.5f, 0.55f);
                level.playSound(null, crushCenter.x, crushCenter.y, crushCenter.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 0.72f);
                PacketDistributor.sendToPlayersNear(level, null, crushCenter.x, crushCenter.y + 0.3, crushCenter.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, crushCenter.x, crushCenter.y + 0.3, crushCenter.z, 1, 1, 0, 2.8f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(crushCenter, crushCenter).inflate(4.2, 3.0, 4.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealEarthMagicDamage(level, casterId, e, 10.5f, true, 1.50f, "earthen_rampart", 4);
                    e.setDeltaMovement(normal.x * 1.15, 0.45, normal.z * 1.15);
                    e.hurtMarked = true;
                }
                return false;
            }
            return true;
        }
    }

    private static class BurrowSurgeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 dir;
        private final Set<UUID> pathHit = new HashSet<>();
        private int age = 0;
        private static final int DURATION = 22;

        BurrowSurgeTask(ServerLevel level, UUID casterId, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            if (age < DURATION) {
                Vec3 steer = flatDirection(caster.getLookAngle()).lerp(dir, 0.35).normalize();
                caster.setDeltaMovement(steer.x * 1.08, Math.min(0.12, caster.getDeltaMovement().y), steer.z * 1.08);
                caster.fallDistance = 0.0f;
                caster.hurtMarked = true;

                if (age % 5 == 0) {
                    level.playSound(null, caster.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.PLAYERS, 1.0f, 0.72f);
                }

                // Раздвигает врагов на пути гребня земли
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(1.9, 1.5, 1.9),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (pathHit.add(e.getUUID())) {
                        dealEarthMagicDamage(level, casterId, e, 6.0f, true, 1.35f, "burrow_surge", 2);
                        e.setDeltaMovement(steer.x * 0.65, 0.48, steer.z * 0.65);
                        e.hurtMarked = true;
                    }
                }
                return true;
            }

            // Финальный вырыв из земли фонтаном скал!
            EarthManager.setBurrowing(level, caster, 0);
            Vec3 pop = caster.position();
            caster.setDeltaMovement(caster.getDeltaMovement().x * 0.35, 0.56, caster.getDeltaMovement().z * 0.35);
            caster.hurtMarked = true;

            level.playSound(null, pop.x, pop.y, pop.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.35f, 0.72f);
            level.playSound(null, pop.x, pop.y, pop.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4f, 0.60f);
            PacketDistributor.sendToPlayersNear(level, null, pop.x, pop.y + 0.2, pop.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, pop.x, pop.y + 0.2, pop.z, 1, 1, 0, 3.0f));

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pop, pop).inflate(4.6, 3.5, 4.6),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(pop) <= 4.8) {
                    dealEarthMagicDamage(level, casterId, e, 11.0f, true, 1.55f, "burrow_surge", 4);
                    Vec3 out = e.position().subtract(pop);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? dir : h.normalize();
                    e.setDeltaMovement(h.x * 0.95, 0.74, h.z * 0.95);
                    e.hurtMarked = true;
                }
            }
            return false;
        }
    }

    private static class GaiaHammerTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 casterOrigin;
        private final Vec3 impact;
        private final Vec3 dir;
        private int age = 0;

        GaiaHammerTask(ServerLevel level, UUID casterId, Vec3 casterOrigin, Vec3 impact, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.casterOrigin = casterOrigin;
            this.impact = impact;
            this.dir = dir;
        }

        @Override
        public boolean tick() {
            age++;
            // Тик 10: гигантский молот впечатывается в землю!
            if (age == 10) {
                level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.5f, 0.52f);
                level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.65f, 0.62f);
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y + 0.2, impact.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, impact.x, impact.y + 0.2, impact.z, 1, 1, 0, 3.9f));

                // Ударная волна по 6.5-бл. конусу перед магом!
                AABB box = new AABB(impact, impact).inflate(6.5, 4.0, 6.5);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 toE = e.position().subtract(casterOrigin);
                    double d = e.position().distanceTo(impact);
                    if (d <= 5.2 || (toE.length() <= 8.5 && toE.normalize().dot(dir) > 0.45)) {
                        boolean sundered = dealEarthMagicDamage(level, casterId, e, 17.5f, true, 1.85f, "gaia_hammer", 6);
                        Vec3 out = e.position().subtract(impact);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? dir : h.normalize();
                        e.setDeltaMovement(h.x * (sundered ? 1.35 : 0.95), sundered ? 0.72 : 0.52, h.z * (sundered ? 1.35 : 0.95));
                        e.hurtMarked = true;
                    }
                }
                return false;
            }
            return age < 12;
        }
    }

    private static class EarthquakeFaultTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 120;
        private static final double RADIUS = 10.5;

        EarthquakeFaultTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // 5 мощных сейсмических толчков каждые 22 тика!
            if (age == 12 || age == 34 || age == 56 || age == 78 || age == 104) {
                boolean isFinal = (age == 104);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                        isFinal ? 1.9f : 1.25f, isFinal ? 0.52f : 0.66f);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.4f, 0.55f);

                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 0.15, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_EARTH_SEISMIC_BURST, center.x, center.y + 0.15, center.z, 1, 1, 0, isFinal ? 4.8f : 3.2f));

                // 3 вырывающихся базальтовых шипа в случайных точках разлома
                for (int s = 0; s < (isFinal ? 5 : 3); s++) {
                    double ang = level.random.nextDouble() * Math.PI * 2.0;
                    double r = 1.5 + Math.sqrt(level.random.nextDouble()) * (RADIUS - 2.0);
                    Vec3 sp = snapToSurface(level, center.add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
                    PacketDistributor.sendToPlayersNear(level, null, sp.x, sp.y, sp.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_EARTH_SPIKE, sp.x, sp.y, sp.z,
                                    Math.cos(ang) * 0.25, 1.0, Math.sin(ang) * 0.25, isFinal ? 1.75f : 1.25f));
                }

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 5.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        dealEarthMagicDamage(level, casterId, e, isFinal ? 13.5f : 6.2f, true, 1.45f, "earthquake_fault", isFinal ? 7 : 2);
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * (isFinal ? 1.1 : 0.35), isFinal ? 0.78 : 0.44, h.z * (isFinal ? 1.1 : 0.35));
                        e.hurtMarked = true;
                    }
                }
            }
            return age < DURATION;
        }
    }

    private static class MonolithCataclysmTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 130;
        private static final double RADIUS = 9.5;
        // 6 колоссальных монолитов бьют по очереди в тиках 24, 40, 56, 72, 88, 108!
        private static final int[] SLAM_TICKS = {24, 40, 56, 72, 88, 108};

        MonolithCataclysmTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            for (int i = 0; i < SLAM_TICKS.length; i++) {
                if (age == SLAM_TICKS[i]) {
                    boolean isFinal = (i == SLAM_TICKS.length - 1);
                    double ang = i * (Math.PI * 2.0 / 5.0);
                    Vec3 hitPos = isFinal
                            ? center
                            : snapToSurface(level, center.add(Math.cos(ang) * 4.4, 0, Math.sin(ang) * 4.4));

                    level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS,
                            isFinal ? 1.8f : 1.25f, isFinal ? 0.48f : 0.62f);
                    level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                            isFinal ? 2.0f : 1.3f, isFinal ? 0.55f : 0.72f);

                    PacketDistributor.sendToPlayersNear(level, null, hitPos.x, hitPos.y, hitPos.z, 140.0,
                            new VfxPayload(VfxPayload.TYPE_MONOLITH_SLAM, hitPos.x, hitPos.y, hitPos.z,
                                    Math.cos(ang), isFinal ? 1 : 0, Math.sin(ang), isFinal ? 1.95f : 1.25f));

                    double hitRad = isFinal ? RADIUS : 4.5;
                    float dmg = isFinal ? 21.0f : 9.5f;
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitPos, hitPos).inflate(hitRad, 5.5, hitRad),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        if (e.position().distanceTo(hitPos) <= hitRad) {
                            dealEarthMagicDamage(level, casterId, e, dmg, true, 1.65f, "monolith_cataclysm", isFinal ? 10 : 3);
                            Vec3 out = e.position().subtract(hitPos);
                            Vec3 h = new Vec3(out.x, 0, out.z);
                            h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                            e.setDeltaMovement(h.x * (isFinal ? 1.45 : 0.75), isFinal ? 0.80 : 0.45, h.z * (isFinal ? 1.45 : 0.75));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // MYTHIC VOID SCHOOL TASKS (8 ОРИГИНАЛЬНЫХ ЗАКЛИНАНИЙ)
    // =========================================================================

    private static class RiftSlashTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, end;
        private int age = 0;

        RiftSlashTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 end) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean tick() {
            age++;
            // Тик 1: первый бритвенный разрез пространства
            if (age == 1) {
                strikeLine(5.8f, 1, false);
            }
            // Тик 11: разлом резко схлопывается с истинным уроном и подтягиванием к линии трещины!
            if (age == 11) {
                Vec3 mid = start.lerp(end, 0.5);
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.55f);
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 0.65f);
                strikeLine(7.2f, 1, true);
                return false;
            }
            return age < 12;
        }

        private void strikeLine(float dmg, int stacks, boolean collapse) {
            AABB bounds = new AABB(start, end).inflate(1.85);
            Vec3 seg = end.subtract(start);
            double lenSq = Math.max(1e-4, seg.lengthSqr());
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, bounds,
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                Vec3 p = e.position().add(0, e.getBbHeight() * 0.5, 0);
                double t = Math.max(0.0, Math.min(1.0, p.subtract(start).dot(seg) / lenSq));
                Vec3 closest = start.add(seg.scale(t));
                if (p.distanceTo(closest) <= 1.75) {
                    dealVoidMagicDamage(level, casterId, e, dmg, stacks, false, false, "rift_slash", collapse ? 2 : 1);
                    if (collapse) {
                        Vec3 pull = closest.subtract(p);
                        if (pull.lengthSqr() > 0.04) {
                            e.setDeltaMovement(pull.normalize().scale(0.45).add(0, 0.22, 0));
                            e.hurtMarked = true;
                        }
                    }
                }
            }
        }
    }

    /**
     * «Путь сквозь Пустоту» (v0.12.0):
     * 1) Ставит 3D-проход в Разлом перед игроком (ждёт до 7 сек., пока игрок физически войдёт в портал).
     * 2) Когда игрок заходит в Разлом — переносит его в настоящее личное Измерение Пустоты (aetherium:void_realm):
     *    вокруг буквально бескрайний космос Пустоты, обычный мир полностью скрыт!
     * 3) Игрок свободно ходит по космосу Пустоты (1 блок = 2 блока реального мира, до 12 сек.).
     * 4) По нажатию [Shift] (или повторному ПКМ / таймеру) — открывается Портал Выхода,
     *    и маг появляется в реальном мире ровно там, куда дошёл (с проверкой noCollision — никогда не в блоках!).
     */
    private static class VoidDimensionWalkTask implements ActiveSpellInstance {
        private static final int GATE_WAIT_TICKS = 140; // 7 сек ожидания входа в портал
        private static final int VOID_WALK_TICKS = 240; // 12 сек прогулки в космосе Пустоты!
        private static final double DISTANCE_MULT = 2.0; // 1 блок в Пустоте = 2 блока реального мира

        private final ResourceKey<Level> returnDimKey;
        private final UUID casterId;
        private final Vec3 gatePos;
        private final Vec3 gateNormal;
        private final MinecraftServer server;

        private boolean insideVoid = false;
        private boolean usingRealDim = false;
        private Vec3 entryWorldPos;
        private Vec3 voidStartPos;
        private int waitAge = 0;
        private int voidAge = 0;

        VoidDimensionWalkTask(ServerLevel originLevel, UUID casterId, Vec3 gatePos, Vec3 gateNormal) {
            this.server = originLevel.getServer();
            this.returnDimKey = originLevel.dimension();
            this.casterId = casterId;
            this.gatePos = gatePos;
            this.gateNormal = gateNormal;
        }

        @Override
        public boolean tick() {
            ServerPlayer caster = server.getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) {
                return false;
            }

            // ФАЗА 1: Проход открыт — ждём, пока игрок зайдёт внутрь разлома!
            if (!insideVoid) {
                waitAge++;
                if (waitAge > GATE_WAIT_TICKS) {
                    return false;
                }
                if (!caster.level().dimension().equals(returnDimKey)) {
                    return false;
                }

                // Проверяем, подошёл ли игрок вплотную к проходу (шагнул в портал!)
                Vec3 playerMid = caster.position().add(0, 1.0, 0);
                if (waitAge >= 2 && playerMid.distanceTo(gatePos) <= 1.65) {
                    enterCosmicVoid(caster);
                }
                return true;
            }

            // ФАЗА 2: Игрок ВНУТРИ космоса Пустоты!
            voidAge++;
            caster.fallDistance = 0.0f;

            Vec3 curPos = caster.position();
            double dx = (curPos.x - voidStartPos.x) * DISTANCE_MULT;
            double dz = (curPos.z - voidStartPos.z) * DISTANCE_MULT;
            int realDist = (int) Math.round(Math.hypot(dx, dz));

            // Поддерживаем скорость и живой индикатор пройденного пути
            if (voidAge % 5 == 1 && voidAge < VOID_WALK_TICKS) {
                String sec = String.format(Locale.ROOT, "%.1f", (VOID_WALK_TICKS - voidAge) / 20.0f);
                caster.displayClientMessage(
                        Component.literal("✦ Космос Пустоты: путь " + realDist + "м  •  [Shift] — выйти в реальный мир (" + sec + "с)")
                                .withStyle(ChatFormatting.AQUA), true);
            }

            boolean wantsExit = (voidAge >= 12 && caster.isShiftKeyDown())
                    || VoidManager.consumeExitRequest(casterId)
                    || voidAge >= VOID_WALK_TICKS;

            if (wantsExit) {
                emergeAtWalkedDestination(caster, dx, dz);
                return false;
            }
            return true;
        }

        private void enterCosmicVoid(ServerPlayer caster) {
            insideVoid = true;
            entryWorldPos = caster.position();
            ServerLevel originLevel = caster.serverLevel();

            // Пробуем перенести в настоящее измерение aetherium:void_realm!
            ServerLevel voidLevel = server.getLevel(VoidManager.VOID_REALM_KEY);
            if (voidLevel != null) {
                usingRealDim = true;
                double vx = Math.floor(entryWorldPos.x) + 0.5;
                double vz = Math.floor(entryWorldPos.z) + 0.5;
                voidStartPos = new Vec3(vx, 64.0, vz);

                // Переносим игрока в бескрайний космос Пустоты (обычный мир полностью отсутствует!)
                caster.teleportTo(voidLevel, vx, 64.0, vz, caster.getYRot(), caster.getXRot());
                caster.setDeltaMovement(gateNormal.scale(0.35));
                caster.fallDistance = 0.0f;
                caster.hurtMarked = true;

                VoidManager.enterVoidRealm(voidLevel, caster, VOID_WALK_TICKS + 10);
                // Ставим Врата Входа позади игрока в космосе Пустоты, чтобы видеть точку отправления!
                Vec3 backGate = voidStartPos.subtract(gateNormal.scale(2.2)).add(0, 1.55, 0);
                PacketDistributor.sendToPlayersNear(voidLevel, null, backGate.x, backGate.y, backGate.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_PORTAL_GATE,
                                backGate.x, backGate.y, backGate.z,
                                gateNormal.x, VOID_WALK_TICKS, gateNormal.z, 1.15f));
                voidLevel.playSound(null, vx, 65.0, vz, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.70f, 1.55f);
                voidLevel.playSound(null, vx, 65.0, vz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.2f, 0.75f);
            } else {
                // Авто-фоллбэк для старых миров, где level.dat заблокировал новые измерения:
                // 100% непрозрачная сфера космоса на клиенте полностью скрывает обычный мир!
                usingRealDim = false;
                voidStartPos = entryWorldPos;
                VoidManager.enterVoidRealm(originLevel, caster, VOID_WALK_TICKS + 10);
                originLevel.playSound(null, entryWorldPos.x, entryWorldPos.y + 1.0, entryWorldPos.z,
                        SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.70f, 1.55f);
            }

            caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, VOID_WALK_TICKS + 10, 1, false, false));
            caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, VOID_WALK_TICKS + 10, 0, false, false));
        }

        private void emergeAtWalkedDestination(ServerPlayer caster, double dx, double dz) {
            ServerLevel returnLevel = server.getLevel(returnDimKey);
            if (returnLevel == null) returnLevel = server.overworld();

            double destX = entryWorldPos.x + dx;
            double destZ = entryWorldPos.z + dz;
            Vec3 safeDest = findGuaranteedSafePos(returnLevel, caster, destX, entryWorldPos.y, destZ);

            VoidManager.exitVoidRealm(caster.serverLevel(), caster);
            VoidManager.grantPhaseInvuln(caster, 24);
            VoidManager.grantFallProtection(caster, 100);
            caster.removeEffect(MobEffects.MOVEMENT_SPEED);
            caster.removeEffect(MobEffects.INVISIBILITY);

            if (usingRealDim) {
                caster.teleportTo(returnLevel, safeDest.x, safeDest.y, safeDest.z, caster.getYRot(), caster.getXRot());
            } else {
                caster.teleportTo(safeDest.x, safeDest.y, safeDest.z);
            }
            Vec3 flat = flatDirection(caster.getLookAngle());
            caster.setDeltaMovement(flat.x * 0.45, 0.16, flat.z * 0.45);
            caster.fallDistance = 0.0f;
            caster.hurtMarked = true;

            int distM = (int) Math.round(Math.hypot(dx, dz));
            caster.displayClientMessage(
                    Component.literal("✦ Вы вышли из Разлома Пустоты (перенесено на " + distM + "м)!")
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);

            Vec3 portalPos = safeDest.subtract(flat.scale(1.1)).add(0, 1.55, 0);
            returnLevel.playSound(null, portalPos.x, portalPos.y, portalPos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 1.25f);
            returnLevel.playSound(null, portalPos.x, portalPos.y, portalPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25f, 1.15f);
            returnLevel.playSound(null, portalPos.x, portalPos.y, portalPos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.95f, 1.45f);

            // Величественный Портал Выхода позади игрока + взрыв Пустоты!
            PacketDistributor.sendToPlayersNear(returnLevel, null, portalPos.x, portalPos.y, portalPos.z, 128.0,
                    new VfxPayload(VfxPayload.TYPE_VOID_PORTAL_GATE,
                            portalPos.x, portalPos.y, portalPos.z,
                            flat.x, 48, flat.z, 1.35f));
            PacketDistributor.sendToPlayersNear(returnLevel, null, safeDest.x, safeDest.y + 1.0, safeDest.z, 128.0,
                    new VfxPayload(VfxPayload.TYPE_VOID_BURST, safeDest.x, safeDest.y + 1.0, safeDest.z, 1, 1, 0, 2.5f));

            // Лёгкая волна выхода отталкивает врагов рядом с точкой появления
            for (LivingEntity e : returnLevel.getEntitiesOfClass(LivingEntity.class, new AABB(safeDest, safeDest).inflate(4.5, 3.0, 4.5),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(safeDest) <= 4.7) {
                    dealVoidMagicDamage(returnLevel, casterId, e, 8.5f, 2, false, false, "void_blink", 3);
                    Vec3 out = e.position().subtract(safeDest);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? flat : h.normalize();
                    e.setDeltaMovement(h.x * 0.85, 0.38, h.z * 0.85);
                    e.hurtMarked = true;
                }
            }
        }
    }

    private static class RiftTurretTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 120;

        RiftTurretTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // Каждые 18 тиков все 3 парящих портала выпускают залп чёрных лучей-игл по врагам в 12 бл.!
            if (age >= 10 && age % 18 == 10 && age < DURATION - 4) {
                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(12.0, 6.0, 12.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && !VoidManager.isExiled(e));
                if (!enemies.isEmpty()) {
                    double baseRot = age * 0.04;
                    for (int p = 0; p < 3; p++) {
                        double ang = baseRot + p * (Math.PI * 2.0 / 3.0);
                        Vec3 portalPos = center.add(Math.cos(ang) * 2.4, 2.8 + Math.sin(age * 0.15 + p * 2.0) * 0.35, Math.sin(ang) * 2.4);
                        LivingEntity target = enemies.get(p % enemies.size());
                        Vec3 tgtPos = target.position().add(0, target.getBbHeight() * 0.5, 0);

                        level.playSound(null, portalPos.x, portalPos.y, portalPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.75f);
                        PacketDistributor.sendToPlayersNear(level, null, portalPos.x, portalPos.y, portalPos.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_VOID_BEAM, portalPos.x, portalPos.y, portalPos.z,
                                        tgtPos.x, tgtPos.y, tgtPos.z, 0.58f));

                        dealVoidMagicDamage(level, casterId, target, 4.6f, 1, false, false, "rift_turret", 1);
                    }
                }
            }
            return age < DURATION;
        }
    }

    private static class AnnihilationRayTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, end;
        private int age = 0;

        AnnihilationRayTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 end) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean tick() {
            age++;
            // Тик 5: основной залп луча Стирания (поглощает все стаки Эрозии + казнь <18% ХП!)
            if (age == 5) {
                AABB bounds = new AABB(start, end).inflate(2.4);
                Vec3 seg = end.subtract(start);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, bounds,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 p = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    double t = Math.max(0.0, Math.min(1.0, p.subtract(start).dot(seg) / lenSq));
                    Vec3 closest = start.add(seg.scale(t));
                    if (p.distanceTo(closest) <= 2.15) {
                        int consumed = dealVoidMagicDamage(level, casterId, e, 15.5f, 0, true, true, "annihilation_ray", 6);
                        if (consumed > 0 || !e.isAlive()) {
                            PacketDistributor.sendToPlayersNear(level, null, p.x, p.y, p.z, 112.0,
                                    new VfxPayload(VfxPayload.TYPE_VOID_BURST, p.x, p.y, p.z, 1, 1, 0, 1.9f + consumed * 0.35f));
                        }
                    }
                }
                return false;
            }
            return age < 8;
        }
    }

    /**
     * «Извержение Пустоты» (v0.12.0):
     * - Тики 1..14: землю разрывает огромная пасть Пустоты.
     * - Тики 14..46: из разлома вылезают щупальца Пустоты, хватают врагов в 8.5 бл. и затягивают их внутрь!
     * - Тик 46: разлом с грохотом захлопывается, поглощая затянутых врагов!
     * - Тик 94 (через 2.4 сек.): возле мага открывается разлом выброса и выкидывает всех врагов
     *   СТРОГО НЕ В БЛОКАХ (проверка реального хитбокса noCollision!) с сокрушительным уроном!
     */
    private static class VoidEruptionTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 riftCenter;
        private Vec3 lastCasterPos;
        private Vec3 lastCasterLook;
        private final List<LivingEntity> grabbed = new ArrayList<>();
        private final Set<UUID> grabbedIds = new HashSet<>();
        private final List<LivingEntity> swallowed = new ArrayList<>();
        private int age = 0;

        VoidEruptionTask(ServerLevel level, UUID casterId, Vec3 riftCenter, Vec3 casterPos, Vec3 casterLook) {
            this.level = level;
            this.casterId = casterId;
            this.riftCenter = riftCenter;
            this.lastCasterPos = casterPos;
            this.lastCasterLook = casterLook;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.serverLevel() == level) {
                lastCasterPos = caster.position();
                lastCasterLook = flatDirection(caster.getLookAngle());
            }

            // ФАЗА 2 (тики 14..45): Щупальца вылезают из разлома, хватают врагов и затягивают в центр!
            if (age == 14 || age == 22) {
                List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                                new AABB(riftCenter, riftCenter).inflate(8.8, 5.0, 8.8),
                                e -> e.isAlive() && !e.getUUID().equals(casterId)
                                        && !VoidManager.isExiled(e)
                                        && e.position().distanceTo(riftCenter) <= 8.8)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(riftCenter)))
                        .toList();

                for (LivingEntity e : nearby) {
                    if (grabbed.size() >= 8) break;
                    if (grabbedIds.add(e.getUUID())) {
                        grabbed.add(e);
                        dealVoidMagicDamage(level, casterId, e, 5.2f, 1, false, false, "rift_storm", 2);
                        level.playSound(null, e.getX(), e.getY() + 0.8, e.getZ(),
                                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 0.55f);
                        // Отправляем клиенту 3D-щупальце, привязанное прямо к этому мобу!
                        PacketDistributor.sendToPlayersNear(level, null, riftCenter.x, riftCenter.y, riftCenter.z, 128.0,
                                new VfxPayload(VfxPayload.TYPE_VOID_TENTACLE_GRAB,
                                        riftCenter.x, riftCenter.y + 0.1, riftCenter.z,
                                        e.getId(), 46 - age, 0, 1.0f));
                    }
                }
            }

            // Активное затягивание всех схваченных щупальцами врагов в пасть разлома!
            if (age >= 14 && age < 46 && !grabbed.isEmpty()) {
                for (LivingEntity e : grabbed) {
                    if (!e.isAlive() || e.isRemoved()) continue;
                    Vec3 targetCenter = riftCenter.add(0, 0.25, 0);
                    Vec3 pull = targetCenter.subtract(e.position());
                    double dist = pull.length();
                    if (dist > 0.35) {
                        double speed = Math.min(0.68, 0.24 + dist * 0.11);
                        e.setDeltaMovement(pull.scale(speed / dist).add(0, 0.05, 0));
                    } else {
                        e.setDeltaMovement(0, -0.08, 0);
                    }
                    e.fallDistance = 0.0f;
                    e.hurtMarked = true;
                }
            }

            // ФАЗА 3 (тик 46): РАЗЛОМ ЗАХЛОПЫВАЕТСЯ И ПРОГЛАТЫВАЕТ ВРАГОВ!
            if (age == 46) {
                level.playSound(null, riftCenter.x, riftCenter.y + 0.5, riftCenter.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.58f);
                level.playSound(null, riftCenter.x, riftCenter.y + 0.5, riftCenter.z,
                        SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.70f, 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, riftCenter.x, riftCenter.y + 0.5, riftCenter.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BURST, riftCenter.x, riftCenter.y + 0.5, riftCenter.z, 1, 1, 0, 3.4f));

                // Проглатываем всех схваченных + тех, кто оказался в центре разлома
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(riftCenter, riftCenter).inflate(5.2, 4.0, 5.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !VoidManager.isExiled(ent))) {
                    if (grabbedIds.add(e.getUUID())) {
                        grabbed.add(e);
                    }
                }

                Vec3 holdPos = riftCenter.add(0, 0.2, 0);
                for (LivingEntity e : grabbed) {
                    if (!e.isAlive() || e.isRemoved()) continue;
                    VoidManager.swallowIntoRift(level, e, holdPos, 64);
                    swallowed.add(e);
                }

                // Если никого не поймали — завершаем досрочно после закрытия разлома
                if (swallowed.isEmpty()) {
                    return false;
                }
                if (caster != null) {
                    caster.displayClientMessage(
                            Component.literal("✦ Разлом поглотил врагов (" + swallowed.size() + ") — скоро выброс рядом с вами!")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }

            // Предупреждающий разрыв выброса возле мага за 6 тиков до выплёвывания (тик 88)!
            if (age == 88 && !swallowed.isEmpty()) {
                Vec3 ejectGate = snapToSurface(level, lastCasterPos.add(lastCasterLook.scale(3.6)));
                level.playSound(null, ejectGate.x, ejectGate.y + 0.6, ejectGate.z,
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25f, 0.62f);
                PacketDistributor.sendToPlayersNear(level, null, ejectGate.x, ejectGate.y, ejectGate.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_EJECT_PORTAL, ejectGate.x, ejectGate.y, ejectGate.z,
                                lastCasterLook.x, 38, lastCasterLook.z, 1.0f));
            }

            // ФАЗА 4 (тик 94): ВЫБРОС ПОГЛОЩЁННЫХ ВРАГОВ ВОЗЛЕ МАГА — СТРОГО НЕ В БЛОКАХ + СОКРУШИТЕЛЬНЫЙ УРОН!
            if (age >= 94) {
                Vec3 ejectOrigin = snapToSurface(level, lastCasterPos.add(lastCasterLook.scale(3.5)));
                level.playSound(null, ejectOrigin.x, ejectOrigin.y + 0.8, ejectOrigin.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.75f, 0.68f);
                level.playSound(null, ejectOrigin.x, ejectOrigin.y + 0.8, ejectOrigin.z,
                        SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, ejectOrigin.x, ejectOrigin.y + 0.8, ejectOrigin.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BURST, ejectOrigin.x, ejectOrigin.y + 0.8, ejectOrigin.z, 1, 1, 0, 3.8f));

                int total = swallowed.size();
                for (int i = 0; i < total; i++) {
                    LivingEntity victim = swallowed.get(i);
                    VoidManager.releaseFromRift(victim);
                    if (!victim.isAlive() || victim.isRemoved()) continue;

                    // 100% безопасная позиция по реальному хитбоксу моба (НИКОГДА не застрянет в блоках!)
                    Vec3 safeSpot = findSafeEjectNearCaster(level, victim, lastCasterPos, lastCasterLook, i, total);
                    victim.teleportTo(safeSpot.x, safeSpot.y, safeSpot.z);
                    victim.fallDistance = 0.0f;

                    // Сокрушительный урон Пустоты при выбросе из разлома!
                    dealVoidMagicDamage(level, casterId, victim, 22.0f, 2, false, true, "rift_storm", 8);

                    Vec3 out = safeSpot.subtract(lastCasterPos);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? lastCasterLook : h.normalize();
                    victim.setDeltaMovement(h.x * 0.55, 0.62, h.z * 0.55);
                    victim.hurtMarked = true;
                }
                return false;
            }
            return true;
        }
    }

    private static class RealityCollapseTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 116;
        private static final double RADIUS = 11.0;

        RealityCollapseTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // Фаза схлопывания купола (тики 1..92): втягиваем врагов, замедляем и настакиваем Эрозию!
            if (age <= 92 && age % 6 == 0) {
                double pullStrength = 0.14 + (age / 92.0) * 0.24;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 7.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        Vec3 toC = center.add(0, 1.2, 0).subtract(e.position());
                        if (toC.lengthSqr() > 0.36) {
                            e.setDeltaMovement(e.getDeltaMovement().scale(0.55).add(toC.normalize().scale(pullStrength)));
                            e.hurtMarked = true;
                        }
                        if (age % 18 == 0) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 28, 2, false, false));
                            dealVoidMagicDamage(level, casterId, e, 4.2f, 1, false, false, "reality_collapse", 1);
                        }
                    }
                }
            }

            // Тик 98: СИНГУЛЯРНЫЙ КРАХ РЕАЛЬНОСТИ — купол сжимается в ноль и взрывается белым разрывом!
            if (age == 98) {
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.5f, 1.45f);
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.52f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.6, center.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_VOID_BURST, center.x, center.y + 1.6, center.z, 1, 1, 0, 5.5f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 7.5, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        dealVoidMagicDamage(level, casterId, e, 24.0f, 0, true, true, "reality_collapse", 12);
                        Vec3 out = e.position().subtract(center);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.55, 0.78, h.z * 1.55);
                        e.hurtMarked = true;
                    }
                }
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // EPIC STAR SCHOOL TASKS v0.14.1 — 8 ПОЛНОСТЬЮ ОРИГИНАЛЬНЫХ МЕХАНИК!
    // =========================================================================

    /**
     * 1. «Лук Стрельца»: 3D-лук перед руками натягивает тетиву и выпускает 3 самонаводящиеся звёздные стрелы по прицелу!
     */
    private static class CelestialBowTask implements ActiveSpellInstance {
        private static final int[] SHOT_TICKS = {4, 15, 26};
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private int shotIdx = 0;

        CelestialBowTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            if (shotIdx < SHOT_TICKS.length && age == SHOT_TICKS[shotIdx]) {
                shotIdx++;
                boolean thirdShot = (shotIdx == 3);
                Vec3 look = caster.getLookAngle().normalize();
                Vec3 start = caster.getEyePosition().add(look.scale(1.35)).add(0, -0.12, 0);
                Vec3 vel = look.scale(thirdShot ? 1.85 : 1.65);

                level.playSound(null, caster.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1.0f, 1.35f + shotIdx * 0.12f);
                level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.15f, 1.45f + shotIdx * 0.14f);

                scheduleTask(new HomingStarArrowTask(level, casterId, start, vel, thirdShot));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_DART, start.x, start.y, start.z,
                                vel.x, vel.y, vel.z, thirdShot ? 1.35f : 0.95f));
            }
            return age < 34;
        }
    }

    private static class HomingStarArrowTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private Vec3 vel;
        private final boolean finaleArrow;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        HomingStarArrowTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel, boolean finaleArrow) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
            this.finaleArrow = finaleArrow;
        }

        @Override
        public boolean tick() {
            age++;
            // Мягкое самонаведение звёздной стрелы на ближайшего врага впереди (приоритет меченым!)
            Vec3 dir = vel.normalize();
            LivingEntity best = null;
            double bestScore = Double.MAX_VALUE;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.5, 4.0, 6.5),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !hit.contains(ent.getUUID()))) {
                Vec3 toE = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(pos);
                double d = toE.length();
                if (d < 0.2 || toE.normalize().dot(dir) < 0.45) continue;
                double score = d * (StarManager.isMarked(e) ? 0.55 : 1.0);
                if (score < bestScore) {
                    bestScore = score;
                    best = e;
                }
            }
            if (best != null) {
                Vec3 desired = best.position().add(0, best.getBbHeight() * 0.5, 0).subtract(pos).normalize().scale(vel.length());
                vel = vel.lerp(desired, 0.28);
            }

            Vec3 next = pos.add(vel);
            BlockHitResult blockHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (blockHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = blockHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, loc.x, loc.y, loc.z, 0, 1, 0, 0.9f));
                return false;
            }

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.15),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    boolean bonusBurst = finaleArrow && StarManager.isMarked(e);
                    dealStarMagicDamage(level, casterId, e, bonusBurst ? 8.8f : 5.0f, true, true, "star_mark_dart", bonusBurst ? 3 : 1);
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95f, bonusBurst ? 1.85f : 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_STAR_BURST, ep.x, ep.y, ep.z, bonusBurst ? 1 : 0, 1, 0, bonusBurst ? 1.85f : 1.05f));
                    if (hit.size() >= 2) return false;
                }
            }
            pos = next;
            return age < 22;
        }
    }

    /**
     * 2. «Звёздная Туманность»: дрейфующее космическое газовое облако!
     *    - Гасит и сжигает вражеские снаряды (стрелы/фаерболы) внутри туманности!
     *    - Замедляет и ослабляет врагов в вязком звёздном свете!
     *    - Каждые 16 тиков внутри туманности рождается протозвезда и бьёт лучом в ближайшего врага, вешая Метку!
     */
    private static class StarNebulaTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 driftVel;
        private int age = 0;
        private static final int DURATION = 100;
        private static final double RADIUS = 4.4;

        StarNebulaTask(ServerLevel level, UUID casterId, Vec3 startPos, Vec3 driftVel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = startPos;
            this.driftVel = driftVel;
        }

        @Override
        public boolean tick() {
            age++;
            pos = pos.add(driftVel);

            // 1. Перехват и аннигиляция вражеских снарядов внутри Звёздной Туманности!
            AABB box = new AABB(pos, pos).inflate(RADIUS, 3.6, RADIUS);
            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive())) {
                if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                Vec3 pp = proj.position();
                PacketDistributor.sendToPlayersNear(level, null, pp.x, pp.y, pp.z, 80.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, pp.x, pp.y, pp.z, 0, 1, 0, 0.7f));
                proj.discard();
            }

            // 2. Вязкий звёздный свет замедляет и ослабляет врагов внутри туманности
            if (age % 6 == 2) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(pos) <= RADIUS + 0.8)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 1, false, false));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 0, false, false));
                    // Спиральное течение галактики мягко закручивает и подтягивает врагов к центру!
                    Vec3 rel = e.position().subtract(pos);
                    double dist = Math.hypot(rel.x, rel.z);
                    if (dist > 0.45) {
                        double nx = rel.x / dist, nz = rel.z / dist;
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.70).add(-nz * 0.14 - nx * 0.10, 0.03, nx * 0.14 - nz * 0.10));
                        e.hurtMarked = true;
                    }
                }
            }

            // 3. Каждые 16 тиков внутри туманности рождается яркая мини-звезда и бьёт в ближайшего врага (до 9 бл.)!
            if (age >= 10 && age % 16 == 10 && age < DURATION - 4) {
                LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(9.2, 5.0, 9.2),
                                e -> e.isAlive() && !e.getUUID().equals(casterId))
                        .stream()
                        .min(Comparator.comparingDouble(e -> e.distanceToSqr(pos)))
                        .orElse(null);
                if (prey != null) {
                    Vec3 birthPos = pos.add((level.random.nextDouble() - 0.5) * 2.4, (level.random.nextDouble() - 0.5) * 1.4, (level.random.nextDouble() - 0.5) * 2.4);
                    Vec3 ep = prey.position().add(0, prey.getBbHeight() * 0.55, 0);
                    level.playSound(null, birthPos.x, birthPos.y, birthPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.65f);
                    PacketDistributor.sendToPlayersNear(level, null, birthPos.x, birthPos.y, birthPos.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_STAR_LINK_PULSE, birthPos.x, birthPos.y, birthPos.z, ep.x, ep.y, ep.z, 1.05f));
                    dealStarMagicDamage(level, casterId, prey, 5.4f, true, true, "constellation_bind", 2);
                }
            }
            return age < DURATION;
        }
    }

    /**
     * 5. «Созвездие-Ловушка»: 3-звёздная треугольная лазерная арена!
     *    - Любой враг внутри не может пересечь лазерные грани треугольника (отбрасывается внутрь с уроном и Меткой).
     *    - На 86-м тике 3 вершины схлопываются в центр, сжимая всех пойманных и взрывая созвездие!
     */
    private static class ConstellationCageTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final float yaw;
        private final Map<UUID, Integer> edgeZapCd = new HashMap<>();
        private int age = 0;
        private static final int COLLAPSE_TICK = 86;
        private static final double RADIUS = 6.2;

        ConstellationCageTask(ServerLevel level, UUID casterId, Vec3 center, float yaw) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
            this.yaw = yaw;
        }

        @Override
        public boolean tick() {
            age++;
            if (!edgeZapCd.isEmpty()) {
                Iterator<Map.Entry<UUID, Integer>> it = edgeZapCd.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<UUID, Integer> en = it.next();
                    int v = en.getValue() - 1;
                    if (v <= 0) it.remove();
                    else en.setValue(v);
                }
            }

            // Вычисляем 3 вершины равностороннего треугольника созвездия
            Vec3[] verts = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double a = yaw + i * (Math.PI * 2.0 / 3.0);
                verts[i] = center.add(Math.cos(a) * RADIUS, 0, Math.sin(a) * RADIUS);
            }

            // Активный барьер граней (тики 6..84): касание любой из 3 лазерных стен бьёт и откидывает ВНУТРЬ!
            if (age >= 6 && age < COLLAPSE_TICK && age % 2 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS + 1.5, 4.5, RADIUS + 1.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 ep = e.position();
                    double minEdgeDist = Double.MAX_VALUE;
                    for (int i = 0; i < 3; i++) {
                        double d = distPointToSeg2D(ep.x, ep.z, verts[i].x, verts[i].z, verts[(i + 1) % 3].x, verts[(i + 1) % 3].z);
                        if (d < minEdgeDist) minEdgeDist = d;
                    }
                    if (minEdgeDist <= 1.05) {
                        // Откидываем внутрь центра треугольника!
                        Vec3 toIn = center.subtract(ep);
                        Vec3 h = new Vec3(toIn.x, 0, toIn.z);
                        if (h.lengthSqr() > 1e-4) {
                            h = h.normalize();
                            e.setDeltaMovement(h.x * 0.85, 0.28, h.z * 0.85);
                            e.hurtMarked = true;
                        }
                        if (!edgeZapCd.containsKey(e.getUUID())) {
                            edgeZapCd.put(e.getUUID(), 14);
                            level.playSound(null, ep.x, ep.y + 1.0, ep.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.65f);
                            dealStarMagicDamage(level, casterId, e, 4.8f, true, true, "stellar_aegis", 2);
                        }
                    }
                }
            }

            // Тик 86: 3 звезды-вершины стремительно смыкаются в центре -> сжатие и взрыв Созвездия!
            if (age >= COLLAPSE_TICK) {
                level.playSound(null, center.x, center.y + 1.2, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.35f, 1.05f);
                level.playSound(null, center.x, center.y + 1.2, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.4f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.2, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, center.x, center.y + 1.2, center.z, 1, 1, 0, 3.2f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 5.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(center) <= RADIUS) {
                        Vec3 pull = center.subtract(e.position());
                        e.setDeltaMovement(pull.x * 0.45, 0.42, pull.z * 0.45);
                        e.hurtMarked = true;
                        dealStarMagicDamage(level, casterId, e, 11.5f, true, true, "stellar_aegis", 5);
                    }
                }
                return false;
            }
            return true;
        }
    }

    /**
     * 6. «Двойная Звезда»: Голубой Гигант и Золотой Карлик вращаются вокруг друг друга и ЛЕТЯТ ЗА ПРИЦЕЛОМ ИГРОКА!
     *    Нажмите [Shift] (после 0.5с) или дождитесь 3.5с -> столкновение звёзд в Килоновой с детонацией всех Меток!
     */
    private static class BinaryStarTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private Vec3 centerPos;
        private int age = 0;
        private static final int DURATION = 72;

        BinaryStarTask(ServerLevel level, UUID casterId, Vec3 startPos, int vfxId) {
            this.level = level;
            this.casterId = casterId;
            this.centerPos = startPos;
            this.vfxId = vfxId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            boolean earlyDetonate = false;

            if (caster != null && caster.isAlive() && !caster.isRemoved()) {
                Vec3 look = caster.getLookAngle().normalize();
                Vec3 aimPoint = caster.getEyePosition().add(look.scale(10.5));
                BlockHitResult hit = level.clip(new ClipContext(caster.getEyePosition(), aimPoint,
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
                Vec3 goal = hit.getType() != HitResult.Type.MISS ? hit.getLocation().add(0, 1.35, 0) : aimPoint;

                Vec3 delta = goal.subtract(centerPos);
                double len = delta.length();
                if (len > 0.15) {
                    centerPos = centerPos.add(delta.scale(Math.min(0.62, len * 0.26) / len));
                }

                if (age % 6 == 1 && age < DURATION - 4) {
                    caster.displayClientMessage(
                            Component.literal("✦ Двойная Звезда — наводите прицелом • [Shift] столкнуть в Килоновой!")
                                    .withStyle(ChatFormatting.GOLD), true);
                }
                if (age >= 10 && caster.isShiftKeyDown()) {
                    earlyDetonate = true;
                }
            }

            if (age % 2 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, centerPos.x, centerPos.y, centerPos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BINARY_STAR_UPDATE, centerPos.x, centerPos.y, centerPos.z,
                                vfxId, Math.max(2, DURATION - age), earlyDetonate ? 1 : 0, 1.0f));
            }

            // Орбитальные срезы и втягивание врагов между двумя танцующими звёздами!
            if (age % 8 == 3 && !earlyDetonate) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(centerPos, centerPos).inflate(3.6, 3.0, 3.6),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealStarMagicDamage(level, casterId, e, 4.4f, true, true, "zodiac_alignment", 1);
                    Vec3 pull = centerPos.subtract(e.position());
                    if (pull.lengthSqr() > 0.25) {
                        e.setDeltaMovement(e.getDeltaMovement().scale(0.5).add(pull.normalize().scale(0.28)));
                        e.hurtMarked = true;
                    }
                }
            }

            // СТОЛКНОВЕНИЕ В КИЛОНОВОЙ (по [Shift] или в конце 3.5с) — сжигает все Звёздные Метки в 8 бл.!
            if (earlyDetonate || age >= DURATION) {
                // Гасим орбитальный VFX на клиенте
                PacketDistributor.sendToPlayersNear(level, null, centerPos.x, centerPos.y, centerPos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_BINARY_STAR_UPDATE, centerPos.x, centerPos.y, centerPos.z,
                                vfxId, 0, 1, 1.0f));

                level.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.75f, 0.85f);
                level.playSound(null, centerPos.x, centerPos.y, centerPos.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, centerPos.x, centerPos.y, centerPos.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, centerPos.x, centerPos.y, centerPos.z, 1, 1, 0, 4.2f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(centerPos, centerPos).inflate(7.8, 5.5, 7.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(centerPos) <= 8.0) {
                        boolean consumed = StarManager.consumeStarMark(level, e);
                        if (consumed) {
                            Vec3 bp = e.position();
                            PacketDistributor.sendToPlayersNear(level, null, bp.x, bp.y, bp.z, 128.0,
                                    new VfxPayload(VfxPayload.TYPE_ZODIAC_PILLAR, bp.x, bp.y, bp.z, 0, 1, 0, 1.25f));
                        }
                        dealStarMagicDamage(level, casterId, e, consumed ? 19.5f : 12.0f, false, false, "zodiac_alignment", consumed ? 7 : 3);
                        Vec3 out = e.position().subtract(centerPos);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.15, 0.58, h.z * 1.15);
                        e.hurtMarked = true;
                    }
                }
                return false;
            }
            return true;
        }
    }

    /**
     * 7. «Звездопад Судьбы»: ПОЛНОСТЬЮ УПРАВЛЯЕМЫЙ ИГРОКОМ ЗВЕЗДОПАД НА 5.5 СЕК.!
     *    Живая 3D-астролябия-портал скользит по небу над вашим курсором (до 32 бл.),
     *    18 пылающих 3D-комет + финальная Королевская Комета летят по дуге с неба и взрываются точно в кадр удара!
     */
    private static class StarfallControllerTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private Vec3 cursorPos;
        private int age = 0;
        private int cometsDropped = 0;
        private final List<PendingComet> pending = new ArrayList<>();
        private static final int DURATION = 112;

        private static class PendingComet {
            final Vec3 impact;
            final boolean royal;
            int ticksLeft;

            PendingComet(Vec3 impact, boolean royal, int delay) {
                this.impact = impact;
                this.royal = royal;
                this.ticksLeft = delay;
            }
        }

        StarfallControllerTask(ServerLevel level, UUID casterId, Vec3 startCursor, int vfxId) {
            this.level = level;
            this.casterId = casterId;
            this.cursorPos = startCursor;
            this.vfxId = vfxId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            // Обрабатываем удары долетевших комет точно в кадр приземления!
            if (!pending.isEmpty()) {
                Iterator<PendingComet> pit = pending.iterator();
                while (pit.hasNext()) {
                    PendingComet pc = pit.next();
                    pc.ticksLeft--;
                    if (pc.ticksLeft <= 0) {
                        pit.remove();
                        detonateComet(pc.impact, pc.royal);
                    }
                }
            }

            if (caster != null && caster.isAlive() && !caster.isRemoved() && age <= DURATION) {
                Vec3 aimed = snapToSurface(level, raycastGround(level, caster, 32.0));
                cursorPos = cursorPos.lerp(aimed, 0.55);

                if (age % 2 == 0) {
                    PacketDistributor.sendToPlayersNear(level, null, cursorPos.x, cursorPos.y, cursorPos.z, 150.0,
                            new VfxPayload(VfxPayload.TYPE_STARFALL_CURSOR, cursorPos.x, cursorPos.y, cursorPos.z,
                                    vfxId, Math.max(2, DURATION - age), 0, 3.6f));
                }
                if (age % 8 == 1 && age < DURATION - 4) {
                    String sec = String.format(Locale.ROOT, "%.1f", (DURATION - age) / 20.0f);
                    caster.displayClientMessage(
                            Component.literal("✦ Звездопад Судьбы — водите прицелом по врагам! (" + sec + "с)")
                                    .withStyle(ChatFormatting.GOLD), true);
                }
            }

            if (age >= 6 && age <= 108 && age % 6 == 0) {
                cometsDropped++;
                boolean isRoyal = (cometsDropped >= 18 || age == 108);
                double jitter = isRoyal ? 0.0 : 1.35;
                Vec3 impact = isRoyal
                        ? cursorPos
                        : snapToSurface(level, cursorPos.add((level.random.nextDouble() - 0.5) * jitter * 2.0, 0, (level.random.nextDouble() - 0.5) * jitter * 2.0));

                double skyAng = cometsDropped * 1.15;
                Vec3 skyStart = impact.add(Math.cos(skyAng) * 4.8, isRoyal ? 14.5 : 12.2, Math.sin(skyAng) * 4.8);

                level.playSound(null, skyStart.x, skyStart.y, skyStart.z, SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS,
                        isRoyal ? 1.2f : 0.7f, isRoyal ? 0.65f : 1.35f);

                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_LANCE_DROP,
                                skyStart.x, skyStart.y, skyStart.z,
                                impact.x, impact.y, impact.z,
                                isRoyal ? 2.15f : 1.10f));

                // Ровно через 6 тиков комета врезается в землю!
                pending.add(new PendingComet(impact, isRoyal, 6));
            }
            return age < DURATION || !pending.isEmpty();
        }

        private void detonateComet(Vec3 impact, boolean isRoyal) {
            level.playSound(null, impact.x, impact.y, impact.z,
                    isRoyal ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.AMETHYST_CLUSTER_BREAK,
                    SoundSource.PLAYERS, isRoyal ? 1.85f : 0.95f, isRoyal ? 0.78f : (1.25f + level.random.nextFloat() * 0.35f));

            if (isRoyal) {
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y + 0.6, impact.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, impact.x, impact.y + 0.6, impact.z, 1, 1, 0, 4.4f));
            }

            double rad = isRoyal ? 5.8 : 3.2;
            float dmg = isRoyal ? 18.0f : 6.4f;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(rad, 4.0, rad),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (e.position().distanceTo(impact) <= rad) {
                    dealStarMagicDamage(level, casterId, e, dmg, true, true, "celestial_orrery", isRoyal ? 8 : 1);
                    if (isRoyal) {
                        Vec3 out = e.position().subtract(impact);
                        Vec3 h = new Vec3(out.x, 0, out.z);
                        h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                        e.setDeltaMovement(h.x * 1.25, 0.68, h.z * 1.25);
                        e.hurtMarked = true;
                    }
                }
            }
        }
    }

    /**
     * Звёздное Эхо «Астральной Рокировки»: 0.6 сек. сжимается на месте, куда перенёсся враг, и взрывается!
     */
    private static class AstralEchoDetonateTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 pos;
        private int age = 0;

        AstralEchoDetonateTask(ServerLevel level, UUID casterId, Vec3 pos) {
            this.level = level;
            this.casterId = casterId;
            this.pos = pos;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 12) {
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.35f);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, pos.x, pos.y, pos.z, 0, 1, 0, 2.3f));
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(4.0, 3.2, 4.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (e.position().distanceTo(pos) <= 4.2) {
                        dealStarMagicDamage(level, casterId, e, 7.5f, true, true, "astral_shift", 3);
                    }
                }
                return false;
            }
            return age < 14;
        }
    }

    /**
     * 8. «Пульсар-Маяк»: рождает Нейтронную Звезду в космической туманности с 4 вращающимися 14-бл. лучами!
     *    Лучи сметают врагов на 360° с ускорением, а в финале (тик 92) сходятся в колоссальный Квазар по взгляду мага!
     */
    private static class PulsarBeaconTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private final Map<UUID, Integer> beamHitCd = new HashMap<>();
        private static final int QUASAR_TICK = 92;
        private static final int DURATION = 108;
        private static final double BEAM_LEN = 14.0;

        PulsarBeaconTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (!beamHitCd.isEmpty()) {
                Iterator<Map.Entry<UUID, Integer>> it = beamHitCd.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<UUID, Integer> en = it.next();
                    int v = en.getValue() - 1;
                    if (v <= 0) it.remove();
                    else en.setValue(v);
                }
            }

            Vec3 pulsarCore = center.add(0, 1.9, 0);

            // Фаза вращающегося маяка (тики 8..90): 4 гигантских луча прометают всё на 360°!
            if (age >= 8 && age < QUASAR_TICK && age % 2 == 0) {
                double tSec = age / 20.0;
                // Точно совпадает с формулой угла на клиенте в StarPulsarEffect!
                double angle = tSec * 1.45 + 0.28 * tSec * tSec;

                List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(pulsarCore, pulsarCore).inflate(BEAM_LEN + 1.0, 5.0, BEAM_LEN + 1.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId));

                for (LivingEntity e : nearby) {
                    if (beamHitCd.containsKey(e.getUUID())) continue;
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    for (int b = 0; b < 4; b++) {
                        double ba = angle + b * (Math.PI * 0.5);
                        double ex = pulsarCore.x + Math.cos(ba) * BEAM_LEN;
                        double ez = pulsarCore.z + Math.sin(ba) * BEAM_LEN;
                        double dist = distPointToSeg2D(ep.x, ep.z, pulsarCore.x, pulsarCore.z, ex, ez);
                        if (dist <= 1.25 && Math.abs(ep.y - pulsarCore.y) <= 3.2) {
                            beamHitCd.put(e.getUUID(), 12);
                            dealStarMagicDamage(level, casterId, e, 6.8f, true, true, "supernova_constellation", 2);
                            // Касательное сметание по ходу вращения луча!
                            Vec3 tang = new Vec3(-Math.sin(ba), 0.28, Math.cos(ba)).normalize();
                            e.setDeltaMovement(tang.x * 0.85, 0.34, tang.z * 0.85);
                            e.hurtMarked = true;
                            level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.65f);
                            break;
                        }
                    }
                }
            }

            // Тик 92: ФИНАЛЬНЫЙ УПРАВЛЯЕМЫЙ КВАЗАР — все 4 луча сходятся в точку, куда смотрит маг!
            if (age == QUASAR_TICK) {
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                Vec3 quasarTarget = (caster != null && caster.isAlive())
                        ? raycastGround(level, caster, 28.0).add(0, 1.0, 0)
                        : pulsarCore.add(14.0, 0, 0);
                Vec3 qDir = quasarTarget.subtract(pulsarCore);
                qDir = qDir.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : qDir.normalize();
                Vec3 quasarEnd = pulsarCore.add(qDir.scale(22.0));

                level.playSound(null, pulsarCore.x, pulsarCore.y, pulsarCore.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.68f);
                level.playSound(null, pulsarCore.x, pulsarCore.y, pulsarCore.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2f, 1.45f);

                PacketDistributor.sendToPlayersNear(level, null, pulsarCore.x, pulsarCore.y, pulsarCore.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_QUASAR_BEAM,
                                pulsarCore.x, pulsarCore.y, pulsarCore.z,
                                quasarEnd.x, quasarEnd.y, quasarEnd.z, 1.5f));
                PacketDistributor.sendToPlayersNear(level, null, pulsarCore.x, pulsarCore.y, pulsarCore.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_STAR_BURST, pulsarCore.x, pulsarCore.y, pulsarCore.z, 1, 1, 0, 4.5f));

                // Пробивающий урон Квазара по всей 22-бл. линии + взрыв всех Меток рядом!
                Vec3 seg = quasarEnd.subtract(pulsarCore);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pulsarCore, quasarEnd).inflate(3.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 p = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    double t = Math.max(0.0, Math.min(1.0, p.subtract(pulsarCore).dot(seg) / lenSq));
                    Vec3 closest = pulsarCore.add(seg.scale(t));
                    if (p.distanceTo(closest) <= 2.9) {
                        boolean marked = StarManager.consumeStarMark(level, e);
                        dealStarMagicDamage(level, casterId, e, marked ? 24.0f : 16.5f, false, false, "supernova_constellation", marked ? 10 : 5);
                        e.setDeltaMovement(qDir.x * 1.45, 0.65, qDir.z * 1.45);
                        e.hurtMarked = true;
                    }
                }
            }
            return age < DURATION;
        }
    }

    private static double distPointToSeg2D(double px, double pz, double ax, double az, double bx, double bz) {
        double vx = bx - ax, vz = bz - az;
        double wx = px - ax, wz = pz - az;
        double lenSq = vx * vx + vz * vz;
        double t = lenSq < 1e-6 ? 0.0 : Math.max(0.0, Math.min(1.0, (wx * vx + wz * vz) / lenSq));
        double cx = ax + vx * t, cz = az + vz * t;
        return Math.hypot(px - cx, pz - cz);
    }

    // =========================================================================
    // SECRET RUNE & GOLEMANCY TASKS (v0.16.1 FULL OVERHAUL)
    // =========================================================================

    // 1. «Рунный Топор»: крутящийся 3D-топор (variant: 0=Огненный, 1=Ледяной, 2=Бритвенный!)
    private static class RuneAxeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final int variant;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        RuneAxeTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel, int variant) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
            this.variant = variant;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                impactAt(bHit.getLocation(), null);
                return false;
            }

            int maxPierce = (variant == 2) ? 5 : 2;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.20),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    if (variant == 0) {
                        // ОГНЕННЫЙ ТОПОР: урон + поджог 5с + огненный взрыв 3.5 бл.!
                        dealFireMagicDamage(level, casterId, e, 9.5f, 5.0f, "rune_mine", 2);
                        RuneManager.applyBrand(level, e, 120);
                        impactAt(ep, e);
                    } else if (variant == 1) {
                        // ЛЕДЯНОЙ ТОПОР: урон холодом + полная статуйная заморозка на 2.5с!
                        dealIceMagicDamage(level, casterId, e, 9.0f, 50, "rune_mine", 3);
                        RuneManager.applyBrand(level, e, 120);
                        impactAt(ep, e);
                    } else {
                        // НЕВЕРОЯТНО ОСТРЫЙ (БРИТВЕННЫЙ) ТОПОР: огромный пробивающий истинный урон + пролёт до 5 целей!
                        dealRuneMagicDamage(level, casterId, e, 15.5f, true, "rune_mine", 4);
                        level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.15f, 1.45f);
                        PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 96.0,
                                new VfxPayload(VfxPayload.TYPE_RUNE_BURST, ep.x, ep.y, ep.z, 1, 1, 0, 1.35f));
                    }
                    if (hit.size() >= maxPierce) return false;
                }
            }
            pos = next;
            return age < 15;
        }

        private void impactAt(Vec3 loc, LivingEntity directVictim) {
            if (variant == 0) {
                level.playSound(null, loc.x, loc.y, loc.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, loc.x, loc.y, loc.z, 0, 1, 0, 1.15f));
                for (LivingEntity splash : level.getEntitiesOfClass(LivingEntity.class, new AABB(loc, loc).inflate(3.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId)
                                && (directVictim == null || !ent.getUUID().equals(directVictim.getUUID())))) {
                    dealFireMagicDamage(level, casterId, splash, 5.2f, 4.0f, "rune_mine", 1);
                }
            } else if (variant == 1) {
                level.playSound(null, loc.x, loc.y, loc.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, loc.x, loc.y, loc.z, 0, 1, 0, 1.25f));
                for (LivingEntity splash : level.getEntitiesOfClass(LivingEntity.class, new AABB(loc, loc).inflate(3.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId)
                                && (directVictim == null || !ent.getUUID().equals(directVictim.getUUID())))) {
                    dealIceMagicDamage(level, casterId, splash, 4.5f, 36, "rune_mine", 1);
                }
            } else {
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_BURST, loc.x, loc.y, loc.z, 0, 1, 0, 1.15f));
            }
        }
    }

    private static class RuneMirrorShieldTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private static final int DURATION = 110;

        RuneMirrorShieldTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            Vec3 look = caster.getLookAngle().normalize();
            Vec3 shieldCenter = caster.getEyePosition().add(look.scale(2.1)).add(0, -0.25, 0);
            AABB box = new AABB(shieldCenter, shieldCenter).inflate(2.2, 2.0, 2.2);

            // Отражает ВСЕ вражеские снаряды обратно с удвоенной скоростью!
            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> p.isAlive())) {
                if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                Vec3 reflect = look.scale(Math.max(1.8, proj.getDeltaMovement().length() * 2.0));
                proj.setDeltaMovement(reflect);
                proj.setOwner(caster);
                proj.hurtMarked = true;
                level.playSound(null, shieldCenter.x, shieldCenter.y, shieldCenter.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.1f, 1.55f);
            }

            // Отбрасывает подошедших врагов руническим толчком!
            if (age % 6 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    e.setDeltaMovement(look.x * 1.15, 0.36, look.z * 1.15);
                    e.hurtMarked = true;
                    dealRuneMagicDamage(level, casterId, e, 4.5f, true, "rune_silence", 1);
                }
            }
            return age < DURATION;
        }
    }

    private static class RuneBloodPactTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private static final int DURATION = 120;

        RuneBloodPactTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved()) return false;

            // Каждые 14 тиков: золотисто-изумрудные 3D-цепи высасывают жизнь до 6 врагов в 9.5 бл. в мага!
            if (age % 14 == 4) {
                Vec3 glyphTop = caster.position().add(0, 2.6, 0);
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, new AABB(glyphTop, glyphTop).inflate(9.5, 5.5, 9.5),
                                e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(caster.position()) <= 9.5)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(caster)))
                        .limit(6)
                        .toList();

                float totalHeal = 0.0f;
                for (LivingEntity v : victims) {
                    Vec3 vp = v.position().add(0, v.getBbHeight() * 0.55, 0);
                    PacketDistributor.sendToPlayersNear(level, null, glyphTop.x, glyphTop.y, glyphTop.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_RUNE_BEAM, vp.x, vp.y, vp.z, glyphTop.x, glyphTop.y, glyphTop.z, 1.0f));
                    dealRuneMagicDamage(level, casterId, v, 4.6f, true, "rune_sanctum", 1);
                    v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 30, 1, false, false));
                    // Если враг на краю цепи (> 7.5 бл.) — рывок к магу и удар молнией!
                    if (v.position().distanceTo(caster.position()) > 7.5) {
                        Vec3 pull = caster.position().subtract(v.position()).normalize();
                        v.setDeltaMovement(pull.x * 0.65, 0.28, pull.z * 0.65);
                        v.hurtMarked = true;
                    }
                    totalHeal += 0.9f;
                }
                if (totalHeal > 0.0f) {
                    caster.heal(Math.min(4.0f, totalHeal));
                    PlayerMagicManager.restoreMana(caster, Math.min(8.0f, victims.size() * 1.5f));
                }
            }
            return age < DURATION;
        }
    }

    // 8. «Руническое Запечатывание» (D&D Imprisonment — 60-секундный ритуал запечатывания в 3D Алмаз!)
    private static class RuneSealingRitualTask implements ActiveSpellInstance {
        private static final int RITUAL_TICKS = 1200; // Ровно 1 минута (60.0 секунд)!
        private static final double MAX_RANGE = 22.0;

        private final ServerLevel level;
        private final UUID casterId;
        private final LivingEntity target;
        private final int ritualVfxId;
        private int age = 0;

        RuneSealingRitualTask(ServerLevel level, UUID casterId, LivingEntity target, int ritualVfxId) {
            this.level = level;
            this.casterId = casterId;
            this.target = target;
            this.ritualVfxId = ritualVfxId;
        }

        private void cancelRitual(ServerPlayer caster, String reason) {
            Vec3 tp = target.position();
            PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y, tp.z, 140.0,
                    new VfxPayload(VfxPayload.TYPE_RUNE_SEAL_RITUAL, tp.x, tp.y, tp.z,
                            ritualVfxId, target.getId(), caster != null ? caster.getId() : -1, -1.0f));
            if (caster != null) {
                caster.displayClientMessage(Component.literal("✖ Ритуал Запечатывания прерван: " + reason)
                        .withStyle(ChatFormatting.RED), true);
            }
            if (target instanceof ServerPlayer targetPl) {
                targetPl.displayClientMessage(Component.literal("✦ Вы вырвались из Ритуала Запечатывания!")
                        .withStyle(ChatFormatting.GREEN), true);
            }
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) {
                cancelRitual(caster, "маг выбыл");
                return false;
            }
            if (!target.isAlive() || target.isRemoved() || target.level() != level) {
                cancelRitual(caster, "цель исчезла");
                return false;
            }
            if (caster.distanceTo(target) > MAX_RANGE) {
                cancelRitual(caster, "цель ушла дальше 22 бл.");
                return false;
            }

            float progress = Math.min(1.0f, (float) age / (float) RITUAL_TICKS);
            Vec3 tp = target.position();

            // Синхронизируем прогресс 3D-алмаза-клетки на клиент каждые 4 тика
            if (age % 4 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y, tp.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_SEAL_RITUAL, tp.x, tp.y, tp.z,
                                ritualVfxId, target.getId(), caster.getId(), progress));
            }

            // Живой таймер обратного отсчёта в actionbar для мага и цели
            if (age % 10 == 1) {
                String remSec = String.format(Locale.ROOT, "%.1f", (RITUAL_TICKS - age) / 20.0f);
                int pct = Math.round(progress * 100.0f);
                caster.displayClientMessage(
                        Component.literal("✦ Запечатывание [" + target.getDisplayName().getString() + "]: "
                                + remSec + "с (" + pct + "%) • Не отходите >22 бл.!")
                                .withStyle(ChatFormatting.AQUA), true);
                if (target instanceof ServerPlayer targetPl) {
                    targetPl.displayClientMessage(
                            Component.literal("⚠ ЗАТОЧЕНИЕ ЧЕРЕЗ " + remSec + "с (" + pct + "%) • Убегите >22 бл.!")
                                    .withStyle(ChatFormatting.RED), true);
                }
            }

            // Нарастающий звук ритуала каждые 15 секунд + финальный отсчёт 5..4..3..2..1!
            if (age == 300 || age == 600 || age == 900 || age == 1100 || age == 1140 || age == 1160 || age == 1180) {
                float pitch = 0.85f + progress * 0.75f;
                level.playSound(null, tp.x, tp.y + 1.0, tp.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.35f, pitch);
                level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95f, pitch);
            }

            // Последние 10 секунд (тики 1000..1200): кристальная клетка смыкается, замедляя жертву!
            if (age >= 1000 && age % 20 == 0) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false));
            }

            // ФИНАЛ (60.0 СЕКУНД = 1200 ТИКОВ): ЗАПЕЧАТЫВАЕМ В АЛМАЗ!
            if (age >= RITUAL_TICKS) {
                if (!caster.isCreative()) {
                    if (ArcaneForgeRecipes.countItem(caster.getInventory(), Items.DIAMOND) < 1) {
                        cancelRitual(caster, "в инвентаре пропал Алмаз");
                        return false;
                    }
                    if (caster.experienceLevel < 20) {
                        cancelRitual(caster, "стало меньше 20 ур. XP");
                        return false;
                    }
                    // Списываем 1 Алмаз и 20 уровней опыта!
                    int toTake = 1;
                    var inv = caster.getInventory();
                    for (int i = 0; i < inv.getContainerSize() && toTake > 0; i++) {
                        ItemStack st = inv.getItem(i);
                        if (!st.isEmpty() && st.is(Items.DIAMOND)) {
                            st.shrink(1);
                            toTake--;
                        }
                    }
                    inv.setChanged();
                    caster.giveExperienceLevels(-20);
                }

                // Гасим ритуальный VFX и запускаем взрыв запечатывания
                PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y, tp.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_SEAL_RITUAL, tp.x, tp.y, tp.z,
                                ritualVfxId, target.getId(), caster.getId(), -1.0f));
                level.playSound(null, tp.x, tp.y + 1.0, tp.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 1.35f, 1.35f);
                level.playSound(null, tp.x, tp.y + 1.0, tp.z, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.15f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y + 1.0, tp.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_FROST_SHATTER, tp.x, tp.y + 1.0, tp.z, 0, 1, 0, 3.2f));
                PacketDistributor.sendToPlayersNear(level, null, tp.x, tp.y + 1.0, tp.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_RUNE_BURST, tp.x, tp.y + 1.0, tp.z, 1, 1, 0, 3.6f));

                // Создаём 3D «Алмаз Заточения» с душой узника внутри!
                ItemStack diamond = new ItemStack(ModItems.SEALING_DIAMOND.get());
                String victimName = target.getDisplayName().getString();
                String casterName = caster.getName().getString();

                if (target instanceof ServerPlayer targetPlayer) {
                    SealedSoulData soul = new SealedSoulData(
                            true,
                            targetPlayer.getUUID().toString(),
                            victimName,
                            casterName,
                            "",
                            new CompoundTag()
                    );
                    SealingDiamondItem.setSoulData(diamond, soul);
                    RuneManager.imprisonPlayer(targetPlayer, casterName);
                } else {
                    CompoundTag savedMobTag = new CompoundTag();
                    target.saveWithoutId(savedMobTag);
                    savedMobTag.remove("Pos");
                    savedMobTag.remove("Motion");
                    savedMobTag.remove("UUID");
                    String typeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
                    SealedSoulData soul = new SealedSoulData(
                            false,
                            "",
                            victimName,
                            casterName,
                            typeId,
                            savedMobTag
                    );
                    SealingDiamondItem.setSoulData(diamond, soul);
                    target.discard();
                }

                if (!caster.getInventory().add(diamond)) {
                    caster.drop(diamond, false);
                }
                WizardProgressionManager.grantXp(caster, 45, false);
                caster.sendSystemMessage(Component.literal("✦ ЗАПЕЧАТЫВАНИЕ ЗАВЕРШЕНО! «" + victimName + "» заточен в вашем Алмазе Заточения!")
                        .withStyle(ChatFormatting.AQUA));
                return false;
            }
            return true;
        }
    }

    private static class GolemFactoryTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 220;

        GolemFactoryTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // Каждые 48 тиков (2.4с) Фабрика штампует НАСТОЯЩЕГО 3D Мини-Голема-Камикадзе!
            if (age == 12 || age == 60 || age == 108 || age == 156 || age == 204) {
                double ang = (age / 48.0) * 1.6;
                Vec3 spawn = snapToSurface(level, center.add(Math.cos(ang) * 2.2, 0, Math.sin(ang) * 2.2));
                GolemManager.spawnRealGolem(level, casterId, GolemManager.KIND_KAMIKAZE, spawn, (float) Math.toDegrees(ang), 140);
                level.playSound(null, spawn.x, spawn.y + 0.6, spawn.z, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1.25f, 0.72f);
                PacketDistributor.sendToPlayersNear(level, null, spawn.x, spawn.y + 0.5, spawn.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_GOLEM_BURST, spawn.x, spawn.y + 0.5, spawn.z, 0, 1, 0, 1.15f));
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // RARE LIGHTNING SCHOOL TASKS (v0.19.0 — 8 COMPLETELY ORIGINAL MECHANICS)
    // =========================================================================

    // 1. ГРОМОВОЕ КОПЬЁ (полёт 24 бл. -> вонзается как Громоотвод на 4с, разряжая ток в округу!)
    private static class ThunderJavelinTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private boolean planted = false;
        private Vec3 rodPos;
        private int age = 0;
        private int plantedAge = 0;

        ThunderJavelinTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            if (!planted) {
                Vec3 next = pos.add(vel);
                List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.85),
                        e -> e.isAlive() && !e.getUUID().equals(casterId));
                if (!hits.isEmpty()) {
                    LivingEntity target = hits.get(0);
                    dealLightningMagicDamage(level, casterId, target, 8.2f, 2, false, "thunder_javelin", 2);
                    plantRod(snapToSurface(level, target.position()));
                    return true;
                }
                BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                if (bHit.getType() != HitResult.Type.MISS) {
                    plantRod(bHit.getLocation());
                    return true;
                }
                pos = next;
                if (age >= 12) {
                    plantRod(snapToSurface(level, pos));
                }
                return true;
            }

            // Громоотвод воткнут (80 тиков = 4с): каждые 16 тиков бьёт током до 2 врагов в 5.5 бл.!
            plantedAge++;
            if (plantedAge % 16 == 4) {
                Vec3 tip = rodPos.add(0, 2.2, 0);
                List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, new AABB(rodPos, rodPos).inflate(5.8, 4.0, 5.8),
                                e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(rodPos) <= 5.8)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(rodPos)))
                        .limit(2)
                        .toList();
                for (LivingEntity e : nearby) {
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    dealLightningMagicDamage(level, casterId, e, 3.8f, 1, false, "thunder_javelin", 1);
                    level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.75f);
                    PacketDistributor.sendToPlayersNear(level, null, tip.x, tip.y, tip.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, tip.x, tip.y, tip.z, ep.x, ep.y, ep.z, 0.9f));
                }
            }
            return plantedAge < 80;
        }

        private void plantRod(Vec3 loc) {
            planted = true;
            rodPos = loc;
            level.playSound(null, loc.x, loc.y + 0.8, loc.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.75f, 1.55f);
            PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y + 0.5, loc.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, loc.x, loc.y + 0.5, loc.z, 0, 1, 0, 1.35f));
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(loc, loc).inflate(3.2, 2.8, 3.2),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                dealLightningMagicDamage(level, casterId, e, 4.2f, 1, false, "thunder_javelin", 1);
            }
        }
    }

    // 2. ШАГ МОЛНИИ (мгновенный удар вдоль линии рывка + 2.5с живая стена молнии!)
    private static class VoltStepWallTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, end;
        private final Map<UUID, Integer> shockCd = new HashMap<>();
        private int age = 0;

        VoltStepWallTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 end) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 1 || age % 7 == 0) {
                Vec3 seg = end.subtract(start);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                AABB box = new AABB(start, end).inflate(2.0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    int readyAt = shockCd.getOrDefault(e.getUUID(), 0);
                    if (age < readyAt) continue;
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    double t = Math.max(0.0, Math.min(1.0, ep.subtract(start).dot(seg) / lenSq));
                    if (ep.distanceTo(start.add(seg.scale(t))) <= 1.75) {
                        shockCd.put(e.getUUID(), age + 18);
                        dealLightningMagicDamage(level, casterId, e, age == 1 ? 7.8f : 4.2f, 1, false, "volt_step", age == 1 ? 2 : 1);
                        if (age == 1) LightningManager.applyShockStun(level, e, 10);
                    }
                }
            }
            return age < 52;
        }
    }

    // 3. КАТУШКА ТЕСЛЫ (парящий 3D-пилон 6.5с: дуги между 2 пилонами + токовые разряды по заряженным врагам в 9 бл.!)
    private static class TeslaPylonTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 base;
        private int age = 0;
        private static final int DURATION = 130;

        TeslaPylonTask(ServerLevel level, UUID casterId, Vec3 base) {
            this.level = level;
            this.casterId = casterId;
            this.base = base;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 orb = base.add(0, 2.75, 0);

            // 1. Высоковольтная лазерная дуга между парой пилонов (режет всех, кто проходит между ними!)
            if (age % 6 == 2) {
                for (TeslaPylonTask other : ACTIVE_PYLONS) {
                    if (other == this || other.level != this.level || !other.casterId.equals(this.casterId)) continue;
                    double dist = other.base.distanceTo(this.base);
                    if (dist >= 1.5 && dist <= 13.5 && System.identityHashCode(this) < System.identityHashCode(other)) {
                        Vec3 otherOrb = other.base.add(0, 2.75, 0);
                        PacketDistributor.sendToPlayersNear(level, null, orb.x, orb.y, orb.z, 128.0,
                                new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, orb.x, orb.y, orb.z, otherOrb.x, otherOrb.y, otherOrb.z, 1.35f));

                        Vec3 seg = other.base.subtract(this.base);
                        double lenSq = Math.max(1e-4, seg.lengthSqr());
                        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.base, other.base).inflate(1.8, 3.6, 1.8),
                                ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                            Vec3 ep = e.position();
                            double t = Math.max(0.0, Math.min(1.0, ep.subtract(this.base).dot(seg) / lenSq));
                            Vec3 closest = this.base.add(seg.scale(t));
                            if (Math.hypot(ep.x - closest.x, ep.z - closest.z) <= 1.45 && Math.abs(ep.y - closest.y) <= 3.4) {
                                dealLightningMagicDamage(level, casterId, e, 5.2f, 1, false, "tesla_pylon", 2);
                            }
                        }
                    }
                }
            }

            // 2. Автоматические разряды по врагам в 9 бл. каждые 15 тиков (приоритет заряженным!)
            if (age % 15 == 6) {
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(base, base).inflate(9.0, 5.0, 9.0),
                                e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(base) <= 9.2)
                        .stream()
                        .sorted(Comparator.comparingInt((LivingEntity e) -> -LightningManager.getChargeStacks(e))
                                .thenComparingDouble(e -> e.distanceToSqr(base)))
                        .limit(3)
                        .toList();
                for (LivingEntity t : targets) {
                    Vec3 tp = t.position().add(0, t.getBbHeight() * 0.55, 0);
                    dealLightningMagicDamage(level, casterId, t, 4.4f, 1, false, "tesla_pylon", 1);
                    level.playSound(null, orb.x, orb.y, orb.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, 1.85f);
                    PacketDistributor.sendToPlayersNear(level, null, orb.x, orb.y, orb.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, orb.x, orb.y, orb.z, tp.x, tp.y, tp.z, 1.0f));
                }
            }

            if (age >= DURATION) {
                ACTIVE_PYLONS.remove(this);
                level.playSound(null, orb.x, orb.y, orb.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 0.75f, 1.4f);
                PacketDistributor.sendToPlayersNear(level, null, orb.x, orb.y, orb.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, orb.x, orb.y, orb.z, 0, 1, 0, 1.5f));
                return false;
            }
            return true;
        }
    }

    // 4. ЭЛЕКТРОМАГНИТНЫЙ РЕЛЬСОТРОН (8 тиков зарядки 5 колец -> гиперзвуковой пробивающий 24-бл. залп!)
    private static class RailgunSurgeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 start, end;
        private int age = 0;

        RailgunSurgeTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 end) {
            this.level = level;
            this.casterId = casterId;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 8) {
                level.playSound(null, start.x, start.y, start.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.65f, 1.15f);
                level.playSound(null, start.x, start.y, start.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.55f);

                Vec3 seg = end.subtract(start);
                double lenSq = Math.max(1e-4, seg.lengthSqr());
                Vec3 dir = seg.normalize();
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(2.4),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.5, 0);
                    double t = Math.max(0.0, Math.min(1.0, ep.subtract(start).dot(seg) / lenSq));
                    if (ep.distanceTo(start.add(seg.scale(t))) <= 1.95) {
                        int hadStacks = LightningManager.getChargeStacks(e);
                        dealLightningMagicDamage(level, casterId, e, 13.5f, 0, true, "railgun_surge", 4);
                        e.setDeltaMovement(dir.x * 1.15, 0.36, dir.z * 1.15);
                        e.hurtMarked = true;
                        if (hadStacks > 0) {
                            PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 112.0,
                                    new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, ep.x, ep.y, ep.z, 1, 1, 0, 1.8f));
                        }
                    }
                }
                PacketDistributor.sendToPlayersNear(level, null, end.x, end.y, end.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, end.x, end.y, end.z, 1, 1, 0, 2.0f));
                return false;
            }
            return age < 10;
        }
    }

    // 5. МАГНИТНЫЙ ПОЛЮС (разноимённые заряды + и − притягивают врагов и с грохотом сталкивают лбами!)
    private static class MagneticPolarityTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final List<LivingEntity> victims = new ArrayList<>();
        private int age = 0;

        MagneticPolarityTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
            List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(7.5, 4.5, 7.5),
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 7.6);
            found.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
            for (int i = 0; i < Math.min(8, found.size()); i++) {
                victims.add(found.get(i));
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (victims.isEmpty()) return false;

            // Тики 1..11: парное магнитное притяжение (+ тянется к −) прямо к точке столкновения!
            if (age <= 11) {
                for (int i = 0; i < victims.size(); i++) {
                    LivingEntity v = victims.get(i);
                    if (!v.isAlive()) continue;
                    Vec3 pullGoal = (victims.size() >= 2)
                            ? victims.get(i % 2 == 0 ? Math.min(victims.size() - 1, i + 1) : i - 1).position()
                            : center;
                    Vec3 delta = pullGoal.subtract(v.position());
                    double dist = delta.length();
                    if (dist > 0.65) {
                        double spd = Math.min(0.95, 0.30 + dist * 0.16);
                        v.setDeltaMovement(delta.scale(spd / dist).add(0, 0.12, 0));
                        v.hurtMarked = true;
                    }
                    if (age % 3 == 1 && i % 2 == 0 && i + 1 < victims.size() && victims.get(i + 1).isAlive()) {
                        Vec3 a = v.position().add(0, v.getBbHeight() * 0.55, 0);
                        Vec3 b = victims.get(i + 1).position().add(0, victims.get(i + 1).getBbHeight() * 0.55, 0);
                        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, a.x, a.y, a.z, b.x, b.y, b.z, 1.1f));
                    }
                }
            }

            // Тик 12: МАГНИТНОЕ СТОЛКНОВЕНИЕ + электромагнитный взрыв и оглушение!
            if (age == 12) {
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.25f, 1.25f);
                level.playSound(null, center.x, center.y + 1.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.05f, 1.35f);
                boolean multi = victims.size() >= 2;
                for (LivingEntity v : victims) {
                    if (!v.isAlive()) continue;
                    Vec3 vp = v.position().add(0, v.getBbHeight() * 0.55, 0);
                    dealLightningMagicDamage(level, casterId, v, multi ? 11.5f : 8.5f, 2, false, "magnetic_polarity", multi ? 4 : 2);
                    LightningManager.applyShockStun(level, v, 24);
                    PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, vp.x, vp.y, vp.z, 1, 1, 0, 1.65f));
                }
                return false;
            }
            return age < 14;
        }
    }

    // 6. ШАРОВАЯ МОЛНИЯ (плывущая нестабильная сфера 4.5с: жжёт снаряды, бьёт дугами в 6.5 бл. и детонирует ЭМИ!)
    private static class BallLightningTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private int age = 0;
        private static final int DURATION = 90;

        BallLightningTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = start;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() == HitResult.Type.MISS) {
                pos = next;
            }

            // 1. Испаряет все вражеские снаряды в радиусе 5.5 бл.!
            AABB projBox = new AABB(pos, pos).inflate(5.5);
            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, projBox, Projectile::isAlive)) {
                if (proj.getOwner() != null && proj.getOwner().getUUID().equals(casterId)) continue;
                Vec3 pp = proj.position();
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, pos.x, pos.y, pos.z, pp.x, pp.y, pp.z, 0.7f));
                proj.discard();
            }

            // 2. Каждые 9 тиков беспрерывно бьёт ветвящимися дугами по всем врагам в 6.5 бл.!
            if (age % 9 == 3 && age < DURATION - 3) {
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.5, 4.5, 6.5),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(pos) <= 6.8);
                int hitCount = 0;
                for (LivingEntity e : targets) {
                    if (hitCount++ >= 4) break;
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    dealLightningMagicDamage(level, casterId, e, 4.2f, 1, false, "ball_lightning", 1);
                    PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, pos.x, pos.y, pos.z, ep.x, ep.y, ep.z, 1.05f));
                }
                if (hitCount > 0) {
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.85f);
                }
            }

            // 3. Финальная ЭМИ-детонация!
            if (age >= DURATION) {
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.55f, 1.05f);
                level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.35f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, pos.x, pos.y, pos.z, 1, 1, 0, 3.4f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.8, 4.5, 6.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(pos) <= 7.0)) {
                    dealLightningMagicDamage(level, casterId, e, 13.0f, 0, true, "ball_lightning", 5);
                    LightningManager.applyShockStun(level, e, 18);
                }
                return false;
            }
            return true;
        }
    }

    // 7. СУД ГРОМОВЕРЖЦА (7 небесных копий молнии падают по очереди и замыкают цепь тока с общим взрывом!)
    private static class JudgmentSpearsTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final List<Vec3> plantedSpears = new ArrayList<>();
        private int age = 0;
        private int spearIdx = 0;
        private static final int DETONATE_TICK = 64;

        JudgmentSpearsTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // Каждые 6 тиков с 12 по 48 тик падает 1 гигантское Копьё Молнии (всего 7!)
            if (spearIdx < 7 && age >= 12 && (age - 12) % 6 == 0) {
                spearIdx++;
                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(9.2, 5.0, 9.2),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 9.2);
                Vec3 impact;
                if (!enemies.isEmpty()) {
                    LivingEntity pick = enemies.get((spearIdx - 1) % enemies.size());
                    impact = snapToSurface(level, pick.position());
                } else {
                    double a = spearIdx * (Math.PI * 2.0 / 7.0);
                    double r = (spearIdx == 7) ? 0.0 : 5.2;
                    impact = snapToSurface(level, center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                }

                // Соединяем новое копьё дугой с предыдущим!
                if (!plantedSpears.isEmpty()) {
                    Vec3 prev = plantedSpears.get(plantedSpears.size() - 1).add(0, 1.8, 0);
                    Vec3 cur = impact.add(0, 1.8, 0);
                    PacketDistributor.sendToPlayersNear(level, null, cur.x, cur.y, cur.z, 144.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, prev.x, prev.y, prev.z, cur.x, cur.y, cur.z, 1.45f));
                }
                plantedSpears.add(impact);

                level.playSound(null, impact.x, impact.y + 1.0, impact.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.15f, 1.15f + spearIdx * 0.06f);
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, impact.x, impact.y + 13.0, impact.z, impact.x, impact.y + 0.3, impact.z, 1.75f));
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y + 0.4, impact.z, 144.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, impact.x, impact.y + 0.4, impact.z, 0, 1, 0, 1.85f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(3.2, 4.0, 3.2),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    dealLightningMagicDamage(level, casterId, e, 7.8f, 1, false, "judgment_spears", 2);
                }
            }

            // Тик 64: ЗАМЫКАНИЕ ВСЕХ 7 КОПИЙ И МАССИВНЫЙ ФИНАЛЬНЫЙ ВЗРЫВ!
            if (age == DETONATE_TICK) {
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.72f);
                level.playSound(null, center.x, center.y + 1.5, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.65f, 1.05f);
                for (int i = 0; i < plantedSpears.size(); i++) {
                    Vec3 a = plantedSpears.get(i).add(0, 1.8, 0);
                    Vec3 b = plantedSpears.get((i + 1) % plantedSpears.size()).add(0, 1.8, 0);
                    PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 144.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM, a.x, a.y, a.z, b.x, b.y, b.z, 2.0f));
                }
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.0, center.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, center.x, center.y + 1.0, center.z, 1, 1, 0, 4.2f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(9.5, 6.0, 9.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= 9.6)) {
                    dealLightningMagicDamage(level, casterId, e, 16.5f, 0, true, "judgment_spears", 8);
                    LightningManager.applyShockStun(level, e, 24);
                }
                return false;
            }
            return age < 76;
        }
    }

    // 8. УЛЬТА «ГНЕВ ГРОЗОВОГО ДРАКОНА» (3D-Дракон из молнии пикирует с небес и врезается в землю катаклизмом 11 бл.!)
    private static class ThunderDragonTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 target, flatDir;
        private final Set<UUID> pathHit = new HashSet<>();
        private int age = 0;
        private static final int IMPACT_TICK = 34;

        ThunderDragonTask(ServerLevel level, UUID casterId, Vec3 target, Vec3 flatDir) {
            this.level = level;
            this.casterId = casterId;
            this.target = target;
            this.flatDir = flatDir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            // Тики 10..33: пикирующий Дракон сечёт током врагов на дуге своего пролёта!
            if (age >= 10 && age < IMPACT_TICK && age % 3 == 0) {
                float p = (age - 4) / (float) (IMPACT_TICK - 4);
                Vec3 startSky = target.subtract(flatDir.scale(18.0)).add(0, 17.5, 0);
                Vec3 headPos = startSky.lerp(target, p * p * 0.4 + p * 0.6)
                        .add(0, Math.sin(p * Math.PI) * 3.5, 0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(headPos, headPos).inflate(4.5),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (pathHit.add(e.getUUID())) {
                        dealLightningMagicDamage(level, casterId, e, 10.5f, 2, false, "thunder_dragon_wrath", 4);
                    }
                }
            }

            // Тик 34: КОЛОССАЛЬНЫЙ УДАР ГРОЗОВОГО ДРАКОНА О ЗЕМЛЮ!
            if (age == IMPACT_TICK) {
                level.playSound(null, target.x, target.y + 1.5, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.55f);
                level.playSound(null, target.x, target.y + 1.5, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.68f);
                level.playSound(null, target.x, target.y + 1.5, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.35f, 0.85f);

                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 1.0, target.z, 160.0,
                        new VfxPayload(VfxPayload.TYPE_LIGHTNING_BURST, target.x, target.y + 1.0, target.z, 1, 1, 0, 5.2f));

                // 6 расходящихся радиальных молний от кратера удара Дракона!
                for (int k = 0; k < 6; k++) {
                    double a = k * (Math.PI / 3.0) + 0.3;
                    Vec3 rim = snapToSurface(level, target.add(Math.cos(a) * 10.2, 0, Math.sin(a) * 10.2));
                    PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 1.0, target.z, 160.0,
                            new VfxPayload(VfxPayload.TYPE_LIGHTNING_ARC_BEAM,
                                    target.x, target.y + 1.4, target.z,
                                    rim.x, rim.y + 0.5, rim.z, 1.9f));
                }

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(11.0, 7.0, 11.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(target) <= 11.2)) {
                    dealLightningMagicDamage(level, casterId, e, 24.5f, 0, true, "thunder_dragon_wrath", 12);
                    LightningManager.applyShockStun(level, e, 30);
                    Vec3 out = e.position().subtract(target);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? flatDir : h.normalize();
                    e.setDeltaMovement(h.x * 1.45, 0.78, h.z * 1.45);
                    e.hurtMarked = true;
                }
                return false;
            }
            return age < 56;
        }
    }

    // =========================================================================
    // EPIC ILLUSION SCHOOL TASKS (v0.22.0 — CLONES, STEALTH, FOG, SLEEP, CAGE!)
    // =========================================================================

    // 1. ПСИХИЧЕСКИЙ КЛИНОК (сквозь броню, пронзает до 2 врагов, x1.75 Кошмарный Крит по спящим!)
    private static class PsychicLanceTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        PsychicLanceTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.05),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    boolean crit = dealIllusionMagicDamage(level, casterId, e, 8.8f, true, true, "psychic_lance", 2);
                    level.playSound(null, ep.x, ep.y, ep.z,
                            crit ? SoundEvents.GLASS_BREAK : SoundEvents.AMETHYST_CLUSTER_BREAK,
                            SoundSource.PLAYERS, 1.05f, crit ? 1.15f : 1.55f);
                    PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, ep.x, ep.y, ep.z, crit ? 1 : 0, 1, 0, crit ? 1.8f : 1.05f));
                    if (hit.size() >= 2) return false;
                }
            }
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, loc.x, loc.y, loc.z, 0, 1, 0, 0.85f));
                return false;
            }
            pos = next;
            return age < 12;
        }
    }

    // 2 & 6. ПРИЗРАЧНЫЙ ДВОЙНИК / ЗЕРКАЛЬНЫЙ ЛЕГИОН (живой бегущий 3D-клон: отвлекает, стреляет пси-лучами и взрывается!)
    private static class PhantomCloneTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private Vec3 dir;
        private final int vfxId;
        private final int duration;
        private final boolean combatLegion;
        private int age = 0;

        PhantomCloneTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 dir, int vfxId, int duration, boolean combatLegion) {
            this.level = level;
            this.casterId = casterId;
            this.pos = start;
            this.dir = dir.normalize();
            this.vfxId = vfxId;
            this.duration = duration;
            this.combatLegion = combatLegion;
        }

        @Override
        public boolean tick() {
            age++;
            // Ищем ближайшего врага в 12 бл., чтобы бежать к нему и отвлекать агр!
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(12.0, 5.0, 12.0),
                            e -> e.isAlive() && !e.getUUID().equals(casterId))
                    .stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(pos)))
                    .orElse(null);

            double speed = combatLegion ? 0.34 : 0.30;
            if (prey != null) {
                Vec3 toPrey = new Vec3(prey.getX() - pos.x, 0, prey.getZ() - pos.z);
                double d = toPrey.length();
                if (d > 2.2) {
                    dir = toPrey.scale(1.0 / d);
                    Vec3 cand = snapToSurface(level, pos.add(dir.scale(speed)));
                    if (Math.abs(cand.y - pos.y) <= 2.2) pos = cand;
                } else if (!combatLegion) {
                    // Одиночный двойник при столкновении с врагом в упор взрывается зеркальным туманом!
                    detonateClone();
                    return false;
                }
            } else {
                Vec3 cand = snapToSurface(level, pos.add(dir.scale(speed * 0.8)));
                if (Math.abs(cand.y - pos.y) <= 2.0) pos = cand;
            }

            // Переагриваем ближайших мобов на иллюзию (они сбиваются с толку и бегут к клону!)
            if (age % 8 == 1) {
                for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(pos, pos).inflate(10.0, 4.0, 10.0), Mob::isAlive)) {
                    if (mob.getTarget() != null && mob.getTarget().getUUID().equals(casterId)) {
                        mob.setTarget(null);
                    }
                    mob.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.15);
                }
            }

            // Клоны Зеркального Легиона каждые 18 тиков стреляют пси-лучами во врагов!
            if (combatLegion && prey != null && age % 18 == 10 && prey.position().distanceTo(pos) <= 10.5) {
                Vec3 cloneEye = pos.add(0, 1.45, 0);
                Vec3 preyMid = prey.position().add(0, prey.getBbHeight() * 0.55, 0);
                dealIllusionMagicDamage(level, casterId, prey, 4.5f, true, false, "phantom_troupe", 1);
                level.playSound(null, cloneEye.x, cloneEye.y, cloneEye.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.70f, 1.65f);
                PacketDistributor.sendToPlayersNear(level, null, cloneEye.x, cloneEye.y, cloneEye.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_PSYCHIC_BEAM, cloneEye.x, cloneEye.y, cloneEye.z,
                                preyMid.x, preyMid.y, preyMid.z, 0.85f));
            }

            if (age % 2 == 0) {
                double yaw = Math.atan2(-dir.x, dir.z);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y + 1.0, pos.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_PHANTOM_CLONE_UPDATE, pos.x, pos.y, pos.z,
                                vfxId, Math.max(2, duration - age), yaw, 1.0f));
            }

            if (age >= duration) {
                detonateClone();
                return false;
            }
            return true;
        }

        private void detonateClone() {
            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y + 1.0, pos.z, 128.0,
                    new VfxPayload(VfxPayload.TYPE_PHANTOM_CLONE_UPDATE, pos.x, pos.y, pos.z, vfxId, 0, 0, 1.0f));
            Vec3 mid = pos.add(0, 1.05, 0);
            level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.25f, 1.45f);
            PacketDistributor.sendToPlayersNear(level, null, mid.x, mid.y, mid.z, 112.0,
                    new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, mid.x, mid.y, mid.z, 1, 1, 0, combatLegion ? 1.85f : 2.15f));

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(4.2, 3.2, 4.2),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(pos) <= 4.3)) {
                dealIllusionMagicDamage(level, casterId, e, combatLegion ? 6.5f : 7.5f, true, true,
                        combatLegion ? "phantom_troupe" : "mirror_clone", 2);
            }
        }
    }

    // 3. ТУМАН РАЗУМА (6с чистого затуманивания разума — 0 прямого урона! Слепота, качка, безумие, сброс агра!)
    private static class MindFogTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final int DURATION = 120;
        private static final double RADIUS = 6.8;

        MindFogTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster != null && caster.isAlive() && caster.position().distanceTo(center) <= RADIUS && age % 12 == 1) {
                IllusionManager.applyStealth(level, caster, 28);
            }

            if (age % 14 == 2) {
                List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(RADIUS, 4.0, RADIUS),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= RADIUS);
                for (LivingEntity e : inside) {
                    // Никакого прямого урона — только плотное затуманивание разума, потеря цели и галлюцинации!
                    IllusionManager.applyMindHaze(level, e, 75);
                    IllusionManager.applyMindMadness(level, e, casterId, 65);
                }
            }
            return age < DURATION;
        }
    }

    // 6. «ЗЕРКАЛЬНЫЙ БЛИЦ»: 5 изящных фантомов по кругу 3 раза перекрёстно проносятся сквозь зону!
    private static class PhantomBlitzTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private static final double RADIUS = 5.6;

        PhantomBlitzTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            // 3 синхронных перекрёстных рывка фантомов на тиках 12, 26 и 40!
            if (age == 12 || age == 26 || age == 40) {
                boolean finalSlash = (age == 40);
                level.playSound(null, center.x, center.y + 1.2, center.z,
                        finalSlash ? SoundEvents.GLASS_BREAK : SoundEvents.AMETHYST_CLUSTER_BREAK,
                        SoundSource.PLAYERS, finalSlash ? 1.55f : 1.25f, finalSlash ? 1.05f : 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.1, center.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, center.x, center.y + 1.1, center.z,
                                finalSlash ? 1 : 0, 1, 0, finalSlash ? 2.65f : 1.65f));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(RADIUS, 4.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= RADIUS)) {
                    dealIllusionMagicDamage(level, casterId, e, finalSlash ? 9.2f : 5.4f, true, finalSlash, "phantom_troupe", finalSlash ? 3 : 1);
                    if (e instanceof Mob mob) mob.setTarget(null);
                }
            }
            return age < 48;
        }
    }

    // 4. ГИПНОТИЧЕСКИЙ СОН (Всевидящее Око Иллюзий усыпляет до 6 врагов на 5с!)
    private static class HypnoticSlumberTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> putToSleep = new HashSet<>();
        private int age = 0;

        HypnoticSlumberTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 8 || age == 22) {
                level.playSound(null, center.x, center.y + 3.2, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 0.92f + age * 0.015f);
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                                new AABB(center, center).inflate(5.8, 4.5, 5.8),
                                e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 5.8)
                        .stream()
                        .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(center)))
                        .limit(6)
                        .toList();
                for (LivingEntity v : victims) {
                    if (putToSleep.add(v.getUUID())) {
                        IllusionManager.applyHypnoticSleep(level, v, 100);
                        Vec3 vp = v.position().add(0, v.getBbHeight() + 0.4, 0);
                        PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 3.6, center.z, 112.0,
                                new VfxPayload(VfxPayload.TYPE_PSYCHIC_BEAM, center.x, center.y + 3.6, center.z,
                                        vp.x, vp.y, vp.z, 0.95f));
                    }
                }
            }
            return age < 30;
        }
    }

    // 8. УЛЬТА «ПАРАДОКС ТЕССЕРАКТА» (7.5с: 4D-куб без граней над головой мага — инверсия управления, качка и поворот голов!)
    private static class TesseractParadoxTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private static final int DURATION = 150;
        private static final double RADIUS = 11.0;

        TesseractParadoxTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) {
                return false;
            }

            Vec3 center = caster.position();
            Vec3 cubePos = center.add(0, caster.getBbHeight() + 1.65, 0);

            if (age % 20 == 1) {
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 36, 0, false, false));
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 36, 0, false, false));
            }

            List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(center, center).inflate(RADIUS, 6.5, RADIUS),
                    e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= RADIUS);

            // Постоянно поддерживаем искажение управления, качку и непроизвольный поворот голов у всех вокруг!
            if (age == 2 || age % 12 == 0) {
                for (LivingEntity e : victims) {
                    IllusionManager.applyParadox(level, e, 36);
                    IllusionManager.applyMindHaze(level, e, 50);
                }
            }

            // Каждые 25 тиков (1.25с): 4D-Тессеракт стреляет тонкими ментальными лучами в головы врагов!
            if (age >= 20 && age < DURATION - 10 && age % 25 == 20) {
                level.playSound(null, cubePos.x, cubePos.y, cubePos.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.15f + (age / 300.0f));
                for (LivingEntity e : victims) {
                    Vec3 head = e.position().add(0, e.getBbHeight() * 0.82, 0);
                    PacketDistributor.sendToPlayersNear(level, null, cubePos.x, cubePos.y, cubePos.z, 140.0,
                            new VfxPayload(VfxPayload.TYPE_PSYCHIC_BEAM, cubePos.x, cubePos.y, cubePos.z,
                                    head.x, head.y, head.z, 0.95f));
                    dealIllusionMagicDamage(level, casterId, e, 4.8f, true, false, "mirror_labyrinth", 2);
                }
            }

            // Финальный 4D-коллапс Тессеракта (тик 146)!
            if (age == DURATION - 4) {
                level.playSound(null, cubePos.x, cubePos.y, cubePos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.85f, 0.72f);
                level.playSound(null, cubePos.x, cubePos.y, cubePos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.75f, 1.05f);
                PacketDistributor.sendToPlayersNear(level, null, cubePos.x, cubePos.y, cubePos.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, cubePos.x, cubePos.y, cubePos.z, 1, 1, 0, 3.8f));
                for (LivingEntity e : victims) {
                    dealIllusionMagicDamage(level, casterId, e, 15.5f, true, true, "mirror_labyrinth", 8);
                }
            }

            return age < DURATION;
        }
    }

    // =========================================================================
    // MYTHIC DEATH SCHOOL v0.27.0 TASKS (BONE SPEAR & BONE SPIKES!)
    // =========================================================================

    // 1. КОСТЯНОЕ КОПЬЁ (быстрое пронзающее 3D-копьё на 24 бл., до 4 врагов, 10.5 урона + Разложение!)
    private static class BoneSpearTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        BoneSpearTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 vel) {
            this.level = level;
            this.casterId = casterId;
            this.pos = origin;
            this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.95),
                    ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, casterId))) {
                if (hit.add(e.getUUID())) {
                    dealDeathMagicDamage(level, casterId, e, 10.5f, true, 0.0f, "blood_scythe", 2);
                    Vec3 ep = e.position().add(0, e.getBbHeight() * 0.55, 0);
                    level.playSound(null, ep.x, ep.y, ep.z, SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 0.95f, 1.15f);
                    PacketDistributor.sendToPlayersNear(level, null, ep.x, ep.y, ep.z, 112.0,
                            new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, ep.x, ep.y, ep.z, 0, 1, 0, 0.85f));
                    if (hit.size() >= 4) return false;
                }
            }
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SHATTER_BURST, loc.x, loc.y, loc.z, 0, 1, 0, 0.70f));
                return false;
            }
            pos = next;
            return age < 12;
        }
    }

    // 3. КОСТЯНОЙ ШИП (7 острых костяных шипов по очереди прорываются вперёд на 14 бл.!)
    private static class BoneSpikesLineTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin, dir;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;
        private int idx = 0;

        BoneSpikesLineTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 dir) {
            this.level = level;
            this.casterId = casterId;
            this.origin = origin;
            this.dir = dir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            if (idx < 7 && age >= 1 && age % 2 == 1) {
                idx++;
                Vec3 pt = snapToSurface(level, origin.add(dir.scale(1.3 + idx * 1.85)));
                float scale = 0.85f + idx * 0.08f;
                level.playSound(null, pt.x, pt.y + 0.6, pt.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 0.90f, 0.85f + idx * 0.04f);
                PacketDistributor.sendToPlayersNear(level, null, pt.x, pt.y, pt.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_BONE_SPIKE_ERUPT, pt.x, pt.y, pt.z, dir.x, 1.0, dir.z, scale));

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(1.85, 3.2, 1.85),
                        ent -> ent.isAlive() && !DeathManager.isFriendlyTarget(ent, casterId))) {
                    if (hit.add(e.getUUID())) {
                        dealDeathMagicDamage(level, casterId, e, 11.0f, true, 0.0f, "curse_of_agony", 2);
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 4, false, false));
                        e.setDeltaMovement(dir.x * 0.15, 0.56, dir.z * 0.15);
                        e.hurtMarked = true;
                    }
                }
            }
            return age < 16;
        }
    }

    // =========================================================================
    // AWAKENED CLOUD SCHOOL TASKS (v0.34.0 — SUN DEITY & TEMPEST!)
    // =========================================================================

    // 1. ГРАД ОБЛАЧНЫХ УДАРОВ (10 скоростных 3D-кулаков по живому прицелу + цепная молния на каждый 3-й!)
    private static class AwakenedCloudBarrageTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private int age = 0;
        private int fired = 0;

        AwakenedCloudBarrageTask(ServerLevel level, UUID casterId) {
            this.level = level;
            this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) return false;

            if (fired < 10 && age % 2 == 1) {
                fired++;
                boolean charged = (fired % 3 == 0);
                Vec3 look = caster.getLookAngle().normalize();
                Vec3 right = flatDirection(look).cross(new Vec3(0, 1, 0)).normalize();
                Vec3 up = right.cross(look).normalize();
                double sideOff = ((fired % 2 == 0) ? 1.0 : -1.0) * (0.75 + (fired % 3) * 0.28);
                double upOff = ((fired % 3) - 1) * 0.35;
                Vec3 start = caster.getEyePosition().add(look.scale(0.9)).add(right.scale(sideOff)).add(up.scale(upOff));
                Vec3 aimPoint = raycastGround(level, caster, 18.0);
                Vec3 dir = aimPoint.subtract(start);
                dir = dir.lengthSqr() < 1e-4 ? look : dir.normalize();
                Vec3 vel = dir.scale(1.85);

                level.playSound(null, start.x, start.y, start.z,
                        charged ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.PLAYER_ATTACK_SWEEP,
                        SoundSource.PLAYERS, charged ? 0.65f : 0.75f, charged ? 1.55f : (1.15f + (fired % 3) * 0.12f));

                scheduleTask(new AwakenedCloudFistProjectile(level, casterId, start, vel, charged, 1.05f, "awakened_cloud_barrage"));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_AWAKENED_CLOUD_FIST, start.x, start.y, start.z,
                                vel.x, vel.y, vel.z, charged ? 1.32f : 1.02f));
            }
            return fired < 10;
        }
    }

    private static class AwakenedCloudFistProjectile implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final boolean charged;
        private final float dmgScale;
        private final String spellId;
        private int age = 0;

        AwakenedCloudFistProjectile(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel, boolean charged, float dmgScale, String spellId) {
            this.level = level; this.casterId = casterId; this.pos = start;
            this.vel = vel; this.charged = charged; this.dmgScale = dmgScale; this.spellId = spellId;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.35),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                boolean sleeping = CloudManager.isSleeping(victim);
                float dmg = (charged ? 6.8f : 4.2f) * dmgScale * mult * (sleeping ? 1.60f : 1.0f);
                boolean wasAlive = victim.isAlive();
                victim.hurt(level.damageSources().magic(), dmg);
                Vec3 kb = vel.normalize();
                victim.setDeltaMovement(kb.x * 0.42, sleeping ? 0.62 : 0.20, kb.z * 0.42);
                victim.hurtMarked = true;
                if (caster != null) {
                    WizardProgressionManager.grantCombatXp(caster, spellId, victim, wasAlive && !victim.isAlive(), charged ? 2 : 1);
                }

                Vec3 vp = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
                PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, vp.x, vp.y, vp.z, charged ? 1 : 0, 1, 0, charged ? 1.5f : 1.0f));

                // Заряженный кулак пускает цепную молнию в соседа в 6.5 бл.!
                if (charged) {
                    LivingEntity chain = level.getEntitiesOfClass(LivingEntity.class, new AABB(vp, vp).inflate(6.5),
                                    e -> e.isAlive() && e != victim && !e.getUUID().equals(casterId))
                            .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(vp))).orElse(null);
                    if (chain != null) {
                        Vec3 cp = chain.position().add(0, chain.getBbHeight() * 0.55, 0);
                        chain.hurt(level.damageSources().lightningBolt(), 5.8f * dmgScale * mult);
                        PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 128.0,
                                new VfxPayload(VfxPayload.TYPE_MEGA_LIGHTNING_STRIKE, vp.x, vp.y, vp.z, cp.x, cp.y, cp.z, 0.72f));
                    }
                }
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 112.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, loc.x, loc.y, loc.z, charged ? 1 : 0, 1, 0, charged ? 1.4f : 0.9f));
                return false;
            }
            pos = next;
            return age < 11;
        }
    }

    // 4. ГРОЗОВАЯ ТУЧА СУДА (v0.35.0: высоко в небе +25 бл., 30-бл. туча, титанические молнии с окном захвата 1.2с!)
    private static class AwakenedThunderheadTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 groundCenter;
        private int age = 0;
        private static final int DURATION = 200;
        private static final double RADIUS = 12.5;
        private static final double CLOUD_ALT = 25.0;
        private static final int DESCENT_TICKS = 24;

        private boolean boltDescending = false;
        private int boltTimer = 0;
        private Vec3 pendingCloudOrigin;
        private Vec3 pendingStrikeGround;
        private LivingEntity pendingPrimary;

        AwakenedThunderheadTask(ServerLevel level, UUID casterId, Vec3 groundCenter) {
            this.level = level; this.casterId = casterId; this.groundCenter = groundCenter;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            // Запускаем схождение титанической молнии с неба на тиках 10, 56, 102, 148!
            if (!boltDescending && (age == 10 || age == 56 || age == 102 || age == 148)) {
                List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(groundCenter, groundCenter).inflate(RADIUS, 10.0, RADIUS),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(groundCenter) <= RADIUS);

                if (!victims.isEmpty()) {
                    pendingPrimary = victims.get(level.random.nextInt(victims.size()));
                    pendingStrikeGround = pendingPrimary.position();
                } else {
                    pendingPrimary = null;
                    double a = level.random.nextDouble() * Math.PI * 2.0;
                    double r = level.random.nextDouble() * (RADIUS * 0.65);
                    pendingStrikeGround = snapToSurface(level, groundCenter.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                }

                pendingCloudOrigin = new Vec3(
                        pendingStrikeGround.x + (level.random.nextDouble() - 0.5) * 3.5,
                        groundCenter.y + CLOUD_ALT,
                        pendingStrikeGround.z + (level.random.nextDouble() - 0.5) * 3.5
                );
                boltDescending = true;
                boltTimer = 0;

                // Регистрируем молнию как доступную для захвата в руку на 24 тика (1.2с)!
                CloudManager.registerCatchableBolt(level, casterId, pendingCloudOrigin, pendingStrikeGround, DESCENT_TICKS);

                level.playSound(null, pendingStrikeGround.x, pendingStrikeGround.y + 12.0, pendingStrikeGround.z,
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.45f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, pendingStrikeGround.x, pendingStrikeGround.y + 10.0, pendingStrikeGround.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_DESCENDING_SKY_BOLT,
                                pendingCloudOrigin.x, pendingCloudOrigin.y, pendingCloudOrigin.z,
                                pendingStrikeGround.x, pendingStrikeGround.y + 0.1, pendingStrikeGround.z, (float) DESCENT_TICKS));

                if (caster != null && caster.isAlive() && !CloudManager.isHoldingLightning(caster)) {
                    caster.displayClientMessage(
                            Component.literal("⚡ ТИТАНИЧЕСКАЯ МОЛНИЯ СХОДИТ С НЕБА! [Shift] или [ПКМ] — СХВАТИТЬ В РУКУ!")
                                    .withStyle(ChatFormatting.YELLOW), true);
                }
            }

            if (boltDescending) {
                boltTimer++;
                // Если маг УСПЕЛ СХВАТИТЬ молнию -> она ушла в его руку, в землю не бьёт!
                if (CloudManager.wasCatchableBoltGrabbed(casterId)) {
                    boltDescending = false;
                    CloudManager.clearCatchableBolt(casterId);
                } else if (boltTimer >= DESCENT_TICKS) {
                    // Маг НЕ схватил молнию -> ОГРОМНАЯ ТИТАНИЧЕСКАЯ МОЛНИЯ СОКРУШАЕТ ЗЕМЛЮ!
                    boltDescending = false;
                    CloudManager.clearCatchableBolt(casterId);
                    strikeTitanicGroundBolt(level, casterId, pendingCloudOrigin, pendingStrikeGround, pendingPrimary, "awakened_thunderhead", 18.5f, 5.5);
                }
            }

            return age < DURATION;
        }
    }

    private static void strikeTitanicGroundBolt(ServerLevel level, UUID casterId, Vec3 skyOrigin, Vec3 impactGround,
                                                LivingEntity primary, String spellId, float baseDmg, double aoeRadius) {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

        level.playSound(null, impactGround.x, impactGround.y + 2.0, impactGround.z,
                SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.2f, 0.72f);
        level.playSound(null, impactGround.x, impactGround.y + 2.0, impactGround.z,
                SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2.0f, 0.80f);
        level.playSound(null, impactGround.x, impactGround.y + 2.0, impactGround.z,
                SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.75f);

        PacketDistributor.sendToPlayersNear(level, null, impactGround.x, impactGround.y + 2.0, impactGround.z, 210.0,
                new VfxPayload(VfxPayload.TYPE_TITANIC_LIGHTNING,
                        skyOrigin.x, skyOrigin.y, skyOrigin.z,
                        impactGround.x, impactGround.y + 0.1, impactGround.z, 2.4f));

        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(impactGround, impactGround).inflate(aoeRadius, 6.0, aoeRadius),
                ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(impactGround) <= aoeRadius + 0.2)) {
            boolean sleeping = CloudManager.consumeSleepForCombo(level, e);
            float dmg = (e == primary ? baseDmg : baseDmg * 0.72f) * mult * (sleeping ? 1.65f : 1.0f);
            boolean wasAlive = e.isAlive();
            e.hurt(level.damageSources().lightningBolt(), dmg);
            Vec3 out = e.position().subtract(impactGround);
            Vec3 h = new Vec3(out.x, 0, out.z);
            h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
            e.setDeltaMovement(h.x * 0.65, 0.62, h.z * 0.65);
            e.hurtMarked = true;
            if (caster != null) {
                WizardProgressionManager.grantCombatXp(caster, spellId, e, wasAlive && !e.isAlive(), sleeping ? 6 : 3);
            }
        }
    }

    /**
     * МЕТНУТЬ СХВАЧЕННУЮ ГИГАНТСКУЮ МОЛНИЮ туда, куда смотрит игрок (0 Маны, без КД)!
     */
    public static void launchThrownGiantLightning(ServerLevel level, ServerPlayer caster) {
        if (!CloudManager.consumeHeldLightning(level, caster)) return;
        Vec3 look = caster.getLookAngle().normalize();
        Vec3 start = caster.getEyePosition().add(look.scale(1.1)).add(0, -0.15, 0);
        Vec3 vel = look.scale(2.85);

        level.playSound(null, start.x, start.y, start.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.65f, 1.25f);
        level.playSound(null, start.x, start.y, start.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.55f, 1.35f);

        scheduleTask(new ThrownGiantLightningTask(level, caster.getUUID(), start, vel));
        PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 200.0,
                new VfxPayload(VfxPayload.TYPE_THROWN_GIANT_LIGHTNING, start.x, start.y, start.z,
                        vel.x, vel.y, vel.z, 2.2f));
        caster.displayClientMessage(Component.literal("⚡ ВЫ МЕТНУЛИ ГИГАНТСКУЮ МОЛНИЮ!").withStyle(ChatFormatting.GOLD), true);
    }

    private static class ThrownGiantLightningTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private int age = 0;

        ThrownGiantLightningTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel) {
            this.level = level; this.casterId = casterId; this.pos = start; this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);

            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.85),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity primary = hits.get(0);
                detonateThrownLightning(primary.position(), primary);
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                detonateThrownLightning(bHit.getLocation(), null);
                return false;
            }

            pos = next;
            if (age >= 17) {
                detonateThrownLightning(pos, null);
                return false;
            }
            return true;
        }

        private void detonateThrownLightning(Vec3 impact, LivingEntity primary) {
            Vec3 skyTop = impact.add(0, 26.0, 0);
            // Титанический взрыв брошенной молнии + небесный мега-удар в точку попадания!
            strikeTitanicGroundBolt(level, casterId, skyTop, impact, primary, "awakened_thunderhead", 26.5f, 6.5);

            // Цепные разряды перескакивают ещё на 4 врагов в радиусе 10.5 бл.!
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
            List<LivingEntity> chains = level.getEntitiesOfClass(LivingEntity.class, new AABB(impact, impact).inflate(10.5, 6.0, 10.5),
                            e -> e.isAlive() && e != primary && !e.getUUID().equals(casterId) && e.position().distanceTo(impact) > 4.0)
                    .stream()
                    .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(impact)))
                    .limit(4)
                    .toList();
            for (LivingEntity c : chains) {
                Vec3 cp = c.position().add(0, c.getBbHeight() * 0.55, 0);
                c.hurt(level.damageSources().lightningBolt(), 11.5f * mult);
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y + 1.0, impact.z, 170.0,
                        new VfxPayload(VfxPayload.TYPE_MEGA_LIGHTNING_STRIKE, impact.x, impact.y + 1.0, impact.z,
                                cp.x, cp.y, cp.z, 1.25f));
            }
        }
    }

    // 5. КОЛЫБЕЛЬ ТУМАНА (плывущая 6.5-бл. сонная облачная гряда -> Глубокий Сон 5.5с + замедление!)
    private static class AwakenedLullabyMistTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 center;
        private final Vec3 drift;
        private int age = 0;
        private static final int DURATION = 130;

        AwakenedLullabyMistTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 flatDir) {
            this.level = level; this.casterId = casterId; this.center = start;
            this.drift = flatDir.normalize().scale(0.11);
        }

        @Override
        public boolean tick() {
            age++;
            center = snapToSurface(level, center.add(drift));
            if (age == 2 || age % 12 == 2) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(6.6, 4.5, 6.6),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(center) <= 6.7)) {
                    CloudManager.putToDeepSleep(level, e, 110);
                }
            }
            return age < DURATION;
        }
    }

    // 6. ЛУЧ БОГА СОЛНЦА (v0.35.1: ОДИН непрерывный исполинский 9-бл. луч 3.8с — плавно скользит за прицелом без рывков и телепортов!)
    private static class AwakenedSolarBeamTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final int beamId;
        private Vec3 currentPos;
        private int age = 0;
        private static final int DURATION = 76;
        private static final double RADIUS = 4.55;

        AwakenedSolarBeamTask(ServerLevel level, UUID casterId, int beamId, Vec3 startPos) {
            this.level = level;
            this.casterId = casterId;
            this.beamId = beamId;
            this.currentPos = startPos;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) return false;

            // Плавно ведём точку удара луча к текущему прицелу (макс. скорость скольжения 1.35 бл./тик — НИКАКИХ телепортов!)
            Vec3 desired = snapToSurface(level, raycastGround(level, caster, 28.0));
            Vec3 diff = desired.subtract(currentPos);
            double horizDist = Math.hypot(diff.x, diff.z);
            if (horizDist > 0.04) {
                double step = Math.min(horizDist, Math.max(0.22, horizDist * 0.24));
                step = Math.min(step, 1.35);
                double nx = currentPos.x + (diff.x / horizDist) * step;
                double nz = currentPos.z + (diff.z / horizDist) * step;
                double ny = currentPos.y + (desired.y - currentPos.y) * 0.30;
                currentPos = new Vec3(nx, ny, nz);
            } else {
                currentPos = currentPos.lerp(desired, 0.35);
            }

            // Каждые 2 тика шлём лёгкий пакет обновления координат в УЖЕ существующий клиентский эффект (0 перезапусков анимации!)
            if (age % 2 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, currentPos.x, currentPos.y + 6.0, currentPos.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_DEITY_BEAM_UPDATE,
                                currentPos.x, currentPos.y, currentPos.z, beamId, 0, 0, 0f));
            }

            // Тик 8: кульминация раскрытия луча — гром и солнечная ударная волна!
            if (age == 8) {
                level.playSound(null, currentPos.x, currentPos.y + 2.0, currentPos.z,
                        SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.45f, 0.72f);
                level.playSound(null, currentPos.x, currentPos.y + 2.0, currentPos.z,
                        SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.45f, 0.75f);
            }

            // Основная активная фаза луча (тики 8..68): выжигание врагов + мощный хил союзников!
            if (age >= 8 && age <= DURATION - 8 && age % 5 == 3) {
                float mult = WizardProgressionManager.getEffectiveDamageMultiplier(caster);
                level.playSound(null, currentPos.x, currentPos.y + 1.5, currentPos.z,
                        SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.85f, 1.15f);

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(currentPos, currentPos).inflate(RADIUS, 12.0, RADIUS),
                        ent -> ent.isAlive() && Math.hypot(ent.getX() - currentPos.x, ent.getZ() - currentPos.z) <= RADIUS)) {
                    if (e.getUUID().equals(casterId) || e instanceof ServerPlayer) {
                        e.heal(3.0f);
                        e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 45, 1, false, false));
                        CloudManager.applySunBlessing(level, e, 45);
                    } else {
                        boolean wasAlive = e.isAlive();
                        boolean sleeping = CloudManager.isSleeping(e);
                        e.hurt(level.damageSources().magic(), (sleeping ? 10.2f : 6.8f) * mult);
                        e.igniteForSeconds(3.5f);
                        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
                        if (age == 8) {
                            Vec3 out = e.position().subtract(currentPos);
                            Vec3 h = new Vec3(out.x, 0, out.z);
                            h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                            e.setDeltaMovement(h.x * 0.45, 0.35, h.z * 0.45);
                            e.hurtMarked = true;
                        }
                        WizardProgressionManager.grantCombatXp(caster, "awakened_solar_beam", e, wasAlive && !e.isAlive(), 1);
                    }
                }
            }
            return age < DURATION;
        }
    }

    // 7. ШКВАЛ ТЫСЯЧИ КУЛАКОВ (6 небесных облачных врат над зоной 9 бл. -> 18 гигантских облачных кулаков с молниями!)
    private static class AwakenedTempestFuryTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private int age = 0;
        private int drops = 0;

        AwakenedTempestFuryTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level; this.casterId = casterId; this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            if (drops < 18 && age % 3 == 1) {
                drops++;
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(9.2, 6.0, 9.2),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && e.position().distanceTo(center) <= 9.2);

                Vec3 land;
                if (!enemies.isEmpty() && drops % 2 == 1) {
                    LivingEntity pick = enemies.get(level.random.nextInt(enemies.size()));
                    land = pick.position().add((level.random.nextDouble() - 0.5) * 1.4, 0, (level.random.nextDouble() - 0.5) * 1.4);
                } else {
                    double a = level.random.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(level.random.nextDouble()) * 8.2;
                    land = snapToSurface(level, center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                }

                Vec3 gatePos = land.add((level.random.nextDouble() - 0.5) * 2.5, 9.5 + level.random.nextDouble() * 2.5, (level.random.nextDouble() - 0.5) * 2.5);
                boolean bolt = (drops % 2 == 0);

                PacketDistributor.sendToPlayersNear(level, null, land.x, land.y + 2.0, land.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_GATE_FIST, gatePos.x, gatePos.y, gatePos.z,
                                land.x, land.y + 0.1, land.z, bolt ? 1.75f : 1.45f));

                level.playSound(null, land.x, land.y + 1.0, land.z,
                        bolt ? SoundEvents.LIGHTNING_BOLT_IMPACT : SoundEvents.GENERIC_EXPLODE.value(),
                        SoundSource.PLAYERS, 0.85f, bolt ? 1.25f : 1.35f);

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(land, land).inflate(3.1, 3.8, 3.1),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(land) <= 3.2)) {
                    boolean sleeping = CloudManager.isSleeping(e);
                    float dmg = (bolt ? 8.2f : 6.4f) * mult * (sleeping ? 1.50f : 1.0f);
                    boolean wasAlive = e.isAlive();
                    e.hurt(bolt ? level.damageSources().lightningBolt() : level.damageSources().magic(), dmg);
                    e.setDeltaMovement(e.getDeltaMovement().x * 0.35, -0.35, e.getDeltaMovement().z * 0.35);
                    e.hurtMarked = true;
                    if (caster != null) {
                        WizardProgressionManager.grantCombatXp(caster, "awakened_tempest_fury", e, wasAlive && !e.isAlive(), 2);
                    }
                }
            }
            return drops < 18;
        }
    }

    // 8. УЛЬТА «ГНЕВ БОГА СОЛНЦА» (v0.36.0: исполинское Солнце 12с медленно плывёт за игроком + грозовые молнии + стая облачных рыб!)
    private static class AwakenedSolarApocalypseTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final int sunId;
        private Vec3 sunPos;
        private int age = 0;
        private static final int DURATION = 560; // 28 секунд
        private static final double DOMAIN_RADIUS = 16.5;

        AwakenedSolarApocalypseTask(ServerLevel level, UUID casterId, int sunId, Vec3 startSunPos) {
            this.level = level;
            this.casterId = casterId;
            this.sunId = sunId;
            this.sunPos = startSunPos;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            // 1. Солнце медленно и величественно плывёт следом за игроком (высоко в небе, чуть позади/над головой)!
            if (caster != null && caster.isAlive() && !caster.isRemoved() && caster.serverLevel() == level) {
                Vec3 flatLook = flatDirection(caster.getLookAngle());
                Vec3 desired = caster.position().add(-flatLook.x * 3.8, 17.5, -flatLook.z * 3.8);
                Vec3 diff = desired.subtract(sunPos);
                double dist = diff.length();
                if (dist > 0.15) {
                    // Величественное плавное отставание: не быстрее 0.42 бл./тик (если игрок улетел очень далеко — чуть ускоряется)
                    double maxStep = dist > 32.0 ? 0.95 : 0.42;
                    double step = Math.min(dist, Math.min(maxStep, dist * 0.048));
                    sunPos = sunPos.add(diff.scale(step / dist));
                }

                if (age % 20 == 1) {
                    caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 38, 1, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 38, 1, false, false));
                    caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 38, 0, false, false));
                    CloudManager.applySunBlessing(level, caster, 38);
                }
            }

            // Каждые 2 тика шлём плавное обновление позиции Солнца в клиентский эффект (0 рывков и телепортов!)
            if (age % 2 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, sunPos.x, sunPos.y, sunPos.z, 240.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_APOCALYPSE_UPDATE,
                                sunPos.x, sunPos.y, sunPos.z, sunId, 0, 0, 0f));
            }

            double groundApproxY = (caster != null && caster.isAlive()) ? caster.getY() : (sunPos.y - 17.5);
            Vec3 groundCenter = new Vec3(sunPos.x, groundApproxY, sunPos.z);

            // 2. Грозовые тучи вокруг Солнца каждые 22 тика сбрасывают молнии на врагов (или эффектно бьют вокруг)!
            if (age >= 20 && age < DURATION - 18 && age % 22 == 20) {
                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(groundCenter, groundCenter).inflate(DOMAIN_RADIUS, 16.0, DOMAIN_RADIUS),
                        e -> e.isAlive() && !e.getUUID().equals(casterId)
                                && Math.hypot(e.getX() - sunPos.x, e.getZ() - sunPos.z) <= DOMAIN_RADIUS);

                int strikes = enemies.isEmpty() ? 1 : Math.min(2, enemies.size());
                for (int k = 0; k < strikes; k++) {
                    Vec3 hitP;
                    if (!enemies.isEmpty()) {
                        hitP = enemies.get((age + k) % enemies.size()).position();
                    } else {
                        double a = level.random.nextDouble() * Math.PI * 2.0;
                        double r = 6.0 + level.random.nextDouble() * 9.5;
                        hitP = snapToSurface(level, new Vec3(sunPos.x + Math.cos(a) * r, groundApproxY, sunPos.z + Math.sin(a) * r));
                    }
                    double cloudAng = Math.atan2(hitP.z - sunPos.z, hitP.x - sunPos.x);
                    Vec3 topP = sunPos.add(Math.cos(cloudAng) * 14.5, -2.5, Math.sin(cloudAng) * 14.5);
                    level.playSound(null, hitP.x, hitP.y + 1.0, hitP.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.35f, 0.85f);
                    PacketDistributor.sendToPlayersNear(level, null, hitP.x, hitP.y + 4.0, hitP.z, 220.0,
                            new VfxPayload(VfxPayload.TYPE_MEGA_LIGHTNING_STRIKE, topP.x, topP.y, topP.z,
                                    hitP.x, hitP.y + 0.1, hitP.z, 1.95f));
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitP, hitP).inflate(3.8, 5.0, 3.8),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(hitP) <= 4.0)) {
                        boolean sleeping = CloudManager.consumeSleepForCombo(level, e);
                        boolean wasAlive = e.isAlive();
                        e.hurt(level.damageSources().lightningBolt(), 11.5f * mult * (sleeping ? 1.65f : 1.0f));
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_solar_apocalypse", e, wasAlive && !e.isAlive(), sleeping ? 4 : 2);
                    }
                }
            }

            // 3. Каждые 18 тиков: 3 облачные рыбы отделяются от Солнца и разлетаются в разные стороны!
            if (age >= 16 && age < DURATION - 16 && age % 18 == 16) {
                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(groundCenter, groundCenter).inflate(DOMAIN_RADIUS + 4.0, 18.0, DOMAIN_RADIUS + 4.0),
                        e -> e.isAlive() && !e.getUUID().equals(casterId));

                for (int f = 0; f < 3; f++) {
                    double baseAng = (age * 0.37) + f * (Math.PI * 2.0 / 3.0) + level.random.nextDouble() * 0.45;
                    Vec3 spawnP = sunPos.add(Math.cos(baseAng) * 9.5, (level.random.nextDouble() - 0.5) * 4.5, Math.sin(baseAng) * 9.5);
                    Vec3 dir;
                    if (!enemies.isEmpty() && (f == 0 || (f == 1 && enemies.size() > 1))) {
                        LivingEntity pick = enemies.get((age + f) % enemies.size());
                        dir = pick.position().add(0, pick.getBbHeight() * 0.55, 0).subtract(spawnP).normalize();
                    } else {
                        // Свободный разлёт облачных рыб в разные стороны по небу!
                        double pitch = -0.35 + level.random.nextDouble() * 0.65;
                        dir = new Vec3(Math.cos(baseAng), pitch, Math.sin(baseAng)).normalize();
                    }
                    Vec3 vel = dir.scale(1.15);
                    float fishScale = 1.65f + level.random.nextFloat() * 0.85f;
                    scheduleTask(new CloudFishProjectileTask(level, casterId, spawnP, vel, f == 2, fishScale));
                    PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 220.0,
                            new VfxPayload(VfxPayload.TYPE_CLOUD_FISH_PROJ, spawnP.x, spawnP.y, spawnP.z,
                                    vel.x, vel.y, vel.z, fishScale));
                }
            }

            // 4. ФИНАЛ (тик 228): Сверхновая Зари + грандиозный разлёт 8 облачных рыб во все стороны!
            if (age == DURATION - 12) {
                // Сигнал dy = 2: все орбитальные рыбы на клиенте одновременно разлетаются веером в стороны!
                PacketDistributor.sendToPlayersNear(level, null, sunPos.x, sunPos.y, sunPos.z, 240.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_APOCALYPSE_UPDATE,
                                sunPos.x, sunPos.y, sunPos.z, sunId, 2, 0, 0f));

                for (int f = 0; f < 8; f++) {
                    double a = f * (Math.PI * 0.25) + 0.2;
                    Vec3 spawnP = sunPos.add(Math.cos(a) * 8.0, 0.0, Math.sin(a) * 8.0);
                    Vec3 vel = new Vec3(Math.cos(a), -0.32 + (f % 3) * 0.28, Math.sin(a)).normalize().scale(1.45);
                    scheduleTask(new CloudFishProjectileTask(level, casterId, spawnP, vel, f % 2 == 0, 2.2f));
                    PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 220.0,
                            new VfxPayload(VfxPayload.TYPE_CLOUD_FISH_PROJ, spawnP.x, spawnP.y, spawnP.z,
                                    vel.x, vel.y, vel.z, 2.2f));
                }

                level.playSound(null, groundCenter.x, groundCenter.y + 4.0, groundCenter.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.0f, 0.60f);
                level.playSound(null, groundCenter.x, groundCenter.y + 4.0, groundCenter.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.0f, 0.68f);
                level.playSound(null, groundCenter.x, groundCenter.y + 4.0, groundCenter.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.15f, 1.12f);

                PacketDistributor.sendToPlayersNear(level, null, groundCenter.x, groundCenter.y + 1.5, groundCenter.z, 220.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, groundCenter.x, groundCenter.y + 1.5, groundCenter.z, 1, 1, 0, 6.2f));

                if (caster != null && caster.isAlive()) {
                    caster.setHealth(caster.getMaxHealth());
                    PlayerMagicManager.restoreMana(caster, 50.0f);
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(groundCenter, groundCenter).inflate(DOMAIN_RADIUS, 16.0, DOMAIN_RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId)
                                && Math.hypot(ent.getX() - sunPos.x, ent.getZ() - sunPos.z) <= DOMAIN_RADIUS)) {
                    boolean sleeping = CloudManager.consumeSleepForCombo(level, e);
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().magic(), (sleeping ? 38.0f : 28.0f) * mult);
                    e.igniteForSeconds(4.0f);
                    Vec3 out = e.position().subtract(groundCenter);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 0.95, 0.72, h.z * 0.95);
                    e.hurtMarked = true;
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_solar_apocalypse", e, wasAlive && !e.isAlive(), 10);
                }
            }
            return age < DURATION;
        }
    }

    // Разлетающаяся от Солнца 3D Облачная Рыба (плавно подворачивает к ближайшему врагу, либо парит в небе!)
    private static class CloudFishProjectileTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos, vel;
        private final boolean lullabyFish;
        private final float scale;
        private int age = 0;

        CloudFishProjectileTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel, boolean lullabyFish, float scale) {
            this.level = level; this.casterId = casterId; this.pos = start;
            this.vel = vel; this.lullabyFish = lullabyFish; this.scale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();

            // Мягкое наведение на ближайшего врага впереди (не ломает красивый свободный разлёт, если врагов нет!)
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(6.5),
                            e -> e.isAlive() && !e.getUUID().equals(casterId))
                    .stream()
                    .filter(e -> e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(pos).normalize().dot(dir) >= 0.45)
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(pos)))
                    .orElse(null);
            if (prey != null) {
                Vec3 des = prey.position().add(0, prey.getBbHeight() * 0.55, 0).subtract(pos).normalize().scale(vel.length());
                vel = vel.lerp(des, 0.22);
            }

            Vec3 next = pos.add(vel);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.35),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                boolean sleeping = CloudManager.isSleeping(victim);
                boolean wasAlive = victim.isAlive();
                victim.hurt(level.damageSources().magic(), 8.5f * mult * (sleeping ? 1.50f : 1.0f));
                if (victim.isAlive()) {
                    if (lullabyFish) CloudManager.putToSleep(level, victim, 50);
                    else victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, false, false));
                }
                if (caster != null && caster.isAlive()) {
                    caster.heal(1.0f);
                    WizardProgressionManager.grantCombatXp(caster, "awakened_solar_apocalypse", victim, wasAlive && !victim.isAlive(), 1);
                }
                Vec3 vp = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
                level.playSound(null, vp.x, vp.y, vp.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.50f);
                PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, vp.x, vp.y, vp.z, lullabyFish ? 0 : 1, 1, 0, Math.min(2.2f, scale * 0.9f)));
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 128.0,
                        new VfxPayload(VfxPayload.TYPE_CLOUD_IMPACT, loc.x, loc.y, loc.z, 0, 1, 0, 1.15f));
                return false;
            }
            pos = next;
            return age < 30;
        }
    }

    // =========================================================================
    // AWAKENED ICE SCHOOL TASKS (v0.38.0 — COLOSSAL ICE AGE!)
    // =========================================================================

    // 1. ПЕЧАТЬ ХОЛОДА — быстрое 28-бл. копьё -> 12 прозрачных пик и 10-м Ледяное Древо (4.5с) -> раскол!
    private static class FrostSealSpearTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private int age = 0;

        FrostSealSpearTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel) {
            this.level = level; this.casterId = casterId; this.pos = start; this.vel = vel;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.35),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                victim.hurt(level.damageSources().freeze(), 7.5f * mult);

                Vec3 treeBase = snapToSurface(level, victim.position());
                // Также подмораживаем и притягиваем соседей в 2.5 бл. в корни дерева!
                for (LivingEntity nb : level.getEntitiesOfClass(LivingEntity.class, new AABB(treeBase, treeBase).inflate(2.5, 3.0, 2.5),
                        e -> e.isAlive() && e != victim && !e.getUUID().equals(casterId))) {
                    FreezeManager.freezeEntity(level, nb, 56);
                }

                if (victim.isAlive()) {
                    FreezeManager.freezeEntity(level, victim, 90);
                    scheduleTask(new FrostSealTreeTask(level, casterId, victim, treeBase, 90, 10.2f, "awakened_frost_seal"));
                } else {
                    scheduleTask(new FrostSealTreeTask(level, casterId, null, treeBase, 42, 8.8f, "awakened_frost_seal"));
                }
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                level.playSound(null, loc.x, loc.y + 0.5, loc.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.90f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y + 0.3, loc.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, loc.x, loc.y + 0.3, loc.z, 0, 1, 0, 1.0f));
                return false;
            }
            pos = next;
            return age < 14;
        }
    }

    // Высокое 10-м прозрачное Ледяное Древо Печати (вырастает из пик и копий -> держит пленника -> раскалывается!)
    private static class FrostSealTreeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final LivingEntity target;
        private final Vec3 basePos;
        private final int duration;
        private final float treeHeight;
        private final String spellId;
        private int age = 0;

        FrostSealTreeTask(ServerLevel level, UUID casterId, LivingEntity target, Vec3 basePos, int duration, float treeHeight, String spellId) {
            this.level = level; this.casterId = casterId; this.target = target;
            this.basePos = snapToSurface(level, basePos);
            this.duration = duration; this.treeHeight = treeHeight; this.spellId = spellId;

            level.playSound(null, this.basePos.x, this.basePos.y + 2.0, this.basePos.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.65f, 0.62f);
            level.playSound(null, this.basePos.x, this.basePos.y + 2.0, this.basePos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.45f, 0.80f);
            PacketDistributor.sendToPlayersNear(level, null, this.basePos.x, this.basePos.y + 3.0, this.basePos.z, 190.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_SEAL_TREE, this.basePos.x, this.basePos.y, this.basePos.z,
                            level.random.nextFloat() * 6.28f, duration, 0, treeHeight));
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 14) {
                level.playSound(null, basePos.x, basePos.y + 4.0, basePos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.35f);
            }
            if (age == duration - 14) {
                level.playSound(null, basePos.x, basePos.y + 3.0, basePos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.30f, 1.15f);
            }
            if (target != null && target.isAlive() && !target.isRemoved() && age < duration) {
                if (age % 12 == 0) FreezeManager.freezeEntity(level, target, Math.max(16, duration - age + 2));
                target.setDeltaMovement(Vec3.ZERO);
                target.hurtMarked = true;
                FreezeManager.moveFrozenAnchor(target, basePos.x, basePos.y + 0.05, basePos.z);
            }
            if (age >= duration) {
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                if (target != null && target.isAlive()) FreezeManager.unfreezeEntity(target, false);

                Vec3 mid = basePos.add(0, treeHeight * 0.42, 0);
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.95f, 0.55f);
                level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.15f, 1.10f);
                PacketDistributor.sendToPlayersNear(level, null, mid.x, mid.y, mid.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, basePos.x, basePos.y + 0.6, basePos.z,
                                1, 1, 0, Math.max(2.0f, treeHeight * 0.28f)));

                double aoe = 5.0;
                int shatteredFrozen = 0;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(basePos, basePos).inflate(aoe, 7.0, aoe),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(basePos) <= aoe + 0.2)) {
                    boolean isPrisoner = (e == target);
                    if (isPrisoner || FreezeManager.isFrozen(e)) shatteredFrozen++;
                    float dmg = (isPrisoner ? 18.5f : 12.5f) * mult;
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), dmg);
                    Vec3 out = e.position().subtract(basePos);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 0.60, 0.46, h.z * 0.60);
                    e.hurtMarked = true;
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, spellId, e, wasAlive && !e.isAlive(), isPrisoner ? 4 : 2);
                }
                if (caster != null && caster.isAlive() && shatteredFrozen > 0 && "awakened_frost_garden".equals(spellId)) {
                    caster.heal(Math.min(6.0f, shatteredFrozen * 1.5f));
                }
                return false;
            }
            return true;
        }
    }

    // 2. ХРЕБЕТ ЛЕДНИКА (v0.39.0: 16 исполинских прозрачных пик до 20 м + 4 ветвящихся ответвления в стороны!)
    private static class BranchingGlacierRidgeTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final List<SpireNode> nodes = new ArrayList<>();
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        private record SpireNode(int triggerTick, Vec3 pos, Vec3 dir, float height, float width, float dmg) {}

        BranchingGlacierRidgeTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 flatDir) {
            this.level = level;
            this.casterId = casterId;
            Vec3 fwd = flatDir.normalize();

            // Главный центральный хребет (7 огромных кластеров до 30 бл. вперёд, от 7.5 м до 20.0 м!)
            for (int i = 0; i < 7; i++) {
                float f = i / 6.0f;
                Vec3 pt = origin.add(fwd.scale(i * 4.8));
                float h = 7.5f + f * 12.5f; // 7.5 -> 20.0 м!
                float w = 2.1f + f * 2.5f;  // 2.1 -> 4.6 м!
                nodes.add(new SpireNode(1 + i * 3, pt, fwd, h, w, 13.0f + f * 8.5f));
            }
            // Ветка 1 (лево/право от 9.6 бл. под углом ±42°, по 3 массивных пика!)
            addBranch(origin.add(fwd.scale(9.6)), rotateY(fwd,  0.74), 7, 3, 4.4, 8.2f, 14.5f, 2.2f, 3.6f, 14.0f, 18.0f);
            addBranch(origin.add(fwd.scale(9.6)), rotateY(fwd, -0.74), 8, 3, 4.4, 8.2f, 14.5f, 2.2f, 3.6f, 14.0f, 18.0f);
            // Ветка 2 (лево/право от 19.2 бл. под углом ±32°, по 2 гигантских пика!)
            addBranch(origin.add(fwd.scale(19.2)), rotateY(fwd,  0.56), 13, 2, 4.8, 12.5f, 17.5f, 3.0f, 4.0f, 17.0f, 20.0f);
            addBranch(origin.add(fwd.scale(19.2)), rotateY(fwd, -0.56), 14, 2, 4.8, 12.5f, 17.5f, 3.0f, 4.0f, 17.0f, 20.0f);
            // (Итого: 7 + 3 + 3 + 2 + 2 = 17 исполинских кластеров пик!)
        }

        private void addBranch(Vec3 start, Vec3 dir, int startTick, int count, double stepDist,
                               float h0, float h1, float w0, float w1, float d0, float d1) {
            for (int i = 1; i <= count; i++) {
                float f = (float) (i - 1) / Math.max(1, count - 1);
                Vec3 pt = start.add(dir.scale(i * stepDist));
                nodes.add(new SpireNode(startTick + i * 3, pt, dir, h0 + (h1 - h0) * f, w0 + (w1 - w0) * f, d0 + (d1 - d0) * f));
            }
        }

        private static Vec3 rotateY(Vec3 v, double rad) {
            double c = Math.cos(rad), s = Math.sin(rad);
            return new Vec3(v.x * c - v.z * s, 0, v.x * s + v.z * c).normalize();
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            for (SpireNode n : nodes) {
                if (n.triggerTick != age) continue;
                Vec3 pt = snapToSurface(level, n.pos);
                level.playSound(null, pt.x, pt.y + 3.0, pt.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.35f, 0.58f);
                if (n.height >= 16.0f) {
                    level.playSound(null, pt.x, pt.y + 4.0, pt.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.65f, 0.44f);
                }
                PacketDistributor.sendToPlayersNear(level, null, pt.x, pt.y + 4.0, pt.z, 220.0,
                        new VfxPayload(VfxPayload.TYPE_GLACIAL_LEVIATHAN, pt.x, pt.y, pt.z,
                                n.dir.x, n.height, n.dir.z, n.width));

                double hitR = n.width * 1.15;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(hitR, n.height * 0.75, hitR),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(pt) <= hitR + 0.4)) {
                    if (hit.add(e.getUUID())) {
                        boolean wasAlive = e.isAlive();
                        e.hurt(level.damageSources().freeze(), n.dmg * mult);
                        if (e.isAlive()) {
                            FreezeManager.freezeEntity(level, e, 56);
                            e.setDeltaMovement(n.dir.x * 0.68, 0.78, n.dir.z * 0.68);
                            e.hurtMarked = true;
                        }
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_glacial_leviathan", e, wasAlive && !e.isAlive(), n.height >= 16f ? 3 : 2);
                    }
                }
            }
            return age < 26;
        }
    }

    // 3. КОНУС ХОЛОДА (v0.39.0: широкий 72° конус на 19 бл., земля покрывается льдом 5с, враги вмораживаются ногами!)
    private static class ConeOfColdTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 origin, dir;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;
        private static final double RANGE = 26.0;
        private static final double COS_HALF = Math.cos(Math.toRadians(43.0)); // 86° полный угол конуса!

        ConeOfColdTask(ServerLevel level, UUID casterId, Vec3 origin, Vec3 flatDir) {
            this.level = level; this.casterId = casterId; this.origin = origin; this.dir = flatDir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            // Волна холода быстро прокатывается по конусу за 10 тиков (1.9 -> 19 бл.)
            if (age <= 12) {
                double reach = (age / 12.0) * RANGE;
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(reach + 1.0, 4.5, reach + 1.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (hit.contains(e.getUUID())) continue;
                    Vec3 to = new Vec3(e.getX() - origin.x, 0, e.getZ() - origin.z);
                    double dist = to.length();
                    if (dist < 0.5 || dist > reach) continue;
                    if (to.scale(1.0 / dist).dot(dir) >= COS_HALF) {
                        hit.add(e.getUUID());
                        boolean wasFrozen = FreezeManager.isFrozen(e);
                        boolean wasAlive = e.isAlive();
                        e.hurt(level.damageSources().freeze(), (wasFrozen ? 26.5f : 18.5f) * mult);
                        if (e.isAlive()) {
                            // Вмораживаем врага ногами в лёд на 3.8с (76 тиков) + сильное замедление после!
                            FreezeManager.freezeEntity(level, e, 84);
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 3, false, false));
                            e.setDeltaMovement(Vec3.ZERO);
                            e.hurtMarked = true;
                            PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY(), e.getZ(), 160.0,
                                    new VfxPayload(VfxPayload.TYPE_FROST_FOOT_LOCK, e.getX(), e.getY(), e.getZ(),
                                            0, 84, 0, Math.max(0.95f, e.getBbWidth())));
                        }
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_cryo_prisms", e, wasAlive && !e.isAlive(), wasFrozen ? 4 : 2);
                    }
                }
            }
            // Остаточная ледяная корка на земле замедляет зашедших в конус врагов (до 5с)!
            if (age > 12 && age < 130 && age % 14 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(origin, origin).inflate(RANGE, 3.0, RANGE),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    Vec3 to = new Vec3(e.getX() - origin.x, 0, e.getZ() - origin.z);
                    double dist = to.length();
                    if (dist >= 0.5 && dist <= RANGE && to.scale(1.0 / dist).dot(dir) >= COS_HALF) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 2, false, false));
                    }
                }
            }
            return age < 130;
        }
    }

    // 4. СНЕЖНЫЙ СМЕРЧ (v0.41.0: исполинский 28-м торнадо, 14с, очень медленно движется за взглядом игрока!)
    private static class BlizzardTornadoTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private Vec3 pos;
        private final Map<UUID, Integer> chillStacks = new HashMap<>();
        private int age = 0;
        private static final int DURATION = 280; // 14 секунд
        private static final double PULL_RADIUS = 11.5;

        BlizzardTornadoTask(ServerLevel level, UUID casterId, int vfxId, Vec3 startPos) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.pos = startPos;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            // 1. Очень медленное и величественное движение строго за взглядом владельца (до 38 бл.)!
            if (caster != null && caster.isAlive() && !caster.isRemoved() && caster.serverLevel() == level && age < DURATION - 12) {
                Vec3 desired = snapToSurface(level, raycastGround(level, caster, 38.0));
                double dx = desired.x - pos.x;
                double dz = desired.z - pos.z;
                double horizDist = Math.hypot(dx, dz);
                if (horizDist > 0.35) {
                    // Ооочень медленный и плавный ход: максимум 0.145 бл./тик (~2.9 бл./сек)!
                    double step = Math.min(horizDist, Math.min(0.145, horizDist * 0.04));
                    double nx = pos.x + (dx / horizDist) * step;
                    double nz = pos.z + (dz / horizDist) * step;
                    Vec3 surf = snapToSurface(level, new Vec3(nx, pos.y, nz));
                    double ny = Math.abs(surf.y - pos.y) <= 5.0 ? (pos.y + (surf.y - pos.y) * 0.16) : pos.y;
                    pos = new Vec3(nx, ny, nz);
                }
                if (caster.position().distanceTo(pos) <= 16.0) {
                    caster.fallDistance = 0.0f;
                }
            }

            // Каждые 2 тика шлём плавное обновление позиции в ОДИН непрерывный клиентский эффект (0 рывков!)
            if (age % 2 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y + 8.0, pos.z, 260.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_CHUNKS_UPDATE,
                                pos.x, pos.y, pos.z, vfxId, 0, 0, 0.0f));
            }

            // Гулкий звук вьюги и бушующего ветра
            if (age % 18 == 1 && age < DURATION - 12) {
                level.playSound(null, pos.x, pos.y + 4.0, pos.z,
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.35f, 0.40f + level.random.nextFloat() * 0.10f);
            }

            // 2. Затягивание и спиральное кружение врагов внутри 11.5 бл. (не трогаем владельца и его дракона!)
            if (age >= 6 && age < DURATION - 12) {
                boolean doDamage = (age % 10 == 6);
                AABB box = new AABB(pos.x - PULL_RADIUS, pos.y - 2.0, pos.z - PULL_RADIUS,
                        pos.x + PULL_RADIUS, pos.y + 24.0, pos.z + PULL_RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.getUUID().equals(casterId)) continue;
                    double ex = e.getX() - pos.x;
                    double ez = e.getZ() - pos.z;
                    double dist = Math.hypot(ex, ez);
                    if (dist > PULL_RADIUS) continue;

                    double relY = e.getY() - pos.y;
                    double norm = 1.0 - (dist / PULL_RADIUS);

                    // Мягкое затягивание к центру + медленное кружение по спирали + плавный подъём
                    double invD = dist > 0.25 ? (1.0 / dist) : 0.0;
                    double radX = ex * invD;
                    double radZ = ez * invD;
                    double tanX = -radZ;
                    double tanZ = radX;

                    double pullStr = dist > 2.2 ? (0.14 + 0.18 * norm) : -0.02;
                    double swirlStr = 0.28 + 0.24 * norm;
                    double desiredH = 1.6 + norm * 5.2 + Math.sin(age * 0.12 + e.getId()) * 1.1;
                    double liftY = Math.max(-0.12, Math.min(0.32, (desiredH - relY) * 0.08));

                    if (!(e instanceof IceHourglassEntity)) {
                        e.setDeltaMovement(
                                e.getDeltaMovement().x * 0.62 - radX * pullStr + tanX * swirlStr,
                                liftY,
                                e.getDeltaMovement().z * 0.62 - radZ * pullStr + tanZ * swirlStr
                        );
                        e.fallDistance = 0.0f;
                        e.hurtMarked = true;
                    }

                    if (doDamage) {
                        boolean wasAlive = e.isAlive();
                        e.hurt(level.damageSources().freeze(), 4.8f * mult);
                        if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 2, false, false));
                            int st = chillStacks.merge(e.getUUID(), 1, Integer::sum);
                            if (st >= 3) {
                                chillStacks.put(e.getUUID(), 0);
                                FreezeManager.freezeEntity(level, e, 48);
                            }
                        }
                        if (caster != null) {
                            WizardProgressionManager.grantCombatXp(caster, "awakened_glacier_wave", e, wasAlive && !e.isAlive(), 1);
                        }
                    }
                }
            }

            // 3. Финал (тик 268): коллапс исполинского смерча — ледяной взрыв по 11.5 бл.!
            if (age == DURATION - 12) {
                level.playSound(null, pos.x, pos.y + 4.0, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.2f, 0.48f);
                level.playSound(null, pos.x, pos.y + 4.0, pos.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.85f, 0.58f);
                PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y + 2.0, pos.z, 260.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, pos.x, pos.y + 1.5, pos.z, 1, 1, 0, 5.2f));

                AABB box = new AABB(pos.x - PULL_RADIUS, pos.y - 2.0, pos.z - PULL_RADIUS,
                        pos.x + PULL_RADIUS, pos.y + 24.0, pos.z + PULL_RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.getUUID().equals(casterId)) continue;
                    if (Math.hypot(e.getX() - pos.x, e.getZ() - pos.z) > PULL_RADIUS + 0.5) continue;
                    boolean frozen = FreezeManager.isFrozen(e);
                    if (frozen) FreezeManager.unfreezeEntity(e, false);
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), (frozen ? 28.0f : 18.0f) * mult);
                    if (!(e instanceof IceHourglassEntity)) {
                        Vec3 out = new Vec3(e.getX() - pos.x, 0, e.getZ() - pos.z);
                        out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
                        e.setDeltaMovement(out.x * 0.85, 0.55, out.z * 0.85);
                        e.hurtMarked = true;
                    }
                    if (caster != null) {
                        WizardProgressionManager.grantCombatXp(caster, "awakened_glacier_wave", e, wasAlive && !e.isAlive(), 4);
                    }
                }
            }

            return age < DURATION;
        }
    }

    /**
     * Повторный ПКМ по «Ледяному Лотосу» мгновенно запускает фазу захлопывания (0 MP, без КД).
     */
    public static boolean trySnapFrostLotus(ServerLevel level, ServerPlayer player) {
        FrostLotusTask task = ACTIVE_FROST_LOTUSES.get(player.getUUID());
        if (task == null || task.level != level) return false;
        if (task.requestEarlySnap()) {
            player.displayClientMessage(Component.literal("❄ ЛЕДЯНОЙ ЛОТОС захлопывается!").withStyle(ChatFormatting.WHITE), true);
            return true;
        }
        return false;
    }

    // 5. ЛЕДЯНОЙ ЛОТОС (v0.44.0: завязь -> расцвет 13 бл. -> пульсация и хил -> смыкание и раскол!)
    private static class FrostLotusTask implements ActiveSpellInstance {
        final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private final Vec3 center;
        private final Map<UUID, Integer> chillStacks = new HashMap<>();
        private int age = 0;
        private int snapStartTick = 64; // 3.2с (можно сдвинуть раньше через requestEarlySnap!)
        private boolean snapStarted = false;
        private boolean detonated = false;
        private static final double RADIUS = 6.5;

        FrostLotusTask(ServerLevel level, UUID casterId, int vfxId, Vec3 center) {
            this.level = level;
            this.casterId = casterId;
            this.vfxId = vfxId;
            this.center = center;
        }

        boolean requestEarlySnap() {
            if (snapStarted || detonated || age < 12) return false;
            this.snapStartTick = this.age + 1;
            this.snapStarted = true;
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 2.0, center.z, 210.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_LOTUS_SNAP, center.x, center.y, center.z,
                            vfxId, 0, 0, 0.0f));
            return true;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            // Тик 20: полный расцвет лотоса — морозный перезвон, 9 урона, замедление и мягкое стягивание к сердцу!
            if (age == 20 && !detonated) {
                level.playSound(null, center.x, center.y + 2.0, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.55f, 1.55f);
                AABB box = new AABB(center, center).inflate(RADIUS, 5.5, RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.getUUID().equals(casterId) || e.position().distanceTo(center) > RADIUS + 0.25) continue;
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), 9.0f * mult);
                    if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 2, false, false));
                        Vec3 in = center.subtract(e.position());
                        double d = Math.hypot(in.x, in.z);
                        if (d > 1.0) {
                            e.setDeltaMovement(e.getDeltaMovement().x * 0.4 + (in.x / d) * 0.65, 0.22, e.getDeltaMovement().z * 0.4 + (in.z / d) * 0.65);
                            e.hurtMarked = true;
                        }
                    }
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_iceberg_drop", e, wasAlive && !e.isAlive(), 1);
                }
            }

            // Фаза сияния (тики 28..snapStartTick-1): каждые 8 тиков (0.4с) пульс урона + хил союзников внутри!
            if (age >= 28 && age < snapStartTick && age % 8 == 4 && !detonated) {
                level.playSound(null, center.x, center.y + 1.8, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.75f);
                AABB box = new AABB(center, center).inflate(RADIUS, 5.5, RADIUS);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.position().distanceTo(center) > RADIUS + 0.25) continue;
                    if (e.getUUID().equals(casterId)) {
                        e.heal(2.0f);
                        if (e instanceof ServerPlayer sp) PlayerMagicManager.restoreMana(sp, 6.0f);
                        continue;
                    }
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), 5.5f * mult);
                    if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 2, false, false));
                        int st = chillStacks.merge(e.getUUID(), 1, Integer::sum);
                        if (st >= 3) {
                            chillStacks.put(e.getUUID(), 0);
                            FreezeManager.freezeEntity(level, e, 50);
                        }
                    }
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_iceberg_drop", e, wasAlive && !e.isAlive(), 1);
                }
            }

            // Начало смыкания лепестков (автоматически на 64 тике или раньше при повторном ПКМ)
            if (age == snapStartTick && !detonated) {
                snapStarted = true;
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.45f, 1.25f);
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.35f, 0.72f);
                AABB box = new AABB(center, center).inflate(RADIUS + 0.5, 6.0, RADIUS + 0.5);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.getUUID().equals(casterId) || e instanceof IceHourglassEntity) continue;
                    if (e.position().distanceTo(center) <= RADIUS + 0.5) {
                        Vec3 in = center.subtract(e.position());
                        double d = Math.hypot(in.x, in.z);
                        if (d > 0.6) {
                            e.setDeltaMovement((in.x / d) * Math.min(1.15, d * 0.32), 0.34, (in.z / d) * Math.min(1.15, d * 0.32));
                            e.hurtMarked = true;
                        }
                    }
                }
            }

            // Взрыв и раскол сомкнувшегося лотоса (через 10 тиков после начала смыкания!)
            if (age >= snapStartTick + 10 && !detonated) {
                detonated = true;
                ACTIVE_FROST_LOTUSES.remove(casterId, this);

                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.2f, 0.52f);
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.55f, 0.78f);
                level.playSound(null, center.x, center.y + 2.5, center.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.75f, 1.45f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 1.8, center.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, center.x, center.y + 1.0, center.z, 1, 1, 0, 3.8f));

                double blastR = RADIUS + 0.5;
                AABB box = new AABB(center, center).inflate(blastR, 7.0, blastR);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
                    if (e.getUUID().equals(casterId) || e.position().distanceTo(center) > blastR + 0.25) continue;
                    boolean frozen = FreezeManager.isFrozen(e);
                    boolean wasAlive = e.isAlive();
                    float dmg = (frozen ? 32.0f : 22.0f) * mult;
                    e.hurt(level.damageSources().freeze(), dmg);
                    if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                        FreezeManager.freezeEntity(level, e, 60);
                        Vec3 out = new Vec3(e.getX() - center.x, 0, e.getZ() - center.z);
                        out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
                        e.setDeltaMovement(out.x * 0.78, 0.58, out.z * 0.78);
                        e.hurtMarked = true;
                    }
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_iceberg_drop", e, wasAlive && !e.isAlive(), frozen ? 5 : 3);
                }
                return false;
            }
            return true;
        }
    }

    // 7. ВЕЛИКИЙ ЛЕДЯНОЙ ОБСТРЕЛ (v0.39.0: 15 порталов за спиной, 5.5с -> 36 массивных копий + финальный залп 15 копий!)
    private static class ImperialIceBarrageTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Map<UUID, Integer> hitStacks = new HashMap<>();
        private int age = 0;
        private int shotIndex = 0;
        private static final int STREAM_SHOTS = 36;
        private static final int DURATION = 112;

        // 15 позиций порталов в 2-ярусном грандиозном веере за спиной мага: (rightOffset, upOffset, backOffset)
        private static final double[][] PORTALS = {
                // Нижний ярус (7 порталов)
                {-2.8, 0.4, -1.0}, {2.8, 0.4, -1.0},
                {-2.1, 1.3, -1.2}, {2.1, 1.3, -1.2},
                {-1.2, 1.9, -1.3}, {1.2, 1.9, -1.3},
                { 0.0, 2.2, -1.4},
                // Верхний широкий царский ярус (8 порталов)
                {-3.6, 1.7, -1.6}, {3.6, 1.7, -1.6},
                {-3.1, 2.8, -1.8}, {3.1, 2.8, -1.8},
                {-2.2, 3.6, -2.0}, {2.2, 3.6, -2.0},
                {-1.0, 4.1, -2.1}, {1.0, 4.1, -2.1}
        };

        ImperialIceBarrageTask(ServerLevel level, UUID casterId) {
            this.level = level; this.casterId = casterId;
        }

        private Vec3 portalWorldPos(ServerPlayer p, int idx) {
            double[] o = PORTALS[idx % PORTALS.length];
            Vec3 flat = flatDirection(p.getLookAngle());
            Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
            return p.position().add(0, 1.1, 0).add(right.scale(o[0])).add(0, o[1], 0).add(flat.scale(o[2]));
        }

        private void fireLanceFrom(ServerPlayer p, int portalIdx, Vec3 aimPt, float scale, float dmg) {
            Vec3 start = portalWorldPos(p, portalIdx);
            Vec3 spread = aimPt.add((level.random.nextDouble() - 0.5) * 1.4, (level.random.nextDouble() - 0.5) * 0.8 + 0.6, (level.random.nextDouble() - 0.5) * 1.4);
            Vec3 dir = spread.subtract(start);
            dir = dir.lengthSqr() < 1e-4 ? p.getLookAngle().normalize() : dir.normalize();
            Vec3 vel = dir.scale(2.55);
            scheduleTask(new ImperialIceLanceProj(level, casterId, start, vel, dmg, hitStacks));
            PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 190.0,
                    new VfxPayload(VfxPayload.TYPE_FROST_SEAL_SPEAR, start.x, start.y, start.z, vel.x, vel.y, vel.z, scale));
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) return false;

            // Основная очередь: 36 массивных копий (тики 10..89, каждые 2 тика!)
            if (age >= 10 && shotIndex < STREAM_SHOTS && age % 2 == 0) {
                Vec3 aim = raycastGround(level, caster, 32.0);
                fireLanceFrom(caster, shotIndex, aim, 1.15f + (shotIndex % 3) * 0.12f, 8.5f);
                if (shotIndex % 3 == 0) {
                    level.playSound(null, caster.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.95f, 0.72f + (shotIndex % 4) * 0.12f);
                    level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.45f);
                }
                shotIndex++;
            }

            // ФИНАЛЬНЫЙ ЗАЛП (тик 96): все 15 порталов разом выпускают 15 гигантских копий в точку прицела!
            if (age == 96) {
                Vec3 aim = raycastGround(level, caster, 34.0);
                level.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.75f, 1.25f);
                level.playSound(null, caster.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.45f, 0.85f);
                for (int i = 0; i < PORTALS.length; i++) {
                    fireLanceFrom(caster, i, aim, 1.65f, 11.5f);
                }
            }
            return age < DURATION;
        }
    }

    private static class ImperialIceLanceProj implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private final float baseDmg;
        private final Map<UUID, Integer> hitStacks;
        private int age = 0;

        ImperialIceLanceProj(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel, float baseDmg, Map<UUID, Integer> hitStacks) {
            this.level = level; this.casterId = casterId; this.pos = start;
            this.vel = vel; this.baseDmg = baseDmg; this.hitStacks = hitStacks;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(vel);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.25),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                Vec3 vp = victim.position().add(0, victim.getBbHeight() * 0.5, 0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(vp, vp).inflate(2.6),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), (e == victim ? baseDmg : baseDmg * 0.6f) * mult);
                    int stacks = hitStacks.merge(e.getUUID(), 1, Integer::sum);
                    if (stacks >= 2 && e.isAlive()) {
                        hitStacks.put(e.getUUID(), 0);
                        FreezeManager.freezeEntity(level, e, 50);
                    }
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_frost_garden", e, wasAlive && !e.isAlive(), 1);
                }
                PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 140.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, vp.x, vp.y, vp.z, 0, 1, 0, 0.85f));
                return false;
            }
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                Vec3 loc = bHit.getLocation();
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 130.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, loc.x, loc.y, loc.z, 0, 1, 0, 0.70f));
                return false;
            }
            pos = next;
            return age < 15;
        }
    }

    // 8. УЛЬТА «КОРОНА СЕВЕРНОГО СИЯНИЯ» (v0.39.0: 14с = 280т, 28 БЛОКОВ, массовая заморозка всего вокруг + лучи авроры!)
    private static class AuroraBorealisUltTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 center;
        private final Set<UUID> waveFrozen = new HashSet<>();
        private int age = 0;
        private static final int DURATION = 280; // 14 секунд
        private static final double RADIUS = 28.0;

        AuroraBorealisUltTask(ServerLevel level, UUID casterId, Vec3 center) {
            this.level = level; this.casterId = casterId; this.center = center;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;

            // Благодать Авроры для мага и ближайших союзников (Скорость II, Регенерация II, Сопротивление II, +4 MP/сек!)
            if (age % 20 == 1) {
                for (ServerPlayer sp : level.getEntitiesOfClass(ServerPlayer.class, new AABB(center, center).inflate(RADIUS, 16.0, RADIUS))) {
                    if (!sp.isAlive()) continue;
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 38, 1, false, false));
                    sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 38, 1, false, false));
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 38, 1, false, false));
                    PlayerMagicManager.restoreMana(sp, 4.0f);
                    FreezeManager.grantFallProtection(sp, 45);
                }
            }

            // 1. Расходящаяся волна абсолютного холода (тики 1..30): замораживает ВСЁ вокруг в радиусе 28 блоков!
            if (age <= 30) {
                double waveR = (age / 30.0) * RADIUS;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(waveR + 1.0, 18.0, waveR + 1.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !(ent instanceof ServerPlayer))) {
                    if (e.position().distanceTo(center) <= waveR && waveFrozen.add(e.getUUID())) {
                        e.hurt(level.damageSources().freeze(), 9.0f * mult);
                        if (e.isAlive()) {
                            FreezeManager.freezeEntity(level, e, 140);
                            PacketDistributor.sendToPlayersNear(level, null, e.getX(), e.getY(), e.getZ(), 220.0,
                                    new VfxPayload(VfxPayload.TYPE_FROST_FOOT_LOCK, e.getX(), e.getY(), e.getZ(),
                                            0, 140, 0, Math.max(0.95f, e.getBbWidth())));
                        }
                    }
                }
            }

            // Поддерживаем заморозку всех врагов внутри 28 бл. каждые 40 тиков (2с)!
            if (age > 30 && age < DURATION - 20 && age % 40 == 30) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 18.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !(ent instanceof ServerPlayer)
                                && ent.position().distanceTo(center) <= RADIUS)) {
                    FreezeManager.freezeEntity(level, e, 60);
                }
            }

            // 2. Каждые 26 тиков (1.3с): 3 луча северного сияния спускаются с небес на замороженных врагов в 28 бл.!
            if (age >= 26 && age < DURATION - 24 && age % 26 == 0) {
                List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 18.0, RADIUS),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && !(e instanceof ServerPlayer)
                                && e.position().distanceTo(center) <= RADIUS);

                int beams = enemies.isEmpty() ? 2 : Math.min(3, enemies.size());
                for (int b = 0; b < beams; b++) {
                    Vec3 hitP;
                    if (!enemies.isEmpty()) {
                        hitP = enemies.get((age + b) % enemies.size()).position();
                    } else {
                        double a = level.random.nextDouble() * Math.PI * 2.0;
                        double r = 4.0 + level.random.nextDouble() * (RADIUS - 6.0);
                        hitP = snapToSurface(level, center.add(Math.cos(a) * r, 0, Math.sin(a) * r));
                    }
                    level.playSound(null, hitP.x, hitP.y + 4.0, hitP.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.35f + b * 0.15f);
                    PacketDistributor.sendToPlayersNear(level, null, hitP.x, hitP.y + 8.0, hitP.z, 250.0,
                            new VfxPayload(VfxPayload.TYPE_AURORA_SKY_BEAM, hitP.x, hitP.y, hitP.z, b, 24, 0, 2.4f));

                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hitP, hitP).inflate(3.6, 12.0, 3.6),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !(ent instanceof ServerPlayer)
                                    && Math.hypot(ent.getX() - hitP.x, ent.getZ() - hitP.z) <= 3.7)) {
                        boolean wasAlive = e.isAlive();
                        e.hurt(level.damageSources().freeze(), 11.5f * mult);
                        if (e.isAlive()) FreezeManager.freezeEntity(level, e, 50);
                        if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_age_of_winter", e, wasAlive && !e.isAlive(), 2);
                    }
                }
            }

            // 3. ФИНАЛ (тик 262): Раскол Полярного Неба — 38/54 урона всем в 28 бл. + хил + щит Поглощения III!
            if (age == DURATION - 18) {
                level.playSound(null, center.x, center.y + 6.0, center.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.5f, 0.42f);
                level.playSound(null, center.x, center.y + 6.0, center.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.2f, 0.52f);
                level.playSound(null, center.x, center.y + 6.0, center.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.2f, 1.40f);
                PacketDistributor.sendToPlayersNear(level, null, center.x, center.y + 3.0, center.z, 280.0,
                        new VfxPayload(VfxPayload.TYPE_ICE_TREE_SHATTER, center.x, center.y + 2.0, center.z, 1, 1, 0, 8.2f));

                if (caster != null && caster.isAlive()) {
                    caster.heal(14.0f);
                    caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 280, 2, false, true));
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(RADIUS, 20.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !(ent instanceof ServerPlayer)
                                && ent.position().distanceTo(center) <= RADIUS + 0.5)) {
                    boolean frozen = FreezeManager.isFrozen(e);
                    if (frozen) FreezeManager.unfreezeEntity(e, false);
                    boolean wasAlive = e.isAlive();
                    e.hurt(level.damageSources().freeze(), (frozen ? 54.0f : 38.0f) * mult);
                    Vec3 out = e.position().subtract(center);
                    Vec3 h = new Vec3(out.x, 0, out.z);
                    h = h.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : h.normalize();
                    e.setDeltaMovement(h.x * 1.15, 0.82, h.z * 1.15);
                    e.hurtMarked = true;
                    if (caster != null) WizardProgressionManager.grantCombatXp(caster, "awakened_age_of_winter", e, wasAlive && !e.isAlive(), 14);
                }
            }
            return age < DURATION;
        }
    }

    // =========================================================================
    // AWAKENED FIRE SCHOOL TASKS (v0.45.0 — PRIMORDIAL FLAME!)
    // =========================================================================

    // 1. РОСЧЕРК ФЕНИКСА (v0.46.0: 3 широких объёмных 3D огненных полумесяца — горизонтальный + X-удар!)
    private static class PhoenixTripleSlashTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 initFlat;
        private int age = 0;

        PhoenixTripleSlashTask(ServerLevel level, UUID casterId, Vec3 initFlat) {
            this.level = level; this.casterId = casterId; this.initFlat = initFlat.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) return false;

            if (age == 1 || age == 5 || age == 10) {
                int idx = (age == 1) ? 0 : ((age == 5) ? 1 : 2);
                Vec3 dir = caster.getLookAngle().normalize();
                Vec3 start = caster.getEyePosition().add(dir.scale(1.2)).add(0.0, -0.25, 0.0);
                float roll = (idx == 0) ? 0.0f : ((idx == 1) ? 0.68f : -0.68f);
                boolean third = (idx == 2);

                level.playSound(null, start.x, start.y, start.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
                        third ? 1.65f : 1.25f, third ? 0.65f : (0.95f + idx * 0.12f));
                scheduleTask(new FlameSlashProjTask(level, casterId, start, dir, third));
                PacketDistributor.sendToPlayersNear(level, null, start.x, start.y, start.z, 190.0,
                        new VfxPayload(VfxPayload.TYPE_PHOENIX_WINGS_SLASH, start.x, start.y, start.z,
                                dir.x, dir.y, dir.z, roll));
            }
            return age < 12;
        }
    }

    private static class FlameSlashProjTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 dir;
        private final boolean isFinisher;
        private final boolean canClone;
        private final Set<UUID> hit = new HashSet<>();
        private int age = 0;

        FlameSlashProjTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 dir, boolean isFinisher) {
            this(level, casterId, start, dir, isFinisher, true);
        }

        FlameSlashProjTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 dir, boolean isFinisher, boolean canClone) {
            this.level = level; this.casterId = casterId; this.pos = start;
            this.dir = dir.normalize(); this.isFinisher = isFinisher; this.canClone = canClone;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 next = pos.add(dir.scale(1.95));
            if (canClone && age >= 2 && !ACTIVE_INFERNO_PORTALS.isEmpty()) {
                tryCloneFlameSlashThroughPortals(level, casterId, pos, next, dir);
            }
            double rad = isFinisher ? 3.2 : 2.7;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(rad, 2.2, rad),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    float base = (isFinisher ? 13.5f : 8.0f) * (canClone ? 1.0f : 1.35f);
                    dealFireMagicDamage(level, casterId, e, e.isOnFire() ? base * 1.35f : base, 5.0f, "awakened_phoenix_wings", isFinisher ? 2 : 1);
                    if (isFinisher) {
                        Vec3 vp = e.position().add(0.0, 0.4, 0.0);
                        level.playSound(null, vp.x, vp.y + 1.0, vp.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.95f, 1.05f);
                        PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 160.0,
                                new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, vp.x, vp.y, vp.z, 0, 1, 0, 2.0f));
                    }
                }
            }
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                if (isFinisher) {
                    Vec3 loc = bHit.getLocation();
                    PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y, loc.z, 160.0,
                            new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, loc.x, loc.y, loc.z, 0, 1, 0, 1.85f));
                }
                return false;
            }
            pos = next;
            return age < 14;
        }
    }

    // Универсальный самонаводящийся снаряд (перо для Возрождения Феникса или лисий огонёк Кицунэ!)
    private static class HomingFlameProjTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos, vel;
        private final float baseDmg, burnMult;
        private final boolean isFoxfire;
        private final String spellId;
        private final Map<UUID, Integer> wispStacks;
        private int age = 0;

        HomingFlameProjTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel,
                            float baseDmg, float burnMult, boolean isFoxfire, String spellId) {
            this(level, casterId, start, vel, baseDmg, burnMult, isFoxfire, spellId, null);
        }

        HomingFlameProjTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel,
                            float baseDmg, float burnMult, boolean isFoxfire, String spellId, Map<UUID, Integer> wispStacks) {
            this.level = level; this.casterId = casterId; this.pos = start; this.vel = vel;
            this.baseDmg = baseDmg; this.burnMult = burnMult; this.isFoxfire = isFoxfire;
            this.spellId = spellId; this.wispStacks = wispStacks;
        }

        @Override
        public boolean tick() {
            age++;
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(16.0),
                            e -> e.isAlive() && !e.getUUID().equals(casterId))
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(pos) * (e.isOnFire() ? 0.5 : 1.0))).orElse(null);
            if (prey != null) {
                Vec3 des = prey.position().add(0.0, prey.getBbHeight() * 0.55, 0.0).subtract(pos).normalize().scale(vel.length());
                vel = vel.lerp(des, isFoxfire ? 0.28 : 0.26);
            }
            Vec3 next = pos.add(vel);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.35),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                Vec3 vp = victim.position().add(0.0, victim.getBbHeight() * 0.55, 0.0);
                if (isFoxfire) {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(vp, vp).inflate(2.8),
                            ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                        float dmg = e == victim ? baseDmg : baseDmg * 0.65f;
                        if (wispStacks != null && e == victim) {
                            int st = wispStacks.merge(e.getUUID(), 1, Integer::sum);
                            if (st >= 3) {
                                wispStacks.put(e.getUUID(), 0);
                                dmg += 9.0f;
                                level.playSound(null, vp.x, vp.y, vp.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.35f);
                            }
                        }
                        dealFireMagicDamage(level, casterId, e, e.isOnFire() ? dmg * burnMult : dmg, 4.5f, spellId, 1);
                    }
                } else {
                    float dmg = victim.isOnFire() ? (baseDmg * burnMult) : baseDmg;
                    dealFireMagicDamage(level, casterId, victim, dmg, 4.0f, spellId, 1);
                }
                PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 150.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, vp.x, vp.y, vp.z, 0, 1, 0, isFoxfire ? 1.25f : 0.72f));
                return false;
            }
            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) return false;
            pos = next;
            return age < (isFoxfire ? 28 : 24);
        }
    }

    // 2. ОГНИ КИЦУНЭ (v0.46.0: 9 пышных 3D-хвостов + 9 поочерёдных самонаводящихся лисьих огоньков!)
    private static class KitsuneWispsTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Map<UUID, Integer> stacks = new HashMap<>();
        private int age = 0;
        private int launched = 0;

        KitsuneWispsTask(ServerLevel level, UUID casterId) {
            this.level = level; this.casterId = casterId;
        }

        @Override
        public boolean tick() {
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) return false;

            // Каждые 6 тиков (тики 12, 18, 24, ..., 60) вылетает 1 из 9 лисьих огоньков!
            if (launched < 9 && age >= 12 && (age - 12) % 6 == 0) {
                int idx = launched++;
                Vec3 flat = flatDirection(caster.getLookAngle());
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                double ang = (idx - 4.0) * 0.34;
                Vec3 spawnP = caster.position().add(0.0, 2.2 + Math.abs(idx - 4) * 0.14, 0.0)
                        .add(right.scale(Math.sin(ang) * 2.2)).subtract(flat.scale(Math.cos(ang) * 0.8));
                Vec3 aim = raycastGround(level, caster, 24.0).add(0.0, 0.7, 0.0);
                Vec3 vel = aim.subtract(spawnP);
                vel = vel.lengthSqr() < 1e-4 ? caster.getLookAngle().normalize() : vel.normalize();
                vel = vel.scale(1.45);

                level.playSound(null, spawnP.x, spawnP.y, spawnP.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.80f, 1.18f + (idx % 3) * 0.10f);
                scheduleTask(new HomingFlameProjTask(level, casterId, spawnP, vel, 6.5f, 1.25f, true, "awakened_fox_tails", stacks));
                PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 180.0,
                        new VfxPayload(VfxPayload.TYPE_FOXFIRE_ORB, spawnP.x, spawnP.y, spawnP.z, vel.x, vel.y, vel.z, 1.25f));
            }
            return age < 90;
        }
    }

    /**
     * Повторный ПКМ для «Сердца Вулкана» (0 MP, без КД): метает парящую магмовую глыбу точно по прицелу!
     */
    public static boolean tryLaunchMoltenBoulder(ServerLevel level, ServerPlayer player) {
        MoltenBoulderTask task = ACTIVE_MOLTEN_BOULDERS.get(player.getUUID());
        if (task == null || task.level != level || !task.isHovering()) return false;
        task.launchAlong(player.getLookAngle().normalize());
        return true;
    }

    // 3. СЕРДЦЕ ВУЛКАНА (v0.48.0: вырвать глыбу -> парит у плеча -> бросок по взгляду -> 4 рикошетящих куска магмы!)
    private static class MoltenBoulderTask implements ActiveSpellInstance {
        final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private Vec3 pos, vel;
        private boolean hovering = true;
        private boolean canClone;
        private boolean cancelled = false;
        private float dmgScale;
        private int age = 0;
        private int flightAge = 0;
        private static final int MAX_HOVER_TICKS = 160; // 8 секунд держать у плеча

        MoltenBoulderTask(ServerLevel level, UUID casterId, int vfxId, Vec3 startPos) {
            this.level = level; this.casterId = casterId; this.vfxId = vfxId;
            this.pos = startPos; this.vel = Vec3.ZERO; this.canClone = true; this.dmgScale = 1.0f;
        }

        // Конструктор для усиленного клона из «Врат Пекла» (сразу летит!)
        MoltenBoulderTask(ServerLevel level, UUID casterId, int vfxId, Vec3 startPos, Vec3 launchVel, float dmgScale) {
            this.level = level; this.casterId = casterId; this.vfxId = vfxId;
            this.pos = startPos; this.vel = launchVel; this.hovering = false;
            this.canClone = false; this.dmgScale = dmgScale;
        }

        boolean isHovering() {
            return hovering && !cancelled && age >= 4;
        }

        void cancel() {
            cancelled = true;
        }

        void launchAlong(Vec3 dir) {
            if (!hovering || cancelled) return;
            hovering = false;
            ACTIVE_MOLTEN_BOULDERS.remove(casterId, this);
            Vec3 d = dir.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : dir.normalize();
            this.vel = d.scale(2.15).add(0.0, 0.14, 0.0);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.75f, 0.62f);
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.55f, 0.55f);
            PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 220.0,
                    new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER_STATE, pos.x, pos.y, pos.z,
                            vel.x, vel.y, vel.z, (float) vfxId));
        }

        @Override
        public boolean tick() {
            if (cancelled) {
                ACTIVE_MOLTEN_BOULDERS.remove(casterId, this);
                return false;
            }
            age++;
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);

            if (hovering) {
                if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) {
                    ACTIVE_MOLTEN_BOULDERS.remove(casterId, this);
                    return false;
                }
                Vec3 flat = flatDirection(caster.getLookAngle());
                Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                Vec3 desired = caster.getEyePosition().add(right.scale(1.85)).add(0.0, 0.55 + Math.sin(age * 0.22) * 0.22, 0.0).subtract(flat.scale(0.35));
                pos = pos.lerp(desired, 0.34);

                if (age % 2 == 0) {
                    PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, 210.0,
                            new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER_STATE, pos.x, pos.y, pos.z,
                                    0.0, -99.0, 0.0, (float) vfxId));
                }
                if (age >= MAX_HOVER_TICKS) {
                    launchAlong(caster.getLookAngle().normalize());
                }
                return true;
            }

            // Фаза полёта глыбы
            flightAge++;
            vel = vel.add(0.0, -0.028, 0.0);
            Vec3 next = pos.add(vel);

            // Синергия с «Вратами Пекла»: пролёт сквозь арку клонирует усиленную глыбу (x1.4 скорость, x1.35 урон)!
            if (canClone && flightAge >= 2 && !ACTIVE_INFERNO_PORTALS.isEmpty()) {
                if (tryCloneBoulderThroughPortals(level, casterId, pos, next, vel)) {
                    canClone = false;
                }
            }

            if (flightAge % 2 == 0) {
                PacketDistributor.sendToPlayersNear(level, null, next.x, next.y, next.z, 220.0,
                        new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER_STATE, next.x, next.y, next.z,
                                vel.x, vel.y, vel.z, (float) vfxId));
            }

            // Прямое попадание по врагу (кинетический удар БЕЗ плоского круга AoE!)
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.45),
                    e -> e.isAlive() && !e.getUUID().equals(casterId));
            if (!hits.isEmpty()) {
                LivingEntity victim = hits.get(0);
                float dmg = (victim.isOnFire() ? 25.0f : 18.0f) * dmgScale;
                dealFireMagicDamage(level, casterId, victim, dmg, 6.0f, "awakened_earth_eruption", 3);
                if (victim.isAlive() && !(victim instanceof IceHourglassEntity)) {
                    Vec3 kb = vel.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : vel.normalize();
                    victim.setDeltaMovement(kb.x * 1.15, 0.52, kb.z * 1.15);
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 42, 3, false, false));
                    victim.hurtMarked = true;
                }
                shatterIntoBouncingRocks(victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0), victim.getUUID());
                return false;
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                shatterIntoBouncingRocks(bHit.getLocation().add(0.0, 0.45, 0.0), null);
                return false;
            }
            pos = next;
            if (flightAge >= 26) {
                shatterIntoBouncingRocks(pos, null);
                return false;
            }
            return true;
        }

        private void shatterIntoBouncingRocks(Vec3 impact, UUID ignoreFirst) {
            level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.PLAYERS, 1.95f, 0.55f);
            level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.25f, 0.85f);
            PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 210.0,
                    new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, impact.x, impact.y, impact.z, 0, 1, 0, 1.85f));
            // Снимаем полётную визуализацию основной глыбы
            PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 220.0,
                    new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER_STATE, impact.x, impact.y, impact.z,
                            0.0, 99.0, 0.0, (float) vfxId));

            Vec3 fwd = vel.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flatDirection(vel);
            Vec3 right = fwd.cross(new Vec3(0, 1, 0)).normalize();
            double[] spreadAng = {-0.85, -0.32, 0.32, 0.85};
            for (int i = 0; i < 4; i++) {
                double a = spreadAng[i];
                Vec3 hDir = fwd.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize();
                double spd = 0.58 + (i % 2) * 0.22;
                Vec3 rVel = new Vec3(hDir.x * spd, 0.42 + (i % 2) * 0.14, hDir.z * spd);
                scheduleTask(new BouncingMagmaRockTask(level, casterId, impact, rVel, dmgScale, ignoreFirst));
                PacketDistributor.sendToPlayersNear(level, null, impact.x, impact.y, impact.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_BOUNCING_MAGMA_ROCK, impact.x, impact.y, impact.z,
                                rVel.x, rVel.y, rVel.z, level.random.nextFloat() * 6.28318f));
            }
        }
    }

    // Физический рикошетящий кусок раскалённой магмы (2 реальных отскока от пола!)
    private static class BouncingMagmaRockTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos, vel;
        private final float dmgScale;
        private final Set<UUID> hit = new HashSet<>();
        private int bounces = 0;
        private int age = 0;

        BouncingMagmaRockTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel, float dmgScale, UUID ignoreFirst) {
            this.level = level; this.casterId = casterId; this.pos = start; this.vel = vel; this.dmgScale = dmgScale;
            if (ignoreFirst != null) hit.add(ignoreFirst);
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 5) hit.clear(); // после разлёта отскок может задеть и первую цель!
            vel = vel.add(0.0, -0.055, 0.0);
            Vec3 next = pos.add(vel);

            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.05),
                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                if (hit.add(e.getUUID())) {
                    dealFireMagicDamage(level, casterId, e, 9.5f * dmgScale, 4.5f, "awakened_earth_eruption", 1);
                    if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                        e.setDeltaMovement(vel.x * 0.65, 0.35, vel.z * 0.65);
                        e.hurtMarked = true;
                    }
                    level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.95f, 0.85f);
                }
            }

            BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (bHit.getType() != HitResult.Type.MISS) {
                bounces++;
                Vec3 loc = bHit.getLocation();
                level.playSound(null, loc.x, loc.y, loc.z, SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.85f, 0.72f + bounces * 0.16f);
                PacketDistributor.sendToPlayersNear(level, null, loc.x, loc.y + 0.15, loc.z, 160.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, loc.x, loc.y + 0.15, loc.z, 0, 1, 0, 0.82f));
                if (bounces >= 3) return false;
                vel = new Vec3(vel.x * 0.74, Math.max(0.24, Math.abs(vel.y) * 0.62), vel.z * 0.74);
                pos = loc.add(0.0, 0.25, 0.0);
            } else {
                pos = next;
            }
            return age < 38;
        }
    }

    /**
     * Повторный ПКМ для «Обмена Кицунэ» (0 MP, без КД):
     * - Прицел на враге В -> ОБМЕН А↔В (14/20 урона обоим + уязвимость +45%)!
     * - Прицел в пустое место -> ОБМЕН ВАС↔А (Скорость II, Сопротивление II, уязвимость А)!
     */
    public static boolean tryTriggerKitsuneSwap(ServerLevel level, ServerPlayer player) {
        KitsuneTagTask task = ACTIVE_KITSUNE_TAGS.get(player.getUUID());
        if (task == null || task.level != level || !task.isTagged()) return false;
        return task.executeSwap(player);
    }

    /**
     * Метка уязвимости «Обмена Кицунэ»: следующий удар владельца по цели наносит +45% урона!
     */
    @SubscribeEvent
    public static void onKitsuneVulnIncoming(LivingIncomingDamageEvent event) {
        if (KITSUNE_VULN_MARKS.isEmpty()) return;
        LivingEntity victim = event.getEntity();
        VulnMark mark = KITSUNE_VULN_MARKS.get(victim.getUUID());
        if (mark == null) return;
        if (victim.level().getGameTime() > mark.expireGameTime) {
            KITSUNE_VULN_MARKS.remove(victim.getUUID());
            return;
        }
        if (event.getSource().getEntity() != null && mark.casterId.equals(event.getSource().getEntity().getUUID())) {
            KITSUNE_VULN_MARKS.remove(victim.getUUID());
            event.setAmount(event.getAmount() * 1.45f);
            if (victim.level() instanceof ServerLevel sl) {
                Vec3 vp = victim.position().add(0.0, victim.getBbHeight() * 0.6, 0.0);
                sl.playSound(null, vp.x, vp.y, vp.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.15f, 1.25f);
                PacketDistributor.sendToPlayersNear(sl, null, vp.x, vp.y, vp.z, 170.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, vp.x, vp.y, vp.z, 0, 1, 0, 1.15f));
            }
        }
    }

    // 4. ОБМЕН КИЦУНЭ (v0.48.0: точечная талисман-стрела -> метка А + нить -> ОБМЕН А↔В или ВАС↔А, 0 AoE!)
    private static class KitsuneTagTask implements ActiveSpellInstance {
        final ServerLevel level;
        private final UUID casterId;
        private Vec3 pos;
        private final Vec3 vel;
        private LivingEntity targetA = null;
        private boolean tagged = false;
        private boolean cancelled = false;
        private int age = 0;
        private int tagTicksLeft = 160; // 8 секунд

        KitsuneTagTask(ServerLevel level, UUID casterId, Vec3 start, Vec3 vel) {
            this.level = level; this.casterId = casterId; this.pos = start; this.vel = vel;
        }

        boolean isTagged() {
            return tagged && !cancelled && targetA != null && targetA.isAlive() && !targetA.isRemoved();
        }

        void cancel() {
            cancelled = true;
        }

        boolean executeSwap(ServerPlayer caster) {
            if (!isTagged()) return false;
            cancelled = true;
            ACTIVE_KITSUNE_TAGS.remove(casterId, this);

            // Ищем вторую цель В строго вдоль взгляда игрока (мягкий захват конуса до 34 бл.)
            Vec3 eye = caster.getEyePosition();
            Vec3 look = caster.getLookAngle().normalize();
            LivingEntity targetB = level.getEntitiesOfClass(LivingEntity.class,
                            new AABB(eye, eye.add(look.scale(34.0))).inflate(4.5),
                            e -> e.isAlive() && e != targetA && !e.getUUID().equals(casterId)
                                    && !(e instanceof IceHourglassEntity))
                    .stream()
                    .filter(e -> e.position().add(0.0, e.getBbHeight() * 0.5, 0.0).subtract(eye).normalize().dot(look) >= 0.92)
                    .min(Comparator.comparingDouble(e -> {
                        Vec3 toE = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0).subtract(eye).normalize();
                        return 1.0 - toE.dot(look);
                    }))
                    .orElse(null);

            long expireAt = level.getGameTime() + 80L; // 4с уязвимость +45%!
            if (targetB != null) {
                // ОБМЕН А ↔ В!
                Vec3 posA = targetA.position();
                Vec3 posB = targetB.position();
                targetA.teleportTo(posB.x, posB.y + 0.15, posB.z);
                targetB.teleportTo(posA.x, posA.y + 0.15, posA.z);
                targetA.setDeltaMovement(0.0, 0.36, 0.0);
                targetB.setDeltaMovement(0.0, 0.36, 0.0);
                targetA.hurtMarked = true;
                targetB.hurtMarked = true;
                targetA.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 3, false, false));
                targetB.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 3, false, false));

                KITSUNE_VULN_MARKS.put(targetA.getUUID(), new VulnMark(casterId, expireAt));
                KITSUNE_VULN_MARKS.put(targetB.getUUID(), new VulnMark(casterId, expireAt));

                dealFireMagicDamage(level, casterId, targetA, targetA.isOnFire() ? 20.0f : 14.0f, 5.0f, "awakened_fox_dash", 2);
                dealFireMagicDamage(level, casterId, targetB, targetB.isOnFire() ? 20.0f : 14.0f, 5.0f, "awakened_fox_dash", 2);

                level.playSound(null, posA.x, posA.y + 1.2, posA.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.35f, 1.35f);
                level.playSound(null, posB.x, posB.y + 1.2, posB.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.35f, 1.15f);
                PacketDistributor.sendToPlayersNear(level, null, posA.x, posA.y + 1.0, posA.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_KITSUNE_LINK_FLASH, posA.x, posA.y + 1.0, posA.z,
                                posB.x, posB.y + 1.0, posB.z, 2.0f));
                PacketDistributor.sendToPlayersNear(level, null, posB.x, posB.y + 1.0, posB.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, posB.x, posB.y + 1.0, posB.z, 0, 1, 0, 1.45f));
                caster.displayClientMessage(Component.literal("🔥 ОБМЕН А ↔ В! Обе цели отмечены уязвимостью (+45% урона)!")
                        .withStyle(ChatFormatting.GOLD), true);
            } else {
                // ОБМЕН ВАС ↔ А!
                Vec3 pSelf = caster.position();
                Vec3 pTarget = targetA.position();
                float sYaw = caster.getYRot();
                float sPitch = caster.getXRot();

                FreezeManager.grantFallProtection(caster, 90);
                caster.teleportTo(pTarget.x, pTarget.y + 0.1, pTarget.z);
                caster.setYRot(sYaw);
                caster.setXRot(sPitch);
                caster.fallDistance = 0.0f;
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 1, false, false));
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50, 1, false, false));

                targetA.teleportTo(pSelf.x, pSelf.y + 0.12, pSelf.z);
                targetA.setDeltaMovement(0.0, 0.34, 0.0);
                targetA.hurtMarked = true;
                targetA.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2, false, false));
                targetA.igniteForSeconds(5.0f);
                KITSUNE_VULN_MARKS.put(targetA.getUUID(), new VulnMark(casterId, expireAt));

                level.playSound(null, pSelf.x, pSelf.y + 1.2, pSelf.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25f, 1.45f);
                level.playSound(null, pTarget.x, pTarget.y + 1.2, pTarget.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.25f, 1.25f);
                PacketDistributor.sendToPlayersNear(level, null, pSelf.x, pSelf.y + 1.0, pSelf.z, 210.0,
                        new VfxPayload(VfxPayload.TYPE_KITSUNE_LINK_FLASH, pSelf.x, pSelf.y + 1.0, pSelf.z,
                                pTarget.x, pTarget.y + 1.0, pTarget.z, 1.85f));
                caster.displayClientMessage(Component.literal("🔥 ОБМЕН ВАС ↔ ЦЕЛЬ! +Скорость/Броня, на цели уязвимость +45%!")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            return true;
        }

        @Override
        public boolean tick() {
            if (cancelled) {
                ACTIVE_KITSUNE_TAGS.remove(casterId, this);
                return false;
            }
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (!tagged) {
                age++;
                Vec3 next = pos.add(vel);
                // Мягкий хитбокс попадания талисман-стрелы (радиус 1.45 бл.)
                List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(1.45),
                        e -> e.isAlive() && !e.getUUID().equals(casterId) && !(e instanceof IceHourglassEntity));
                if (!hits.isEmpty()) {
                    targetA = hits.get(0);
                    tagged = true;
                    dealFireMagicDamage(level, casterId, targetA, 6.0f, 6.0f, "awakened_fox_dash", 1);
                    if (!targetA.isAlive()) {
                        ACTIVE_KITSUNE_TAGS.remove(casterId, this);
                        return false;
                    }
                    targetA.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false));
                    level.playSound(null, targetA.getX(), targetA.getY() + 1.4, targetA.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.45f, 1.65f);
                    PacketDistributor.sendToPlayersNear(level, null, targetA.getX(), targetA.getY() + targetA.getBbHeight() + 0.7, targetA.getZ(), 200.0,
                            new VfxPayload(VfxPayload.TYPE_KITSUNE_MARK, targetA.getX(), targetA.getY() + targetA.getBbHeight() + 0.7, targetA.getZ(),
                                    0, tagTicksLeft, 0, targetA.getId()));
                    if (caster != null) {
                        caster.displayClientMessage(
                                Component.literal("🔥 ЦЕЛЬ А ПОМЕЧЕНА (8с)! [ПКМ] на цель В — А↔В • [ПКМ] в пустоту — ВАС↔А!")
                                        .withStyle(ChatFormatting.GOLD), true);
                    }
                    return true;
                }
                BlockHitResult bHit = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
                if (bHit.getType() != HitResult.Type.MISS || age >= 14) {
                    ACTIVE_KITSUNE_TAGS.remove(casterId, this);
                    return false;
                }
                pos = next;
                return true;
            }

            // Метка висит на targetA — пульсируем тонкую огненную нить к руке владельца!
            tagTicksLeft--;
            if (targetA == null || !targetA.isAlive() || targetA.isRemoved() || caster == null || !caster.isAlive() || caster.serverLevel() != level || tagTicksLeft <= 0) {
                ACTIVE_KITSUNE_TAGS.remove(casterId, this);
                return false;
            }
            if (tagTicksLeft % 8 == 0) {
                Vec3 from = caster.getEyePosition().add(0.0, -0.35, 0.0);
                Vec3 to = targetA.position().add(0.0, targetA.getBbHeight() * 0.55, 0.0);
                PacketDistributor.sendToPlayersNear(level, null, to.x, to.y, to.z, 200.0,
                        new VfxPayload(VfxPayload.TYPE_KITSUNE_LINK_FLASH, from.x, from.y, from.z,
                                to.x, to.y, to.z, 0.72f));
            }
            return true;
        }
    }

    /**
     * Повторный ПКМ во время «Полёта Феникса» (0 MP, без КД): пронзающий рывок-стрела сквозь врагов!
     */
    public static boolean tryTriggerPhoenixSwoop(ServerLevel level, ServerPlayer player) {
        PhoenixFlightTask task = ACTIVE_PHOENIX_FLIGHTS.get(player.getUUID());
        if (task == null || task.level != level || !task.canSwoop()) return false;
        task.startSwoop(player.getLookAngle().normalize());
        return true;
    }

    // 5. ПОЛЁТ ФЕНИКСА (v0.48.0: 3.5с управляемого полёта по взгляду + 2-й [ПКМ] пронзающий рывок-стрела, 0 кругов AoE!)
    private static class PhoenixFlightTask implements ActiveSpellInstance {
        final ServerLevel level;
        private final UUID casterId;
        private final int vfxId;
        private final Set<UUID> brushedHit = new HashSet<>();
        private final Set<UUID> swoopHit = new HashSet<>();
        private Vec3 swoopDir = Vec3.ZERO;
        private boolean swooping = false;
        private boolean cancelled = false;
        private int age = 0;
        private int swoopAge = 0;
        private static final int FLIGHT_DURATION = 70; // 3.5 секунды управляемого полёта
        private static final int SWOOP_DURATION = 10;

        PhoenixFlightTask(ServerLevel level, UUID casterId, int vfxId) {
            this.level = level; this.casterId = casterId; this.vfxId = vfxId;
        }

        boolean canSwoop() {
            return !swooping && !cancelled && age >= 5;
        }

        void cancel() {
            cancelled = true;
        }

        void startSwoop(Vec3 look) {
            if (!canSwoop()) return;
            swooping = true;
            swoopAge = 0;
            swoopDir = look.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.normalize();
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(casterId);
            if (p != null) {
                level.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.95f, 1.25f);
                level.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.85f, 0.78f);
                PacketDistributor.sendToPlayersNear(level, null, p.getX(), p.getY() + 1.0, p.getZ(), 210.0,
                        new VfxPayload(VfxPayload.TYPE_PHOENIX_SWOOP, p.getX(), p.getY() + 1.0, p.getZ(),
                                swoopDir.x, swoopDir.y, swoopDir.z, (float) vfxId));
                p.displayClientMessage(Component.literal("🔥 РЫВОК-СТРЕЛА ФЕНИКСА!").withStyle(ChatFormatting.GOLD), true);
            }
        }

        @Override
        public boolean tick() {
            if (cancelled) {
                ACTIVE_PHOENIX_FLIGHTS.remove(casterId, this);
                return false;
            }
            ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
            if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.serverLevel() != level) {
                ACTIVE_PHOENIX_FLIGHTS.remove(casterId, this);
                return false;
            }
            caster.fallDistance = 0.0f;

            if (!swooping) {
                age++;
                // Плавное рулевое управление полётом точно по взгляду игрока!
                Vec3 look = caster.getLookAngle().normalize();
                double speed = 0.86;
                Vec3 desired = look.scale(speed);
                if (look.y > -0.15) {
                    desired = new Vec3(desired.x, Math.max(0.08, desired.y + 0.09), desired.z);
                }
                Vec3 nextVel = caster.getDeltaMovement().lerp(desired, 0.34);
                caster.setDeltaMovement(nextVel);
                caster.hurtMarked = true;

                // Касание врагов в полёте поджигает и раскидывает их (6 урона)
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(1.8),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (brushedHit.add(e.getUUID())) {
                        dealFireMagicDamage(level, casterId, e, 6.0f, 4.0f, "awakened_phoenix_rebirth", 1);
                    }
                }

                if (age >= FLIGHT_DURATION) {
                    CloudManager.grantFallProtection(caster, 90);
                    FreezeManager.grantFallProtection(caster, 90);
                    ACTIVE_PHOENIX_FLIGHTS.remove(casterId, this);
                    return false;
                }
                return true;
            } else {
                swoopAge++;
                caster.setDeltaMovement(swoopDir.scale(1.92));
                caster.hurtMarked = true;

                // Пронзающий удар на линии рывка-стрелы (18 урона, 25 по горящим)!
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(2.4),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (swoopHit.add(e.getUUID())) {
                        float dmg = e.isOnFire() ? 25.0f : 18.0f;
                        dealFireMagicDamage(level, casterId, e, dmg, 6.0f, "awakened_phoenix_rebirth", 2);
                        if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                            Vec3 side = swoopDir.cross(new Vec3(0, 1, 0));
                            side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
                            double sgn = e.position().subtract(caster.position()).dot(side) >= 0.0 ? 1.0 : -1.0;
                            e.setDeltaMovement(side.x * sgn * 0.95, 0.42, side.z * sgn * 0.95);
                            e.hurtMarked = true;
                        }
                        Vec3 vp = e.position().add(0.0, e.getBbHeight() * 0.55, 0.0);
                        PacketDistributor.sendToPlayersNear(level, null, vp.x, vp.y, vp.z, 170.0,
                                new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, vp.x, vp.y, vp.z, 0, 1, 0, 1.35f));
                    }
                }

                if (swoopAge >= SWOOP_DURATION) {
                    caster.setDeltaMovement(swoopDir.scale(0.55).add(0.0, 0.15, 0.0));
                    caster.hurtMarked = true;
                    CloudManager.grantFallProtection(caster, 90);
                    FreezeManager.grantFallProtection(caster, 90);
                    ACTIVE_PHOENIX_FLIGHTS.remove(casterId, this);
                    return false;
                }
                return true;
            }
        }
    }

    /**
     * Второй ПКМ для «Врат Пекла» ставит парные Врата II бесплатно (0 MP, до 38 бл.)!
     */
    public static boolean tryPlaceSecondInfernoGate(ServerLevel level, ServerPlayer player) {
        TwinInfernoPortalsTask task = ACTIVE_INFERNO_PORTALS.get(player.getUUID());
        if (task == null || task.level != level || task.hasGateB()) return false;
        Vec3 gateB = snapToSurface(level, raycastGround(level, player, 38.0));
        if (gateB.distanceTo(task.gateA) < 3.5) {
            player.displayClientMessage(Component.literal("🔥 Врата II должны быть минимум в 3.5 бл. от Врат I!")
                    .withStyle(ChatFormatting.GRAY), true);
            return true;
        }
        Vec3 facingB = flatDirection(player.position().subtract(gateB));
        if (facingB.lengthSqr() < 1e-4) facingB = flatDirection(player.getLookAngle()).scale(-1.0);
        task.placeGateB(gateB, facingB);
        player.displayClientMessage(
                Component.literal("🔥 ПАРНЫЕ ВРАТА СВЯЗАНЫ (12с)! Пройдите, бросьте врага или выстрелите сквозь арку!")
                        .withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    /**
     * Вызывается из FlameSlashProjTask — клонирует и усиливает (x1.35) огненные полумесяцы, пролетевшие через арку!
     */
    private static boolean tryCloneBoulderThroughPortals(ServerLevel level, UUID casterId, Vec3 pA, Vec3 pB, Vec3 vel) {
        TwinInfernoPortalsTask pair = ACTIVE_INFERNO_PORTALS.get(casterId);
        if (pair == null || pair.level != level || !pair.hasGateB()) return false;
        return pair.tryCloneBoulder(pA, pB, vel);
    }

    private static void tryCloneFlameSlashThroughPortals(ServerLevel level, UUID casterId, Vec3 pA, Vec3 pB, Vec3 dir) {
        TwinInfernoPortalsTask pair = ACTIVE_INFERNO_PORTALS.get(casterId);
        if (pair == null || pair.level != level || !pair.hasGateB()) return;
        pair.tryCloneSlash(pA, pB, dir);
    }

    // 6. ПАРНЫЕ «ВРАТА ПЕКЛА» (v0.47.0: 2 обсидианово-огненные портальные арки — телепорт, вышвыривание врагов и клонирование снарядов!)
    private static class TwinInfernoPortalsTask implements ActiveSpellInstance {
        final ServerLevel level;
        private final UUID casterId;
        private final int pairId;
        final Vec3 gateA, facingA;
        Vec3 gateB = null, facingB = null;
        private int age = 0;
        private int duration = 280; // 14с ожидания Врат II; после связи сбрасывается на age + 240 (12с!)
        private boolean closed = false;
        private final Map<UUID, Integer> entityCooldown = new HashMap<>();
        private final Set<UUID> warpedProjectiles = new HashSet<>();

        TwinInfernoPortalsTask(ServerLevel level, UUID casterId, int pairId, Vec3 gateA, Vec3 facingA) {
            this.level = level; this.casterId = casterId; this.pairId = pairId;
            this.gateA = gateA; this.facingA = facingA.normalize();
        }

        boolean hasGateB() {
            return gateB != null;
        }

        void closeNow() {
            closed = true;
        }

        void placeGateB(Vec3 posB, Vec3 faceB) {
            this.gateB = posB;
            this.facingB = faceB.normalize();
            this.duration = this.age + 240; // ровно 12 секунд работы связки!
            level.playSound(null, posB.x, posB.y + 3.0, posB.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.85f, 0.95f);
            level.playSound(null, posB.x, posB.y + 3.0, posB.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.65f, 0.80f);
            PacketDistributor.sendToPlayersNear(level, null, posB.x, posB.y + 3.0, posB.z, 240.0,
                    new VfxPayload(VfxPayload.TYPE_SOLAR_FLARES, posB.x, posB.y, posB.z,
                            facingB.x, 240, facingB.z, 2.0f));
            // Связующая вспышка-дуга между двумя арками
            PacketDistributor.sendToPlayersNear(level, null, gateA.x, gateA.y + 3.5, gateA.z, 240.0,
                    new VfxPayload(VfxPayload.TYPE_KITSUNE_LINK_FLASH, gateA.x, gateA.y + 3.6, gateA.z,
                            posB.x, posB.y + 3.6, posB.z, 1.85f));
        }

        void tryCloneSlash(Vec3 pA, Vec3 pB, Vec3 dir) {
            if (!hasGateB()) return;
            Vec3 mid = pA.lerp(pB, 0.5);
            Vec3 cA = gateA.add(0.0, 3.2, 0.0);
            Vec3 cB = gateB.add(0.0, 3.2, 0.0);
            boolean fromA = mid.distanceTo(cA) <= 3.6;
            boolean fromB = !fromA && mid.distanceTo(cB) <= 3.6;
            if (!fromA && !fromB) return;

            Vec3 exitCenter = fromA ? cB : cA;
            Vec3 exitFacing = fromA ? facingB : facingA;
            // Наводим усиленный клон на ближайшего врага перед выходной аркой (или ровно вперёд из арки!)
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(exitCenter, exitCenter).inflate(22.0, 8.0, 22.0),
                            e -> e.isAlive() && !e.getUUID().equals(casterId)
                                    && e.position().subtract(exitCenter).normalize().dot(exitFacing) >= -0.2)
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(exitCenter))).orElse(null);
            Vec3 outDir = prey != null
                    ? prey.position().add(0.0, prey.getBbHeight() * 0.55, 0.0).subtract(exitCenter).normalize()
                    : exitFacing;
            Vec3 spawnP = exitCenter.add(outDir.scale(1.6));

            scheduleTask(new FlameSlashProjTask(level, casterId, spawnP, outDir, false, false));
            PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 200.0,
                    new VfxPayload(VfxPayload.TYPE_PHOENIX_WINGS_SLASH, spawnP.x, spawnP.y, spawnP.z,
                            outDir.x, outDir.y, outDir.z, 0.0f));
            sendWarpPulse(fromA ? cA : cB);
            sendWarpPulse(exitCenter);
        }

        boolean tryCloneBoulder(Vec3 pA, Vec3 pB, Vec3 vel) {
            if (!hasGateB()) return false;
            Vec3 mid = pA.lerp(pB, 0.5);
            Vec3 cA = gateA.add(0.0, 3.2, 0.0);
            Vec3 cB = gateB.add(0.0, 3.2, 0.0);
            boolean fromA = mid.distanceTo(cA) <= 3.8;
            boolean fromB = !fromA && mid.distanceTo(cB) <= 3.8;
            if (!fromA && !fromB) return false;

            Vec3 exitCenter = fromA ? cB : cA;
            Vec3 exitFacing = fromA ? facingB : facingA;
            LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(exitCenter, exitCenter).inflate(26.0, 9.0, 26.0),
                            e -> e.isAlive() && !e.getUUID().equals(casterId)
                                    && e.position().subtract(exitCenter).normalize().dot(exitFacing) >= -0.2)
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(exitCenter))).orElse(null);
            Vec3 outDir = prey != null
                    ? prey.position().add(0.0, prey.getBbHeight() * 0.55, 0.0).subtract(exitCenter).normalize()
                    : exitFacing;
            Vec3 spawnP = exitCenter.add(outDir.scale(1.8));
            Vec3 outVel = outDir.scale(Math.max(2.6, vel.length() * 1.38));
            int cid = nextFireVfxId++;

            scheduleTask(new MoltenBoulderTask(level, casterId, cid, spawnP, outVel, 1.35f));
            PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 220.0,
                    new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER, spawnP.x, spawnP.y, spawnP.z,
                            cid, 30, level.random.nextFloat() * 6.28318f, 1.52f));
            PacketDistributor.sendToPlayersNear(level, null, spawnP.x, spawnP.y, spawnP.z, 220.0,
                    new VfxPayload(VfxPayload.TYPE_MOLTEN_BOULDER_STATE, spawnP.x, spawnP.y, spawnP.z,
                            outVel.x, outVel.y, outVel.z, (float) cid));
            sendWarpPulse(fromA ? cA : cB);
            sendWarpPulse(exitCenter);
            return true;
        }

        private void sendWarpPulse(Vec3 center) {
            level.playSound(null, center.x, center.y, center.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95f, 1.35f);
            PacketDistributor.sendToPlayersNear(level, null, center.x, center.y, center.z, 190.0,
                    new VfxPayload(VfxPayload.TYPE_INFERNO_PORTAL_PULSE, center.x, center.y, center.z, 0, 18, 0, 3.2f));
        }

        @Override
        public boolean tick() {
            age++;
            if (closed || age >= duration) {
                ACTIVE_INFERNO_PORTALS.remove(casterId, this);
                return false;
            }
            if (!hasGateB()) return true;

            entityCooldown.entrySet().removeIf(en -> en.getValue() <= age);
            Vec3 cA = gateA.add(0.0, 2.6, 0.0);
            Vec3 cB = gateB.add(0.0, 2.6, 0.0);

            // 1. Телепорт игроков и вышвыривание врагов между Вратами I и Вратами II!
            for (int side = 0; side < 2; side++) {
                Vec3 inBase = (side == 0) ? gateA : gateB;
                Vec3 outBase = (side == 0) ? gateB : gateA;
                Vec3 outDir = (side == 0) ? facingB : facingA;

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(inBase, inBase).inflate(2.2, 5.2, 2.2),
                        ent -> ent.isAlive() && !(ent instanceof IceHourglassEntity))) {
                    if (entityCooldown.containsKey(e.getUUID())) continue;
                    double hDist = Math.hypot(e.getX() - inBase.x, e.getZ() - inBase.z);
                    if (hDist > 2.2) continue;

                    entityCooldown.put(e.getUUID(), age + (e instanceof ServerPlayer ? 22 : 28));
                    Vec3 exitPos = outBase.add(outDir.scale(2.1)).add(0.0, 0.25, 0.0);

                    if (e instanceof ServerPlayer sp) {
                        double spd = Math.max(0.65, Math.hypot(sp.getDeltaMovement().x, sp.getDeltaMovement().z));
                        sp.teleportTo(exitPos.x, exitPos.y, exitPos.z);
                        sp.setDeltaMovement(outDir.x * spd, 0.28, outDir.z * spd);
                        sp.fallDistance = 0.0f;
                        sp.hurtMarked = true;
                        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, false));
                        sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 120, 0, false, false));
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 44, 1, false, false));
                    } else {
                        e.teleportTo(exitPos.x, exitPos.y, exitPos.z);
                        e.setDeltaMovement(outDir.x * 1.15, 0.56, outDir.z * 1.15);
                        e.hurtMarked = true;
                        dealFireMagicDamage(level, casterId, e, e.isOnFire() ? 22.0f : 16.0f, 6.0f, "awakened_solar_flares", 2);
                    }
                    sendWarpPulse(inBase.add(0.0, 2.8, 0.0));
                    sendWarpPulse(outBase.add(0.0, 2.8, 0.0));
                }

                // 2. Перехват и усиленный выстрел обычных снарядов (стрел, трезубцев, фаерболов)!
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, new AABB(inBase, inBase).inflate(2.8, 6.0, 2.8))) {
                    if (!proj.isAlive() || proj.isRemoved() || warpedProjectiles.contains(proj.getUUID())) continue;
                    double spd = proj.getDeltaMovement().length();
                    if (spd < 0.08) continue;
                    warpedProjectiles.add(proj.getUUID());

                    Vec3 exitCenter = outBase.add(0.0, 2.8, 0.0);
                    LivingEntity prey = level.getEntitiesOfClass(LivingEntity.class, new AABB(exitCenter, exitCenter).inflate(24.0, 8.0, 24.0),
                                    ent -> ent.isAlive() && !ent.getUUID().equals(casterId)
                                            && ent.position().subtract(exitCenter).normalize().dot(outDir) >= -0.2)
                            .stream().min(Comparator.comparingDouble(ent -> ent.distanceToSqr(exitCenter))).orElse(null);
                    Vec3 shootDir = prey != null
                            ? prey.position().add(0.0, prey.getBbHeight() * 0.55, 0.0).subtract(exitCenter).normalize()
                            : outDir;
                    Vec3 outPos = exitCenter.add(shootDir.scale(1.6));
                    proj.setPos(outPos.x, outPos.y, outPos.z);
                    proj.setDeltaMovement(shootDir.scale(Math.max(1.4, spd * 1.45)));
                    proj.igniteForSeconds(6.0f);
                    proj.hurtMarked = true;

                    // Бонусный пылающий клон-осколок из выходной арки!
                    scheduleTask(new HomingFlameProjTask(level, casterId, outPos, shootDir.scale(1.65), 8.5f, 1.35f, true, "awakened_solar_flares"));
                    PacketDistributor.sendToPlayersNear(level, null, outPos.x, outPos.y, outPos.z, 200.0,
                            new VfxPayload(VfxPayload.TYPE_FOXFIRE_ORB, outPos.x, outPos.y, outPos.z,
                                    shootDir.x * 1.65, shootDir.y * 1.65, shootDir.z * 1.65, 1.25f));
                    sendWarpPulse(exitCenter);
                }
            }
            return true;
        }
    }

    // 7. ПИКИРОВАНИЕ ФЕНИКСА (v0.47.0: плавный непрерывный полёт 0..72 без остановок: круг 0..33 -> спираль на +27 бл. -> ускоряющееся пикирование!)
    private static class PhoenixDescentTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 target;
        private final double startAng;
        private final Set<UUID> ringHit = new HashSet<>();
        private int age = 0;
        private static final double RADIUS = 11.5;

        PhoenixDescentTask(ServerLevel level, UUID casterId, Vec3 target, Vec3 flatDir) {
            this.level = level; this.casterId = casterId; this.target = target;
            this.startAng = Math.atan2(-flatDir.z, -flatDir.x);
        }

        @Override
        public boolean tick() {
            age++;
            // Фаза 1 (1..33): плавный пролёт круга радиусом 11.5 бл. с поджогом стены пламени
            if (age <= 33) {
                double frac = age / 33.0;
                double ang = startAng + frac * Math.PI * 2.0;
                Vec3 fx = target.add(Math.cos(ang) * RADIUS, 2.2, Math.sin(ang) * RADIUS);
                if (age % 6 == 2) {
                    level.playSound(null, fx.x, fx.y, fx.z, SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 1.35f, 0.90f);
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(fx, fx).inflate(4.4, 4.5, 4.4),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId))) {
                    if (ringHit.add(e.getUUID())) {
                        dealFireMagicDamage(level, casterId, e, 10.0f, 5.0f, "awakened_phoenix_descent", 1);
                    }
                }
            }
            if (age == 34) {
                level.playSound(null, target.x, target.y + 8.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.65f, 1.65f);
                level.playSound(null, target.x, target.y + 8.0, target.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.85f, 0.95f);
            }
            // Плавная стяжка врагов к центру пока Феникс набирает высоту и входит в пикирование (44..68)
            if (age >= 44 && age <= 68 && age % 2 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(RADIUS + 1.0, 8.0, RADIUS + 1.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && !(ent instanceof IceHourglassEntity)
                                && ent.position().distanceTo(target) <= RADIUS + 1.0)) {
                    Vec3 in = new Vec3(target.x - e.getX(), 0, target.z - e.getZ());
                    double d = in.length();
                    if (d > 1.2) {
                        e.setDeltaMovement(e.getDeltaMovement().x * 0.58 + (in.x / d) * 0.36, 0.10, e.getDeltaMovement().z * 0.58 + (in.z / d) * 0.36);
                        e.hurtMarked = true;
                    }
                }
            }
            if (age == 58) {
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 2.2f, 0.50f);
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0f, 0.45f);
            }
            // Тик 72: УДАР НОСОМ В ЦЕНТР ПОДОЖЖЁННОГО КРУГА!
            if (age == 72) {
                level.playSound(null, target.x, target.y + 3.0, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.6f, 0.46f);
                level.playSound(null, target.x, target.y + 3.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.85f, 0.65f);
                level.playSound(null, target.x, target.y + 3.0, target.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.20f, 1.15f);
                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 1.5, target.z, 250.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, target.x, target.y + 1.5, target.z, 0, 1, 0, 6.2f));

                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                if (caster != null && caster.isAlive()) caster.heal(10.0f);

                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(RADIUS + 1.0, 11.0, RADIUS + 1.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(target) <= RADIUS + 1.2)) {
                    dealFireMagicDamage(level, casterId, e, e.isOnFire() ? 44.0f : 32.0f, 8.0f, "awakened_phoenix_descent", 7);
                    if (e.isAlive() && !(e instanceof IceHourglassEntity)) {
                        Vec3 out = new Vec3(e.getX() - target.x, 0, e.getZ() - target.z);
                        out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
                        e.setDeltaMovement(out.x * 1.18, 0.92, out.z * 1.18);
                        e.hurtMarked = true;
                    }
                }
                return false;
            }
            return age < 76;
        }
    }

    // 8. УЛЬТА «ПАДЕНИЕ СОЛНЦА» — 52т разгорания -> 32т медленного падения -> тик 84 КАТАКЛИЗМ 24 бл. + 200т (10с) магмовой кальдеры!
    private static class FallingSunUltTask implements ActiveSpellInstance {
        private final ServerLevel level;
        private final UUID casterId;
        private final Vec3 target;
        private int age = 0;
        private static final int DROP_START = 52;
        private static final int IMPACT_TICK = 84;
        private static final int DURATION = 284;
        private static final double RADIUS = 24.0;

        FallingSunUltTask(ServerLevel level, UUID casterId, Vec3 target) {
            this.level = level; this.casterId = casterId; this.target = target;
        }

        @Override
        public boolean tick() {
            age++;
            // Фаза формирования и падения: жар мягко стягивает врагов в 22-бл. кальдеру и поджигает!
            if (age < IMPACT_TICK && age % 6 == 0) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(22.0, 10.0, 22.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(target) <= 22.0)) {
                    Vec3 in = new Vec3(target.x - e.getX(), 0, target.z - e.getZ());
                    double d = in.length();
                    if (d > 2.5) {
                        e.setDeltaMovement(e.getDeltaMovement().x * 0.7 + (in.x / d) * 0.16, e.getDeltaMovement().y, e.getDeltaMovement().z * 0.7 + (in.z / d) * 0.16);
                        e.hurtMarked = true;
                    }
                    if (age % 18 == 0) e.igniteForSeconds(3.0f);
                }
            }

            if (age == DROP_START) {
                level.playSound(null, target.x, target.y + 18.0, target.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 2.0f, 0.45f);
            }

            // ТИК 84: МОМЕНТ УДАРА ИСПОЛИНСКОГО 17-БЛОКОВОГО СОЛНЦА!
            if (age == IMPACT_TICK) {
                level.playSound(null, target.x, target.y + 5.0, target.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 2.8f, 0.40f);
                level.playSound(null, target.x, target.y + 5.0, target.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2.5f, 0.55f);
                level.playSound(null, target.x, target.y + 5.0, target.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.35f, 0.92f);

                PacketDistributor.sendToPlayersNear(level, null, target.x, target.y + 2.5, target.z, 280.0,
                        new VfxPayload(VfxPayload.TYPE_SOLAR_IMPACT, target.x, target.y + 2.5, target.z, 0, 1, 0, 8.8f));

                ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
                if (caster != null && caster.isAlive()) {
                    caster.heal(12.0f);
                    caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 320, 2, false, true));
                }
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(RADIUS, 16.0, RADIUS),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(target) <= RADIUS + 0.5)) {
                    dealFireMagicDamage(level, casterId, e, e.isOnFire() ? 68.0f : 48.0f, 10.0f, "awakened_falling_sun", 14);
                    if (e.isAlive()) {
                        Vec3 out = new Vec3(e.getX() - target.x, 0, e.getZ() - target.z);
                        out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
                        e.setDeltaMovement(out.x * 1.45, 1.15, out.z * 1.45);
                        e.hurtMarked = true;
                    }
                }
            }

            // 10 секунд остаточной кипящей магмовой кальдеры (тики 94..274)!
            if (age > IMPACT_TICK && age < DURATION - 8 && age % 16 == 4) {
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(target, target).inflate(18.0, 5.0, 18.0),
                        ent -> ent.isAlive() && !ent.getUUID().equals(casterId) && ent.position().distanceTo(target) <= 18.0)) {
                    dealFireMagicDamage(level, casterId, e, 4.5f, 4.0f, "awakened_falling_sun", 0);
                }
            }
            return age < DURATION;
        }
    }
}
