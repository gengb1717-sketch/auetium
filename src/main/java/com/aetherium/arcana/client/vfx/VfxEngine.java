package com.aetherium.arcana.client.vfx;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientFreezeManager;
import com.aetherium.arcana.client.ClientAshStatusManager;
import com.aetherium.arcana.client.ClientCloudStatusManager;
import com.aetherium.arcana.client.ClientEarthStatusManager;
import com.aetherium.arcana.client.ClientVoidStatusManager;
import com.aetherium.arcana.client.ClientStarStatusManager;
import com.aetherium.arcana.client.ClientRuneStatusManager;
import com.aetherium.arcana.client.ClientGolemStatusManager;
import com.aetherium.arcana.client.ClientLightningStatusManager;
import com.aetherium.arcana.client.ClientIllusionStatusManager;
import com.aetherium.arcana.client.ClientDeathStatusManager;
import com.aetherium.arcana.client.ClientGravityManager;
import com.aetherium.arcana.client.ClientSlimeStatusManager;
import com.aetherium.arcana.client.ModShaders;
import com.aetherium.arcana.network.VfxPayload;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import com.aetherium.arcana.client.ClientInputHandler;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.magic.ArcaneEquipmentHelper;
import com.aetherium.arcana.magic.CloudManager;
import com.aetherium.arcana.magic.MagicSchool;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class VfxEngine {

    private static final List<VfxEffect> EFFECTS = new ArrayList<>();
    private static final List<Ember> EMBERS = new ArrayList<>();
    private static final List<AltarAuraEntry> ALTAR_AURAS = new ArrayList<>();
    private record IceHourglassRenderEntry(Vec3 base, float hpFrac, float timeFrac, float shake, float radius, float height) {}
    private static final List<IceHourglassRenderEntry> ICE_HOURGLASSES = new ArrayList<>();
    private static final Random RNG = new Random();
    private static long clientTickCounter = 0;
    private static Quaternionf activeCamRot = new Quaternionf();

    public static void queueAltarAura(BlockPos pos, boolean hasGrimoire, float r, float g, float b) {
        ALTAR_AURAS.add(new AltarAuraEntry(pos, hasGrimoire, r, g, b));
    }

    public static void queueIceHourglass(Vec3 base, float hpFrac, float timeFrac, float shake, float radius, float height) {
        ICE_HOURGLASSES.add(new IceHourglassRenderEntry(base, hpFrac, timeFrac, shake, radius, height));
    }

    public static void spawnEmber(Vec3 pos, Vec3 vel, float size, int maxAge, float r, float g, float b) {
        if (EMBERS.size() > 1100) return;
        EMBERS.add(new Ember(pos, vel, size, maxAge, r, g, b));
    }

    public static void spawnFromPacket(VfxPayload p) {
        Vec3 pos = new Vec3(p.x(), p.y(), p.z());
        Vec3 dir = new Vec3(p.dx(), p.dy(), p.dz());
        switch (p.vfxType()) {
            // Fire & General
            case VfxPayload.TYPE_CAST_SIGIL -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 0));
            case VfxPayload.TYPE_SOLAR_LANCE -> EFFECTS.add(new SolarLanceEffect(pos, dir));
            case VfxPayload.TYPE_SOLAR_IMPACT -> EFFECTS.add(new SolarImpactEffect(pos, p.scale()));
            case VfxPayload.TYPE_INFERNO_VORTEX -> EFFECTS.add(new InfernoVortexEffect(pos));
            case VfxPayload.TYPE_ALTAR_RITUAL -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 0));
            case VfxPayload.TYPE_PHOENIX_FAN -> EFFECTS.add(new PhoenixFanEffect(pos, dir));
            case VfxPayload.TYPE_SUPERNOVA_RING -> EFFECTS.add(new SupernovaRingEffect(pos));
            case VfxPayload.TYPE_BLAZING_DASH -> EFFECTS.add(new BlazingDashEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_FIRE_PILLAR -> EFFECTS.add(new FirePillarEffect(pos));
            case VfxPayload.TYPE_METEOR_CALL -> EFFECTS.add(new MeteorCallEffect(pos, dir));
            case VfxPayload.TYPE_METEOR_IMPACT -> EFFECTS.add(new MeteorImpactEffect(pos, p.scale()));
            case VfxPayload.TYPE_SOLAR_CROWN_AURA -> EFFECTS.add(new SolarCrownEffect((int) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_SOLAR_BEAM -> EFFECTS.add(new SolarBeamEffect(pos, dir));

            // Ice School v0.17.0 Overhaul VFX
            case VfxPayload.TYPE_CAST_SIGIL_ICE -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 1));
            case VfxPayload.TYPE_ALTAR_RITUAL_ICE -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 1));
            case VfxPayload.TYPE_FROST_SHATTER -> EFFECTS.add(new FrostShatterEffect(pos, p.scale()));
            case VfxPayload.TYPE_ICE_BEAM_TETHER -> EFFECTS.add(new IceBeamTetherEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_FROST_BEACON -> EFFECTS.add(new IcePedestalEffect(pos, p.dx() > 0.5, (int) p.dy(), (float) p.dz()));
            case VfxPayload.TYPE_GLACIAL_BASTION -> EFFECTS.add(new FrostHalberdSweepEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_STALACTITE_PORTAL -> EFFECTS.add(new StalactitePortalEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_STALACTITE_DROP -> EFFECTS.add(new StalactiteDropEffect(pos, dir));
            case VfxPayload.TYPE_CRYO_ANCHOR -> EFFECTS.add(new CryoAnchorEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_SHATTER_WAVE -> EFFECTS.add(new ShatterWaveEffect(pos, dir));
            case VfxPayload.TYPE_GLACIAL_RIFT -> EFFECTS.add(new GlacialRiftEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_WINTERS_DOMAIN -> EFFECTS.add(new WintersDomainEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_SPEAR_DART -> EFFECTS.add(new IceSpearDartEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ICE_BREATH -> EFFECTS.add(new IceBreathEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_BOWLING_START -> EFFECTS.add(new IceBowlingEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_BOWLING_UPDATE -> updateIceBowling((int) p.dx(), pos, (int) p.dy(), p.dz() > 0.5);
            case VfxPayload.TYPE_ICE_DOMINO_VEIN -> EFFECTS.add(new IceDominoVeinEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ICE_BRIDGE -> EFFECTS.add(new FrostBridgeEffect(pos, dir, (int) p.scale()));
            case VfxPayload.TYPE_ICE_HALBERD_SWEEP -> EFFECTS.add(new FrostHalberdSweepEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_BARRAGE_PORTALS -> EFFECTS.add(new IceBarragePortalsEffect((int) p.dx(), (int) p.dy()));
            // Rare Lightning School VFX (v0.19.0)
            case VfxPayload.TYPE_CAST_SIGIL_LIGHTNING -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 11));
            case VfxPayload.TYPE_ALTAR_RITUAL_LIGHTNING -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 11));
            case VfxPayload.TYPE_LIGHTNING_BURST -> EFFECTS.add(new LightningBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_LIGHTNING_ARC_BEAM -> EFFECTS.add(new LightningArcBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_THUNDER_JAVELIN -> EFFECTS.add(new ThunderJavelinEffect(pos, dir));
            case VfxPayload.TYPE_VOLT_STEP_TRAIL -> EFFECTS.add(new VoltStepTrailEffect(pos, dir, (int) p.scale()));
            case VfxPayload.TYPE_TESLA_PYLON -> EFFECTS.add(new TeslaPylonEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_RAILGUN_SURGE -> EFFECTS.add(new RailgunSurgeEffect(pos, dir));
            case VfxPayload.TYPE_MAGNETIC_POLARITY -> EFFECTS.add(new MagneticPolarityEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BALL_LIGHTNING -> EFFECTS.add(new BallLightningEffect(pos, dir, (int) p.scale()));
            case VfxPayload.TYPE_JUDGMENT_SPEARS -> EFFECTS.add(new JudgmentSpearsEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_THUNDER_DRAGON -> EFFECTS.add(new ThunderDragonEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            // Rune School v0.21.0 Overhaul VFX
            case VfxPayload.TYPE_RUNE_AXE -> EFFECTS.add(new RuneAxeEffect(pos, dir, (int) p.scale()));
            case VfxPayload.TYPE_RUNE_GIANT_STOMP -> EFFECTS.add(new RuneGiantStompEffect(pos, p.scale()));
            case VfxPayload.TYPE_RUNE_SEAL_RITUAL -> updateOrSpawnSealRitual((int) p.dx(), (int) p.dy(), (int) p.dz(), pos, p.scale());
            // Epic Illusion School VFX (v0.22.0)
            case VfxPayload.TYPE_CAST_SIGIL_ILLUSION -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 12));
            case VfxPayload.TYPE_ALTAR_RITUAL_ILLUSION -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 12));
            case VfxPayload.TYPE_ILLUSION_BURST -> EFFECTS.add(new IllusionBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_PSYCHIC_LANCE -> EFFECTS.add(new PsychicLanceEffect(pos, dir));
            case VfxPayload.TYPE_PHANTOM_CLONE_SPAWN -> EFFECTS.add(new PhantomCloneEffect((int) p.dx(), pos, (int) p.dy(), (float) p.dz(), p.scale()));
            case VfxPayload.TYPE_PHANTOM_CLONE_UPDATE -> updatePhantomClone((int) p.dx(), pos, (int) p.dy(), (float) p.dz());
            case VfxPayload.TYPE_MIND_FOG -> EFFECTS.add(new MindFogEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_HYPNOTIC_EYE -> EFFECTS.add(new HypnoticEyeEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_PSYCHIC_BEAM -> EFFECTS.add(new PsychicBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_MIND_SHATTER_MIRROR -> EFFECTS.add(new MindShatterMirrorEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_MIRROR_LABYRINTH -> EFFECTS.add(new MirrorLabyrinthEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ILLUSION_STEALTH_PUFF -> EFFECTS.add(new IllusionStealthPuffEffect(pos, p.scale()));
            case VfxPayload.TYPE_PHANTOM_BLITZ -> EFFECTS.add(new PhantomBlitzEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_TESSERACT_PARADOX -> EFFECTS.add(new TesseractParadoxEffect((int) p.dx(), (int) p.dy(), p.scale()));
            // Mythic Death School VFX (v0.23.0)
            case VfxPayload.TYPE_CAST_SIGIL_DEATH -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 13));
            case VfxPayload.TYPE_ALTAR_RITUAL_DEATH -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 13));
            case VfxPayload.TYPE_DEATH_BURST -> EFFECTS.add(new DeathBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_BLOOD_SCYTHE_SWEEP -> EFFECTS.add(new BloodScytheSweepEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_GRAVE_SUMMON -> EFFECTS.add(new GraveSummonEffect(pos, p.scale()));
            case VfxPayload.TYPE_CURSE_ZONE -> EFFECTS.add(new CurseZoneEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CRIMSON_SPEAR -> EFFECTS.add(new CrimsonSpearEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_BLOOD_TENDRIL -> EFFECTS.add(new BloodTendrilEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_BONE_CATACOMB -> EFFECTS.add(new BoneCatacombEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_HEMORRHAGE_NOVA -> EFFECTS.add(new HemorrhageNovaEffect(pos, p.scale()));
            case VfxPayload.TYPE_NECROPOLIS_OVERLORD -> EFFECTS.add(new NecropolisOverlordEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CORPSE_SOUL_WISP -> EFFECTS.add(new CorpseSoulWispEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_BLOOD_WHIP -> EFFECTS.add(new BloodWhipEffect(pos, dir));
            case VfxPayload.TYPE_VOODOO_TOTEM -> EFFECTS.add(new VoodooTotemEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BLOOD_BOIL -> EFFECTS.add(new BloodBoilEffect((int) p.dx(), pos, (int) p.dy()));
            case VfxPayload.TYPE_HEART_RUPTURE -> EFFECTS.add(new HeartRuptureEffect((int) p.dx(), pos, (int) p.dy()));
            case VfxPayload.TYPE_BLOOD_ECLIPSE -> EFFECTS.add(new BloodEclipseEffect(pos, (int) p.dy(), p.scale()));
            // Mythic Death School v0.25.0 Ground-Up Visual Overhaul VFX
            case VfxPayload.TYPE_DEVOUR_SKULL -> EFFECTS.add(new DevourSkullEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_TOMBSTONE_RISE -> EFFECTS.add(new TombstoneRiseEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_DEAD_HANDS_GRASP -> EFFECTS.add(new DeadHandsGraspEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BLOOD_PACT_CRESCENTS -> EFFECTS.add(new BloodPactCrescentsEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_GRIM_REAPER_EXEC -> EFFECTS.add(new GrimReaperExecEffect((int) p.dx(), pos, (int) p.dy(), (float) p.dz(), p.scale()));
            case VfxPayload.TYPE_CORPSE_PILLAR -> EFFECTS.add(new CorpsePillarEffect(pos, p.scale()));
            case VfxPayload.TYPE_DEATH_GATE_MARCH -> EFFECTS.add(new DeathGateMarchEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            // Mythic Death School v0.26.0 Black + Cold Spectral-Ash VFX
            case VfxPayload.TYPE_DEATH_CRESCENT -> EFFECTS.add(new DeathCrescentEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ARISE_WAVE -> EFFECTS.add(new AriseWaveEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SOUL_TETHER_LINK -> EFFECTS.add(new SoulTetherLinkEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SHADOW_EXCHANGE_LINE -> EFFECTS.add(new ShadowExchangeLineEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SOUL_SIPHON_BEAM -> EFFECTS.add(new SoulSiphonBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ASH_PILLAR_BLAST -> EFFECTS.add(new AshPillarBlastEffect(pos, p.scale()));
            case VfxPayload.TYPE_ASHEN_SOVEREIGN_AURA -> EFFECTS.add(new AshenSovereignAuraEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_REAPER_SUMMON_RIFT -> EFFECTS.add(new ReaperSummonRiftEffect(pos, (int) p.dy(), p.scale()));
            // Mythic Death School v0.27.0 ZERO-VORTEX Necromancer VFX
            case VfxPayload.TYPE_BONE_SPEAR_PROJ -> EFFECTS.add(new BoneSpearProjEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_BONE_DART_SHOT -> EFFECTS.add(new BoneDartShotEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_BONE_SPIKE_ERUPT -> EFFECTS.add(new BoneSpikeEruptEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_CURSE_CROSS_MARK -> EFFECTS.add(new CurseCrossMarkEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BONE_SHATTER_BURST -> EFFECTS.add(new BoneShatterBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_SHADOW_BLINK_WISPS -> EFFECTS.add(new ShadowBlinkWispsEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SOUL_HARVEST_BOLT -> EFFECTS.add(new SoulHarvestBoltEffect(pos, dir, p.scale()));

            // Awakened Cloud School & Awakening Altar VFX (v0.34.0)
            case VfxPayload.TYPE_CAST_SIGIL_CLOUD_AWAKENED -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 14));
            case VfxPayload.TYPE_ALTAR_RITUAL_CLOUD_AWAKENED -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 14));
            case VfxPayload.TYPE_AWAKENING_RITUAL -> EFFECTS.add(new AwakeningRitualEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_AWAKENED_CLOUD_FIST -> EFFECTS.add(new AwakenedCloudFistEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_WALKABLE_CLOUD_ISLAND -> EFFECTS.add(new WalkableCloudIslandEffect(pos, (float) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_THUNDERHEAD_STORM -> EFFECTS.add(new ThunderheadStormEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_MEGA_LIGHTNING_STRIKE -> EFFECTS.add(new MegaLightningStrikeEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_LULLABY_MIST_BANK -> EFFECTS.add(new LullabyMistBankEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SOLAR_DEITY_BEAM -> EFFECTS.add(new SolarDeityBeamEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SOLAR_DEITY_BEAM_UPDATE -> updateSolarDeityBeam((int) p.dx(), pos);
            case VfxPayload.TYPE_CLOUD_GATE_FIST -> EFFECTS.add(new CloudGateFistEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SOLAR_APOCALYPSE -> EFFECTS.add(new SolarApocalypseEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SOLAR_APOCALYPSE_UPDATE -> updateSolarApocalypse((int) p.dx(), pos, (int) p.dy());
            case VfxPayload.TYPE_CLOUD_FISH_PROJ -> EFFECTS.add(new CloudFishProjectileEffect(pos, dir, p.scale()));

            // Awakened Ice School VFX (v0.39.0 — Full Creative Rework!)
            case VfxPayload.TYPE_CAST_SIGIL_ICE_AWAKENED -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 15));
            case VfxPayload.TYPE_ALTAR_RITUAL_ICE_AWAKENED -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 15));
            case VfxPayload.TYPE_ICE_AWAKENING_RITUAL -> EFFECTS.add(new IceAwakeningRitualEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_FROST_SEAL_SPEAR -> EFFECTS.add(new FrostSealSpearEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_FROST_SEAL_TREE -> EFFECTS.add(new FrostSealTreeEffect(pos, (float) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_TREE_SHATTER -> EFFECTS.add(new IceTreeShatterEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_GLACIAL_LEVIATHAN -> EFFECTS.add(new GlacierRidgeSpireEffect(pos, new Vec3(p.dx(), 0, p.dz()), (float) p.dy(), p.scale()));
            case VfxPayload.TYPE_CRYO_PRISM_TRIANGLE -> EFFECTS.add(new ConeOfColdEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_GLACIER_WAVE_DASH -> EFFECTS.add(new BlizzardTornadoEffect((int) p.dx(), pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ICE_CHUNKS_UPDATE -> updateBlizzardTornado((int) p.dx(), pos);
            case VfxPayload.TYPE_FROST_LOTUS -> EFFECTS.add(new FrostLotusEffect((int) p.dx(), pos, (int) p.dy(), (float) p.dz(), p.scale()));
            case VfxPayload.TYPE_FROST_LOTUS_SNAP -> snapFrostLotus((int) p.dx());

            // Awakened Fire School VFX (v0.46.0 — Volumetric Daytime-Proof Flame!)
            case VfxPayload.TYPE_CAST_SIGIL_FIRE_AWAKENED -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 16));
            case VfxPayload.TYPE_ALTAR_RITUAL_FIRE_AWAKENED -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 16));
            case VfxPayload.TYPE_FIRE_AWAKENING_RITUAL -> EFFECTS.add(new FireAwakeningRitualEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_PHOENIX_WINGS_SLASH -> EFFECTS.add(new FlameSlashProjEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_PHOENIX_FEATHER_HOMING -> EFFECTS.add(new PhoenixFeatherHomingEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_FOX_NINE_TAILS -> EFFECTS.add(new KitsuneWispsEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_FOXFIRE_ORB -> EFFECTS.add(new FoxfireOrbEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_EARTH_ERUPTION -> EFFECTS.add(new VolcanicSpikeBurstEffect(pos, (float) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_MOLTEN_BOULDER -> EFFECTS.add(new MoltenBoulderEffect((int) p.dx(), pos, (int) p.dy(), (float) p.dz(), p.scale()));
            case VfxPayload.TYPE_MOLTEN_BOULDER_STATE -> updateMoltenBoulder((int) p.scale(), pos, dir);
            case VfxPayload.TYPE_BOUNCING_MAGMA_ROCK -> EFFECTS.add(new BouncingMagmaRockEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_KITSUNE_DART -> EFFECTS.add(new KitsuneDartEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_KITSUNE_LINK_FLASH -> EFFECTS.add(new KitsuneLinkFlashEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_KITSUNE_MARK -> EFFECTS.add(new KitsuneMarkEffect(pos, (int) p.dy(), (int) p.scale()));
            case VfxPayload.TYPE_PHOENIX_REBIRTH -> EFFECTS.add(new PhoenixFlightWingsEffect((int) p.dx(), (int) p.dy(), (int) p.dz(), p.scale()));
            case VfxPayload.TYPE_PHOENIX_SWOOP -> triggerPhoenixSwoopVfx(pos, dir, (int) p.scale());
            case VfxPayload.TYPE_SOLAR_FLARES -> EFFECTS.add(new InfernoPortalGateEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale() > 1.5f));
            case VfxPayload.TYPE_INFERNO_PORTAL_PULSE -> EFFECTS.add(new InfernoPortalPulseEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_PHOENIX_DESCENT -> EFFECTS.add(new PhoenixDescentEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_FALLING_SUN_ULT -> EFFECTS.add(new FallingSunUltEffect(pos, (int) p.dy(), p.scale()));
            // Epic Slime School VFX
            case VfxPayload.TYPE_CAST_SIGIL_SLIME -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 2));
            case VfxPayload.TYPE_ALTAR_RITUAL_SLIME -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 2));
            case VfxPayload.TYPE_SLIME_SPLASH -> EFFECTS.add(new SlimeSplashEffect(pos, p.scale()));
            case VfxPayload.TYPE_SLIME_GLOB_STEP -> EFFECTS.add(new SlimeGlobStepEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SLIME_GLIDE_TRAIL -> EFFECTS.add(new SlimeGlideTrailEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_SLIME_SIPHON_BEAM -> EFFECTS.add(new SlimeSiphonBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SLIME_MIRE -> EFFECTS.add(new SlimeMireEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SLIME_TRAMPOLINE -> EFFECTS.add(new SlimeTrampolineEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_VISCOUS_EMBRACE -> EFFECTS.add(new ViscousEmbraceEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_GELATINOUS_TITAN -> EFFECTS.add(new GelatinousTitanEffect(pos, (int) p.dy(), p.scale()));
            // Mythic Gravity School VFX
            case VfxPayload.TYPE_CAST_SIGIL_GRAVITY -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 3));
            case VfxPayload.TYPE_ALTAR_RITUAL_GRAVITY -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 3));
            case VfxPayload.TYPE_GRAV_SHOCKWAVE -> EFFECTS.add(new GravShockwaveEffect(pos, p.scale()));
            case VfxPayload.TYPE_GRAV_PULSE_WAVE -> EFFECTS.add(new GravPulseWaveEffect(pos, dir));
            case VfxPayload.TYPE_ZERO_G_DRIFT_TRAIL -> EFFECTS.add(new ZeroGDriftTrailEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_GRAV_TETHER_BEAM -> EFFECTS.add(new GravTetherBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ZERO_G_SANCTUARY -> EFFECTS.add(new ZeroGSanctuaryEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_GRAVITY_CRUSH -> EFFECTS.add(new GravityCrushEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SATURN_RINGS -> EFFECTS.add(new SaturnRingsEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BLACK_HOLE -> EFFECTS.add(new BlackHoleEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_SKY_INVERSION -> EFFECTS.add(new SkyInversionEffect(pos, (int) p.dy(), p.scale()));
            // Ash School VFX
            case VfxPayload.TYPE_CAST_SIGIL_ASH -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 4));
            case VfxPayload.TYPE_ALTAR_RITUAL_ASH -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 4));
            case VfxPayload.TYPE_ASH_BURST -> EFFECTS.add(new AshBurstEffect(pos, p.scale()));
            case VfxPayload.TYPE_CINDER_STREAM -> EFFECTS.add(new CinderStreamEffect(pos, dir));
            case VfxPayload.TYPE_ASH_CLOUD -> EFFECTS.add(new AshCloudEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SMOLDER_BLINK -> EFFECTS.add(new SmolderBlinkEffect(pos, dir));
            case VfxPayload.TYPE_ASH_DECOY -> EFFECTS.add(new AshDecoyEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_PYROCLASTIC_FALL -> EFFECTS.add(new PyroclasticFallEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CINDER_PILLAR -> EFFECTS.add(new CinderPillarEffect(pos, p.scale()));
            // Rare Cloud School VFX
            case VfxPayload.TYPE_CAST_SIGIL_CLOUD -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 5));
            case VfxPayload.TYPE_ALTAR_RITUAL_CLOUD -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 5));
            case VfxPayload.TYPE_CUMULUS_STRIKE -> EFFECTS.add(new CumulusStrikeEffect(pos, dir));
            case VfxPayload.TYPE_CLOUD_IMPACT -> EFFECTS.add(new CloudImpactEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_LULLABY_CLOUD -> EFFECTS.add(new LullabyCloudEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_NIMBUS_RIDE -> EFFECTS.add(new NimbusRideEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_THUNDERHEAD -> EFFECTS.add(new ThunderheadEffect((int) p.dx(), pos, (int) p.dy()));
            case VfxPayload.TYPE_THUNDERHEAD_MOVE -> updateThunderheadTarget((int) p.dx(), pos);
            case VfxPayload.TYPE_LIGHTNING_STRIKE -> EFFECTS.add(new LightningStrikeEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SUNBREAK_BLESSING -> EFFECTS.add(new SunbreakBlessingEffect((int) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CLOUD_ANVIL -> EFFECTS.add(new CloudAnvilEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_STARRY_SLUMBER -> EFFECTS.add(new StarrySlumberEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_SUPERCELL_TEMPEST -> EFFECTS.add(new SupercellTempestEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CLOUD_FIST_SLAM -> EFFECTS.add(new CloudFistSlamEffect(pos, dir, p.scale()));
            // Common Earth School VFX
            case VfxPayload.TYPE_CAST_SIGIL_EARTH -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 6));
            case VfxPayload.TYPE_ALTAR_RITUAL_EARTH -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 6));
            case VfxPayload.TYPE_EARTH_SEISMIC_BURST -> EFFECTS.add(new EarthSeismicBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_EARTH_BOULDER -> EFFECTS.add(new EarthBoulderEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_EARTH_SPIKE -> EFFECTS.add(new EarthSpikeEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_EARTH_RAMPART -> EFFECTS.add(new EarthRampartEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy()));
            case VfxPayload.TYPE_EARTH_BURROW -> EFFECTS.add(new EarthBurrowEffect((int) p.dx(), (int) p.dy(), pos));
            case VfxPayload.TYPE_GAIA_HAMMER -> EFFECTS.add(new GaiaHammerEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy()));
            case VfxPayload.TYPE_EARTHQUAKE_FAULT -> EFFECTS.add(new EarthquakeFaultEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_MONOLITH_CATACLYSM -> EFFECTS.add(new MonolithCataclysmEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_MONOLITH_SLAM -> EFFECTS.add(new MonolithSlamEffect(pos, new Vec3(p.dx(), 0, p.dz()), p.dy() > 0.5, p.scale()));
            // Mythic Void School VFX
            case VfxPayload.TYPE_CAST_SIGIL_VOID -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 7));
            case VfxPayload.TYPE_ALTAR_RITUAL_VOID -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 7));
            case VfxPayload.TYPE_VOID_BURST -> EFFECTS.add(new VoidBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_RIFT_SLASH -> EFFECTS.add(new RiftSlashEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_VOID_BLINK_PORTALS -> EFFECTS.add(new VoidBlinkPortalsEffect(pos, dir));
            case VfxPayload.TYPE_VOID_BEAM -> EFFECTS.add(new VoidBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_RIFT_TURRET -> EFFECTS.add(new RiftTurretEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_ANNIHILATION_RAY -> EFFECTS.add(new AnnihilationRayEffect(pos, dir));
            case VfxPayload.TYPE_RIFT_STORM -> EFFECTS.add(new RiftStormEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_REALITY_COLLAPSE -> EFFECTS.add(new RealityCollapseEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_VOID_PORTAL_GATE -> EFFECTS.add(new VoidPortalGateEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_VOID_ERUPTION -> EFFECTS.add(new VoidEruptionEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_VOID_TENTACLE_GRAB -> EFFECTS.add(new VoidTentacleGrabEffect(pos, (int) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_VOID_EJECT_PORTAL -> EFFECTS.add(new VoidEjectPortalEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy()));
            // Epic Star School VFX
            case VfxPayload.TYPE_CAST_SIGIL_STARS -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 8));
            case VfxPayload.TYPE_ALTAR_RITUAL_STARS -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 8));
            case VfxPayload.TYPE_STAR_BURST -> EFFECTS.add(new StarBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_STAR_DART -> EFFECTS.add(new StarDartEffect(pos, dir));
            case VfxPayload.TYPE_STAR_LINK_PULSE -> EFFECTS.add(new StarLinkPulseEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_CONSTELLATION_BIND -> EFFECTS.add(new ConstellationBindEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_POLARIS_BEACON -> EFFECTS.add(new PolarisBeaconEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ASTRAL_SHIFT -> EFFECTS.add(new AstralShiftEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ZODIAC_PILLAR -> EFFECTS.add(new ZodiacPillarEffect(pos, p.scale()));
            case VfxPayload.TYPE_CELESTIAL_ORRERY -> EFFECTS.add(new CelestialOrreryEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_STAR_LANCE_DROP -> EFFECTS.add(new StarLanceDropEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_STAR_SUPERNOVA -> EFFECTS.add(new StarSupernovaEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CELESTIAL_BOW -> EFFECTS.add(new CelestialBowEffect((int) p.dx(), (int) p.dy()));
            case VfxPayload.TYPE_STAR_NEBULA -> EFFECTS.add(new StarNebulaEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_ASTRAL_SWAP -> EFFECTS.add(new AstralSwapEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_CONSTELLATION_CAGE -> EFFECTS.add(new ConstellationCageEffect(pos, (float) p.dx(), (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_BINARY_STAR_UPDATE -> updateOrSpawnBinaryStar((int) p.dx(), pos, (int) p.dy(), p.dz() > 0.5);
            case VfxPayload.TYPE_STARFALL_CURSOR -> updateOrSpawnStarfallCursor((int) p.dx(), pos, (int) p.dy(), p.scale());
            case VfxPayload.TYPE_STAR_PULSAR -> EFFECTS.add(new StarPulsarEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_QUASAR_BEAM -> EFFECTS.add(new QuasarBeamEffect(pos, dir, p.scale()));
            // Arcane Forge & 8 3D Artifacts VFX
            case VfxPayload.TYPE_FORGE_CRAFT -> EFFECTS.add(new ForgeCraftEffect(pos, p.scale()));
            case VfxPayload.TYPE_ASTRAL_SLASH -> EFFECTS.add(new AstralSlashEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_CHRONO_DOME -> EFFECTS.add(new ChronoDomeEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_CRIMSON_SIPHON -> EFFECTS.add(new CrimsonSiphonEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ZEPHYR_JUMP -> EFFECTS.add(new ZephyrJumpEffect(pos, p.scale()));
            case VfxPayload.TYPE_PRISMATIC_ARC -> EFFECTS.add(new PrismaticArcEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_SOUL_WISP_FLIGHT -> EFFECTS.add(new SoulWispFlightEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_ELIXIR_HEAL -> EFFECTS.add(new ElixirHealEffect(pos, p.dx() > 0.5, p.scale()));
            // Secret Rune School VFX
            case VfxPayload.TYPE_CAST_SIGIL_RUNES -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 9));
            case VfxPayload.TYPE_ALTAR_RITUAL_RUNES -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 9));
            case VfxPayload.TYPE_RUNE_BURST -> EFFECTS.add(new RuneBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_RUNE_MINE -> EFFECTS.add(new RuneMineEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_WARD -> EFFECTS.add(new RuneWardEffect(pos, new Vec3(p.dx(), 0, p.dz()), (int) p.dy()));
            case VfxPayload.TYPE_RUNE_SILENCE -> EFFECTS.add(new RuneSilenceEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_WAYPOINT -> EFFECTS.add(new RuneWaypointEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_OVERCHARGE -> EFFECTS.add(new RuneOverchargeEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_BEAM -> EFFECTS.add(new RuneBeamEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_RUNE_SANCTUM -> EFFECTS.add(new RuneSanctumEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_WORD_OF_POWER -> EFFECTS.add(new RuneWordOfPowerEffect(pos, (int) p.dy(), p.scale()));
            // Secret Golemancy School VFX
            case VfxPayload.TYPE_CAST_SIGIL_GOLEM -> EFFECTS.add(new CastSigilEffect(pos, dir, p.scale(), 10));
            case VfxPayload.TYPE_ALTAR_RITUAL_GOLEM -> EFFECTS.add(new AltarRitualEffect(pos, p.scale(), 10));
            case VfxPayload.TYPE_GOLEM_BURST -> EFFECTS.add(new GolemBurstEffect(pos, p.dx() > 0.5, p.scale()));
            case VfxPayload.TYPE_GOLEM_CONSTRUCT_SYNC -> updateOrSpawnGolemConstruct((int) p.dy(), (int) p.dx(), pos, (float) p.dz(), (int) p.scale());
            case VfxPayload.TYPE_GOLEM_BOLT -> EFFECTS.add(new GolemBoltEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_GOLEM_TITAN_PUNCH -> EFFECTS.add(new GolemTitanPunchEffect(pos, dir, p.scale()));
            case VfxPayload.TYPE_GOLEM_FACTORY -> EFFECTS.add(new GolemFactoryEffect(pos, (int) p.dy()));
            case VfxPayload.TYPE_GOLEM_STOMP -> EFFECTS.add(new GolemStompEffect(pos, p.scale()));
            case VfxPayload.TYPE_RUNE_SPEAR -> EFFECTS.add(new RuneSpearEffect(pos, dir));
            case VfxPayload.TYPE_RUNE_CHAINS -> EFFECTS.add(new RuneChainsBurstEffect(pos, (int) p.dy(), p.scale()));
            case VfxPayload.TYPE_RUNE_DEATH_STRIKE -> EFFECTS.add(new RuneDeathGuillotineEffect(pos, p.scale()));
            case VfxPayload.TYPE_RUNE_MIRROR_FOLLOW -> EFFECTS.add(new RuneMirrorFollowEffect((int) p.dx(), (int) p.dy()));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused() || mc.level == null) return;
        clientTickCounter++;

        Iterator<VfxEffect> eit = EFFECTS.iterator();
        while (eit.hasNext()) {
            if (!eit.next().tick()) {
                eit.remove();
            }
        }

        Iterator<Ember> pit = EMBERS.iterator();
        while (pit.hasNext()) {
            if (!pit.next().tick()) {
                pit.remove();
            }
        }

        if (mc.level.dimension().location().equals(AetheriumMod.id("astral_plane")) && mc.player != null && clientTickCounter % 3 == 0) {
            long slotX = Math.round(mc.player.getX() / 512.0) * 512L;
            double ang = RNG.nextDouble() * Math.PI * 2.0;
            double rad = 2.0 + RNG.nextDouble() * 9.5;
            Vec3 ap = new Vec3(slotX + 0.5 + Math.cos(ang) * rad, 64.2 + RNG.nextDouble() * 11.0, 0.5 + Math.sin(ang) * rad);
            boolean gold = RNG.nextInt(3) == 0;
            spawnEmber(ap, new Vec3(0, 0.022, 0), 0.10f, 34,
                    gold ? 1.00f : 0.68f, gold ? 0.90f : 0.46f, gold ? 0.46f : 1.00f);
        }

        boolean inVoidCosm = mc.level.dimension().location().equals(AetheriumMod.id("void_realm"))
                || ClientVoidStatusManager.isLocalPlayerInRealm();
        if (inVoidCosm && mc.player != null && clientTickCounter % 2 == 0) {
            for (int k = 0; k < 2; k++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                double rad = 2.0 + RNG.nextDouble() * 14.0;
                Vec3 p = mc.player.position().add(Math.cos(ang) * rad, 0.3 + RNG.nextDouble() * 6.5, Math.sin(ang) * rad);
                boolean cyan = (k == 0);
                spawnEmber(p, new Vec3(0, 0.03 + RNG.nextDouble() * 0.03, 0), 0.14f, 34,
                        cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.24f, cyan ? 1.00f : 0.66f);
            }
        }

        if (clientTickCounter % 3 == 0) {
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();
            for (Player pl : mc.level.players()) {
                if (!pl.isAlive() || pl.isInvisible()) continue;
                if (mc.player != null && pl.distanceToSqr(mc.player) > 2304.0) continue;
                boolean isLocalFirst = (pl == mc.player && firstPerson);

                boolean hasHat = ArcaneEquipmentHelper.hasWizardHat(pl);
                boolean hasCloak = ArcaneEquipmentHelper.hasArchmageCloak(pl);
                boolean hasZephyr = ArcaneEquipmentHelper.hasZephyrBoots(pl);

                boolean hasDeathH = ArcaneEquipmentHelper.hasAshenCrown(pl);
                boolean hasDeathC = ArcaneEquipmentHelper.hasAshenShroud(pl);
                boolean hasSeraphH = ArcaneEquipmentHelper.hasSeraphHalo(pl);
                boolean hasSeraphC = ArcaneEquipmentHelper.hasSeraphCuirass(pl);
                boolean hasAstralH = ArcaneEquipmentHelper.hasAstralDiadem(pl);
                boolean hasAstralC = ArcaneEquipmentHelper.hasAstralMantle(pl);
                boolean hasGlacialH = ArcaneEquipmentHelper.hasGlacialVisor(pl);
                boolean hasGlacialC = ArcaneEquipmentHelper.hasGlacialPlate(pl);

                if (!hasHat && !hasCloak && !hasZephyr
                        && !hasDeathH && !hasDeathC && !hasSeraphH && !hasSeraphC
                        && !hasAstralH && !hasAstralC && !hasGlacialH && !hasGlacialC) continue;

                if (hasZephyr) {
                    double hSpd = Math.hypot(pl.getX() - pl.xo, pl.getZ() - pl.zo);
                    if (hSpd > 0.08 || !pl.onGround()) {
                        Vec3 zp = pl.position().add((RNG.nextDouble() - 0.5) * 0.5, 0.14, (RNG.nextDouble() - 0.5) * 0.5);
                        boolean gold = RNG.nextBoolean();
                        spawnEmber(zp, new Vec3(0, 0.03, 0), 0.085f, 16,
                                gold ? 1.00f : 0.44f, gold ? 0.88f : 0.90f, gold ? 0.42f : 1.00f);
                    }
                }

                // Адаптивный цвет под активную школу Гримуара в руке (или королевский фиолетово-золотой по умолчанию)
                ItemStack grim = ClientInputHandler.findHeldGrimoire(pl);
                MagicSchool sch = !grim.isEmpty() ? GrimoireItem.getData(grim).getSchool() : MagicSchool.NONE;
                float ar = sch != MagicSchool.NONE ? sch.getR() : 0.72f;
                float ag = sch != MagicSchool.NONE ? sch.getG() : 0.44f;
                float ab = sch != MagicSchool.NONE ? sch.getB() : 1.00f;

                if (hasHat && !isLocalFirst && clientTickCounter % 6 == 0) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double rad = 0.35 + RNG.nextDouble() * 0.42;
                    Vec3 hp = pl.position().add(Math.cos(ang) * rad, pl.getBbHeight() + 0.38 + RNG.nextDouble() * 0.45, Math.sin(ang) * rad);
                    boolean gold = RNG.nextBoolean();
                    spawnEmber(hp, new Vec3(0, 0.028, 0), 0.085f, 22,
                            gold ? 1.00f : ar, gold ? 0.90f : ag, gold ? 0.48f : ab);
                }

                if (hasCloak) {
                    double hSpd = Math.hypot(pl.getX() - pl.xo, pl.getZ() - pl.zo);
                    if (hSpd > 0.06 || !pl.onGround() || (clientTickCounter % 9 == 0 && !isLocalFirst)) {
                        double yaw = Math.toRadians(pl.yBodyRot);
                        double backX = Math.sin(yaw);
                        double backZ = -Math.cos(yaw);
                        double side = (RNG.nextDouble() - 0.5) * 0.75;
                        Vec3 cp = pl.position().add(backX * 0.48 - backZ * side, 0.25 + RNG.nextDouble() * 0.95, backZ * 0.48 + backX * side);
                        boolean cyan = RNG.nextInt(3) == 0;
                        spawnEmber(cp, new Vec3(backX * 0.02, 0.025 + RNG.nextDouble() * 0.02, backZ * 0.02),
                                0.09f, 20,
                                cyan ? 0.52f : ar, cyan ? 0.94f : ag, cyan ? 1.00f : ab);
                    }
                }

                // === 4 НОВЫХ 3D-КОМПЛЕКТА МАГИЧЕСКОЙ ОДЕЖДЫ: ЖИВЫЕ ЧАСТИЦЫ И ШЛЕЙФЫ! ===
                double hSpdAll = Math.hypot(pl.getX() - pl.xo, pl.getZ() - pl.zo);
                double bodyYawRad = Math.toRadians(pl.yBodyRot);
                double bX = Math.sin(bodyYawRad);
                double bZ = -Math.cos(bodyYawRad);

                // 1. Повелитель Смерти: холодный призрачно-пепельный дымок с короны и шлейф чёрного пепла за мантией!
                if (hasDeathH && !isLocalFirst && clientTickCounter % 5 == 0) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    Vec3 hp = pl.position().add(Math.cos(ang) * 0.42, pl.getBbHeight() + 0.30 + RNG.nextDouble() * 0.35, Math.sin(ang) * 0.42);
                    boolean pale = RNG.nextBoolean();
                    spawnEmber(hp, new Vec3(0, 0.035, 0), 0.085f, 20,
                            pale ? 0.84f : 0.20f, pale ? 0.92f : 0.24f, pale ? 1.00f : 0.32f);
                }
                if (hasDeathC && (hSpdAll > 0.05 || !pl.onGround() || (clientTickCounter % 7 == 0 && !isLocalFirst))) {
                    double side = (RNG.nextDouble() - 0.5) * 0.78;
                    Vec3 cp = pl.position().add(bX * 0.46 - bZ * side, 0.22 + RNG.nextDouble() * 0.95, bZ * 0.46 + bX * side);
                    boolean pale = RNG.nextInt(3) == 0;
                    spawnEmber(cp, new Vec3(bX * 0.02, 0.03 + RNG.nextDouble() * 0.02, bZ * 0.02), 0.095f, 22,
                            pale ? 0.86f : 0.16f, pale ? 0.94f : 0.20f, pale ? 1.00f : 0.28f);
                }

                // 2. Солнечный Серафим: золотые солнечные искры от нимба и лазурно-золотой шлейф крыльев!
                if (hasSeraphH && !isLocalFirst && clientTickCounter % 5 == 0) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    Vec3 hp = pl.position().add(Math.cos(ang) * 0.48, pl.getBbHeight() + 0.25 + RNG.nextDouble() * 0.40, Math.sin(ang) * 0.48);
                    boolean az = RNG.nextInt(3) == 0;
                    spawnEmber(hp, new Vec3(0, 0.028, 0), 0.085f, 20,
                            az ? 0.46f : 1.00f, az ? 0.92f : 0.88f, az ? 1.00f : 0.38f);
                }
                if (hasSeraphC && (hSpdAll > 0.05 || !pl.onGround() || (clientTickCounter % 7 == 0 && !isLocalFirst))) {
                    double side = (RNG.nextDouble() - 0.5) * 1.15;
                    Vec3 cp = pl.position().add(bX * 0.52 - bZ * side, 0.55 + RNG.nextDouble() * 0.95, bZ * 0.52 + bX * side);
                    boolean white = RNG.nextBoolean();
                    spawnEmber(cp, new Vec3(bX * 0.025, -0.015 + RNG.nextDouble() * 0.03, bZ * 0.025), 0.09f, 22,
                            white ? 1.00f : 1.00f, white ? 0.98f : 0.84f, white ? 0.92f : 0.34f);
                }

                // 3. Звёздный Оракул: золотые и аметистовые звёздочки вокруг шляпы и звёздный след кимоно!
                if (hasAstralH && !isLocalFirst && clientTickCounter % 5 == 0) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    Vec3 hp = pl.position().add(Math.cos(ang) * 0.52, pl.getBbHeight() + 0.45 + RNG.nextDouble() * 0.45, Math.sin(ang) * 0.52);
                    boolean gold = RNG.nextBoolean();
                    spawnEmber(hp, new Vec3(0, 0.025, 0), 0.085f, 22,
                            gold ? 1.00f : 0.72f, gold ? 0.88f : 0.42f, gold ? 0.40f : 1.00f);
                }
                if (hasAstralC && (hSpdAll > 0.05 || !pl.onGround() || (clientTickCounter % 7 == 0 && !isLocalFirst))) {
                    double side = (RNG.nextDouble() - 0.5) * 0.80;
                    Vec3 cp = pl.position().add(bX * 0.48 - bZ * side, 0.24 + RNG.nextDouble() * 0.95, bZ * 0.48 + bX * side);
                    boolean gold = RNG.nextInt(3) == 0;
                    spawnEmber(cp, new Vec3(bX * 0.02, 0.028, bZ * 0.02), 0.09f, 22,
                            gold ? 1.00f : 0.62f, gold ? 0.86f : 0.36f, gold ? 0.38f : 1.00f);
                }

                // 4. Ледниковый Архимаг: морозные снежинки и ледяной пар вокруг капюшона и зимней шубы!
                if (hasGlacialH && !isLocalFirst && clientTickCounter % 5 == 0) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    Vec3 hp = pl.position().add(Math.cos(ang) * 0.45, pl.getBbHeight() + 0.25 + RNG.nextDouble() * 0.38, Math.sin(ang) * 0.45);
                    spawnEmber(hp, new Vec3(0, -0.015, 0), 0.085f, 22, 0.54f, 0.94f, 1.00f);
                }
                if (hasGlacialC && (hSpdAll > 0.05 || !pl.onGround() || (clientTickCounter % 7 == 0 && !isLocalFirst))) {
                    double side = (RNG.nextDouble() - 0.5) * 0.85;
                    Vec3 cp = pl.position().add(bX * 0.46 - bZ * side, 0.20 + RNG.nextDouble() * 1.00, bZ * 0.46 + bX * side);
                    boolean snow = RNG.nextBoolean();
                    spawnEmber(cp, new Vec3(bX * 0.02, -0.012, bZ * 0.02), 0.09f, 24,
                            snow ? 0.92f : 0.38f, snow ? 0.98f : 0.88f, 1.00f);
                }
            }
        }

        if (clientTickCounter % 4 == 0) {
            for (ClientFreezeManager.ClientFrozenEntity fe : ClientFreezeManager.getFrozenEntities()) {
                Entity ent = mc.level.getEntity(fe.entityId);
                if (ent instanceof LivingEntity living && living.isAlive()) {
                    double rad = Math.max(0.55, living.getBbWidth() * 0.75);
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    Vec3 p = living.position().add(Math.cos(ang) * rad, RNG.nextDouble() * living.getBbHeight(), Math.sin(ang) * rad);
                    spawnEmber(p, new Vec3(0, 0.025, 0), 0.09f, 18, 0.65f, 0.94f, 1.0f);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ModShaders.FIRE_PLASMA == null || ModShaders.FROST_CRYSTAL == null || ModShaders.ASH_SMOKE == null || ModShaders.SLIME_GEL == null
                || ModShaders.GRAVITY_WARP == null || ModShaders.EVENT_HORIZON == null
                || ModShaders.CLOUD_FLUFF == null || ModShaders.STORM_BOLT == null || ModShaders.SUN_RAYS == null
                || ModShaders.EARTH_STONE == null || ModShaders.SEISMIC_CRACK == null
                || ModShaders.VOID_RIFT == null || ModShaders.VOID_TEAR == null || ModShaders.VOID_DIMENSION == null || ModShaders.VOID_FLOOR == null
                || ModShaders.STAR_LIGHT == null || ModShaders.CONSTELLATION == null || ModShaders.STAR_NEBULA == null
                || ModShaders.RUNE_GLYPH == null || ModShaders.GOLEM_FORGE == null || ModShaders.LIGHTNING_ARC == null || ModShaders.ILLUSION_PRISM == null || ModShaders.MIND_EYE == null || ModShaders.BLOOD_CRIMSON == null || ModShaders.NECRO_SOUL == null || ModShaders.STORM_CLOUD == null || ModShaders.AURORA_ICE == null || ModShaders.AURORA_SKY == null || ModShaders.PHOENIX_FLAME == null || ModShaders.MOLTEN_CRUST == null || ModShaders.FLAME_WALL == null
                || ModShaders.MAGIC_RING == null || ModShaders.EMBER_GLOW == null) {
            ALTAR_AURAS.clear();
            ICE_HOURGLASSES.clear();
            return;
        }

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        float timeSec = (clientTickCounter + partialTick) / 20.0f;
        Camera camera = event.getCamera();
        Vec3 camPos = camera.getPosition();
        Quaternionf camRot = new Quaternionf(camera.rotation());
        activeCamRot = camRot;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        // 0. Бескрайний Космос Измерения Пустоты (если игрок внутри разлома — скрывает обычный мир на 100%!)
        renderVoidDimensionEnvironment(poseStack, camPos, partialTick, timeSec);
        renderDiamondPrisonEnvironment(poseStack, camPos, partialTick, timeSec);

        // 1. Ауры Алтарей
        if (!ALTAR_AURAS.isEmpty()) {
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (AltarAuraEntry aura : ALTAR_AURAS) {
                Vec3 base = new Vec3(aura.pos.getX() + 0.5, aura.pos.getY() + 0.85, aura.pos.getZ() + 0.5);
                float baseRadius = aura.hasGrimoire ? 1.25f : 0.82f;
                float alpha = aura.hasGrimoire ? 0.92f : 0.45f;
                VfxMeshBuilder.drawMagicRing(poseStack, base, new Vec3(0, 1, 0), baseRadius,
                        timeSec * 0.7f, aura.r, aura.g, aura.b, alpha);
                if (aura.hasGrimoire) {
                    VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.52, 0), new Vec3(0, 1, 0), 0.72f,
                            -timeSec * 1.4f, Math.min(1f, aura.r + 0.2f), Math.min(1f, aura.g + 0.2f), Math.min(1f, aura.b + 0.2f), 0.78f);
                }
            }
            VfxMeshBuilder.endAdditive();
            ALTAR_AURAS.clear();
        }
        renderQueuedHourglasses(poseStack, camPos, timeSec);

        // 2. 3D хрустальные ледяные глыбы вокруг замороженных существ
        renderFrozenCages(poseStack, partialTick, timeSec);
        renderSlimeStatuses(poseStack, partialTick, timeSec);
        renderZeroGHalos(poseStack, partialTick, timeSec);
        renderAshStatuses(poseStack, partialTick, timeSec);
        renderCloudStatuses(poseStack, camPos, partialTick, timeSec);
        renderEarthStatuses(poseStack, partialTick, timeSec);
        renderVoidStatuses(poseStack, partialTick, timeSec);
        renderStarStatuses(poseStack, camPos, partialTick, timeSec);
        renderRuneAndGolemStatuses(poseStack, camPos, partialTick, timeSec);
        renderLightningStatuses(poseStack, camPos, partialTick, timeSec);
        renderIllusionStatuses(poseStack, camPos, partialTick, timeSec);
        renderDeathStatuses(poseStack, camPos, partialTick, timeSec);
        renderAstralPlaneEnvironment(poseStack, camPos, partialTick, timeSec);
        renderArchmageEquipmentAuras(poseStack, partialTick, timeSec);

        // 3. Все активные эффекты заклинаний
        for (VfxEffect effect : EFFECTS) {
            effect.render(poseStack, camPos, partialTick, timeSec);
        }

        // 4. Потоковые искры / кристаллы инея
        if (!EMBERS.isEmpty()) {
            VfxMeshBuilder.beginAdditive(ModShaders.EMBER_GLOW);
            Matrix4f mat = poseStack.last().pose();
            BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (Ember e : EMBERS) {
                float life = (e.age + partialTick) / e.maxAge;
                float fade = Math.max(0f, 1f - life * life);
                Vec3 pos = e.prevPos.lerp(e.pos, partialTick);
                VfxMeshBuilder.addBillboardQuad(bb, mat, pos, camRot, e.size * (0.4f + 0.6f * fade),
                        e.r, e.g, e.b, fade);
            }
            VfxMeshBuilder.flush(bb);
            VfxMeshBuilder.endAdditive();
        }

        poseStack.popPose();
    }

    private static void renderFrozenCages(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var frozenList = ClientFreezeManager.getFrozenEntities();
        if (frozenList.isEmpty()) return;

        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        for (ClientFreezeManager.ClientFrozenEntity fe : frozenList) {
            Entity ent = mc.level.getEntity(fe.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(partialTick).add(0, 0.06, 0);
            float r = Math.max(0.90f, living.getBbWidth() * 1.32f);
            float fadeOut = Math.min(1.0f, fe.remainingTicks / 8.0f);
            VfxMeshBuilder.drawMagicRing(poseStack, base, new Vec3(0, 1, 0), r,
                    timeSec * 0.85f, 0.24f, 0.88f, 1.0f, 0.82f * fadeOut);
        }
        VfxMeshBuilder.endAdditive();

        VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
        for (ClientFreezeManager.ClientFrozenEntity fe : frozenList) {
            Entity ent = mc.level.getEntity(fe.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(partialTick).add(0, 0.08, 0);
            float r = Math.max(1.00f, living.getBbWidth() * 1.45f);
            float fadeOut = Math.min(1.0f, fe.remainingTicks / 8.0f);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, base, new Vec3(0, 1, 0), r,
                    -timeSec * 0.45f + fe.entityId, 0.68f, 0.97f, 1.0f, 0.84f * fadeOut);
        }
        VfxMeshBuilder.endAdditive();

        VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
        for (ClientFreezeManager.ClientFrozenEntity fe : frozenList) {
            Entity ent = mc.level.getEntity(fe.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(partialTick);
            float w = Math.max(0.62f, living.getBbWidth() * 0.84f);
            float h = Math.max(1.40f, living.getBbHeight() * 1.30f);
            float fadeOut = Math.min(1.0f, fe.remainingTicks / 8.0f);
            float yawSeed = (fe.entityId * 1.13f) % 6.28f;

            VfxMeshBuilder.drawIceCluster(poseStack, base.add(0, -0.06, 0),
                    w * 1.65f, h * 0.49f, yawSeed, 0.04f, -0.03f, 4,
                    0.62f, 0.94f, 1.0f, 0.62f * fadeOut);
        }
        VfxMeshBuilder.endAdditive();
    }

    private record AltarAuraEntry(BlockPos pos, boolean hasGrimoire, float r, float g, float b) {}

    private static class Ember {
        Vec3 prevPos, pos, vel;
        float size, r, g, b;
        int age = 0, maxAge;

        Ember(Vec3 pos, Vec3 vel, float size, int maxAge, float r, float g, float b) {
            this.prevPos = pos;
            this.pos = pos;
            this.vel = vel;
            this.size = size;
            this.maxAge = maxAge;
            this.r = r;
            this.g = g;
            this.b = b;
        }

        boolean tick() {
            prevPos = pos;
            double curlX = Math.sin(pos.y * 3.1 + age * 0.4) * 0.012;
            double curlZ = Math.cos(pos.x * 3.1 + age * 0.4) * 0.012;
            vel = vel.scale(0.95).add(curlX, 0.008, curlZ);
            pos = pos.add(vel);
            return ++age < maxAge;
        }
    }

    private interface VfxEffect {
        boolean tick();
        void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec);
    }

    // -------------------------------------------------------------------------
    // SHARED SIGIL & ALTAR RITUAL
    // -------------------------------------------------------------------------

    private static class CastSigilEffect implements VfxEffect {
        final Vec3 origin, normal;
        final float maxScale;
        final int schoolMode; // 0=FIRE, 1=ICE, 2=SLIME
        int age = 0;

        CastSigilEffect(Vec3 origin, Vec3 normal, float scale, int schoolMode) {
            this.origin = origin;
            this.normal = normal.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : normal.normalize();
            this.maxScale = scale;
            this.schoolMode = schoolMode;
        }

        @Override public boolean tick() { return ++age < 20; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 20f;
            float alpha = Math.min(1f, (float) Math.sin(t * Math.PI) * 1.15f);
            float radius = (0.35f + 0.95f * (1f - (1f - t) * (1f - t))) * maxScale;
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            if (schoolMode == 1) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.5f, 0.25f, 0.85f, 1.0f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.65f, -t * 4.2f, 0.80f, 0.97f, 1.0f, alpha * 0.85f);
            } else if (schoolMode == 2) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.5f, 0.20f, 0.96f, 0.42f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.65f, -t * 4.2f, 0.72f, 1.0f, 0.62f, alpha * 0.85f);
            } else if (schoolMode == 3) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.6f, 0.68f, 0.32f, 1.0f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.68f, -t * 4.5f, 1.0f, 0.88f, 0.66f, alpha * 0.90f);
            } else if (schoolMode == 4) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.4f, 0.92f, 0.42f, 0.18f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.66f, -t * 4.0f, 0.65f, 0.60f, 0.62f, alpha * 0.85f);
            } else if (schoolMode == 5) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.3f, 0.74f, 0.90f, 1.00f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.68f, -t * 4.1f, 1.00f, 0.94f, 0.72f, alpha * 0.90f);
            } else if (schoolMode == 6) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.1f, 0.88f, 0.64f, 0.24f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.68f, -t * 3.8f, 1.00f, 0.86f, 0.42f, alpha * 0.90f);
            } else if (schoolMode == 7) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 3.2f, 1.00f, 0.16f, 0.54f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.66f, -t * 5.2f, 0.34f, 0.96f, 1.00f, alpha * 0.92f);
            } else if (schoolMode == 8) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.8f, 1.00f, 0.86f, 0.36f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.68f, -t * 4.6f, 0.36f, 0.78f, 1.00f, alpha * 0.92f);
            } else if (schoolMode == 9) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.6f, 0.22f, 0.96f, 0.69f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.68f, -t * 4.4f, 1.00f, 0.88f, 0.38f, alpha * 0.92f);
            } else if (schoolMode == 10) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.2f, 0.92f, 0.60f, 0.28f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.68f, -t * 3.8f, 0.30f, 0.92f, 1.00f, alpha * 0.92f);
            } else if (schoolMode == 11) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 3.4f, 0.22f, 0.86f, 1.00f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.20)), normal, radius * 0.66f, -t * 5.2f, 0.82f, 0.72f, 1.00f, alpha * 0.95f);
            } else if (schoolMode == 12) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.8f, 0.92f, 0.38f, 1.00f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.68f, -t * 4.4f, 0.36f, 0.96f, 1.00f, alpha * 0.94f);
            } else if (schoolMode == 13) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.2f, 0.78f, 0.86f, 0.96f, alpha * 0.90f);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.64f, -t * 3.4f, 0.32f, 0.38f, 0.48f, alpha * 0.88f);
            } else if (schoolMode == 14) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.6f, 1.00f, 0.88f, 0.38f, alpha * 0.95f);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.66f, -t * 4.0f, 0.46f, 0.92f, 1.00f, alpha * 0.92f);
            } else if (schoolMode == 15) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.4f, 0.44f, 0.94f, 1.00f, alpha * 0.95f);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.66f, -t * 3.8f, 0.92f, 0.99f, 1.00f, alpha * 0.94f);
            } else if (schoolMode == 16) {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.8f, 1.00f, 0.36f, 0.06f, alpha * 0.96f);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.66f, -t * 4.4f, 1.00f, 0.88f, 0.34f, alpha * 0.95f);
            } else {
                VfxMeshBuilder.drawMagicRing(poseStack, origin, normal, radius, t * 2.5f, 1.0f, 0.55f, 0.12f, alpha);
                VfxMeshBuilder.drawMagicRing(poseStack, origin.add(normal.scale(0.18)), normal, radius * 0.65f, -t * 4.2f, 1.0f, 0.9f, 0.45f, alpha * 0.85f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class AltarRitualEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        final int schoolMode;
        int age = 0;

        AltarRitualEffect(Vec3 center, float scale, int schoolMode) {
            this.center = center;
            this.scale = scale;
            this.schoolMode = schoolMode;
            float r = schoolMode == 1 ? 0.45f : (schoolMode == 2 ? 0.25f : (schoolMode == 3 ? 0.76f : (schoolMode == 4 ? 0.92f : (schoolMode == 5 ? 0.82f : (schoolMode == 6 ? 0.90f : (schoolMode == 7 ? 1.00f : (schoolMode == 8 ? 1.00f : (schoolMode == 9 ? 0.22f : (schoolMode == 10 ? 0.92f : (schoolMode == 11 ? 0.24f : (schoolMode == 12 ? 0.92f : (schoolMode == 13 ? 0.78f : (schoolMode == 14 ? 1.00f : (schoolMode == 15 ? 0.44f : (schoolMode == 16 ? 1.00f : 1.0f)))))))))))))));
            float g = schoolMode == 1 ? 0.92f : (schoolMode == 2 ? 0.98f : (schoolMode == 3 ? 0.42f : (schoolMode == 4 ? 0.46f : (schoolMode == 5 ? 0.94f : (schoolMode == 6 ? 0.66f : (schoolMode == 7 ? 0.16f : (schoolMode == 8 ? 0.86f : (schoolMode == 9 ? 0.96f : (schoolMode == 10 ? 0.60f : (schoolMode == 11 ? 0.86f : (schoolMode == 12 ? 0.38f : (schoolMode == 13 ? 0.86f : (schoolMode == 14 ? 0.90f : (schoolMode == 15 ? 0.94f : (schoolMode == 16 ? 0.42f : 0.72f)))))))))))))));
            float b = schoolMode == 1 ? 1.0f  : (schoolMode == 2 ? 0.42f : (schoolMode == 3 ? 1.0f  : (schoolMode == 4 ? 0.24f : (schoolMode == 5 ? 1.00f : (schoolMode == 6 ? 0.26f : (schoolMode == 7 ? 0.54f : (schoolMode == 8 ? 0.36f : (schoolMode == 9 ? 0.69f : (schoolMode == 10 ? 0.30f : (schoolMode == 11 ? 1.00f : (schoolMode == 12 ? 1.00f : (schoolMode == 13 ? 0.96f : (schoolMode == 14 ? 0.44f : (schoolMode == 15 ? 1.00f : (schoolMode == 16 ? 0.10f : 0.20f)))))))))))))));
            for (int i = 0; i < 36; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0, spd = 0.08 + RNG.nextDouble() * 0.16;
                spawnEmber(center.add(Math.cos(ang) * 0.4, 0, Math.sin(ang) * 0.4),
                        new Vec3(Math.cos(ang) * spd, 0.14 + RNG.nextDouble() * 0.18, Math.sin(ang) * spd),
                        0.13f, 24 + RNG.nextInt(16), r, g, b);
            }
        }

        @Override public boolean tick() { return ++age < 44; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 44f, alpha = (float) Math.sin(t * Math.PI);
            float r = schoolMode == 1 ? 0.30f : (schoolMode == 2 ? 0.20f : (schoolMode == 3 ? 0.72f : (schoolMode == 4 ? 0.90f : (schoolMode == 5 ? 0.78f : (schoolMode == 6 ? 0.88f : (schoolMode == 7 ? 1.00f : (schoolMode == 8 ? 1.00f : (schoolMode == 9 ? 0.22f : (schoolMode == 10 ? 0.92f : (schoolMode == 11 ? 0.24f : (schoolMode == 12 ? 0.92f : (schoolMode == 13 ? 0.78f : (schoolMode == 14 ? 1.00f : (schoolMode == 15 ? 0.44f : (schoolMode == 16 ? 1.00f : 1.0f)))))))))))))));
            float g = schoolMode == 1 ? 0.86f : (schoolMode == 2 ? 0.96f : (schoolMode == 3 ? 0.36f : (schoolMode == 4 ? 0.44f : (schoolMode == 5 ? 0.92f : (schoolMode == 6 ? 0.64f : (schoolMode == 7 ? 0.16f : (schoolMode == 8 ? 0.84f : (schoolMode == 9 ? 0.95f : (schoolMode == 10 ? 0.60f : (schoolMode == 11 ? 0.86f : (schoolMode == 12 ? 0.42f : (schoolMode == 13 ? 0.84f : (schoolMode == 14 ? 0.88f : (schoolMode == 15 ? 0.94f : (schoolMode == 16 ? 0.40f : 0.65f)))))))))))))));
            float b = schoolMode == 1 ? 1.0f  : (schoolMode == 2 ? 0.42f : (schoolMode == 3 ? 1.0f  : (schoolMode == 4 ? 0.22f : (schoolMode == 5 ? 1.00f : (schoolMode == 6 ? 0.24f : (schoolMode == 7 ? 0.54f : (schoolMode == 8 ? 0.38f : (schoolMode == 9 ? 0.68f : (schoolMode == 10 ? 0.30f : (schoolMode == 11 ? 1.00f : (schoolMode == 12 ? 1.00f : (schoolMode == 13 ? 0.95f : (schoolMode == 14 ? 0.42f : (schoolMode == 15 ? 1.00f : (schoolMode == 16 ? 0.08f : 0.15f)))))))))))))));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.2 + t * 2.4, 0), new Vec3(0, 1, 0),
                    (1.2f + 1.8f * t) * scale, timeSec * 3.5f, r, g, b, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.8f + 2.4f * t) * scale, -timeSec * 4.5f, Math.min(1f, r + 0.4f), Math.min(1f, g + 0.1f), Math.min(1f, b + 0.3f), alpha * 0.85f);
            VfxMeshBuilder.endAdditive();

            var shader = schoolMode == 1 ? ModShaders.FROST_CRYSTAL : (schoolMode == 2 ? ModShaders.SLIME_GEL : (schoolMode == 3 ? ModShaders.GRAVITY_WARP : (schoolMode == 4 ? ModShaders.ASH_SMOKE : (schoolMode == 5 ? ModShaders.CLOUD_FLUFF : (schoolMode == 6 ? ModShaders.EARTH_STONE : (schoolMode == 7 ? ModShaders.VOID_RIFT : (schoolMode == 8 ? ModShaders.STAR_LIGHT : (schoolMode == 9 ? ModShaders.RUNE_GLYPH : (schoolMode == 10 ? ModShaders.GOLEM_FORGE : (schoolMode == 11 ? ModShaders.LIGHTNING_ARC : (schoolMode == 12 ? ModShaders.ILLUSION_PRISM : (schoolMode == 13 ? ModShaders.BLOOD_CRIMSON : (schoolMode == 14 ? ModShaders.STORM_CLOUD : (schoolMode == 15 ? ModShaders.AURORA_ICE : (schoolMode == 16 ? ModShaders.PHOENIX_FLAME : ModShaders.FIRE_PLASMA)))))))))))))));
            VfxMeshBuilder.beginAdditive(shader);
            VfxMeshBuilder.drawVortexFunnel(poseStack, center.add(0, -0.35, 0), 3.6f * scale,
                    0.35f * scale, 1.15f * scale, timeSec * 1.5f, r, g, b, alpha * 0.75f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center.add(0, 0.35, 0), (0.35f + 0.55f * alpha) * scale,
                    10, 14, timeSec * 2.0f, Math.min(1f, r + 0.35f), 0.98f, Math.min(1f, b + 0.35f), alpha * 0.9f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // -------------------------------------------------------------------------
    // FIRE SCHOOL VFX
    // -------------------------------------------------------------------------

    private static class SolarLanceEffect implements VfxEffect {
        Vec3 prevPos, pos;
        final Vec3 vel, uAxis, vAxis;
        final List<Vec3> centerTrail = new ArrayList<>(), spiralTrailA = new ArrayList<>(), spiralTrailB = new ArrayList<>();
        int age = 0;

        SolarLanceEffect(Vec3 start, Vec3 velocity) {
            this.prevPos = start;
            this.pos = start;
            this.vel = velocity;
            Vec3 dir = velocity.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.uAxis = dir.cross(ref).normalize();
            this.vAxis = dir.cross(uAxis).normalize();
            centerTrail.add(start);
            spiralTrailA.add(start);
            spiralTrailB.add(start);
        }

        @Override
        public boolean tick() {
            prevPos = pos;
            pos = pos.add(vel);
            age++;
            for (int sub = 1; sub <= 3; sub++) {
                double f = sub / 3.0;
                Vec3 p = prevPos.lerp(pos, f);
                double angle = (age + f) * 1.45;
                Vec3 offset = uAxis.scale(Math.cos(angle) * 0.28).add(vAxis.scale(Math.sin(angle) * 0.28));
                centerTrail.add(p);
                spiralTrailA.add(p.add(offset));
                spiralTrailB.add(p.subtract(offset));
            }
            while (centerTrail.size() > 36) centerTrail.remove(0);
            while (spiralTrailA.size() > 32) spiralTrailA.remove(0);
            while (spiralTrailB.size() > 32) spiralTrailB.remove(0);
            for (int i = 0; i < 3; i++) {
                spawnEmber(pos, new Vec3((RNG.nextDouble() - 0.5) * 0.16, (RNG.nextDouble() - 0.5) * 0.16, (RNG.nextDouble() - 0.5) * 0.16),
                        0.11f + RNG.nextFloat() * 0.08f, 12 + RNG.nextInt(10), 1.0f, 0.65f, 0.18f);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 46;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 interp = prevPos.lerp(pos, partialTick);
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawRibbon(poseStack, centerTrail, camPos, 0.26f, 1.0f, 0.72f, 0.22f, 0.95f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailA, camPos, 0.14f, 1.0f, 0.45f, 0.08f, 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, spiralTrailB, camPos, 0.14f, 1.0f, 0.90f, 0.40f, 0.85f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.34f, 10, 14, -timeSec * 2.5f, 1.0f, 0.95f, 0.7f, 1.0f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, interp, 0.56f, 10, 14, timeSec * 1.8f, 1.0f, 0.42f, 0.06f, 0.65f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class SolarImpactEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        SolarImpactEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 42; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.3) * Math.PI, spd = 0.20 + RNG.nextDouble() * 0.42;
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.12, Math.sin(th) * Math.cos(phi) * spd),
                        0.14f + RNG.nextFloat() * 0.12f, 18 + RNG.nextInt(18), 1.0f, 0.55f + RNG.nextFloat() * 0.35f, 0.12f);
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.5f + 2.8f * ease) * scale, 12, 18, timeSec * 2.2f, 1.0f, 0.48f, 0.08f, alpha * 0.9f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.35f + 1.7f * ease) * scale, 10, 14, -timeSec * 3.0f, 1.0f, 0.95f, 0.65f, alpha);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            float ringRad = (0.6f + 3.6f * ease) * scale;
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), ringRad, t * 3.0f, 1.0f, 0.60f, 0.15f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.4, 0.85, 0.3), ringRad * 0.82f, -t * 4.5f, 1.0f, 0.85f, 0.35f, alpha * 0.75f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class InfernoVortexEffect implements VfxEffect {
        final Vec3 base;
        int age = 0;

        InfernoVortexEffect(Vec3 base) { this.base = base; }

        @Override
        public boolean tick() {
            age++;
            if (age < 72) {
                for (int i = 0; i < 4; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, rad = 0.6 + RNG.nextDouble() * 2.2;
                    spawnEmber(base.add(Math.cos(ang) * rad, RNG.nextDouble() * 1.2, Math.sin(ang) * rad),
                            new Vec3(-Math.sin(ang) * 0.25, 0.24 + RNG.nextDouble() * 0.18, Math.cos(ang) * 0.25),
                            0.14f + RNG.nextFloat() * 0.10f, 20 + RNG.nextInt(16), 1.0f, 0.55f + RNG.nextFloat() * 0.35f, 0.10f);
                }
            }
            return age < 84;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float env = Math.max(0f, Math.min(Math.min(1f, (age + partialTick) / 10f), Math.min(1f, (84f - (age + partialTick)) / 14f)));
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 4.4f * env, timeSec * 1.6f, 1.0f, 0.45f, 0.08f, env * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.25, 0), new Vec3(0, 1, 0), 2.8f * env, -timeSec * 2.8f, 1.0f, 0.85f, 0.35f, env * 0.85f);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 6.2f * env, 0), new Vec3(0, 1, 0), 3.3f * env, timeSec * 2.2f, 1.0f, 0.52f, 0.10f, env * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.8f * env, 0.55f, 2.75f, timeSec, 1.0f, 0.46f, 0.08f, env * 0.72f);
            VfxMeshBuilder.drawVortexFunnel(poseStack, base, 6.2f * env, 0.28f, 1.35f, -timeSec * 1.4f, 1.0f, 0.92f, 0.55f, env * 0.68f);
            for (int rIdx = 0; rIdx < 6; rIdx++) {
                List<Vec3> pts = new ArrayList<>(26);
                double phaseOffset = (Math.PI * 2.0 * rIdx) / 6.0 + timeSec * 4.2;
                for (int s = 0; s <= 24; s++) {
                    float f = s / 24.0f;
                    double rad = (0.75 + 2.65 * Math.pow(f, 1.35)) * env, ang = phaseOffset + f * 6.8;
                    pts.add(new Vec3(base.x + Math.sin(timeSec * 3.0 + f * 3.5) * 0.32 * f + Math.cos(ang) * rad,
                            base.y + f * 7.2 * env, base.z + Math.cos(timeSec * 2.6 + f * 3.5) * 0.32 * f + Math.sin(ang) * rad));
                }
                boolean hot = (rIdx % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, hot ? 0.34f : 0.24f, 1.0f, hot ? 0.75f : 0.38f, hot ? 0.25f : 0.06f, env * 0.82f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class PhoenixFanEffect implements VfxEffect {
        final Vec3 origin;
        final List<Vec3> dirs = new ArrayList<>();
        final List<List<Vec3>> trails = new ArrayList<>();
        int age = 0;

        PhoenixFanEffect(Vec3 origin, Vec3 look) {
            this.origin = origin;
            Vec3 fwd = look.normalize();
            Vec3 right = fwd.cross(new Vec3(0, 1, 0));
            right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
            for (double a : new double[]{-0.52, -0.26, 0.0, 0.26, 0.52}) {
                dirs.add(fwd.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize());
                List<Vec3> tr = new ArrayList<>();
                tr.add(origin);
                trails.add(tr);
            }
        }

        @Override
        public boolean tick() {
            age++;
            for (int i = 0; i < dirs.size(); i++) {
                Vec3 tip = origin.add(dirs.get(i).scale(age * 1.15));
                trails.get(i).add(tip);
                while (trails.get(i).size() > 14) trails.get(i).remove(0);
                if (age < 15) {
                    spawnEmber(tip, new Vec3((RNG.nextDouble() - 0.5) * 0.14, 0.06 + RNG.nextDouble() * 0.08, (RNG.nextDouble() - 0.5) * 0.14),
                            0.12f, 14 + RNG.nextInt(10), 1.0f, 0.65f, 0.15f);
                }
            }
            return age < 18;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 18f, fade = Math.max(0f, 1f - t * t);
            double curDist = (age + partialTick) * 1.15;
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            for (int i = 0; i < dirs.size(); i++) {
                Vec3 d = dirs.get(i), tip = origin.add(d.scale(curDist));
                VfxMeshBuilder.drawCrescentBlade(poseStack, tip, d, 0.95f + 0.55f * t, 0.72f, 1.0f, 0.52f, 0.08f, fade * 0.95f);
                VfxMeshBuilder.drawCrescentBlade(poseStack, tip.add(0, 0.05, 0), d, 0.72f + 0.38f * t, 0.42f, 1.0f, 0.95f, 0.55f, fade);
                VfxMeshBuilder.drawRibbon(poseStack, trails.get(i), camPos, 0.18f, 1.0f, 0.68f, 0.18f, fade * 0.78f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class SupernovaRingEffect implements VfxEffect {
        final Vec3 center;
        int age = 0;

        SupernovaRingEffect(Vec3 center) {
            this.center = center;
            for (int i = 0; i < 65; i++) {
                double ang = (Math.PI * 2.0 * i) / 65.0 + RNG.nextDouble() * 0.1, spd = 0.32 + RNG.nextDouble() * 0.36;
                spawnEmber(center.add(Math.cos(ang) * 0.7, 0.25, Math.sin(ang) * 0.7),
                        new Vec3(Math.cos(ang) * spd, 0.08 + RNG.nextDouble() * 0.22, Math.sin(ang) * spd),
                        0.15f + RNG.nextFloat() * 0.10f, 20 + RNG.nextInt(16), 1.0f, 0.62f + RNG.nextFloat() * 0.32f, 0.14f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 28f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);
            float radius = 0.8f + 7.4f * ease;
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), radius, t * 2.4f, 1.0f, 0.50f, 0.08f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.28, 0), new Vec3(0, 1, 0), radius * 0.78f, -t * 3.8f, 1.0f, 0.90f, 0.42f, alpha * 0.88f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.75 + t * 1.4, 0), new Vec3(0, 1, 0), radius * 0.55f, t * 4.5f, 1.0f, 0.70f, 0.20f, alpha * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, radius * 0.92f, 0.45f, -timeSec * 3.0f, 1.0f, 0.58f, 0.12f, alpha * 0.72f);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, radius * 0.64f, 0.35f, timeSec * 4.0f, 1.0f, 0.95f, 0.60f, alpha * 0.80f);
            for (int i = 0; i < 8; i++) {
                double baseAng = (Math.PI * 2.0 * i) / 8.0 + t * 1.2;
                List<Vec3> pts = new ArrayList<>(10);
                for (int s = 0; s < 10; s++) {
                    float f = s / 9.0f;
                    double r = 0.35 + f * radius * 0.95, ang = baseAng + f * 0.55;
                    pts.add(center.add(Math.cos(ang) * r, Math.sin(f * Math.PI) * 0.85, Math.sin(ang) * r));
                }
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.26f, 1.0f, 0.75f, 0.22f, alpha * 0.75f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class BlazingDashEffect implements VfxEffect {
        final int entityId, activeDuration, totalLife;
        final List<Vec3> coreTrail = new ArrayList<>(), helixA = new ArrayList<>(), helixB = new ArrayList<>();
        final List<GateRing> gates = new ArrayList<>();
        Vec3 lastPos;
        int age = 0;

        private record GateRing(Vec3 pos, Vec3 normal, int spawnAge) {}

        BlazingDashEffect(int entityId, int activeDuration, Vec3 startPos) {
            this.entityId = entityId;
            this.activeDuration = activeDuration;
            this.totalLife = activeDuration + 18;
            this.lastPos = startPos;
            coreTrail.add(startPos);
            helixA.add(startPos);
            helixB.add(startPos);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (age <= activeDuration && mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    Vec3 cur = ent.position().add(0, 0.9, 0);
                    Vec3 move = cur.subtract(lastPos);
                    Vec3 dir = move.lengthSqr() > 1e-4 ? move.normalize() : ent.getLookAngle().normalize();
                    Vec3 ref = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    Vec3 u = dir.cross(ref).normalize(), v = dir.cross(u).normalize();
                    for (int sub = 1; sub <= 2; sub++) {
                        double f = sub / 2.0;
                        Vec3 p = lastPos.lerp(cur, f);
                        double ang = (age + f) * 1.7;
                        Vec3 off = u.scale(Math.cos(ang) * 0.55).add(v.scale(Math.sin(ang) * 0.55));
                        coreTrail.add(p);
                        helixA.add(p.add(off));
                        helixB.add(p.subtract(off));
                    }
                    if (age % 3 == 1) gates.add(new GateRing(cur, dir, age));
                    for (int i = 0; i < 4; i++) {
                        spawnEmber(cur, new Vec3((RNG.nextDouble() - 0.5) * 0.2, (RNG.nextDouble() - 0.3) * 0.16, (RNG.nextDouble() - 0.5) * 0.2),
                                0.14f, 16 + RNG.nextInt(12), 1.0f, 0.72f, 0.18f);
                    }
                    lastPos = cur;
                }
            }
            while (coreTrail.size() > 30) coreTrail.remove(0);
            while (helixA.size() > 30) helixA.remove(0);
            while (helixB.size() > 30) helixB.remove(0);
            return age < totalLife;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float fade = age <= activeDuration ? 1.0f : Math.max(0f, 1f - ((age - activeDuration + partialTick) / 18.0f));
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawRibbon(poseStack, coreTrail, camPos, 0.42f, 1.0f, 0.78f, 0.25f, fade * 0.90f);
            VfxMeshBuilder.drawRibbon(poseStack, helixA, camPos, 0.20f, 1.0f, 0.45f, 0.08f, fade * 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, helixB, camPos, 0.20f, 1.0f, 0.94f, 0.50f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            if (!gates.isEmpty()) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                for (GateRing g : gates) {
                    float gAge = (age - g.spawnAge + partialTick) / 18.0f;
                    if (gAge >= 0f && gAge < 1f) {
                        float ga = (float) Math.sin(gAge * Math.PI);
                        VfxMeshBuilder.drawMagicRing(poseStack, g.pos, g.normal, 0.85f + gAge * 0.75f, timeSec * 4.0f, 1.0f, 0.65f, 0.15f, ga * 0.85f);
                    }
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class FirePillarEffect implements VfxEffect {
        final Vec3 base;
        int age = 0;

        FirePillarEffect(Vec3 base) { this.base = base; }

        @Override
        public boolean tick() {
            age++;
            if (age < 8) {
                for (int i = 0; i < 2; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, rad = 0.5 + RNG.nextDouble() * 1.2;
                    spawnEmber(base.add(Math.cos(ang) * rad, 0.15, Math.sin(ang) * rad), new Vec3(0, 0.15, 0), 0.11f, 12, 1.0f, 0.55f, 0.12f);
                }
            } else if (age < 28) {
                for (int i = 0; i < 5; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, rad = 0.3 + RNG.nextDouble() * 1.4;
                    spawnEmber(base.add(Math.cos(ang) * rad, RNG.nextDouble() * 2.5, Math.sin(ang) * rad),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.12, 0.38 + RNG.nextDouble() * 0.32, (RNG.nextDouble() - 0.5) * 0.12),
                            0.14f + RNG.nextFloat() * 0.08f, 18 + RNG.nextInt(12), 1.0f, 0.68f + RNG.nextFloat() * 0.25f, 0.15f);
                }
            }
            return age < 34;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float ringFade = cur < 8f ? Math.min(1f, cur / 4f) : Math.max(0f, 1f - (cur - 8f) / 26f);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 2.15f, timeSec * 3.2f, 1.0f, 0.48f, 0.08f, ringFade);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.22, 0), new Vec3(0, 1, 0), 1.35f, -timeSec * 4.8f, 1.0f, 0.90f, 0.42f, ringFade * 0.85f);
            VfxMeshBuilder.endAdditive();

            if (cur >= 8f) {
                float p = (cur - 8f) / 26f, rise = Math.min(1f, (cur - 8f) / 3.5f), fade = Math.max(0f, 1f - p * p), height = 8.6f * rise;
                VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, base, height, 1.35f * (0.7f + 0.3f * fade), timeSec, 1.0f, 0.48f, 0.08f, fade * 0.82f);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, base, height * 0.94f, 0.68f * (0.7f + 0.3f * fade), -timeSec * 1.4f, 1.0f, 0.95f, 0.60f, fade * 0.95f);
                for (int rIdx = 0; rIdx < 3; rIdx++) {
                    List<Vec3> pts = new ArrayList<>(16);
                    double off = (Math.PI * 2.0 * rIdx) / 3.0 + timeSec * 7.0;
                    for (int s = 0; s <= 15; s++) {
                        float f = s / 15.0f;
                        double ang = off + f * 5.2, rad = 1.45 * (1.0 - f * 0.2);
                        pts.add(base.add(Math.cos(ang) * rad, f * height, Math.sin(ang) * rad));
                    }
                    VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.24f, 1.0f, 0.78f, 0.22f, fade * 0.85f);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class MeteorCallEffect implements VfxEffect {
        final Vec3 target, start;
        final List<List<Vec3>> cometTrails = new ArrayList<>();
        int age = 0;

        MeteorCallEffect(Vec3 target, Vec3 skyOffset) {
            this.target = target;
            this.start = target.add(skyOffset);
            for (int i = 0; i < 5; i++) {
                List<Vec3> l = new ArrayList<>();
                l.add(start);
                cometTrails.add(l);
            }
        }

        @Override
        public boolean tick() {
            age++;
            double eased = Math.pow(Math.min(1f, age / 22f), 1.45);
            Vec3 cur = start.lerp(target, eased);
            for (int i = 0; i < 5; i++) {
                double ang = age * 0.75 + (Math.PI * 2.0 * i) / 5.0, rad = (i == 0) ? 0.0 : 1.05;
                List<Vec3> tr = cometTrails.get(i);
                tr.add(cur.add(Math.cos(ang) * rad, Math.sin(ang) * rad * 0.4, Math.sin(ang) * rad));
                while (tr.size() > 20) tr.remove(0);
            }
            for (int i = 0; i < 6; i++) {
                spawnEmber(cur.add((RNG.nextDouble() - 0.5) * 2.0, (RNG.nextDouble() - 0.5) * 2.0, (RNG.nextDouble() - 0.5) * 2.0),
                        new Vec3((RNG.nextDouble() - 0.5) * 0.25, 0.15 + RNG.nextDouble() * 0.25, (RNG.nextDouble() - 0.5) * 0.25),
                        0.22f + RNG.nextFloat() * 0.12f, 16 + RNG.nextInt(12), 1.0f, 0.58f, 0.12f);
            }
            return age < 22;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = Math.min(1f, (age + partialTick) / 22f);
            Vec3 cur = start.lerp(target, Math.pow(t, 1.45));
            float pulse = 0.85f + 0.15f * (float) Math.sin(timeSec * 14.0);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.1, 0), new Vec3(0, 1, 0), 6.2f * (0.4f + 0.6f * t),
                    timeSec * 2.0f, 1.0f, 0.35f, 0.06f, 0.92f * pulse);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.25, 0), new Vec3(0, 1, 0), 3.9f * (1.2f - 0.35f * t),
                    -timeSec * 3.8f, 1.0f, 0.88f, 0.38f, 0.88f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            for (int i = 0; i < cometTrails.size(); i++) {
                VfxMeshBuilder.drawRibbon(poseStack, cometTrails.get(i), camPos, i == 0 ? 0.95f : 0.42f,
                        1.0f, i % 2 == 0 ? 0.68f : 0.36f, i % 2 == 0 ? 0.18f : 0.05f, 0.88f);
            }
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 1.55f, 12, 18, timeSec * 3.0f, 1.0f, 0.42f, 0.06f, 0.90f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 1.05f, 10, 14, -timeSec * 4.2f, 1.0f, 0.96f, 0.68f, 1.0f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class MeteorImpactEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        MeteorImpactEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 95; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = RNG.nextDouble() * 0.85 * Math.PI * 0.5, spd = 0.25 + RNG.nextDouble() * 0.65;
                spawnEmber(center.add(0, 0.4, 0),
                        new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.18, Math.sin(th) * Math.cos(phi) * spd),
                        0.18f + RNG.nextFloat() * 0.16f, 24 + RNG.nextInt(26), 1.0f, 0.48f + RNG.nextFloat() * 0.45f, 0.10f);
            }
        }

        @Override public boolean tick() { return ++age < 46; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 46f, ease = 1f - (float) Math.pow(1f - t, 3.2), alpha = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, (1.2f + 4.4f * ease) * scale, 0.72f, -timeSec * 2.5f, 1.0f, 0.44f, 0.06f, alpha * 0.88f);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, (0.8f + 2.8f * ease) * scale, 0.85f, timeSec * 3.5f, 1.0f, 0.95f, 0.62f, alpha * 0.95f);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, center, 2.0f + 7.5f * ease, 1.6f * (1f - t * 0.5f), timeSec * 1.4f, 1.0f, 0.68f, 0.18f, alpha * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            float ringRad = (1.0f + 4.5f * ease) * scale;
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0), ringRad, t * 2.5f, 1.0f, 0.48f, 0.08f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.45, 0), new Vec3(0.32, 0.9, -0.28), ringRad * 0.85f, -t * 4.0f, 1.0f, 0.86f, 0.36f, alpha * 0.82f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.45, 0), new Vec3(-0.32, 0.9, 0.28), ringRad * 0.72f, t * 5.0f, 1.0f, 0.65f, 0.16f, alpha * 0.72f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class SolarCrownEffect implements VfxEffect {
        final int entityId, maxAge;
        final List<List<Vec3>> orbTrails = new ArrayList<>();
        int age = 0;

        SolarCrownEffect(int entityId, int duration) {
            this.entityId = entityId;
            this.maxAge = duration;
            for (int i = 0; i < 4; i++) orbTrails.add(new ArrayList<>());
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return false;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return false;
            Vec3 center = ent.position().add(0, 1.35, 0);
            for (int i = 0; i < 4; i++) {
                double ang = (age / 20.0) * 2.4 + (i * Math.PI * 0.5);
                orbTrails.get(i).add(center.add(Math.cos(ang) * 1.45, 0.35 + Math.sin(age * 0.15 + i) * 0.22, Math.sin(ang) * 1.45));
                while (orbTrails.get(i).size() > 14) orbTrails.get(i).remove(0);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return;
            float env = Math.max(0f, Math.min(Math.min(1f, (age + partialTick) / 10f), Math.min(1f, (maxAge - (age + partialTick)) / 14f)));
            Vec3 center = ent.getPosition(partialTick).add(0, 1.35, 0);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.35, 0), new Vec3(0, 1, 0), 1.52f * env, timeSec * 1.8f, 1.0f, 0.72f, 0.18f, env * 0.65f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            double curT = (age + partialTick) / 20.0;
            for (int i = 0; i < 4; i++) {
                double ang = curT * 2.4 + (i * Math.PI * 0.5);
                Vec3 orbPos = center.add(Math.cos(ang) * 1.45, 0.35 + Math.sin((age + partialTick) * 0.15 + i) * 0.22, Math.sin(ang) * 1.45);
                VfxMeshBuilder.drawRibbon(poseStack, orbTrails.get(i), camPos, 0.11f, 1.0f, 0.75f, 0.22f, env * 0.72f);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, orbPos, 0.21f * env, 8, 12, timeSec * 3.0f + i, 1.0f, 0.96f, 0.65f, env);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, orbPos, 0.34f * env, 8, 12, -timeSec * 2.0f + i, 1.0f, 0.52f, 0.08f, env * 0.55f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class SolarBeamEffect implements VfxEffect {
        final Vec3 start, end;
        int age = 0;

        SolarBeamEffect(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
            for (int i = 0; i < 16; i++) {
                spawnEmber(end, new Vec3((RNG.nextDouble() - 0.5) * 0.25, (RNG.nextDouble() - 0.3) * 0.25, (RNG.nextDouble() - 0.5) * 0.25),
                        0.12f, 14, 1.0f, 0.80f, 0.25f);
            }
        }

        @Override public boolean tick() { return ++age < 12; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 12f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.22f * fade, 1.0f, 0.55f, 0.10f, fade * 0.9f);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.10f * fade, 1.0f, 0.98f, 0.78f, fade);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, end, 0.45f + 0.55f * t, 8, 12, timeSec * 4.0f, 1.0f, 0.85f, 0.35f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, end, end.subtract(start), 0.45f + 0.65f * t, timeSec * 6.0f, 1.0f, 0.78f, 0.25f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // ICE SCHOOL v0.17.0 VFX — CRISP FACETED GLACIER CRYSTALS & 8 UNIQUE SKILLS
    // =========================================================================

    private static void updateIceBowling(int vfxId, Vec3 newPos, int remTicks, boolean stopNow) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof IceBowlingEffect ibe && ibe.vfxId == vfxId) {
                ibe.targetPos = newPos;
                if (stopNow || remTicks <= 0) ibe.forceEnd = true;
                return;
            }
        }
    }

    private static class FrostShatterEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        FrostShatterEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            int cnt = Math.min(88, (int) (34 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.25) * Math.PI;
                double spd = (0.18 + RNG.nextDouble() * 0.44) * Math.min(1.8, scale);
                boolean deep = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.14, Math.sin(th) * Math.cos(phi) * spd),
                        0.13f + RNG.nextFloat() * 0.10f, 18 + RNG.nextInt(18),
                        deep ? 0.30f : 0.78f, deep ? 0.80f : 0.97f, 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 24f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, center, new Vec3(0, 1, 0), (0.95f + 2.75f * ease) * scale,
                    timeSec * 2.6f, 0.78f, 0.98f, 1.0f, alpha * 0.95f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < 10; i++) {
                double ang = (Math.PI * 2.0 * i) / 10.0 + 0.25;
                Vec3 dir = new Vec3(Math.cos(ang), (i % 2 == 0 ? 0.44 : 0.14), Math.sin(ang)).normalize();
                Vec3 shardPos = center.add(dir.scale((0.35f + 2.85f * ease) * scale));
                VfxMeshBuilder.drawIceLance(poseStack, shardPos, dir, 1.05f * scale, 0.18f * scale,
                        timeSec * 8f + i * 0.9f, 0.65f, 0.95f, 1.0f, alpha * 0.95f);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.65f + 3.1f * ease) * scale, t * 3.0f, 0.32f, 0.88f, 1.0f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.35, 0.88, -0.25), (0.5f + 2.4f * ease) * scale, -t * 4.5f, 0.84f, 0.98f, 1.0f, alpha * 0.8f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IceBeamTetherEffect implements VfxEffect {
        final Vec3 start, end;
        final float width;
        int age = 0;

        IceBeamTetherEffect(Vec3 start, Vec3 end, float width) {
            this.start = start;
            this.end = end;
            this.width = Math.max(0.10f, width);
            for (int i = 0; i < 6; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.1, 0.05, (RNG.nextDouble() - 0.5) * 0.1),
                        0.10f, 12, 0.65f, 0.96f, 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < 12; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 12f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawBeam(poseStack, start, end, width * fade, 0.35f, 0.88f, 1.0f, fade * 0.92f);
            VfxMeshBuilder.drawBeam(poseStack, start, end, width * 0.45f * fade, 0.90f, 0.99f, 1.0f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IceSpearDartEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale;
        int age = 0;
        final int maxAge = 7;

        IceSpearDartEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = Math.min(1f, (age + partialTick) / maxAge);
            Vec3 cur = start.lerp(end, t);
            Vec3 dir = end.subtract(start);
            float fade = 1f - t * 0.35f;

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawBeam(poseStack, start.lerp(end, Math.max(0f, t - 0.45f)), cur, 0.10f * scale, 0.40f, 0.90f, 1.0f, fade * 0.85f);
            VfxMeshBuilder.drawIceLance(poseStack, cur, dir, 1.35f * scale, 0.20f * scale, timeSec * 12f, 0.78f, 0.98f, 1.0f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IceBreathEffect implements VfxEffect {
        final int casterId, maxAge;
        final float range;
        int age = 0;

        IceBreathEffect(int casterId, int duration, float range) {
            this.casterId = casterId;
            this.maxAge = Math.max(16, duration);
            this.range = Math.max(6.0f, range);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive()) {
                    Vec3 look = ent.getLookAngle().normalize();
                    Vec3 ref = Math.abs(look.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    Vec3 right = look.cross(ref).normalize();
                    Vec3 up = right.cross(look).normalize();
                    Vec3 mouth = ent.getEyePosition().add(look.scale(0.95)).add(0, -0.18, 0);

                    for (int i = 0; i < 6; i++) {
                        double spreadX = (RNG.nextDouble() - 0.5) * 0.42;
                        double spreadY = (RNG.nextDouble() - 0.5) * 0.42;
                        Vec3 vel = look.scale(0.68 + RNG.nextDouble() * 0.48)
                                .add(right.scale(spreadX))
                                .add(up.scale(spreadY));
                        boolean cyan = (i % 2 == 0);
                        spawnEmber(mouth, vel, 0.14f + RNG.nextFloat() * 0.08f, 11 + RNG.nextInt(7),
                                cyan ? 0.36f : 0.88f, cyan ? 0.92f : 0.98f, 1.00f);
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 4.5f), Math.min(1f, (maxAge - cur) / 7.0f)));
            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 ref = Math.abs(look.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = look.cross(ref).normalize();
            Vec3 up = right.cross(look).normalize();

            boolean isLocalFirst = (ent == mc.player && mc.options.getCameraType().isFirstPerson());
            Vec3 origin = ent.getEyePosition(partialTick)
                    .add(look.scale(isLocalFirst ? 0.92 : 1.05))
                    .add(right.scale(isLocalFirst ? 0.22 : 0.0))
                    .add(0, isLocalFirst ? -0.22 : -0.16, 0);

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, origin, look, 0.72f * env, timeSec * 4.2f,
                    0.80f, 0.98f, 1.00f, 0.92f * env);

            for (int rIdx = 0; rIdx < 6; rIdx++) {
                double ang = (Math.PI * 2.0 * rIdx) / 6.0 + Math.sin(timeSec * 3.0 + rIdx) * 0.14;
                List<Vec3> pts = new ArrayList<>(12);
                for (int s = 0; s <= 10; s++) {
                    float f = s / 10.0f;
                    double dist = f * range * env;
                    double coneR = (0.14 + f * f * 2.35) * env;
                    double flutter = Math.sin(f * 10.0 - timeSec * 22.0 + rIdx * 1.7) * 0.16 * f;
                    Vec3 p = origin
                            .add(look.scale(dist))
                            .add(right.scale(Math.cos(ang) * (coneR + flutter)))
                            .add(up.scale(Math.sin(ang) * (coneR + flutter)));
                    pts.add(p);
                }
                boolean bright = (rIdx % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, (bright ? 0.34f : 0.26f) * env,
                        bright ? 0.76f : 0.30f, bright ? 0.97f : 0.86f, 1.00f, 0.62f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int k = 0; k < 9; k++) {
                float cycle = (timeSec * 2.6f + k * 0.111f) % 1.0f;
                double dist = (0.6 + cycle * (range - 0.8)) * env;
                double ang = k * 2.39996 + Math.floor(timeSec * 2.6 + k * 0.111) * 1.1;
                double rad = (0.12 + cycle * 1.85) * env;
                Vec3 shardDir = look.add(right.scale(Math.cos(ang) * 0.18)).add(up.scale(Math.sin(ang) * 0.18)).normalize();
                Vec3 shardPos = origin.add(look.scale(dist)).add(right.scale(Math.cos(ang) * rad)).add(up.scale(Math.sin(ang) * rad));
                float sFade = (float) Math.sin(cycle * Math.PI) * env;
                VfxMeshBuilder.drawIceLance(poseStack, shardPos, shardDir, 0.92f + cycle * 0.55f, 0.14f,
                        timeSec * 10f + k, 0.68f, 0.96f, 1.00f, 0.92f * sFade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int r = 0; r < 3; r++) {
                float p = (timeSec * 2.4f + r / 3.0f) % 1.0f;
                Vec3 rp = origin.add(look.scale(0.5 + p * (range * 0.82) * env));
                float rr = (0.35f + p * 2.15f) * env;
                float ra = (float) Math.sin(p * Math.PI) * 0.78f * env;
                VfxMeshBuilder.drawMagicRing(poseStack, rp, look, rr, timeSec * 3.0f + r, 0.34f, 0.90f, 1.00f, ra);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IcePedestalEffect implements VfxEffect {
        final Vec3 base;
        final boolean selfTower;
        final int maxAge;
        final float height;
        final float yawSeed;
        int age = 0;

        IcePedestalEffect(Vec3 base, boolean selfTower, int duration, float height) {
            this.base = base;
            this.selfTower = selfTower;
            this.maxAge = Math.max(30, duration);
            this.height = Math.max(3.5f, height);
            this.yawSeed = (float) ((base.x * 1.3 + base.z * 0.9) % 6.28);
            for (int i = 0; i < 24; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.22;
                spawnEmber(base.add(Math.cos(a) * 1.1, 0.3, Math.sin(a) * 1.1),
                        new Vec3(Math.cos(a) * sp, 0.28 + RNG.nextDouble() * 0.26, Math.sin(a) * sp),
                        0.13f, 20, 0.62f, 0.95f, 1.0f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 4 == 0 && age < maxAge - 8) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(base.add(Math.cos(a) * 1.6, height, Math.sin(a) * 1.6),
                        new Vec3(0, -0.05, 0), 0.10f, 18, 0.72f, 0.97f, 1.0f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 4.0f);
            float easeRise = 1f - (1f - rise) * (1f - rise) * (1f - rise);
            float fadeOut = cur > (maxAge - 8f) ? Math.max(0f, 1f - (cur - (maxAge - 8f)) / 8.0f) : 1f;
            float hNow = height * easeRise;

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 2.55f * easeRise,
                    timeSec * 0.9f, 0.28f, 0.88f, 1.0f, 0.85f * fadeOut);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, hNow + 0.06, 0), new Vec3(0, 1, 0), 2.05f * easeRise,
                    -timeSec * 1.4f, 0.72f, 0.97f, 1.0f, 0.78f * fadeOut);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawIceCluster(poseStack, base.add(0, -0.12, 0), 1.65f, hNow / 2.55f,
                    yawSeed, 0.0f, 0.0f, 5, 0.56f, 0.92f, 1.00f, 0.90f * fadeOut);
            for (int k = 0; k < 3; k++) {
                float ang = yawSeed + k * (float) (Math.PI * 2.0 / 3.0) + 0.5f;
                Vec3 foot = base.add(Math.cos(ang) * 1.05, -0.1, Math.sin(ang) * 1.05);
                VfxMeshBuilder.drawCrystalPrism(poseStack, foot, 0.44f, 0.30f, hNow * 0.56f,
                        5, ang, (float) Math.cos(ang) * 0.22f, (float) Math.sin(ang) * 0.22f,
                        0.72f, 0.96f, 1.00f, 0.86f * fadeOut);
            }
            VfxMeshBuilder.drawHexIceTile(poseStack, base.add(0, hNow, 0),
                    selfTower ? 2.15f * easeRise : 1.75f * easeRise, 0.44f, yawSeed + 0.25f, 1.15f * easeRise,
                    0.76f, 0.97f, 1.00f, 0.94f * fadeOut);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, base.add(0, hNow + 0.03, 0), new Vec3(0, 1, 0),
                    (selfTower ? 1.85f : 1.50f) * easeRise, timeSec * 0.6f, 0.86f, 0.99f, 1.00f, 0.90f * fadeOut);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class FrostHalberdSweepEffect implements VfxEffect {
        final Vec3 origin, flatDir, right;
        final int maxAge;
        final float length;
        final List<Vec3> outerBladeTrail = new ArrayList<>();
        final List<Vec3> innerBladeTrail = new ArrayList<>();
        int age = 0;

        FrostHalberdSweepEffect(Vec3 origin, Vec3 flatDir, int duration, float length) {
            this.origin = origin;
            Vec3 f = new Vec3(flatDir.x, 0, flatDir.z);
            this.flatDir = f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
            this.right = this.flatDir.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = Math.max(18, duration + 14);
            this.length = Math.max(4.0f, length);
        }

        @Override
        public boolean tick() {
            age++;
            if (age >= 1 && age <= 10) {
                float p = (age - 1) / 9.0f;
                float ease = p < 0.5f ? (2f * p * p) : (1f - (float) Math.pow(-2f * p + 2f, 2.0) / 2f);
                double ang = -1.70 + ease * 3.40;
                Vec3 dir = flatDir.scale(Math.cos(ang)).add(right.scale(Math.sin(ang))).normalize();
                Vec3 tipOuter = origin.add(dir.scale(length * 0.98)).add(0, 0.25, 0);
                Vec3 tipInner = origin.add(dir.scale(length * 0.62)).add(0, 0.25, 0);
                outerBladeTrail.add(tipOuter);
                innerBladeTrail.add(tipInner);

                for (int i = 0; i < 4; i++) {
                    spawnEmber(tipOuter.add((RNG.nextDouble() - 0.5) * 0.6, (RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 0.6),
                            dir.scale(0.16).add(0, 0.08, 0), 0.14f, 16, 0.72f, 0.97f, 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;

            if (cur <= 13.5f) {
                float p = Math.min(1f, Math.max(0f, (cur - 0.5f) / 9.5f));
                float ease = p < 0.5f ? (2f * p * p) : (1f - (float) Math.pow(-2f * p + 2f, 2.0) / 2f);
                double ang = -1.70 + ease * 3.40;
                Vec3 handleDir = flatDir.scale(Math.cos(ang)).add(right.scale(Math.sin(ang))).normalize();
                Vec3 bladeSide = flatDir.scale(-Math.sin(ang)).add(right.scale(Math.cos(ang))).normalize();
                float halberdAlpha = cur <= 10.5f ? 1.0f : Math.max(0f, 1f - (cur - 10.5f) / 3.0f);

                VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawFrostHalberd(poseStack, origin.add(0, 0.20, 0), handleDir, bladeSide,
                        length, 1.38f, 0.62f, 0.95f, 1.00f, 0.95f * halberdAlpha);
                VfxMeshBuilder.endAdditive();
            }

            if (outerBladeTrail.size() >= 2) {
                float trailFade = cur <= 10f ? 1.0f : Math.max(0f, 1f - (cur - 10f) / (maxAge - 10f));
                VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawRibbon(poseStack, outerBladeTrail, camPos, 0.72f * trailFade, 0.34f, 0.90f, 1.00f, 0.88f * trailFade);
                VfxMeshBuilder.drawRibbon(poseStack, innerBladeTrail, camPos, 0.38f * trailFade, 0.86f, 0.99f, 1.00f, 0.82f * trailFade);
                VfxMeshBuilder.endAdditive();
            }

            float clusterFade = cur <= 16f ? 1.0f : Math.max(0f, 1f - (cur - 16f) / (maxAge - 16f));
            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < 5; i++) {
                float spawnAt = 2.0f + i * 1.8f;
                if (cur < spawnAt) continue;
                float rise = Math.min(1f, (cur - spawnAt) / 3.5f);
                double a = -1.25 + i * 0.625;
                Vec3 d = flatDir.scale(Math.cos(a)).add(right.scale(Math.sin(a))).normalize();
                Vec3 cPos = origin.add(d.scale(length * 0.88)).add(0, -0.95, 0);
                float hSc = (0.78f + (i == 2 ? 0.35f : (i % 2 == 0 ? 0.05f : 0.20f))) * rise * clusterFade;
                VfxMeshBuilder.drawIceCluster(poseStack, cPos, 0.88f * rise, hSc,
                        (float) a, (float) (d.x * 0.16), (float) (d.z * 0.16), 3,
                        0.58f, 0.94f, 1.00f, 0.88f * clusterFade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IceBowlingEffect implements VfxEffect {
        final int vfxId, maxAge;
        final float radius;
        Vec3 pos, prevPos, targetPos;
        final List<Vec3> trackTiles = new ArrayList<>();
        boolean forceEnd = false;
        int age = 0;

        IceBowlingEffect(int vfxId, Vec3 startPos, int duration, float radius) {
            this.vfxId = vfxId;
            this.pos = startPos;
            this.prevPos = startPos;
            this.targetPos = startPos;
            this.maxAge = duration;
            this.radius = radius;
            trackTiles.add(startPos);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.55);
            if (age % 2 == 0 && (trackTiles.isEmpty() || trackTiles.get(trackTiles.size() - 1).distanceToSqr(pos) > 1.8)) {
                trackTiles.add(pos);
                if (trackTiles.size() > 10) trackTiles.remove(0);
            }
            for (int i = 0; i < 4; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(pos.add(Math.cos(a) * radius * 0.8, 0.35 + RNG.nextDouble() * 0.8, Math.sin(a) * radius * 0.8),
                        new Vec3(Math.cos(a) * 0.12, 0.10 + RNG.nextDouble() * 0.12, Math.sin(a) * 0.12),
                        0.13f, 14, 0.70f, 0.96f, 1.0f);
            }
            return !forceEnd && age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            Vec3 center = cur.add(0, radius * 0.92, 0);

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < trackTiles.size(); i++) {
                float frac = (float) (i + 1) / trackTiles.size();
                Vec3 tp = trackTiles.get(i);
                VfxMeshBuilder.drawHexIceTile(poseStack, tp.add(0, 0.08, 0), 1.15f * frac, 0.12f,
                        i * 0.5f, 0.0f, 0.56f, 0.94f, 1.00f, 0.65f * frac);
            }

            VfxMeshBuilder.drawIceBoulderPrison(poseStack, center, radius * 1.15f,
                    timeSec * 4.2f, timeSec * 8.5f, 0.64f, 0.95f, 1.00f, 0.92f);

            for (int k = 0; k < 4; k++) {
                double a = timeSec * 5.0 + k * (Math.PI * 0.5);
                Vec3 sDir = new Vec3(Math.cos(a), Math.sin(timeSec * 7.0 + k) * 0.55, Math.sin(a)).normalize();
                VfxMeshBuilder.drawIceLance(poseStack, center.add(sDir.scale(radius * 0.65)), sDir,
                        1.15f, 0.22f, timeSec * 6f + k, 0.78f, 0.98f, 1.0f, 0.90f);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * 1.45f, timeSec * 5.0f, 0.34f, 0.90f, 1.00f, 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ICE VFX: «ЛЕДЯНОЙ ОБСТРЕЛ» — 7 вращающихся крио-порталов за спиной, выпускающих 14 острых сосулек!
    private static class IceBarragePortalsEffect implements VfxEffect {
        final int casterId, maxAge;
        int age = 0;

        private static final double[][] PORTAL_OFFSETS = {
                {-1.55, 0.35, -0.75},
                { 1.55, 0.35, -0.75},
                {-2.10, 1.25, -0.95},
                { 2.10, 1.25, -0.95},
                {-1.25, 2.05, -1.15},
                { 1.25, 2.05, -1.15},
                { 0.00, 2.35, -1.25}
        };

        IceBarragePortalsEffect(int casterId, int duration) {
            this.casterId = casterId;
            this.maxAge = Math.max(24, duration);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && age < maxAge - 4) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive()) {
                    Vec3 look = ent.getLookAngle().normalize();
                    Vec3 flat = new Vec3(look.x, 0, look.z);
                    flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
                    Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
                    Vec3 base = ent.position().add(0, 1.15, 0);

                    int idx = age % PORTAL_OFFSETS.length;
                    double[] off = PORTAL_OFFSETS[idx];
                    Vec3 pPos = base.add(right.scale(off[0])).add(0, off[1], 0).add(flat.scale(off[2]));
                    spawnEmber(pPos.add((RNG.nextDouble() - 0.5) * 0.5, (RNG.nextDouble() - 0.5) * 0.5, (RNG.nextDouble() - 0.5) * 0.5),
                            look.scale(0.06).add(0, 0.03, 0), 0.11f, 14, 0.65f, 0.96f, 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float open = Math.min(1f, cur / 4.5f);
            float close = cur > (maxAge - 7f) ? Math.max(0f, 1f - (cur - (maxAge - 7f)) / 7.0f) : 1f;
            float env = open * close;

            double px = ent.xo + (ent.getX() - ent.xo) * partialTick;
            double py = ent.yo + (ent.getY() - ent.yo) * partialTick;
            double pz = ent.zo + (ent.getZ() - ent.zo) * partialTick;

            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 base = new Vec3(px, py + 1.15, pz);

            // 1. 7 вращающихся крио-магических кругов за плечами мага!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int i = 0; i < PORTAL_OFFSETS.length; i++) {
                double[] off = PORTAL_OFFSETS[i];
                float delay = i * 0.45f;
                if (cur < delay) continue;
                float pPop = Math.min(1f, (cur - delay) / 3.5f) * env;
                Vec3 portalPos = base
                        .add(right.scale(off[0]))
                        .add(0, off[1] + Math.sin(timeSec * 3.5 + i) * 0.06, 0)
                        .add(flat.scale(off[2]));
                float spinDir = (i % 2 == 0) ? 1.0f : -1.0f;

                VfxMeshBuilder.drawMagicRing(poseStack, portalPos, look, 0.78f * pPop,
                        timeSec * 3.6f * spinDir + i, 0.24f, 0.90f, 1.00f, 0.95f * close);
                VfxMeshBuilder.drawMagicRing(poseStack, portalPos.add(look.scale(0.06)), look, 0.48f * pPop,
                        -timeSec * 5.2f * spinDir + i, 0.84f, 0.99f, 1.00f, 0.90f * close);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Резные 3D-снежинки внутри каждого портала + выдвигающиеся из кругов острые сосульки перед выстрелом!
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < PORTAL_OFFSETS.length; i++) {
                double[] off = PORTAL_OFFSETS[i];
                float delay = i * 0.45f;
                if (cur < delay) continue;
                float pPop = Math.min(1f, (cur - delay) / 3.5f) * env;
                Vec3 portalPos = base
                        .add(right.scale(off[0]))
                        .add(0, off[1] + Math.sin(timeSec * 3.5 + i) * 0.06, 0)
                        .add(flat.scale(off[2]));
                float spinDir = (i % 2 == 0) ? 1.0f : -1.0f;

                VfxMeshBuilder.drawFrostSnowflake(poseStack, portalPos, look, 0.64f * pPop,
                        timeSec * 2.8f * spinDir + i, 0.74f, 0.98f, 1.00f, 0.88f * close);

                // Заряжающаяся сосулька, выдвигающаяся из центра вращающегося круга перед залпом
                if (cur < maxAge - 6f) {
                    float chargePhase = ((cur + i * 2.0f) % 14.0f) / 14.0f;
                    Vec3 iciclePos = portalPos.add(look.scale(0.15 + chargePhase * 0.45));
                    VfxMeshBuilder.drawIceLance(poseStack, iciclePos, look, 1.15f * pPop, 0.16f * pPop,
                            timeSec * 8.0f + i, 0.78f, 0.98f, 1.00f, 0.92f * close);
                }
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class FrostBridgeEffect implements VfxEffect {
        final Vec3[] tiles = new Vec3[7];
        final float yawRad;
        final int maxAge;
        int age = 0;

        FrostBridgeEffect(Vec3 start, Vec3 dir, int duration) {
            Vec3 d = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
            this.yawRad = (float) Math.atan2(d.z, d.x);
            this.maxAge = Math.max(40, duration);
            for (int i = 0; i < 7; i++) {
                Vec3 raw = start.add(d.scale(i * 2.15));
                double topY = Math.floor(raw.y - 0.55) + 1.02;
                tiles[i] = new Vec3(raw.x, topY, raw.z);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 3 == 0 && age < maxAge - 8) {
                int idx = RNG.nextInt(7);
                if (age >= idx * 2) {
                    Vec3 t = tiles[idx];
                    spawnEmber(t.add((RNG.nextDouble() - 0.5) * 2.4, -0.35, (RNG.nextDouble() - 0.5) * 2.4),
                            new Vec3(0, -0.08, 0), 0.10f, 16, 0.68f, 0.96f, 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fadeOut = cur > (maxAge - 14f) ? Math.max(0f, 1f - (cur - (maxAge - 14f)) / 14.0f) : 1f;

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < 7; i++) {
                float appearAt = i * 1.8f;
                if (cur < appearAt) continue;
                float pop = Math.min(1f, (cur - appearAt) / 4.0f);
                float ease = 1f - (1f - pop) * (1f - pop);
                float bob = (float) Math.sin(timeSec * 2.2f + i * 0.7f) * 0.035f;

                VfxMeshBuilder.drawHexIceTile(poseStack, tiles[i].add(0, bob, 0),
                        1.68f * ease, 0.28f, yawRad + 0.5236f, 0.85f * ease,
                        0.66f, 0.95f, 1.00f, 0.90f * fadeOut);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < 7; i++) {
                float appearAt = i * 1.8f;
                if (cur < appearAt) continue;
                float pop = Math.min(1f, (cur - appearAt) / 4.0f);
                VfxMeshBuilder.drawFrostSnowflake(poseStack, tiles[i].add(0, 0.04, 0), new Vec3(0, 1, 0),
                        1.18f * pop, yawRad + timeSec * 0.25f * (i % 2 == 0 ? 1f : -1f),
                        0.82f, 0.98f, 1.00f, 0.72f * fadeOut);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class IceDominoVeinEffect implements VfxEffect {
        final Vec3 start, end, dir, side;
        final float length, seed;
        int age = 0;
        static final int MAX_AGE = 26;

        IceDominoVeinEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            Vec3 d = end.subtract(start);
            this.length = (float) Math.max(0.5, d.length());
            this.dir = d.scale(1.0 / this.length);
            Vec3 s = this.dir.cross(new Vec3(0, 1, 0));
            this.side = s.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : s.normalize();
            this.seed = RNG.nextFloat() * 10.0f;

            for (int i = 0; i < 12; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p.add(0, 0.2, 0), new Vec3(0, 0.14 + RNG.nextDouble() * 0.12, 0),
                        0.12f, 16, 0.70f, 0.97f, 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float grow = Math.min(1f, cur / 6.5f);
            float fade = cur <= 10f ? 1.0f : Math.max(0f, 1f - (cur - 10f) / (MAX_AGE - 10f));

            int segs = 7;
            List<Vec3> pts = new ArrayList<>(segs + 1);
            for (int i = 0; i <= segs; i++) {
                float f = ((float) i / segs) * grow;
                double zig = Math.sin(i * 2.2 + seed) * 0.34 * Math.sin(f * Math.PI);
                pts.add(start.lerp(end, f).add(side.scale(zig)).add(0, 0.08, 0));
            }
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.34f * fade, 0.42f, 0.94f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            int spikes = Math.max(4, Math.min(7, (int) (length * 1.15f)));
            for (int i = 1; i <= spikes; i++) {
                float f = (float) i / (spikes + 0.5f);
                if (grow < f) continue;
                float spRise = Math.min(1f, (grow - f) * 4.5f);
                double zig = Math.sin(i * 2.2 + seed) * 0.30 * Math.sin(f * Math.PI);
                Vec3 p = start.lerp(end, f).add(side.scale(zig)).add(0, -0.05, 0);
                float h = (0.95f + 0.55f * (i % 2)) * spRise * fade;
                VfxMeshBuilder.drawCrystalPrism(poseStack, p, 0.24f * spRise, 0.16f * spRise, h,
                        5, seed + i * 1.1f, (float) (dir.x * 0.32), (float) (dir.z * 0.32),
                        0.66f, 0.96f, 1.00f, 0.90f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class StalactitePortalEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;
        StalactitePortalEffect(Vec3 center, int duration, float radius) { this.center = center; this.maxAge = duration; this.radius = radius; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 6f), Math.min(1f, (maxAge - cur) / 8f)));
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), radius * env, timeSec * 1.4f, 0.28f, 0.86f, 1.0f, env * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class StalactiteDropEffect implements VfxEffect {
        final Vec3 start, impact;
        int age = 0;
        final int fallTicks = 6;
        final int lingerTicks = 14;

        StalactiteDropEffect(Vec3 start, Vec3 impact) {
            this.start = start;
            this.impact = impact;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == fallTicks) {
                for (int i = 0; i < 12; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.12 + RNG.nextDouble() * 0.20;
                    spawnEmber(impact.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.14 + RNG.nextDouble() * 0.16, Math.sin(a) * sp),
                            0.11f, 14, 0.68f, 0.96f, 1.0f);
                }
            }
            return age < fallTicks + lingerTicks;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            if (cur <= fallTicks) {
                float t = cur / fallTicks;
                Vec3 pos = start.lerp(impact, t * t);
                VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawIceLance(poseStack, pos, impact.subtract(start), 2.0f, 0.26f, timeSec * 9f, 0.66f, 0.95f, 1.0f, 0.95f);
                VfxMeshBuilder.endAdditive();
            } else {
                float fade = Math.max(0f, 1f - (cur - fallTicks) / lingerTicks);
                VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawIceCluster(poseStack, impact.add(0, -0.08, 0), 0.62f, 0.58f * fade,
                        (float) (impact.x + impact.z), 0.08f, -0.06f, 3, 0.62f, 0.95f, 1.0f, 0.86f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static class CryoAnchorEffect implements VfxEffect {
        final Vec3 center; final int maxAge; int age = 0;
        CryoAnchorEffect(Vec3 center, int duration) { this.center = center; this.maxAge = Math.min(20, duration); }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {}
    }

    private static class ShatterWaveEffect implements VfxEffect {
        final Vec3 origin, dir;
        int age = 0;
        final int maxAge = 13;

        ShatterWaveEffect(Vec3 origin, Vec3 dir) {
            this.origin = origin;
            this.dir = dir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 p = origin.add(dir.scale(age * 1.45));
            Vec3 right = dir.cross(new Vec3(0, 1, 0)).normalize();
            for (int i = -2; i <= 2; i++) {
                spawnEmber(p.add(right.scale(i * 0.85)), dir.scale(0.15).add(0, 0.08, 0),
                        0.13f, 14, 0.72f, 0.97f, 1.0f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float t = cur / maxAge;
            float fade = Math.max(0f, 1f - t * t);
            Vec3 tip = origin.add(dir.scale(cur * 1.45));

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawCrescentBlade(poseStack, tip, dir, 2.35f + 1.45f * t, 1.20f, 0.34f, 0.88f, 1.0f, fade * 0.95f);
            VfxMeshBuilder.drawCrescentBlade(poseStack, tip.add(0, 0.22, 0), dir, 1.95f + 1.15f * t, 0.65f, 0.88f, 0.99f, 1.0f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, tip, dir, 1.6f + 1.4f * t, timeSec * 6.0f, 0.55f, 0.95f, 1.0f, fade * 0.82f);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class GlacialRiftEffect implements VfxEffect {
        final Vec3 start, dir, right;
        final float length;
        int age = 0;
        final int maxAge = 44;

        GlacialRiftEffect(Vec3 start, Vec3 dir, float length) {
            this.start = start;
            this.dir = dir.normalize();
            Vec3 r = this.dir.cross(new Vec3(0, 1, 0));
            this.right = r.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : r.normalize();
            this.length = length;
        }

        @Override
        public boolean tick() {
            age++;
            if (age >= 8 && age <= 15) {
                int pairIdx = age - 8;
                Vec3 pt = start.add(dir.scale(1.6 + pairIdx * 1.95));
                for (int k = 0; k < 7; k++) {
                    spawnEmber(pt.add(0, 0.6, 0),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.30, 0.25 + RNG.nextDouble() * 0.34, (RNG.nextDouble() - 0.5) * 0.30),
                            0.16f, 20, k % 2 == 0 ? 0.35f : 0.82f, 0.95f, 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float lineFade = cur < 14f ? Math.min(1f, cur / 4f) : Math.max(0f, 1f - (cur - 14f) / (maxAge - 14f));

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            List<Vec3> fissurePts = new ArrayList<>(17);
            for (int i = 0; i <= 16; i++) {
                double zig = ((i % 2 == 0) ? 0.24 : -0.24) * Math.sin(i * 0.9);
                fissurePts.add(start.add(dir.scale(i * (length / 16.0))).add(right.scale(zig)).add(0, 0.12, 0));
            }
            VfxMeshBuilder.drawRibbon(poseStack, fissurePts, camPos, cur < 8f ? 0.42f : 0.82f, 0.38f, 0.92f, 1.0f, lineFade * 0.95f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < 8; i++) {
                float pairStart = 5.0f + i * 1.0f;
                if (cur < pairStart) continue;

                float snapProg = Math.min(1f, (cur - pairStart) / 3.2f);
                float snapEase = 1f - (1f - snapProg) * (1f - snapProg) * (1f - snapProg);
                float fade = cur < 22f ? 1.0f : Math.max(0f, 1f - (cur - 22f) / (maxAge - 22f));

                double d = 1.6 + i * (length / 8.2);
                Vec3 mid = start.add(dir.scale(d));

                float jawDist = 3.05f - 1.55f * snapEase;
                float tilt = 0.24f + 0.30f * snapEase;
                float hScaleL = (1.18f + 0.42f * (float) Math.sin(i * 1.3 + 0.4)) * snapEase;
                float hScaleR = (1.18f + 0.42f * (float) Math.cos(i * 1.1 + 0.8)) * snapEase;

                Vec3 leftBase = mid.subtract(right.scale(jawDist)).add(0, -0.15, 0);
                VfxMeshBuilder.drawIceCluster(poseStack, leftBase, 1.18f, hScaleL, i * 0.72f,
                        (float) (right.x * tilt), (float) (right.z * tilt), 3,
                        0.52f, 0.92f, 1.0f, 0.92f * fade);

                Vec3 rightBase = mid.add(right.scale(jawDist)).add(0, -0.15, 0);
                VfxMeshBuilder.drawIceCluster(poseStack, rightBase, 1.18f, hScaleR, -i * 0.85f + 1.2f,
                        (float) (-right.x * tilt), (float) (-right.z * tilt), 3,
                        0.66f, 0.95f, 1.0f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class WintersDomainEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        static final int BLADE_SLAM_TICK = 96;
        int age = 0;

        WintersDomainEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 4) {
                for (int i = 0; i < 7; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * (radius - 0.3);
                    boolean converging = (age >= 24 && age < BLADE_SLAM_TICK && i < 3);
                    if (converging) {
                        Vec3 sp = center.add(Math.cos(ang) * r, 1.2 + RNG.nextDouble() * 5.0, Math.sin(ang) * r);
                        Vec3 toBlade = center.add(0, 8.0, 0).subtract(sp).normalize().scale(0.26);
                        spawnEmber(sp, toBlade, 0.13f, 20, 0.78f, 0.98f, 1.0f);
                    } else {
                        spawnEmber(center.add(Math.cos(ang) * r, 0.4 + RNG.nextDouble() * 6.0, Math.sin(ang) * r),
                                new Vec3((RNG.nextDouble() - 0.5) * 0.04, -0.03, (RNG.nextDouble() - 0.5) * 0.04),
                                0.12f, 26, 0.62f, 0.96f, 1.0f);
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 12.0f);
            float postSlamFade = cur < BLADE_SLAM_TICK ? 1.0f : Math.max(0f, 1f - (cur - BLADE_SLAM_TICK) / (maxAge - BLADE_SLAM_TICK));
            float env = Math.max(0f, Math.min(rise, postSlamFade));
            float rNow = radius * (0.28f + 0.72f * rise);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), rNow, timeSec * 0.55f, 0.24f, 0.86f, 1.0f, env * 0.92f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0), rNow * 0.62f, -timeSec * 1.05f, 0.80f, 0.98f, 1.0f, env * 0.82f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 10.6f, 0), new Vec3(0, 1, 0), rNow * 0.38f, timeSec * 1.9f, 0.55f, 0.95f, 1.0f, env * 0.80f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    rNow * 0.94f, timeSec * 0.28f, 0.70f, 0.97f, 1.0f, env * 0.86f);

            for (int band = 0; band < 4; band++) {
                List<Vec3> pts = new ArrayList<>(24);
                double basePhase = timeSec * 0.75 + (Math.PI * 2.0 * band) / 4.0;
                for (int s = 0; s <= 22; s++) {
                    float f = s / 22.0f;
                    double ang = basePhase + f * Math.PI * 1.45;
                    double rad = rNow * (0.90 - 0.18 * Math.sin(f * Math.PI));
                    double h = 2.4 + 4.8 * Math.sin(f * Math.PI) + Math.sin(timeSec * 2.2 + f * 6.0 + band) * 0.55;
                    pts.add(center.add(Math.cos(ang) * rad, h * rise, Math.sin(ang) * rad));
                }
                float br = band == 0 ? 0.22f : (band == 1 ? 0.34f : (band == 2 ? 0.64f : 0.80f));
                float bg = band == 0 ? 0.92f : (band == 1 ? 1.00f : (band == 2 ? 0.80f : 0.97f));
                float bb = band == 1 ? 0.88f : 1.00f;
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.52f, br, bg, bb, env * 0.68f);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            for (int k = 0; k < 12; k++) {
                float towerStart = k * 1.2f;
                if (cur < towerStart) continue;
                float tRise = Math.min(1f, (cur - towerStart) / 6.0f);
                float tEase = 1f - (1f - tRise) * (1f - tRise);

                double ang = k * (Math.PI / 6.0) + 0.15;
                boolean tall = (k % 2 == 0);
                double rad = rNow * (tall ? 0.96 : 0.88);
                Vec3 p = center.add(Math.cos(ang) * rad, -0.15, Math.sin(ang) * rad);
                float hSc = (tall ? 1.78f : 1.08f) * tEase;
                float sc = (tall ? 1.28f : 0.92f) * tEase;
                float lean = tall ? 0.16f : 0.26f;

                VfxMeshBuilder.drawIceCluster(poseStack, p, sc, hSc, (float) ang,
                        (float) (Math.cos(ang) * lean), (float) (Math.sin(ang) * lean), tall ? 4 : 3,
                        tall ? 0.58f : 0.72f, 0.94f, 1.00f, 0.92f * postSlamFade);
            }

            if (cur >= 16f) {
                float formT = Math.min(1f, (cur - 16f) / 24.0f);
                float bladeAlpha = cur < BLADE_SLAM_TICK ? formT : Math.max(0f, 1f - (cur - BLADE_SLAM_TICK) / (maxAge - BLADE_SLAM_TICK));
                float tipY;
                float bladeYaw;
                if (cur < BLADE_SLAM_TICK - 7f) {
                    tipY = 6.2f + (float) Math.sin(timeSec * 3.0f) * 0.28f;
                    bladeYaw = timeSec * 0.85f;
                } else if (cur < BLADE_SLAM_TICK) {
                    float slamT = (cur - (BLADE_SLAM_TICK - 7f)) / 7.0f;
                    float slamEase = slamT * slamT * slamT;
                    tipY = 6.2f * (1f - slamEase) - 1.2f * slamEase;
                    bladeYaw = (BLADE_SLAM_TICK - 7f) * 0.0425f;
                } else {
                    tipY = -1.2f;
                    bladeYaw = (BLADE_SLAM_TICK - 7f) * 0.0425f;
                }

                VfxMeshBuilder.drawGiantIceBlade(poseStack, center.add(0, tipY, 0),
                        9.2f * (0.45f + 0.55f * formT), bladeYaw, 0.64f, 0.95f, 1.00f, 0.96f * bladeAlpha);
            }
            VfxMeshBuilder.endAdditive();

            if (cur >= BLADE_SLAM_TICK) {
                float wt = (cur - BLADE_SLAM_TICK) / (maxAge - BLADE_SLAM_TICK);
                float wFade = Math.max(0f, 1f - wt * wt);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.22, 0), new Vec3(0, 1, 0),
                        1.5f + radius * 1.45f * wt, timeSec * 4.5f, 0.65f, 0.96f, 1.00f, wFade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // =========================================================================
    // SLIME STATUS OVERLAYS (GLUED TO GROUND PUDDLES + LATCHED LIVING PARASITES)
    // =========================================================================
    private static void renderSlimeStatuses(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientSlimeStatusManager.getAll();
        if (list.isEmpty()) return;

        VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
        for (ClientSlimeStatusManager.SlimeStatusEntry st : list) {
            Entity ent = mc.level.getEntity(st.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 base = living.getPosition(partialTick);
            float w = Math.max(0.65f, living.getBbWidth());
            float h = Math.max(1.0f, living.getBbHeight());

            // 1. Приклеивание к земле: густая лужа слизи + 3 вязких обхвата на ногах!
            if (st.gluedTicks > 0) {
                float fade = Math.min(1.0f, st.gluedTicks / 8.0f);
                VfxMeshBuilder.drawSlimePad(poseStack, base.add(0, 0.02, 0), w * 1.35f, 0.30f, timeSec * 1.4f,
                        0.28f, 0.96f, 0.42f, 0.85f * fade);
                VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, base.add(0, 0.25, 0), w * 0.72f, 0.35f,
                        6, 10, timeSec, 0.14f, 0.42f, 1.0f, 0.50f, 0.72f * fade);
            }

            // 2. Вцепившиеся живые слизни-паразиты, пульсирующие прямо на теле врага!
            if (st.parasiteTicks > 0 && st.parasiteCount > 0) {
                float fade = Math.min(1.0f, st.parasiteTicks / 8.0f);
                int cnt = Math.min(4, st.parasiteCount);
                for (int k = 0; k < cnt; k++) {
                    double ang = timeSec * 1.8 + (Math.PI * 2.0 * k) / cnt + st.entityId;
                    double rad = w * 0.52;
                    double py = h * (0.35 + 0.22 * ((k + 1) % 3));
                    Vec3 pPos = base.add(Math.cos(ang) * rad, py, Math.sin(ang) * rad);
                    float pulse = 1.0f + 0.18f * (float) Math.sin(timeSec * 8.0 + k * 2.0);
                    VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, pPos, 0.24f * pulse, 0.20f * pulse,
                            7, 10, timeSec * 1.8f + k, 0.18f, 0.45f, 1.0f, 0.36f, 0.92f * fade);
                }
            }
        }
        VfxMeshBuilder.endAdditive();
    }

    // =========================================================================
    // EPIC SLIME SCHOOL VFX CLASSES (8 UNIQUE SHADER-DRIVEN EFFECTS)
    // =========================================================================

    // SLIME VFX 1: Брызги и взрыв слизи (волна геля + разлетающиеся капли + кольцо)
    private static class SlimeSplashEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        SlimeSplashEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            int cnt = Math.min(90, (int) (32 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = RNG.nextDouble() * Math.PI * 0.45;
                double spd = (0.16 + RNG.nextDouble() * 0.38) * Math.min(1.8, scale);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.14, Math.sin(th) * Math.cos(phi) * spd),
                        0.15f + RNG.nextFloat() * 0.11f, 18 + RNG.nextInt(16), 0.35f, 0.98f, 0.45f);
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, center, (0.45f + 2.1f * ease) * scale, (0.35f + 1.55f * ease) * scale,
                    10, 16, timeSec * 2.0f, 0.16f, 0.30f, 0.98f, 0.42f, alpha * 0.85f);
            // 6 разлетающихся упругих капель слизи
            for (int i = 0; i < 6; i++) {
                double ang = (Math.PI * 2.0 * i) / 6.0 + 0.4;
                double dist = (0.4 + 2.4 * ease) * scale;
                double arcY = Math.sin(t * Math.PI) * 1.4 * scale;
                Vec3 dropPos = center.add(Math.cos(ang) * dist, arcY, Math.sin(ang) * dist);
                VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, dropPos, 0.24f * scale * (1f - t * 0.5f), 0.22f * scale * (1f - t * 0.5f),
                        6, 10, timeSec * 2.5f + i, 0.15f, 0.55f, 1.0f, 0.45f, alpha);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), (0.6f + 2.8f * ease) * scale,
                    t * 2.5f, 0.25f, 0.96f, 0.42f, alpha * 0.9f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 2: Летящий/прыгающий 3D сгусток слизи (Липкий Ком и прыжок Паразита)
    private static class SlimeGlobStepEffect implements VfxEffect {
        final Vec3 start, end;
        final float radius;
        int age = 0;
        final int maxAge = 5;

        SlimeGlobStepEffect(Vec3 start, Vec3 end, float radius) {
            this.start = start;
            this.end = end;
            this.radius = Math.max(0.22f, radius);
            spawnEmber(start, new Vec3((RNG.nextDouble() - 0.5) * 0.08, 0.04, (RNG.nextDouble() - 0.5) * 0.08),
                    0.10f, 12, 0.42f, 1.0f, 0.45f);
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = Math.min(1f, (age + partialTick) / maxAge);
            Vec3 cur = start.lerp(end, t);
            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawBeam(poseStack, start, cur, radius * 0.42f, 0.35f, 0.98f, 0.45f, 0.72f);
            VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, cur, radius, radius * 0.88f, 8, 12, timeSec * 2.5f, 0.16f,
                    0.38f, 1.0f, 0.46f, 0.92f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 3: Скольжение Слизи (глянцевая широкая лента слизи за игроком на 4.5 сек!)
    private static class SlimeGlideTrailEffect implements VfxEffect {
        final int entityId, activeDuration, totalLife;
        final List<Vec3> trailPts = new ArrayList<>();
        int age = 0;

        SlimeGlideTrailEffect(int entityId, int duration, Vec3 startPos) {
            this.entityId = entityId;
            this.activeDuration = duration;
            this.totalLife = duration + 45;
            trailPts.add(startPos);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (age <= activeDuration && mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    Vec3 p = ent.position().add(0, 0.14, 0);
                    trailPts.add(p);
                    if (age % 2 == 0) {
                        spawnEmber(p.add((RNG.nextDouble() - 0.5) * 0.8, 0.15, (RNG.nextDouble() - 0.5) * 0.8),
                                new Vec3(0, 0.08 + RNG.nextDouble() * 0.08, 0), 0.12f, 18, 0.45f, 1.0f, 0.48f);
                    }
                }
            }
            while (trailPts.size() > 42) trailPts.remove(0);
            return age < totalLife;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float fade = age <= activeDuration ? 1.0f : Math.max(0f, 1f - (age - activeDuration + partialTick) / 45.0f);
            VfxMeshBuilder.beginAdditive(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawRibbon(poseStack, trailPts, camPos, 0.62f, 0.25f, 0.96f, 0.42f, fade * 0.88f);
            VfxMeshBuilder.drawRibbon(poseStack, trailPts, camPos, 0.28f, 0.72f, 1.0f, 0.65f, fade * 0.92f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 4: Поток высасывания жизни (Паразитная слизь -> реген мага!)
    private static class SlimeSiphonBeamEffect implements VfxEffect {
        final Vec3 from, to;
        final float width;
        int age = 0;
        final int maxAge = 14;

        SlimeSiphonBeamEffect(Vec3 from, Vec3 to, float width) {
            this.from = from;
            this.to = to;
            this.width = Math.max(0.12f, width);
            for (int i = 0; i < 6; i++) {
                Vec3 p = from.lerp(to, RNG.nextDouble());
                spawnEmber(p, new Vec3(0, 0.06, 0), 0.11f, 12, 0.55f, 1.0f, 0.52f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float fade = Math.max(0f, 1f - t * t);
            Vec3 orbPos = from.lerp(to, Math.min(1f, t * 1.25f));

            VfxMeshBuilder.beginAdditive(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawBeam(poseStack, from, to, width * fade, 0.25f, 0.98f, 0.42f, fade * 0.85f);
            VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, orbPos, 0.24f, 0.24f, 6, 10, timeSec * 3.0f, 0.16f,
                    0.70f, 1.0f, 0.65f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 5: Клейкое Болото (6-блоковая пузырящаяся топь слизи с лопающимися пузырями)
    private static class SlimeMireEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        SlimeMireEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10) {
                for (int i = 0; i < 4; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius * 0.92;
                    spawnEmber(center.add(Math.cos(ang) * r, 0.18, Math.sin(ang) * r),
                            new Vec3(0, 0.08 + RNG.nextDouble() * 0.08, 0), 0.13f, 18, 0.42f, 1.0f, 0.45f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.06, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 0.55f, 0.20f, 0.95f, 0.40f, env * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawSlimePad(poseStack, center.add(0, 0.02, 0), radius * 0.96f * env, 0.32f * env,
                    timeSec * 1.1f, 0.22f, 0.92f, 0.38f, 0.72f * env);
            // 7 надувающихся и лопающихся пузырей слизи по болоту
            for (int b = 0; b < 7; b++) {
                float cycle = (timeSec * 1.15f + b * 0.37f) % 1.0f;
                float bSize = (float) Math.sin(cycle * Math.PI) * 0.65f * env;
                if (bSize > 0.06f) {
                    double ang = b * 2.39996;
                    double rad = (0.8 + (b % 3) * 1.45) * env;
                    Vec3 bp = center.add(Math.cos(ang) * rad, 0.14 + bSize * 0.35, Math.sin(ang) * rad);
                    VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, bp, bSize, bSize * 0.85f, 6, 10, timeSec * 2f + b, 0.12f,
                            0.50f, 1.0f, 0.48f, 0.85f * env);
                }
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 6: Упругий Батут (упругая колышущаяся 3D-подушка слизи с кольцами)
    private static class SlimeTrampolineEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        SlimeTrampolineEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 6f), Math.min(1f, (maxAge - cur) / 10f)));
            float bounceH = 0.72f + 0.14f * (float) Math.sin(timeSec * 6.5f);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.06, 0), new Vec3(0, 1, 0), (radius + 0.35f) * env,
                    timeSec * 1.8f, 0.32f, 1.0f, 0.48f, env * 0.90f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, bounceH + 0.08, 0), new Vec3(0, 1, 0), radius * 0.65f * env,
                    -timeSec * 2.8f, 0.75f, 1.0f, 0.68f, env * 0.78f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawSlimePad(poseStack, center.add(0, 0.02, 0), radius * env, bounceH * env,
                    timeSec * 2.2f, 0.30f, 0.98f, 0.44f, 0.85f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 7: Вязкое Объятие (кокон слизи вокруг мага + орбитальные вязкие ленты перед взрывом!)
    private static class ViscousEmbraceEffect implements VfxEffect {
        final int entityId, maxAge;
        final float radius;
        int age = 0;

        ViscousEmbraceEffect(int entityId, int duration, float radius) {
            this.entityId = entityId;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return false;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return false;
            if (age % 2 == 0) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                Vec3 p = ent.position().add(Math.cos(ang) * radius, 0.3 + RNG.nextDouble() * 1.8, Math.sin(ang) * radius);
                spawnEmber(p, new Vec3(0, 0.06, 0), 0.13f, 14, 0.42f, 1.0f, 0.45f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 6.0f);
            float charge = cur / maxAge; // чем ближе взрыв, тем сильнее пульсирует и раздувается!
            float pulse = 1.0f + charge * 0.22f + 0.08f * (float) Math.sin(timeSec * (8.0 + charge * 18.0));
            Vec3 center = ent.getPosition(partialTick).add(0, 1.05, 0);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, ent.getPosition(partialTick).add(0, 0.08, 0), new Vec3(0, 1, 0),
                    (radius + 0.6f) * rise, timeSec * (2.0f + charge * 4.0f), 0.25f, 0.98f, 0.42f, 0.85f * rise);
            VfxMeshBuilder.endAdditive();

            // Полупрозрачная колышущаяся 3D сфера-кокон вокруг мага!
            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, center, radius * rise * pulse, (radius * 0.82f) * rise * pulse,
                    12, 18, timeSec * 1.6f, 0.14f + charge * 0.08f, 0.26f, 0.96f, 0.42f, 0.50f * rise);
            VfxMeshBuilder.endAdditive();

            // 4 вязкие затягивающие ленты вокруг кокона
            VfxMeshBuilder.beginAdditive(ModShaders.SLIME_GEL);
            for (int b = 0; b < 4; b++) {
                List<Vec3> pts = new ArrayList<>(18);
                double baseAng = timeSec * 3.8 + (Math.PI * 2.0 * b) / 4.0;
                for (int s = 0; s <= 16; s++) {
                    float f = s / 16.0f;
                    double ang = baseAng + f * 3.6;
                    double rad = (radius + 0.25) * rise * pulse;
                    double yOff = Math.sin(f * Math.PI * 2.0 + timeSec * 3.0 + b) * 1.1;
                    pts.add(center.add(Math.cos(ang) * rad, yOff, Math.sin(ang) * rad));
                }
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.22f, 0.55f, 1.0f, 0.50f, 0.72f * rise);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // SLIME VFX 8: Вязкий Катаклизм (колоссальный 7.5-блоковый купол живого желе + парящие пузыри!)
    private static class GelatinousTitanEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        GelatinousTitanEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 6) {
                for (int i = 0; i < 6; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * (radius - 0.5);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.4 + RNG.nextDouble() * 4.8, Math.sin(ang) * r),
                            new Vec3(0, 0.06, 0), 0.14f, 22, 0.45f, 1.0f, 0.48f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 10.0f);
            float fade = Math.min(1f, (maxAge - cur) / 8.0f);
            float env = Math.max(0f, Math.min(rise, fade));
            float charge = cur / maxAge;
            float rNow = radius * (0.3f + 0.7f * rise) * (1.0f + 0.05f * (float) Math.sin(timeSec * (5.0 + charge * 12.0)));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), rNow,
                    timeSec * 0.8f, 0.22f, 0.96f, 0.40f, env * 0.90f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.20, 0), new Vec3(0, 1, 0), rNow * 0.62f,
                    -timeSec * 1.4f, 0.70f, 1.0f, 0.60f, env * 0.78f);
            VfxMeshBuilder.endAdditive();

            // Гигантский полупрозрачный колышущийся купол слизи + парящие внутри пузыри
            VfxMeshBuilder.beginTranslucent(ModShaders.SLIME_GEL);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, rNow, 0.86f, timeSec * 0.35f,
                    0.24f, 0.95f, 0.40f, env * 0.46f);
            for (int k = 0; k < 8; k++) {
                double ang = timeSec * 0.7 + (Math.PI * 2.0 * k) / 8.0;
                double rad = rNow * (0.45 + 0.30 * Math.sin(timeSec + k));
                double h = 1.2 + 3.2 * (0.5 + 0.5 * Math.sin(timeSec * 1.4 + k * 1.7));
                VfxMeshBuilder.drawWobbleSlimeBlob(poseStack, center.add(Math.cos(ang) * rad, h * rise, Math.sin(ang) * rad),
                        0.55f * env, 0.50f * env, 6, 10, timeSec * 1.8f + k, 0.14f, 0.50f, 1.0f, 0.48f, 0.68f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // ZERO-G ORBITAL HALOS AROUND EVERY WEIGHTLESS ENTITY
    // =========================================================================
    private static void renderZeroGHalos(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientGravityManager.getAll();
        if (list.isEmpty()) return;

        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        for (ClientGravityManager.ZeroGClientEntry zg : list) {
            Entity ent = mc.level.getEntity(zg.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 center = living.getPosition(partialTick).add(0, living.getBbHeight() * 0.5, 0);
            float r = Math.max(0.85f, living.getBbWidth() * 1.15f);
            float fade = Math.min(1.0f, zg.remainingTicks / 8.0f);
            float seed = (zg.entityId * 0.91f);

            // Два изящных перекрещивающихся гироскопических гравитационных кольца вокруг парящего тела!
            Vec3 n1 = new Vec3(Math.sin(timeSec * 0.9 + seed) * 0.55, 1.0, Math.cos(timeSec * 0.9 + seed) * 0.55);
            Vec3 n2 = new Vec3(-Math.cos(timeSec * 1.1 + seed) * 0.65, 0.85, Math.sin(timeSec * 1.1 + seed) * 0.65);

            VfxMeshBuilder.drawMagicRing(poseStack, center, n1, r, timeSec * 1.8f, 0.70f, 0.34f, 1.0f, 0.85f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center, n2, r * 0.78f, -timeSec * 2.5f, 1.0f, 0.86f, 0.62f, 0.72f * fade);
        }
        VfxMeshBuilder.endAdditive();
    }

    // =========================================================================
    // MYTHIC GRAVITY VFX CLASSES (9 COSMIC SPACE-TIME EFFECTS)
    // =========================================================================

    // GRAVITY VFX 1: Космическая ударная волна-кратер
    private static class GravShockwaveEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        GravShockwaveEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            int cnt = Math.min(95, (int) (34 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.15) * Math.PI * 0.5;
                double spd = (0.18 + RNG.nextDouble() * 0.44) * Math.min(1.8, scale);
                boolean gold = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.10, Math.sin(th) * Math.cos(phi) * spd),
                        0.13f + RNG.nextFloat() * 0.10f, 20 + RNG.nextInt(18),
                        gold ? 1.0f : 0.76f, gold ? 0.88f : 0.40f, gold ? 0.62f : 1.0f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 28f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, (0.5f + 2.6f * ease) * scale, 0.55f,
                    -timeSec * 2.5f, 0.72f, 0.34f, 1.0f, alpha * 0.85f);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    (0.3f + 1.8f * ease) * scale, (0.8f + 3.4f * ease) * scale, timeSec * 2.5f, 28,
                    0.82f, 0.44f, 1.0f, alpha * 0.90f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), (0.6f + 3.6f * ease) * scale,
                    t * 2.8f, 0.74f, 0.36f, 1.0f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.25, 0), new Vec3(0.3, 0.92, -0.25), (0.4f + 2.6f * ease) * scale,
                    -t * 4.5f, 1.0f, 0.88f, 0.65f, alpha * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 2: Летящая волна Грави-Импульса (3 расходящихся гравитационных кольца искажения)
    private static class GravPulseWaveEffect implements VfxEffect {
        final Vec3 origin, dir;
        int age = 0;

        GravPulseWaveEffect(Vec3 origin, Vec3 dir) {
            this.origin = origin;
            this.dir = dir.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 p = origin.add(dir.scale(age * 1.45));
            for (int i = 0; i < 4; i++) {
                spawnEmber(p.add((RNG.nextDouble() - 0.5) * 1.6, (RNG.nextDouble() - 0.5) * 1.6, (RNG.nextDouble() - 0.5) * 1.6),
                        new Vec3(0, 0.08, 0), 0.12f, 16, 0.82f, 0.50f, 1.0f);
            }
            return age < 14;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick, t = cur / 14f, fade = Math.max(0f, 1f - t * t);
            Vec3 head = origin.add(dir.scale(cur * 1.45));

            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawAccretionDisk(poseStack, head, dir, 0.35f + 0.6f * t, 1.45f + 1.45f * t,
                    timeSec * 5.0f, 24, 0.78f, 0.38f, 1.0f, fade * 0.92f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, head, dir, 1.4f + 1.6f * t, timeSec * 4.5f, 0.76f, 0.38f, 1.0f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, head.subtract(dir.scale(0.9)), dir, 1.0f + 1.1f * t, -timeSec * 6.0f, 1.0f, 0.88f, 0.64f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 3: Шлейф Невесомого Полёта (орбитальные кольца вокруг мага + космическая лента)
    private static class ZeroGDriftTrailEffect implements VfxEffect {
        final int entityId, activeDuration, totalLife;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        ZeroGDriftTrailEffect(int entityId, int duration, Vec3 startPos) {
            this.entityId = entityId;
            this.activeDuration = duration;
            this.totalLife = duration + 25;
            trail.add(startPos);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (age <= activeDuration && mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    Vec3 p = ent.position().add(0, 0.65, 0);
                    trail.add(p);
                    if (age % 2 == 0) {
                        boolean gold = (age % 4 == 0);
                        spawnEmber(p.add((RNG.nextDouble() - 0.5) * 0.9, (RNG.nextDouble() - 0.5) * 0.6, (RNG.nextDouble() - 0.5) * 0.9),
                                new Vec3(0, 0.05, 0), 0.11f, 20,
                                gold ? 1.0f : 0.76f, gold ? 0.88f : 0.42f, gold ? 0.62f : 1.0f);
                    }
                }
            }
            while (trail.size() > 36) trail.remove(0);
            return age < totalLife;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float fade = age <= activeDuration ? 1.0f : Math.max(0f, 1f - (age - activeDuration + partialTick) / 25.0f);
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.44f, 0.72f, 0.34f, 1.0f, fade * 0.85f);
            VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.18f, 1.0f, 0.90f, 0.68f, fade * 0.90f);
            VfxMeshBuilder.endAdditive();

            Minecraft mc = Minecraft.getInstance();
            if (age <= activeDuration && mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    Vec3 pos = ent.getPosition(partialTick).add(0, 0.25, 0);
                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(poseStack, pos, new Vec3(0.25, 0.95, 0.15), 1.35f, timeSec * 2.4f, 0.76f, 0.38f, 1.0f, 0.82f);
                    VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, 0.35, 0), new Vec3(-0.25, 0.95, -0.2), 1.05f, -timeSec * 3.4f, 1.0f, 0.88f, 0.65f, 0.70f);
                    VfxMeshBuilder.endAdditive();
                }
            }
        }
    }

    // GRAVITY VFX 4: Космическая нить гравитационного захвата
    private static class GravTetherBeamEffect implements VfxEffect {
        final Vec3 from, to;
        final float width;
        int age = 0;

        GravTetherBeamEffect(Vec3 from, Vec3 to, float width) {
            this.from = from;
            this.to = to;
            this.width = Math.max(0.10f, width);
        }

        @Override public boolean tick() { return ++age < 10; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 10f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawBeam(poseStack, from, to, width * fade, 0.74f, 0.36f, 1.0f, fade * 0.88f);
            VfxMeshBuilder.drawBeam(poseStack, from, to, width * 0.42f * fade, 1.0f, 0.90f, 0.68f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 5: ПОЛЕ НЕВЕСОМОСТИ (6.5-бл. космический купол + 3 вращающиеся астролябии + звёздная пыль!)
    private static class ZeroGSanctuaryEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        ZeroGSanctuaryEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10) {
                for (int i = 0; i < 6; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * (radius - 0.3);
                    boolean gold = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.15 + RNG.nextDouble() * 1.4, Math.sin(ang) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.02, 0.08 + RNG.nextDouble() * 0.06, (RNG.nextDouble() - 0.5) * 0.02),
                            0.12f, 34, gold ? 1.0f : 0.78f, gold ? 0.90f : 0.45f, gold ? 0.65f : 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 10.0f);
            float fade = Math.min(1f, (maxAge - cur) / 14.0f);
            float env = Math.max(0f, Math.min(rise, fade));
            float rNow = radius * (0.25f + 0.75f * rise);

            // 1. Мандала на земле + 3 гигантских перекрещивающихся гироскопа-астролябии!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), rNow,
                    timeSec * 0.45f, 0.70f, 0.34f, 1.0f, env * 0.92f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.18, 0), new Vec3(0, 1, 0), rNow * 0.64f,
                    -timeSec * 0.9f, 1.0f, 0.88f, 0.62f, env * 0.80f);

            Vec3 domeMid = center.add(0, rNow * 0.48, 0);
            VfxMeshBuilder.drawMagicRing(poseStack, domeMid, new Vec3(Math.sin(timeSec * 0.5), 0.7, Math.cos(timeSec * 0.5)),
                    rNow * 0.88f, timeSec * 0.8f, 0.78f, 0.40f, 1.0f, env * 0.62f);
            VfxMeshBuilder.drawMagicRing(poseStack, domeMid, new Vec3(-Math.cos(timeSec * 0.4), 0.7, Math.sin(timeSec * 0.4)),
                    rNow * 0.76f, -timeSec * 1.1f, 1.0f, 0.90f, 0.68f, env * 0.55f);
            VfxMeshBuilder.endAdditive();

            // 2. Прозрачный мерцающий космический купол искажения пространства
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, rNow, 0.95f, -timeSec * 0.22f,
                    0.68f, 0.30f, 1.0f, env * 0.34f);

            // 6 плавно поднимающихся спиральных лент невесомости внутри купола
            for (int k = 0; k < 6; k++) {
                List<Vec3> pts = new ArrayList<>(18);
                double baseAng = timeSec * 0.7 + (Math.PI * 2.0 * k) / 6.0;
                for (int s = 0; s <= 16; s++) {
                    float f = s / 16.0f;
                    double h = f * rNow * 0.88;
                    double rad = rNow * 0.82 * Math.sin(f * Math.PI * 0.72 + 0.35);
                    double ang = baseAng + f * 2.4;
                    pts.add(center.add(Math.cos(ang) * rad, h, Math.sin(ang) * rad));
                }
                boolean gold = (k % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.24f,
                        gold ? 1.0f : 0.72f, gold ? 0.88f : 0.36f, gold ? 0.62f : 1.0f, env * 0.58f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 6: ГРАВИТАЦИОННЫЙ ПРЕСС (огромная печать в небе, со свистом падающая вниз!)
    private static class GravityCrushEffect implements VfxEffect {
        final Vec3 target;
        final int maxAge;
        final float radius;
        int age = 0;
        final int slamTick = 8;

        GravityCrushEffect(Vec3 target, int duration, float radius) {
            this.target = target;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float dropT = Math.min(1.0f, cur / slamTick);
            float height = 11.0f * (1.0f - dropT * dropT * dropT); // резкое ускорение вниз!
            float fade = cur <= slamTick ? 1.0f : Math.max(0f, 1f - (cur - slamTick) / (maxAge - slamTick));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            // Падающий пресс-круг
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, height + 0.15, 0), new Vec3(0, 1, 0), radius,
                    timeSec * 4.5f, 0.78f, 0.34f, 1.0f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, height + 0.45, 0), new Vec3(0, 1, 0), radius * 0.68f,
                    -timeSec * 6.0f, 1.0f, 0.88f, 0.62f, fade * 0.90f);
            // Прицел на земле
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.08, 0), new Vec3(0, 1, 0), radius * 1.05f,
                    -timeSec * 2.0f, 0.62f, 0.26f, 1.0f, fade * 0.75f);
            VfxMeshBuilder.endAdditive();

            // 8 вертикальных полос сжатия пространства, идущих сверху вниз
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            for (int i = 0; i < 8; i++) {
                double ang = (Math.PI * 2.0 * i) / 8.0;
                Vec3 bot = target.add(Math.cos(ang) * radius * 0.75, 0.1, Math.sin(ang) * radius * 0.75);
                Vec3 top = bot.add(0, height + 2.5, 0);
                VfxMeshBuilder.drawBeam(poseStack, top, bot, 0.20f * fade, 0.78f, 0.38f, 1.0f, fade * 0.72f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 7: КОЛЬЦА САТУРНА (двойные наклонные планетные кольца + 6 лун со шлейфами вокруг мага!)
    private static class SaturnRingsEffect implements VfxEffect {
        final int entityId, maxAge;
        final float radius;
        final List<List<Vec3>> moonTrails = new ArrayList<>();
        int age = 0;

        SaturnRingsEffect(int entityId, int duration, float radius) {
            this.entityId = entityId;
            this.maxAge = duration;
            this.radius = radius;
            for (int i = 0; i < 6; i++) moonTrails.add(new ArrayList<>());
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return false;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return false;

            Vec3 center = ent.position().add(0, 1.15, 0);
            Vec3 normal = new Vec3(0.28, 0.94, 0.18).normalize();
            Vec3 right = normal.cross(new Vec3(1, 0, 0)).normalize();
            Vec3 fwd = right.cross(normal).normalize();

            for (int i = 0; i < 6; i++) {
                double ang = (age / 20.0) * 3.1 + (Math.PI * 2.0 * i) / 6.0;
                double r = (i % 2 == 0) ? radius * 0.88 : radius * 0.62;
                Vec3 mPos = center.add(right.scale(Math.cos(ang) * r)).add(fwd.scale(Math.sin(ang) * r));
                moonTrails.get(i).add(mPos);
                while (moonTrails.get(i).size() > 14) moonTrails.get(i).remove(0);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(entityId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));
            Vec3 center = ent.getPosition(partialTick).add(0, 1.15, 0);
            Vec3 normal = new Vec3(0.28, 0.94, 0.18).normalize();
            Vec3 right = normal.cross(new Vec3(1, 0, 0)).normalize();
            Vec3 fwd = right.cross(normal).normalize();

            // Двойной величественный диск Колец Сатурна!
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, normal, radius * 0.50f * env, radius * 0.72f * env,
                    timeSec * 1.6f, 36, 1.0f, 0.86f, 0.62f, env * 0.80f);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, normal, radius * 0.78f * env, radius * 1.04f * env,
                    -timeSec * 1.2f, 36, 0.74f, 0.34f, 1.0f, env * 0.85f);

            // 6 светящихся орбитальных лун с хвостами
            double curT = cur / 20.0;
            for (int i = 0; i < 6; i++) {
                double ang = curT * 3.1 + (Math.PI * 2.0 * i) / 6.0;
                double r = ((i % 2 == 0) ? radius * 0.88 : radius * 0.62) * env;
                Vec3 mPos = center.add(right.scale(Math.cos(ang) * r)).add(fwd.scale(Math.sin(ang) * r));
                boolean gold = (i % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, moonTrails.get(i), camPos, 0.14f,
                        gold ? 1.0f : 0.78f, gold ? 0.88f : 0.42f, gold ? 0.62f : 1.0f, env * 0.75f);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, mPos, 0.24f * env, 7, 10, timeSec * 2.5f + i,
                        gold ? 1.0f : 0.82f, gold ? 0.92f : 0.50f, gold ? 0.70f : 1.0f, env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, normal, radius * 1.06f * env, timeSec * 1.4f, 0.76f, 0.38f, 1.0f, env * 0.75f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 8: ЧЁРНАЯ ДЫРА (GARGANTUA! Горизонт событий + Фотонное кольцо + Аккреционный диск + Полярные джеты!)
    private static class BlackHoleEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        int age = 0;

        BlackHoleEffect(Vec3 center, int duration) {
            this.center = center;
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 4) {
                // Поток света и звёзд, затягиваемых по спирали внутрь горизонта событий!
                for (int i = 0; i < 7; i++) {
                    double th = RNG.nextDouble() * Math.PI * 2.0;
                    double phi = (RNG.nextDouble() - 0.5) * Math.PI * 0.85;
                    double dist = 5.5 + RNG.nextDouble() * 4.5;
                    Vec3 p = center.add(Math.cos(th) * Math.cos(phi) * dist, Math.sin(phi) * dist, Math.sin(th) * Math.cos(phi) * dist);
                    Vec3 toCenter = center.subtract(p).normalize();
                    Vec3 tang = new Vec3(-toCenter.z, 0.1, toCenter.x).normalize();
                    Vec3 vel = toCenter.scale(0.36).add(tang.scale(0.18));
                    boolean gold = (i % 2 == 0);
                    spawnEmber(p, vel, 0.14f + RNG.nextFloat() * 0.08f, 18,
                            gold ? 1.0f : 0.78f, gold ? 0.88f : 0.38f, gold ? 0.62f : 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 12.0f);
            float charge = cur / maxAge;
            // За 8 тиков до взрыва сингулярность сжимается и вспыхивает!
            float collapse = (cur > maxAge - 8f) ? (1.0f - ((cur - (maxAge - 8f)) / 8.0f) * 0.45f) : 1.0f;
            float s = open * collapse;

            Vec3 diskNormal = new Vec3(0.24, 0.95, -0.18).normalize();

            // 1. Наклонный золотисто-фиолетовый Аккреционный Диск + вертикальный диск гравитационного линзирования!
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, diskNormal, 1.35f * s, 5.4f * s,
                    timeSec * 2.4f, 40, 0.78f, 0.32f, 1.0f, 0.95f * open);
            VfxMeshBuilder.drawAccretionDisk(poseStack, center, diskNormal, 1.20f * s, 3.3f * s,
                    -timeSec * 3.8f, 36, 1.0f, 0.86f, 0.60f, 0.92f * open);

            // Релятивистские полярные джеты, бьющие вверх и вниз из полюсов Чёрной Дыры!
            Vec3 jetTop = center.add(diskNormal.scale(7.2 * s));
            Vec3 jetBot = center.subtract(diskNormal.scale(7.2 * s));
            VfxMeshBuilder.drawBeam(poseStack, center, jetTop, 0.42f * s, 0.76f, 0.36f, 1.0f, 0.72f * open);
            VfxMeshBuilder.drawBeam(poseStack, center, jetTop, 0.16f * s, 1.0f, 0.92f, 0.74f, 0.88f * open);
            VfxMeshBuilder.drawBeam(poseStack, center, jetBot, 0.42f * s, 0.76f, 0.36f, 1.0f, 0.72f * open);
            VfxMeshBuilder.drawBeam(poseStack, center, jetBot, 0.16f * s, 1.0f, 0.92f, 0.74f, 0.88f * open);

            // 6 спиральных лент света, закручивающихся в центр сингулярности!
            Vec3 right = diskNormal.cross(new Vec3(1, 0, 0)).normalize();
            Vec3 fwd = right.cross(diskNormal).normalize();
            for (int rIdx = 0; rIdx < 6; rIdx++) {
                List<Vec3> pts = new ArrayList<>(20);
                double basePhase = timeSec * 3.6 + (Math.PI * 2.0 * rIdx) / 6.0;
                for (int k = 0; k <= 18; k++) {
                    float f = k / 18.0f; // 0 = край, 1 = горизонт событий
                    double rad = (6.8 * (1.0 - f) + 1.15 * f) * s;
                    double ang = basePhase + f * 4.5;
                    double yWob = Math.sin(f * Math.PI * 2.0 + rIdx) * 0.45 * (1.0 - f);
                    pts.add(center.add(right.scale(Math.cos(ang) * rad))
                            .add(fwd.scale(Math.sin(ang) * rad))
                            .add(diskNormal.scale(yWob)));
                }
                boolean gold = (rIdx % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.26f * s,
                        gold ? 1.0f : 0.74f, gold ? 0.88f : 0.34f, gold ? 0.62f : 1.0f, 0.82f * open);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Вращающиеся рунические кольца вокруг аккреции
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, diskNormal, 5.8f * s, timeSec * 1.5f, 0.72f, 0.32f, 1.0f, 0.75f * open);
            VfxMeshBuilder.drawMagicRing(poseStack, center, diskNormal, 3.6f * s, -timeSec * 2.6f, 1.0f, 0.88f, 0.62f, 0.68f * open);
            VfxMeshBuilder.endAdditive();

            // 3. ГОРИЗОНТ СОБЫТИЙ: непроницаемо-чёрная дыра + ослепительное фотонное кольцо Эйнштейна!
            VfxMeshBuilder.beginTranslucent(ModShaders.EVENT_HORIZON);
            VfxMeshBuilder.drawCameraBillboard(poseStack, center, activeCamRot, (2.25f + charge * 0.25f) * s,
                    1.0f, 1.0f, 1.0f, 1.0f * open);
            VfxMeshBuilder.endAdditive();
        }
    }

    // GRAVITY VFX 9: ИНВЕРСИЯ НЕБА (зеркальные мандалы земля/небо + 8 восходящих столбов -> обрушение!)
    private static class SkyInversionEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;
        final int slamTick = 64;

        SkyInversionEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < slamTick) {
                for (int i = 0; i < 8; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean gold = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.2 + RNG.nextDouble() * 3.0, Math.sin(ang) * r),
                            new Vec3(0, 0.38 + RNG.nextDouble() * 0.25, 0), 0.14f, 24,
                            gold ? 1.0f : 0.76f, gold ? 0.88f : 0.38f, gold ? 0.64f : 1.0f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 10.0f);
            float fade = cur < slamTick ? 1.0f : Math.max(0f, 1f - (cur - slamTick) / (maxAge - slamTick));
            float env = Math.min(rise, fade);
            float rNow = radius * (0.3f + 0.7f * rise);

            // Земная мандала + зеркальная небесная мандала на высоте +12 блоков!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), rNow,
                    timeSec * 0.8f, 0.72f, 0.34f, 1.0f, env * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.24, 0), new Vec3(0, 1, 0), rNow * 0.62f,
                    -timeSec * 1.5f, 1.0f, 0.88f, 0.62f, env * 0.85f);

            // Небесное зеркало гравитации (падает вниз в момент slamTick!)
            float skyY = cur < slamTick ? 12.2f : Math.max(0.2f, 12.2f * (1.0f - Math.min(1f, (cur - slamTick) / 6.0f)));
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, skyY, 0), new Vec3(0, 1, 0), rNow * 0.92f,
                    -timeSec * 1.1f, 0.80f, 0.40f, 1.0f, env * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, skyY - 0.3, 0), new Vec3(0, 1, 0), rNow * 0.55f,
                    timeSec * 2.2f, 1.0f, 0.90f, 0.66f, env * 0.88f);
            VfxMeshBuilder.endAdditive();

            // 8 восходящих гравитационных спиральных лент, связывающих землю и небо
            VfxMeshBuilder.beginAdditive(ModShaders.GRAVITY_WARP);
            for (int k = 0; k < 8; k++) {
                List<Vec3> pts = new ArrayList<>(18);
                double baseAng = (Math.PI * 2.0 * k) / 8.0 + timeSec * 1.3;
                for (int s = 0; s <= 16; s++) {
                    float f = s / 16.0f;
                    double h = f * skyY;
                    double rad = rNow * (0.90 - 0.14 * Math.sin(f * Math.PI));
                    double ang = baseAng + f * 2.1;
                    pts.add(center.add(Math.cos(ang) * rad, h, Math.sin(ang) * rad));
                }
                boolean gold = (k % 2 == 0);
                VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.34f,
                        gold ? 1.0f : 0.72f, gold ? 0.88f : 0.34f, gold ? 0.62f : 1.0f, env * 0.75f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // ASH STATUS OVERLAYS (CINDER MARK RINGS + ASHEN REBIRTH PHOENIX HALO)
    // =========================================================================
    private static void renderAshStatuses(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientAshStatusManager.getAll();
        if (list.isEmpty()) return;

        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        for (ClientAshStatusManager.AshClientEntry ae : list) {
            Entity ent = mc.level.getEntity(ae.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            Vec3 pos = living.getPosition(partialTick);

            if (ae.markTicks > 0) {
                float fade = Math.min(1.0f, ae.markTicks / 10.0f);
                float r = Math.max(0.75f, living.getBbWidth() * 1.15f);
                // Тлеющая руна-мишень над головой и вокруг ног помеченного врага
                VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, living.getBbHeight() + 0.35, 0), new Vec3(0, 1, 0),
                        r * 0.72f, timeSec * 2.4f, 0.96f, 0.42f, 0.14f, 0.92f * fade);
                VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, 0.10, 0), new Vec3(0, 1, 0),
                        r, -timeSec * 1.6f, 0.72f, 0.32f, 0.18f, 0.72f * fade);
            }

            if (ae.rebirthTicks > 0) {
                float fade = Math.min(1.0f, ae.rebirthTicks / 12.0f);
                Vec3 mid = pos.add(0, 1.0, 0);
                // Корона Возрождения из Пепла вокруг мага
                VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, 0.12, 0), new Vec3(0, 1, 0), 1.65f,
                        timeSec * 1.6f, 0.96f, 0.44f, 0.16f, 0.85f * fade);
                VfxMeshBuilder.drawMagicRing(poseStack, mid, new Vec3(Math.sin(timeSec * 1.4) * 0.45, 0.9, Math.cos(timeSec * 1.4) * 0.45),
                        1.45f, -timeSec * 2.8f, 1.0f, 0.78f, 0.34f, 0.75f * fade);
            }
        }
        VfxMeshBuilder.endAdditive();
    }

    // =========================================================================
    // ASH SCHOOL VFX CLASSES (7 VOLUMETRIC VOLCANIC ASH & CINDER EFFECTS)
    // =========================================================================

    // ASH VFX 1: Взрыв густого вулканического пепла + тлеющих углей
    private static class AshBurstEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        AshBurstEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            int cnt = Math.min(95, (int) (36 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, phi = (RNG.nextDouble() - 0.15) * Math.PI * 0.55;
                double spd = (0.16 + RNG.nextDouble() * 0.42) * Math.min(1.8, scale);
                boolean ember = (i % 2 == 0);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(phi) * spd, Math.sin(phi) * spd + 0.12, Math.sin(th) * Math.cos(phi) * spd),
                        0.13f + RNG.nextFloat() * 0.10f, 22 + RNG.nextInt(18),
                        ember ? 0.98f : 0.42f, ember ? 0.44f : 0.38f, ember ? 0.14f : 0.40f);
            }
        }

        @Override public boolean tick() { return ++age < 30; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 30f, ease = 1f - (float) Math.pow(1f - t, 3.0), alpha = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.6f + 2.5f * ease) * scale, 10, 16,
                    -timeSec * 1.4f, 0.72f, 0.52f, 0.46f, alpha * 0.88f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), (0.6f + 3.4f * ease) * scale,
                    t * 2.6f, 0.96f, 0.42f, 0.14f, alpha);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 2: Струя Угольной Метки (плотный поток пепла и спираль углей)
    private static class CinderStreamEffect implements VfxEffect {
        final Vec3 start, end;
        int age = 0;

        CinderStreamEffect(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
            for (int i = 0; i < 18; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.12, 0.06, (RNG.nextDouble() - 0.5) * 0.12),
                        0.12f, 16, 0.98f, 0.46f, 0.15f);
            }
        }

        @Override public boolean tick() { return ++age < 14; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 14f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.36f * fade, 0.65f, 0.55f, 0.55f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.14f * fade, 1.0f, 0.52f, 0.18f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 3: Густое облако дыма и пепла (Пепельная Завеса / Удушающий Туман)
    private static class AshCloudEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        AshCloudEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 12) {
                for (int i = 0; i < 5; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius * 0.92;
                    boolean hot = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.25 + RNG.nextDouble() * 2.2, Math.sin(ang) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.04, 0.05 + RNG.nextDouble() * 0.05, (RNG.nextDouble() - 0.5) * 0.04),
                            0.12f, 22, hot ? 0.98f : 0.45f, hot ? 0.45f : 0.42f, hot ? 0.16f : 0.45f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 8.0f);
            float fade = Math.min(1f, (maxAge - cur) / 14.0f);
            float env = Math.max(0f, Math.min(rise, fade));
            float rNow = radius * (0.35f + 0.65f * rise);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0), rNow,
                    timeSec * 0.6f, 0.92f, 0.40f, 0.15f, env * 0.80f);
            VfxMeshBuilder.endAdditive();

            // Густой клубящийся купол дыма + 5 медленно дрейфующих внутренних клубов пепла!
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, rNow, 0.62f, -timeSec * 0.45f,
                    0.55f, 0.48f, 0.48f, env * 0.68f);
            for (int k = 0; k < 5; k++) {
                double ang = timeSec * 0.55 + (Math.PI * 2.0 * k) / 5.0;
                double rad = rNow * 0.48;
                Vec3 puff = center.add(Math.cos(ang) * rad, 1.1 + Math.sin(timeSec * 1.4 + k) * 0.45, Math.sin(ang) * rad);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, puff, (radius * 0.34f) * env, 8, 12,
                        timeSec * 0.8f + k, 0.48f, 0.42f, 0.44f, env * 0.58f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 4: Теневой блинк Порыва Золы (A -> B с вихрем пепла на обоих концах)
    private static class SmolderBlinkEffect implements VfxEffect {
        final Vec3 start, end;
        int age = 0;

        SmolderBlinkEffect(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
            for (int i = 0; i < 28; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.16, 0.08 + RNG.nextDouble() * 0.12, (RNG.nextDouble() - 0.5) * 0.16),
                        0.13f, 20, 0.96f, 0.44f, 0.16f);
            }
        }

        @Override public boolean tick() { return ++age < 20; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 20f, fade = Math.max(0f, 1f - t * t);
            List<Vec3> pts = new ArrayList<>(12);
            for (int s = 0; s <= 11; s++) {
                float f = s / 11.0f;
                pts.add(start.lerp(end, f).add(0, Math.sin(f * Math.PI) * 0.45, 0));
            }
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, 0.65f * fade, 0.55f, 0.46f, 0.48f, fade * 0.88f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, start, 0.6f + 1.4f * t, 8, 12, timeSec * 1.5f, 0.6f, 0.5f, 0.5f, fade * 0.78f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, end, 0.5f + 1.2f * t, 8, 12, -timeSec * 1.5f, 0.8f, 0.5f, 0.4f, fade * 0.78f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, start, end.subtract(start), 0.7f + 1.1f * t, timeSec * 4f, 0.96f, 0.44f, 0.16f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, end, end.subtract(start), 0.7f + 1.3f * t, -timeSec * 4f, 0.96f, 0.44f, 0.16f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 5: Пепельный Двойник (пульсирующий фантом-вихрь с притягивающими кольцами)
    private static class AshDecoyEffect implements VfxEffect {
        final Vec3 base;
        final int maxAge;
        int age = 0;

        AshDecoyEffect(Vec3 base, int duration) {
            this.base = base;
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(base.add(Math.cos(ang) * 0.6, RNG.nextDouble() * 1.8, Math.sin(ang) * 0.6),
                        new Vec3(0, 0.08, 0), 0.11f, 16, 0.98f, 0.48f, 0.16f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 6f), Math.min(1f, (maxAge - cur) / 8f)));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0), 1.85f * env,
                    timeSec * 2.2f, 0.96f, 0.42f, 0.14f, env * 0.90f);
            float tauntWave = (timeSec * 1.2f) % 1.0f;
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.25, 0), new Vec3(0, 1, 0), 1.0f + tauntWave * 5.0f,
                    -timeSec * 3.0f, 0.92f, 0.38f, 0.12f, (1f - tauntWave) * 0.65f * env);
            VfxMeshBuilder.endAdditive();

            // Вихревой силуэт пепельного фантома с тлеющим ядром-сердцем
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base, 2.0f * env, 0.55f * env, timeSec * 1.8f,
                    0.55f, 0.46f, 0.48f, 0.85f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, base.add(0, 1.15, 0), 0.28f * env, 8, 10, timeSec * 3.0f,
                    1.0f, 0.55f, 0.15f, 0.95f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 6: Погребальный Пеплопад (гигантская грозовая вулканическая туча + дождь углей)
    private static class PyroclasticFallEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        PyroclasticFallEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 8) {
                for (int i = 0; i < 8; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean hot = (i % 2 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 8.2, Math.sin(ang) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.06, -0.38 - RNG.nextDouble() * 0.22, (RNG.nextDouble() - 0.5) * 0.06),
                            0.14f, 24, hot ? 0.98f : 0.42f, hot ? 0.44f : 0.38f, hot ? 0.14f : 0.40f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 10f)));

            // Зона поражения на земле + небесная печать
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 0.7f, 0.94f, 0.40f, 0.14f, env * 0.85f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 8.4, 0), new Vec3(0, 1, 0), radius * 0.92f * env,
                    -timeSec * 1.1f, 0.98f, 0.46f, 0.16f, env * 0.82f);
            VfxMeshBuilder.endAdditive();

            // Мрачная клубящаяся вулканическая туча над головами
            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawSlimePad(poseStack, center.add(0, 8.2, 0), radius * env, 2.2f * env,
                    timeSec * 0.7f, 0.42f, 0.36f, 0.38f, 0.78f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ASH VFX 7: Столб детонации Угольной Метки / удара Пеплопада
    private static class CinderPillarEffect implements VfxEffect {
        final Vec3 base;
        final float scale;
        int age = 0;

        CinderPillarEffect(Vec3 base, float scale) {
            this.base = base;
            this.scale = scale;
            for (int i = 0; i < 26; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.12 + RNG.nextDouble() * 0.25;
                spawnEmber(base.add(0, 0.4, 0), new Vec3(Math.cos(a) * sp, 0.28 + RNG.nextDouble() * 0.30, Math.sin(a) * sp),
                        0.14f, 20, 0.98f, 0.46f, 0.14f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 24f, rise = Math.min(1f, (age + partialTick) / 3.5f), fade = Math.max(0f, 1f - t * t);
            float h = 6.2f * rise * scale;

            VfxMeshBuilder.beginTranslucent(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base, h, 1.15f * scale, timeSec * 1.8f, 0.55f, 0.45f, 0.46f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.ASH_SMOKE);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base, h * 0.9f, 0.55f * scale, -timeSec * 2.4f, 1.0f, 0.50f, 0.15f, fade * 0.95f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.10, 0), new Vec3(0, 1, 0), (1.0f + 2.0f * t) * scale,
                    t * 3.5f, 0.96f, 0.44f, 0.14f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // RARE CLOUD SCHOOL VFX: СОННЫЕ ОБЛАКА СО ЗВЁЗДАМИ, ПРОСВЕТ СОЛНЦА, ГРОЗЫ
    // =========================================================================

    private static void updateThunderheadTarget(int cloudId, Vec3 newTarget) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof ThunderheadEffect te && te.cloudId == cloudId) {
                te.targetPos = newTarget;
                return;
            }
        }
    }

    /**
     * Постоянные 3D-статусы Школы Облаков:
     * - Над каждым спящим врагом плывёт пушистое звёздное облачко-подушка и кружатся 3 золотых 3D-звезды!
     * - Вокруг игрока под Просветом Солнца сияет золотое солнечное кольцо исцеления.
     */
    private static void renderCloudStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientCloudStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientCloudStatusManager.CloudClientEntry ce : list) {
            Entity ent = mc.level.getEntity(ce.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            if (ce.sleepTicks > 0) {
                float fade = Math.min(1f, ce.sleepTicks / 10f);
                float bob = (float) Math.sin(timeSec * 2.2f + ce.entityId) * 0.12f;
                Vec3 crown = new Vec3(x, y + h + 0.52 + bob, z);

                // Пушистое лавандово-звёздное облачко сна над головой
                VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                VfxMeshBuilder.drawCloudCluster(poseStack, crown, w * 0.72f, 0.36f, w * 0.72f,
                        4, timeSec, ce.entityId * 0.7f, 0.70f, 0.64f, 0.98f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();

                // 3 вращающиеся золотые и перламутровые 3D-звёздочки вокруг облачка!
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                for (int i = 0; i < 3; i++) {
                    double ang = timeSec * 1.9 + i * (Math.PI * 2.0 / 3.0) + ce.entityId;
                    double rad = w * 0.88;
                    Vec3 sPos = crown.add(Math.cos(ang) * rad, Math.sin(timeSec * 3.0 + i * 2.1) * 0.14, Math.sin(ang) * rad);
                    float sr = (i == 1) ? 0.82f : 1.00f;
                    float sg = (i == 1) ? 0.90f : 0.94f;
                    float sb = (i == 1) ? 1.00f : 0.56f;
                    VfxMeshBuilder.drawStar3D(poseStack, sPos, 0.16f * fade, timeSec + i * 1.3f, sr, sg, sb, 0.95f * fade);
                }
                VfxMeshBuilder.endAdditive();

                // Нежное лунно-звёздное кольцо у ног спящего
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.08, z), new Vec3(0, 1, 0),
                        w * 0.95f, timeSec * 0.85f, 0.72f, 0.76f, 1.00f, 0.55f * fade);
                VfxMeshBuilder.endAdditive();
            }

            if (ce.sunTicks > 0) {
                float fade = Math.min(1f, ce.sunTicks / 12f);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.12, z), new Vec3(0, 1, 0),
                        1.45f, timeSec * 1.5f, 1.00f, 0.88f, 0.42f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 3. ОБЛАЧНАЯ ФОРМА (Пробужд. Школа Облаков): игрок превращается в живое солнечно-грозовое 3D-Облако с молниями!
            if (ce.cloudFormTicks > 0) {
                boolean isLocalFirst = (living == mc.player && mc.options.getCameraType().isFirstPerson());
                if (!isLocalFirst) {
                    float fade = Math.min(1f, ce.cloudFormTicks / 12f);
                    Vec3 bodyCenter = new Vec3(x, y + h * 0.56, z);

                    // Основное объёмное солнечно-грозовое тело облака
                    VfxMeshBuilder.beginTranslucent(ModShaders.STORM_CLOUD);
                    VfxMeshBuilder.drawCloudCluster(poseStack, bodyCenter, 1.25f * fade, 0.85f * fade, 1.25f * fade,
                            6, timeSec * 1.4f, ce.entityId * 1.3f, 0.92f, 0.94f, 1.00f, 0.92f * fade);
                    VfxMeshBuilder.endAdditive();

                    // Верхний пушистый золотисто-белый венец облака
                    VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                    VfxMeshBuilder.drawCloudCluster(poseStack, bodyCenter.add(0, 0.45 * fade, 0), 0.95f * fade, 0.52f * fade, 0.95f * fade,
                            5, timeSec * 1.8f, ce.entityId * 2.1f, 1.00f, 0.94f, 0.72f, 0.88f * fade);
                    VfxMeshBuilder.endAdditive();

                    // Искрящиеся золотисто-циановые дуги молний, бегущие по телу облака!
                    VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                    long seed = (long) (timeSec * 14.0f) + ce.entityId * 31L;
                    for (int k = 0; k < 2; k++) {
                        double a1 = timeSec * 3.8 + k * Math.PI;
                        double a2 = a1 + 1.85;
                        Vec3 p1 = bodyCenter.add(Math.cos(a1) * 1.05, Math.sin(timeSec * 5.0 + k) * 0.35, Math.sin(a1) * 1.05);
                        Vec3 p2 = bodyCenter.add(Math.cos(a2) * 1.05, -Math.sin(timeSec * 5.0 + k) * 0.35, Math.sin(a2) * 1.05);
                        VfxMeshBuilder.drawLightningBolt(poseStack, p1, p2, camPos, 0.065f * fade, 6, seed + k * 17L,
                                k == 0 ? 1.00f : 0.48f, k == 0 ? 0.90f : 0.94f, k == 0 ? 0.44f : 1.00f, 0.92f * fade);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 4. СХВАЧЕННАЯ ГИГАНТСКАЯ МОЛНИЯ В РУКЕ (Зевс / Луффи — 4.6-блоковое трещащее копьё молнии прямо в руке!)
            if (ce.heldLightningTicks > 0) {
                float fade = Math.min(1f, ce.heldLightningTicks / 8f);
                boolean isLocalFirst = (living == mc.player && mc.options.getCameraType().isFirstPerson());

                Vec3 lookDir = living.getViewVector(partialTick).normalize();
                Vec3 flatR = lookDir.cross(new Vec3(0, 1, 0));
                Vec3 right = flatR.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : flatR.normalize();
                Vec3 up = right.cross(lookDir).normalize();

                // В 1-м лице держим гигантскую молнию чуть правее и ниже прицела; в 3-м лице — прямо в правой руке!
                Vec3 grip;
                if (isLocalFirst) {
                    grip = new Vec3(x, y + living.getEyeHeight(), z)
                            .add(right.scale(0.58))
                            .add(up.scale(-0.34))
                            .add(lookDir.scale(0.85));
                } else {
                    grip = new Vec3(x, y + h * 0.68, z)
                            .add(right.scale(0.68))
                            .add(lookDir.scale(0.45));
                }

                Vec3 spearTail = grip.subtract(lookDir.scale(1.55));
                Vec3 spearTip  = grip.add(lookDir.scale(3.15));
                long lSeed = (long) (timeSec * 22.0f) + ce.entityId * 71L;

                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                // Толстая внешняя золотисто-циановая оболочка схваченной молнии
                VfxMeshBuilder.drawLightningBolt(poseStack, spearTail, spearTip, camPos,
                        0.26f * fade, 11, lSeed, 0.46f, 0.92f, 1.00f, 0.92f * fade);
                // Ослепительное белое-золотое ядро молнии
                VfxMeshBuilder.drawLightningBolt(poseStack, spearTail, spearTip, camPos,
                        0.13f * fade, 11, lSeed, 1.00f, 0.96f, 0.72f, fade);
                // 2 трещащих боковых ответвления от захвата руки!
                Vec3 forkA = grip.add(lookDir.scale(1.8)).add(right.scale(0.55)).add(up.scale(0.42));
                Vec3 forkB = grip.add(lookDir.scale(1.5)).add(right.scale(-0.45)).add(up.scale(-0.38));
                VfxMeshBuilder.drawLightningBolt(poseStack, grip, forkA, camPos, 0.08f * fade, 6, lSeed + 19L, 1.00f, 0.90f, 0.42f, 0.88f * fade);
                VfxMeshBuilder.drawLightningBolt(poseStack, grip, forkB, camPos, 0.07f * fade, 6, lSeed + 37L, 0.50f, 0.94f, 1.00f, 0.86f * fade);
                VfxMeshBuilder.endAdditive();

                // Электрическая сфера-заряд прямо в ладони, сжимающей молнию!
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, grip, 0.24f * fade, 7, 10, timeSec * 4.5f,
                        1.00f, 0.94f, 0.60f, 0.92f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // CLOUD VFX 1: Кумулюс-Таран (летящий сверхплотный облачный таран + звуковые кольца конденсата)
    private static class CumulusStrikeEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        CumulusStrikeEffect(Vec3 origin, Vec3 vel) {
            this.pos = origin;
            this.prevPos = origin;
            this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 14) trail.remove(0);

            for (int i = 0; i < 3; i++) {
                Vec3 off = new Vec3((RNG.nextDouble() - 0.5) * 0.75, (RNG.nextDouble() - 0.5) * 0.75, (RNG.nextDouble() - 0.5) * 0.75);
                spawnEmber(pos.add(off), vel.scale(-0.08).add(0, 0.03, 0), 0.14f, 14, 0.86f, 0.95f, 1.0f);
            }
            return age < 22;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 22f);

            // Пышный плотный облачный кулак-кластер
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudCluster(poseStack, cur, 1.05f, 0.85f, 1.05f, 5, timeSec * 1.8f, 1.4f,
                    0.95f, 0.98f, 1.00f, 0.92f * fade);
            VfxMeshBuilder.drawCloudPuff(poseStack, cur.subtract(dir.scale(0.65)), 0.72f, 0.62f, 0.72f,
                    timeSec * 2.2f, 3.1f, 0.80f, 0.92f, 1.00f, 0.78f * fade);
            VfxMeshBuilder.endAdditive();

            // Воздушный шлейф-лента и звуковые кольца сжатого воздуха (Mach rings)
            VfxMeshBuilder.beginAdditive(ModShaders.CLOUD_FLUFF);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.62f * fade, 0.82f, 0.94f, 1.00f, 0.62f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(dir.scale(0.35)), dir, 0.95f, timeSec * 5.0f, 0.86f, 0.96f, 1.00f, 0.92f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.subtract(dir.scale(0.55)), dir, 1.35f, -timeSec * 4.2f, 0.70f, 0.88f, 1.00f, 0.65f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 2: Взрыв плотного облака / Звёздный Крит Пробуждения!
    private static class CloudImpactEffect implements VfxEffect {
        final Vec3 center;
        final boolean starryCrit;
        final float scale;
        int age = 0;

        CloudImpactEffect(Vec3 center, boolean starryCrit, float scale) {
            this.center = center;
            this.starryCrit = starryCrit;
            this.scale = scale;
            int cnt = Math.min(48, (int) (22 * scale));
            for (int i = 0; i < cnt; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                double spd = (0.12 + RNG.nextDouble() * 0.24) * Math.min(2.2, scale);
                boolean gold = starryCrit && (i % 2 == 0);
                spawnEmber(center.add(0, 0.2, 0),
                        new Vec3(Math.cos(ang) * spd, 0.12 + RNG.nextDouble() * 0.26, Math.sin(ang) * spd),
                        0.16f, 22 + RNG.nextInt(12),
                        gold ? 1.00f : 0.82f, gold ? 0.93f : 0.94f, gold ? 0.52f : 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            // Разлетающийся вал пушистых облаков
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            int puffs = 6;
            for (int i = 0; i < puffs; i++) {
                double ang = i * (Math.PI * 2.0 / puffs) + t * 0.45;
                double dist = (0.35 + 1.55 * expand) * scale;
                Vec3 p = center.add(Math.cos(ang) * dist, 0.2 + expand * 0.65 * scale, Math.sin(ang) * dist);
                float pr = (0.48f + 0.35f * expand) * Math.min(2.4f, scale);
                if (starryCrit) {
                    VfxMeshBuilder.drawCloudPuff(poseStack, p, pr, pr * 0.72f, pr, timeSec, i * 1.7f, 0.74f, 0.68f, 1.00f, 0.80f * fade);
                } else {
                    VfxMeshBuilder.drawCloudPuff(poseStack, p, pr, pr * 0.72f, pr, timeSec, i * 1.7f, 0.94f, 0.97f, 1.00f, 0.85f * fade);
                }
            }
            VfxMeshBuilder.endAdditive();

            // Если это Звёздный Крит Пробуждения — вспышка разлетающихся золотых 3D-звёзд!
            if (starryCrit) {
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                for (int i = 0; i < 7; i++) {
                    double ang = i * (Math.PI * 2.0 / 7.0) + t * 1.6;
                    double rad = (0.4 + 1.8 * expand) * scale;
                    Vec3 sp = center.add(Math.cos(ang) * rad, 0.4 + Math.sin(t * Math.PI) * 1.2 * scale, Math.sin(ang) * rad);
                    VfxMeshBuilder.drawStar3D(poseStack, sp, 0.26f * Math.min(2.0f, scale) * fade, timeSec * 2.0f + i,
                            1.00f, 0.92f, 0.54f, fade);
                }
                VfxMeshBuilder.endAdditive();
            }

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    (0.8f + 2.4f * expand) * scale, t * 2.6f,
                    starryCrit ? 1.0f : 0.76f, starryCrit ? 0.90f : 0.92f, starryCrit ? 0.56f : 1.0f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 3: Колыбельное Облако (пышные звёздные сонные облака + 6 кружащихся 3D-звёзд!)
    private static class LullabyCloudEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        LullabyCloudEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean gold = (i != 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.35 + RNG.nextDouble() * 1.8, Math.sin(ang) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.02, 0.045 + RNG.nextDouble() * 0.03, (RNG.nextDouble() - 0.5) * 0.02),
                            0.13f, 26, gold ? 1.00f : 0.76f, gold ? 0.92f : 0.80f, gold ? 0.52f : 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 12f), Math.min(1f, (maxAge - cur) / 14f)));

            // Нежный звёздный ковёр из 5 объёмных лавандово-ночных облачных кластеров (с мерцающими звёздочками в шейдере!)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudCluster(poseStack, center.add(0, 0.65, 0), radius * 0.56f * env, 0.95f * env, radius * 0.56f * env,
                    6, timeSec * 0.65f, 0.5f, 0.64f, 0.58f, 0.98f, 0.76f * env);
            for (int i = 0; i < 4; i++) {
                double ang = i * (Math.PI * 0.5) + timeSec * 0.16;
                Vec3 pos = center.add(Math.cos(ang) * radius * 0.54 * env, 0.55 + Math.sin(timeSec * 1.4 + i) * 0.22, Math.sin(ang) * radius * 0.54 * env);
                VfxMeshBuilder.drawCloudCluster(poseStack, pos, radius * 0.42f * env, 0.78f * env, radius * 0.42f * env,
                        4, timeSec * 0.7f, 2.2f + i * 1.4f, 0.72f, 0.66f, 0.99f, 0.72f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 6 плавно парящих золотых и перламутровых 3D-звёзд над сонным облаком!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            for (int i = 0; i < 6; i++) {
                double ang = timeSec * 0.85 + i * (Math.PI / 3.0);
                double rad = radius * (0.40 + 0.34 * ((i % 2) == 0 ? 1.0 : 0.45)) * env;
                double yOff = 1.65 + Math.sin(timeSec * 2.1 + i * 1.3) * 0.48;
                Vec3 sp = center.add(Math.cos(ang) * rad, yOff, Math.sin(ang) * rad);
                boolean gold = (i % 2 == 0);
                VfxMeshBuilder.drawStar3D(poseStack, sp, (gold ? 0.28f : 0.21f) * env, timeSec + i,
                        gold ? 1.00f : 0.84f, gold ? 0.93f : 0.90f, gold ? 0.52f : 1.00f, 0.95f * env);
            }
            VfxMeshBuilder.endAdditive();

            // Колыбельные рунические кольца по краю зоны
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.55f, 0.70f, 0.72f, 1.00f, 0.75f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.22, 0), new Vec3(0, 1, 0),
                    radius * 0.62f * env, -timeSec * 0.85f, 1.00f, 0.92f, 0.58f, 0.55f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 4: Небесный Град Кулаков — Взлётный импульс + парящая облачная платформа + 2 заряженных кулака у плеч!
    private static class NimbusRideEffect implements VfxEffect {
        final int entityId, maxAge;
        final Vec3 launchOrigin;
        Vec3 lastPos;
        int age = 0;

        NimbusRideEffect(int entityId, int duration, Vec3 launchOrigin) {
            this.entityId = entityId;
            this.maxAge = duration;
            this.launchOrigin = launchOrigin;
            this.lastPos = launchOrigin;
            for (int i = 0; i < 24; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.22;
                spawnEmber(launchOrigin.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.24, Math.sin(a) * sp),
                        0.15f, 18, 0.88f, 0.96f, 1.00f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null && ent.isAlive()) {
                    lastPos = ent.position();
                    if (age % 2 == 0) {
                        double a = RNG.nextDouble() * Math.PI * 2.0;
                        spawnEmber(lastPos.add(Math.cos(a) * 1.2, -0.05, Math.sin(a) * 1.2),
                                new Vec3(Math.cos(a) * 0.04, -0.06, Math.sin(a) * 0.04),
                                0.13f, 14, 0.86f, 0.95f, 1.00f);
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            Minecraft mc = Minecraft.getInstance();
            Vec3 base = lastPos;
            Vec3 lookFlat = new Vec3(0, 0, 1);
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    base = new Vec3(
                            ent.xo + (ent.getX() - ent.xo) * partialTick,
                            ent.yo + (ent.getY() - ent.yo) * partialTick,
                            ent.zo + (ent.getZ() - ent.zo) * partialTick
                    );
                    Vec3 lk = ent.getLookAngle();
                    Vec3 f = new Vec3(lk.x, 0, lk.z);
                    if (f.lengthSqr() > 1e-4) lookFlat = f.normalize();
                }
            }
            Vec3 right = lookFlat.cross(new Vec3(0, 1, 0)).normalize();

            // 1. Взрывное облачное кольцо отталкивания в точке прыжка (первые 20 тиков)
            if (cur < 20f) {
                float lt = cur / 20f;
                float lFade = Math.max(0f, 1f - lt * lt);
                VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                VfxMeshBuilder.drawCloudCluster(poseStack, launchOrigin.add(0, 0.25, 0),
                        (1.2f + 2.2f * lt), 0.55f * lFade, (1.2f + 2.2f * lt),
                        6, timeSec * 1.8f, 1.5f, 0.94f, 0.98f, 1.00f, 0.85f * lFade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, launchOrigin.add(0, 0.12, 0), new Vec3(0, 1, 0),
                        1.0f + 3.2f * lt, timeSec * 3.5f, 0.82f, 0.95f, 1.00f, lFade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. Плотная парящая облачная подушка под ногами мага во время зависания!
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 7f), Math.min(1f, (maxAge - cur) / 8f)));
            Vec3 padPos = base.add(0, -0.18, 0);

            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudCluster(poseStack, padPos, 1.55f * env, 0.52f * env, 1.55f * env,
                    6, timeSec * 1.6f, 4.2f, 0.96f, 0.98f, 1.00f, 0.94f * env);
            // Во время серии ударов (тики 10..58) у плеч мага парят заряженные облачные перчатки!
            if (cur >= 9f && cur <= 58f) {
                float gEnv = Math.min(1f, Math.min((cur - 9f) / 4f, (58f - cur) / 5f));
                Vec3 leftOrb = base.add(0, 1.25 + Math.sin(timeSec * 8.0) * 0.14, 0).subtract(right.scale(1.45));
                Vec3 rightOrb = base.add(0, 1.25 - Math.sin(timeSec * 8.0) * 0.14, 0).add(right.scale(1.45));
                VfxMeshBuilder.drawCloudPuff(poseStack, leftOrb, 0.42f * gEnv, 0.42f * gEnv, 0.42f * gEnv,
                        timeSec * 2.5f, 2.1f, 0.92f, 0.97f, 1.00f, 0.85f * gEnv);
                VfxMeshBuilder.drawCloudPuff(poseStack, rightOrb, 0.42f * gEnv, 0.42f * gEnv, 0.42f * gEnv,
                        timeSec * 2.5f, 5.4f, 0.92f, 0.97f, 1.00f, 0.85f * gEnv);
            }
            VfxMeshBuilder.endAdditive();

            // 3. Небесное руническое кольцо под парящим облаком
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, padPos.add(0, -0.10, 0), new Vec3(0, 1, 0),
                    1.85f * env, timeSec * 2.8f, 0.78f, 0.93f, 1.00f, 0.78f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 4B: Удар гигантским скульптурным 3D облачным кулаком сверху вниз в землю!
    private static class CloudFistSlamEffect implements VfxEffect {
        final Vec3 start, impact, dir;
        final float scale;
        final float seed;
        final boolean isFinisher;
        int age = 0;
        static final int SLAM_TICKS = 3;
        static final int MAX_AGE = 16;

        CloudFistSlamEffect(Vec3 start, Vec3 impact, float scale) {
            this.start = start;
            this.impact = impact;
            Vec3 d = impact.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : d.normalize();
            this.scale = scale;
            this.seed = RNG.nextFloat() * 12.0f;
            this.isFinisher = scale > 1.35f;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == SLAM_TICKS) {
                int cnt = isFinisher ? 34 : 18;
                for (int i = 0; i < cnt; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double sp = (0.14 + RNG.nextDouble() * 0.28) * scale;
                    boolean gold = isFinisher && (i % 3 == 0);
                    spawnEmber(impact.add(0, 0.25, 0),
                            new Vec3(Math.cos(a) * sp, 0.14 + RNG.nextDouble() * 0.24, Math.sin(a) * sp),
                            0.14f * Math.min(1.5f, scale), 18,
                            gold ? 1.00f : 0.86f, gold ? 0.94f : 0.95f, gold ? 0.56f : 1.00f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;

            if (cur < SLAM_TICKS) {
                // Фаза стремительного удара кулака вниз (easeInQuad для ощущения веса и мощи!)
                float t = cur / SLAM_TICKS;
                float ease = t * t;
                Vec3 fistPos = start.lerp(impact.add(0, 0.55 * scale, 0), ease);

                // Скульптурный 3D облачный кулак!
                VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                float cr = isFinisher ? 1.00f : 0.95f;
                float cg = isFinisher ? 0.96f : 0.98f;
                float cb = isFinisher ? 0.84f : 1.00f;
                VfxMeshBuilder.drawCloudFist(poseStack, fistPos, dir, scale * 1.08f, timeSec * 2.2f, seed, cr, cg, cb, 0.95f);
                VfxMeshBuilder.endAdditive();

                // Плотный воздушный след-лента за летящим кулаком + звуковые кольца прорыва!
                List<Vec3> trailPts = List.of(start, start.lerp(fistPos, 0.5), fistPos);
                VfxMeshBuilder.beginAdditive(ModShaders.CLOUD_FLUFF);
                VfxMeshBuilder.drawRibbon(poseStack, trailPts, camPos, 0.65f * scale, 0.84f, 0.95f, 1.00f, 0.68f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, fistPos.subtract(dir.scale(0.35 * scale)), dir,
                        1.05f * scale, timeSec * 6.0f, isFinisher ? 1.0f : 0.82f, 0.95f, isFinisher ? 0.64f : 1.0f, 0.92f);
                VfxMeshBuilder.endAdditive();
            } else {
                // Фаза впечатывания кулака в землю и разлёта ударной волны пара!
                float postT = Math.min(1f, (cur - SLAM_TICKS) / (MAX_AGE - SLAM_TICKS));
                float fade = Math.max(0f, 1f - postT * postT);
                float expand = 1f - (1f - postT) * (1f - postT);

                VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                // Сам кулак на миг остаётся впечатанным в землю, затем растворяется
                if (postT < 0.62f) {
                    float fFade = 1f - (postT / 0.62f);
                    VfxMeshBuilder.drawCloudFist(poseStack, impact.add(0, 0.45 * scale, 0), dir,
                            scale * (1.12f + 0.18f * postT), timeSec * 1.5f, seed,
                            isFinisher ? 1.00f : 0.94f, 0.97f, isFinisher ? 0.86f : 1.00f, 0.92f * fFade);
                }
                // Разлетающийся по земле венец из 5 пушистых облачных клубов
                for (int i = 0; i < 5; i++) {
                    double ang = seed + i * (Math.PI * 2.0 / 5.0);
                    double dist = (0.55 + 2.1 * expand) * scale;
                    Vec3 p = impact.add(Math.cos(ang) * dist, 0.28 + expand * 0.45 * scale, Math.sin(ang) * dist);
                    float pr = (0.48f + 0.30f * expand) * scale;
                    VfxMeshBuilder.drawCloudPuff(poseStack, p, pr, pr * 0.65f, pr, timeSec, seed + i * 1.4f,
                            0.92f, 0.97f, 1.00f, 0.82f * fade);
                }
                VfxMeshBuilder.endAdditive();

                // Ударные кольца на земле
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, impact.add(0, 0.10, 0), new Vec3(0, 1, 0),
                        (0.95f + 2.85f * expand) * scale, postT * 3.0f,
                        isFinisher ? 1.00f : 0.78f, isFinisher ? 0.92f : 0.94f, isFinisher ? 0.56f : 1.00f, fade);
                if (isFinisher) {
                    VfxMeshBuilder.drawMagicRing(poseStack, impact.add(0, 0.26, 0), new Vec3(0, 1, 0),
                            (0.6f + 3.6f * expand) * scale, -postT * 3.8f,
                            0.80f, 0.94f, 1.00f, fade * 0.85f);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // CLOUD VFX 5: Грозовая Туча (охотящаяся свинцово-синяя туча с внутренними зарницами!)
    private static class ThunderheadEffect implements VfxEffect {
        final int cloudId;
        final int maxAge;
        Vec3 pos, prevPos, targetPos;
        int age = 0;

        ThunderheadEffect(int cloudId, Vec3 startPos, int duration) {
            this.cloudId = cloudId;
            this.pos = startPos;
            this.prevPos = startPos;
            this.targetPos = startPos;
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.22);

            if (age % 2 == 0) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                double r = RNG.nextDouble() * 2.1;
                boolean arc = (age % 6 == 0);
                spawnEmber(pos.add(Math.cos(ang) * r, -0.45, Math.sin(ang) * r),
                        new Vec3(0, arc ? -0.18 : -0.12, 0),
                        arc ? 0.14f : 0.08f, 14,
                        arc ? 0.65f : 0.45f, arc ? 0.88f : 0.62f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, t / 10f), Math.min(1f, (maxAge - t) / 12f)));

            // Многослойная тяжёлая грозовая туча (тёмная палитра включает внутренние зарницы в aether_cloud_fluff!)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudCluster(poseStack, cur, 2.55f * env, 1.25f * env, 2.55f * env,
                    7, timeSec * 1.1f, cloudId * 1.7f, 0.26f, 0.30f, 0.44f, 0.94f * env);
            VfxMeshBuilder.drawCloudCluster(poseStack, cur.add(0, 0.55, 0), 1.85f * env, 0.95f * env, 1.85f * env,
                    5, timeSec * 0.9f, cloudId * 2.9f + 1.0f, 0.38f, 0.44f, 0.58f, 0.82f * env);
            VfxMeshBuilder.endAdditive();

            // Грозовое электрическое кольцо под тучей
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(0, -0.65, 0), new Vec3(0, 1, 0),
                    2.15f * env, -timeSec * 2.2f, 0.46f, 0.76f, 1.00f, 0.68f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 6: Ветвящаяся 3D-Молния (двойной разряд с белым ядром и ударным кольцом)
    private static class LightningStrikeEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale;
        final long baseSeed;
        int age = 0;

        LightningStrikeEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
            this.baseSeed = RNG.nextLong();
            for (int i = 0; i < (int) (18 * scale); i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.14 + RNG.nextDouble() * 0.28;
                spawnEmber(end.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.15 + RNG.nextDouble() * 0.28, Math.sin(a) * sp),
                        0.13f, 14, 0.70f, 0.92f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 13; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 13f;
            float fade = Math.max(0f, 1f - t * t);
            long jitterSeed = baseSeed + (age / 2) * 31L;

            VfxMeshBuilder.beginAdditive(ModShaders.STORM_BOLT);
            // Внешняя электрическая дуга
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.34f * scale * fade, 11, jitterSeed,
                    0.45f, 0.75f, 1.00f, fade * 0.92f);
            // Яркое белое ядро молнии
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.14f * scale * fade, 11, jitterSeed,
                    1.00f, 1.00f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, end.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    (0.7f + 2.2f * t) * scale, timeSec * 5.0f, 0.62f, 0.88f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 7: ПРОСВЕТ СОЛНЦА — ОБЛАКА РАЗДВИГАЮТСЯ, РАСКРЫВАЯ СОЛНЦЕ И ЛУЧИ ИСЦЕЛЕНИЯ!
    private static class SunbreakBlessingEffect implements VfxEffect {
        final int entityId;
        final int maxAge;
        final float radius;
        Vec3 lastPos;
        int age = 0;

        SunbreakBlessingEffect(int entityId, int duration, float radius) {
            this.entityId = entityId;
            this.maxAge = duration;
            this.radius = radius;
            this.lastPos = Vec3.ZERO;
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null && ent.isAlive()) {
                    lastPos = ent.position();
                    if (age >= 10 && age % 2 == 0) {
                        for (int i = 0; i < 3; i++) {
                            double ang = RNG.nextDouble() * Math.PI * 2.0;
                            double r = Math.sqrt(RNG.nextDouble()) * (radius * 0.72);
                            spawnEmber(lastPos.add(Math.cos(ang) * r, 0.25 + RNG.nextDouble() * 1.4, Math.sin(ang) * r),
                                    new Vec3(0, 0.09 + RNG.nextDouble() * 0.06, 0),
                                    0.13f, 22, 1.00f, 0.92f, 0.48f);
                        }
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 base = lastPos;
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null) {
                    base = new Vec3(
                            ent.xo + (ent.getX() - ent.xo) * partialTick,
                            ent.yo + (ent.getY() - ent.yo) * partialTick,
                            ent.zo + (ent.getZ() - ent.zo) * partialTick
                    );
                }
            }

            float cur = age + partialTick;
            float fadeIn = Math.min(1f, cur / 10f);
            float fadeOut = Math.min(1f, (maxAge - cur) / 14f);
            float env = Math.max(0f, Math.min(fadeIn, fadeOut));

            // Анимация раздвигания облаков: с 0 до 16 тиков облака плавно расходятся в стороны!
            float partRaw = Math.max(0f, Math.min(1f, (cur - 3f) / 16f));
            float partEase = 1f - (1f - partRaw) * (1f - partRaw) * (1f - partRaw);
            // В конце (последние 16 тиков) облака мягко смыкаются обратно
            float closeBack = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16f) : 1f;
            float openFrac = partEase * closeBack;

            Vec3 skyCenter = base.add(0, 6.8, 0);

            // 1. ВЕЛИЧЕСТВЕННЫЕ РАЗДВИГАЮЩИЕСЯ ОБЛАКА С ЗОЛОТОЙ КАЙМОЙ (6 пышных кластеров по кругу!)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int i = 0; i < 6; i++) {
                double ang = i * (Math.PI / 3.0) + timeSec * 0.14;
                double dist = 0.85 + openFrac * 3.15;
                Vec3 cPos = skyCenter.add(Math.cos(ang) * dist, -0.35 + Math.sin(timeSec + i) * 0.15, Math.sin(ang) * dist);
                // Тёплый бело-золотой оттенок включает золотую солнечную окантовку (silver/gold lining) в aether_cloud_fluff!
                VfxMeshBuilder.drawCloudCluster(poseStack, cPos, 1.85f * env, 0.92f * env, 1.85f * env,
                        5, timeSec * 0.7f, 7.0f + i * 1.8f, 1.00f, 0.94f, 0.78f, 0.90f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 2. РАСКРЫВШЕЕСЯ СИЯЮЩЕЕ СОЛНЦЕ В ПРОСВЕТЕ МЕЖДУ ОБЛАКАМИ!
            if (openFrac > 0.05f) {
                Vec3 sunCenter = skyCenter.add(0, 0.75, 0);
                float sunScale = openFrac * env;

                VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, sunCenter, 1.15f * sunScale, 12, 16, timeSec * 1.4f,
                        1.00f, 0.95f, 0.62f, 0.95f * sunScale);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, sunCenter, 1.75f * sunScale, 10, 14, -timeSec * 0.9f,
                        1.00f, 0.82f, 0.32f, 0.42f * sunScale);
                VfxMeshBuilder.endAdditive();

                // 3. ЗОЛОТЫЕ СОЛНЕЧНЫЕ ЛУЧИ (GOD RAYS), ЛЬЮЩИЕСЯ СКВОЗЬ ПРОСВЕТ НА ИГРОКА!
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                // Внешний широкий конус мягкого света
                VfxMeshBuilder.drawSunbeamCone(poseStack, sunCenter.add(0, -0.5, 0), base.add(0, 0.05, 0),
                        1.45f * sunScale, radius * 0.88f * sunScale, timeSec * 0.35f,
                        1.00f, 0.88f, 0.42f, 0.62f * sunScale);
                // Внутренний яркий луч исцеления
                VfxMeshBuilder.drawSunbeamCone(poseStack, sunCenter.add(0, -0.5, 0), base.add(0, 0.05, 0),
                        0.72f * sunScale, radius * 0.42f * sunScale, -timeSec * 0.55f,
                        1.00f, 0.96f, 0.72f, 0.78f * sunScale);
                // Сияющие 3D-лучи-звёзды вокруг солнечного диска
                VfxMeshBuilder.drawStar3D(poseStack, sunCenter, 2.35f * sunScale, timeSec * 0.8f,
                        1.00f, 0.94f, 0.62f, 0.72f * sunScale);
                VfxMeshBuilder.endAdditive();

                // 4. Небесная и земная солнечные печати исцеления
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.09, 0), new Vec3(0, 1, 0),
                        radius * 0.82f * sunScale, timeSec * 1.1f, 1.00f, 0.88f, 0.40f, 0.88f * sunScale);
                VfxMeshBuilder.drawMagicRing(poseStack, sunCenter.add(0, -0.55, 0), new Vec3(0, 1, 0),
                        2.15f * sunScale, -timeSec * 1.5f, 1.00f, 0.95f, 0.65f, 0.82f * sunScale);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // CLOUD VFX 8: Облачная Наковальня (сжимается высоко в небе и сокрушительно падает вниз!)
    private static class CloudAnvilEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        CloudAnvilEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= 19) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(center.add(Math.cos(ang) * radius * 0.8, 0.2, Math.sin(ang) * radius * 0.8),
                        new Vec3(-Math.cos(ang) * 0.12, 0.14, -Math.sin(ang) * 0.12),
                        0.12f, 16, 0.82f, 0.92f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fadeOut = cur > 22f ? Math.max(0f, 1f - (cur - 22f) / (maxAge - 22f)) : 1f;

            // Фаза 1 (0..15): конденсация на высоте 9 бл.; Фаза 2 (15..19): стремительное падение!
            float dropT = cur < 15f ? 0f : Math.min(1f, (cur - 15f) / 4.0f);
            float dropEase = dropT * dropT;
            float anvilY = 9.0f * (1f - dropEase) + 1.05f * dropEase;
            float compress = Math.min(1f, cur / 15f);

            // По мере сжатия облако темнеет и тяжелеет (от белоснежного к стальному свинцу)
            float shade = 0.96f - 0.56f * compress;

            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            // Нижняя плотная ударная плита наковальни
            VfxMeshBuilder.drawCloudCluster(poseStack, center.add(0, anvilY, 0),
                    (2.8f - 0.45f * compress) * (1f + 0.35f * (1f - fadeOut)),
                    1.15f * fadeOut,
                    (2.8f - 0.45f * compress) * (1f + 0.35f * (1f - fadeOut)),
                    7, timeSec * 1.4f, 2.5f, shade, shade + 0.04f, shade + 0.14f, 0.94f * fadeOut);
            // Широкая «шляпка» наковальни сверху
            VfxMeshBuilder.drawCloudCluster(poseStack, center.add(0, anvilY + 1.55, 0),
                    3.65f, 0.95f * fadeOut, 3.65f,
                    7, timeSec * 1.1f, 6.1f, shade + 0.10f, shade + 0.12f, shade + 0.20f, 0.88f * fadeOut);
            VfxMeshBuilder.endAdditive();

            // Целевая печать удара на земле
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * (0.45f + 0.55f * compress), timeSec * 2.5f, 0.72f, 0.88f, 1.00f, 0.85f * fadeOut);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 9: УЛЬТА «ЗВЁЗДНАЯ КОЛЫБЕЛЬ» — НОЧНЫЕ СОННЫЕ ОБЛАКА + СОЗВЕЗДИЕ 9 ПАДАЮЩИХ 3D-ЗВЁЗД!
    private static class StarrySlumberEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        StarrySlumberEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10) {
                for (int i = 0; i < 5; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean gold = (i % 2 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, 0.4 + RNG.nextDouble() * 4.5, Math.sin(ang) * r),
                            new Vec3(0, 0.04, 0), 0.14f, 26,
                            gold ? 1.00f : 0.78f, gold ? 0.93f : 0.80f, gold ? 0.52f : 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 14f), Math.min(1f, (maxAge - cur) / 14f)));

            // 1. Нижняя пышная облачная перина + верхний звёздный облачный купол
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int i = 0; i < 6; i++) {
                double ang = i * (Math.PI / 3.0) + timeSec * 0.12;
                Vec3 lowPos = center.add(Math.cos(ang) * radius * 0.52 * env, 0.55 + Math.sin(timeSec + i) * 0.2, Math.sin(ang) * radius * 0.52 * env);
                VfxMeshBuilder.drawCloudCluster(poseStack, lowPos, 2.9f * env, 1.05f * env, 2.9f * env,
                        5, timeSec * 0.6f, 1.1f + i * 1.5f, 0.66f, 0.60f, 0.98f, 0.70f * env);

                Vec3 highPos = center.add(Math.cos(ang + 0.5) * radius * 0.56 * env, 7.6, Math.sin(ang + 0.5) * radius * 0.56 * env);
                VfxMeshBuilder.drawCloudCluster(poseStack, highPos, 3.2f * env, 1.35f * env, 3.2f * env,
                        5, timeSec * 0.5f, 5.2f + i * 1.3f, 0.52f, 0.46f, 0.92f, 0.74f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 2. СОЗВЕЗДИЕ ИЗ 9 СИЯЮЩИХ 3D-ЗВЁЗД (кружатся в небе -> с 104 по 114 тик падают дождём вниз!)
            float fallT = cur < 104f ? 0f : Math.min(1f, (cur - 104f) / 10.0f);
            float fallEase = fallT * fallT;
            if (cur <= 118f) {
                float starAlpha = cur > 114f ? Math.max(0f, 1f - (cur - 114f) / 4f) : env;
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                for (int i = 0; i < 9; i++) {
                    double ang = i * (Math.PI * 2.0 / 9.0) + timeSec * (0.65 + fallEase * 1.8);
                    double orbitR = radius * (i % 2 == 0 ? 0.68 : 0.36) * (1.0 - fallEase * 0.25) * env;
                    double baseH = 5.8 + Math.sin(timeSec * 1.8 + i * 1.1) * 0.65;
                    double yPos = baseH * (1.0 - fallEase) + 0.8 * fallEase;
                    Vec3 sPos = center.add(Math.cos(ang) * orbitR, yPos, Math.sin(ang) * orbitR);

                    boolean gold = (i % 3 != 0);
                    VfxMeshBuilder.drawStar3D(poseStack, sPos, (gold ? 0.52f : 0.40f) * env, timeSec * 1.7f + i,
                            gold ? 1.00f : 0.84f, gold ? 0.94f : 0.92f, gold ? 0.54f : 1.00f, starAlpha);

                    // Если звёзды падают — рисуем яркие кометные лучи-хвосты!
                    if (fallT > 0.02f) {
                        Vec3 tailTop = sPos.add(0, 3.2 * fallT, 0);
                        VfxMeshBuilder.drawBeam(poseStack, tailTop, sPos, 0.16f,
                                1.00f, 0.94f, 0.60f, starAlpha * 0.85f);
                    }
                }
                VfxMeshBuilder.endAdditive();
            }

            // 3. Гигантские небесные и земные звёздные печати
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.45f, 0.72f, 0.72f, 1.00f, 0.82f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 7.2, 0), new Vec3(0, 1, 0),
                    radius * 0.85f * env, -timeSec * 0.75f, 1.00f, 0.93f, 0.58f, 0.75f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // CLOUD VFX 10: УЛЬТА «СУПЕРЪЯЧЕЙКА» — ВРАЩАЮЩИЙСЯ ГРОЗОВОЙ МЕЗОЦИКЛОН + ВИХРЬ!
    private static class SupercellTempestEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        SupercellTempestEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 6) {
                for (int i = 0; i < 7; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean spark = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(ang) * r, spark ? 8.6 : 0.4, Math.sin(ang) * r),
                            new Vec3(-Math.sin(ang) * 0.18, spark ? -0.35 : 0.14, Math.cos(ang) * 0.18),
                            spark ? 0.14f : 0.10f, 18,
                            spark ? 0.66f : 0.56f, spark ? 0.90f : 0.72f, 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 12f), Math.min(1f, (maxAge - cur) / 12f)));

            // 1. Огромный вращающийся многоуровневый диск грозовых туч мезоциклона!
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int i = 0; i < 8; i++) {
                double ang = i * (Math.PI * 0.25) + timeSec * 0.52;
                Vec3 cPos = center.add(Math.cos(ang) * radius * 0.58 * env, 9.0, Math.sin(ang) * radius * 0.58 * env);
                VfxMeshBuilder.drawCloudCluster(poseStack, cPos, 3.6f * env, 1.75f * env, 3.6f * env,
                        6, timeSec * 1.2f, 10.0f + i * 1.4f, 0.24f, 0.28f, 0.42f, 0.92f * env);
            }
            // Центральное тёмное око бури (wall cloud)
            VfxMeshBuilder.drawCloudCluster(poseStack, center.add(0, 8.2, 0), 4.2f * env, 1.85f * env, 4.2f * env,
                    7, timeSec * 1.5f, 3.3f, 0.20f, 0.24f, 0.38f, 0.94f * env);
            VfxMeshBuilder.endAdditive();

            // 2. Нисходящий воздушный вихрь шквала
            VfxMeshBuilder.beginAdditive(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawVortexFunnel(poseStack, center.add(0, 0.1, 0), 8.5f * env,
                    1.6f * env, radius * 0.46f * env, timeSec * 2.2f, 0.48f, 0.72f, 1.00f, 0.34f * env);
            VfxMeshBuilder.endAdditive();

            // 3. Грозовые кольца на земле и под суперъячейкой
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 1.1f, 0.46f, 0.76f, 1.00f, 0.85f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 7.6, 0), new Vec3(0, 1, 0),
                    radius * 0.86f * env, -timeSec * 1.5f, 0.62f, 0.86f, 1.00f, 0.82f * env);
            VfxMeshBuilder.endAdditive();

        }
    }

    // =========================================================================
    // COMMON EARTH SCHOOL VFX (v0.20.0 — NATURAL SCULPTED CRAGS, ZERO NEON BOXES!)
    // =========================================================================

    private static void renderEarthStatuses(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientEarthStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientEarthStatusManager.EarthClientEntry ee : list) {
            Entity ent = mc.level.getEntity(ee.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float w = Math.max(0.65f, living.getBbWidth());

            // 1. Каменный Доспех: 4 вращающихся угловатых 3D-валуна-щита вокруг мага!
            if (ee.aegisTicks > 0) {
                float fade = Math.min(1f, ee.aegisTicks / 12f);
                VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
                for (int i = 0; i < 4; i++) {
                    double ang = timeSec * 1.45 + i * (Math.PI * 0.5);
                    double rad = w * 1.18 + 0.45;
                    Vec3 pPos = new Vec3(x + Math.cos(ang) * rad, y + 1.05 + Math.sin(timeSec * 2.8 + i * 1.5) * 0.14, z + Math.sin(ang) * rad);
                    VfxMeshBuilder.drawRockBoulder(poseStack, pPos, 0.46f * fade, timeSec * 1.8f + i, i * 1.1f, i * 2.3f,
                            0.84f, 0.78f, 0.72f, 0.96f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.10, z), new Vec3(0, 1, 0),
                        w * 1.35f + 0.45f, -timeSec * 1.1f, 0.86f, 0.58f, 0.22f, 0.65f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. Раскол Брони: тёмный сейсмический разлом под ногами врага
            if (ee.sunderTicks > 0) {
                float fade = Math.min(1f, ee.sunderTicks / 10f);
                VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
                VfxMeshBuilder.drawSeismicDisc(poseStack, new Vec3(x, y + 0.08, z), w * 1.35f + 0.35f,
                        ee.entityId * 0.8f, 0.90f, 0.58f, 0.20f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // EARTH VFX 1: Сейсмический взрыв (трещины на земле + фонтан разлетающихся 3D каменных глыб!)
    private static class EarthSeismicBurstEffect implements VfxEffect {
        final Vec3 center;
        final boolean heavyShrapnel;
        final float scale;
        final float seed;
        int age = 0;

        EarthSeismicBurstEffect(Vec3 center, boolean heavyShrapnel, float scale) {
            this.center = center;
            this.heavyShrapnel = heavyShrapnel;
            this.scale = scale;
            this.seed = RNG.nextFloat() * 10.0f;
            int cnt = Math.min(46, (int) (16 * scale));
            for (int i = 0; i < cnt; i++) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                double spd = (0.12 + RNG.nextDouble() * 0.26) * Math.min(2.2, scale);
                boolean ember = (i % 4 == 0);
                spawnEmber(center.add(0, 0.2, 0),
                        new Vec3(Math.cos(ang) * spd, 0.16 + RNG.nextDouble() * 0.30, Math.sin(ang) * spd),
                        0.14f, 20 + RNG.nextInt(12),
                        ember ? 0.96f : 0.64f, ember ? 0.62f : 0.54f, ember ? 0.22f : 0.44f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 28f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.08, 0), (1.1f + 2.35f * expand) * scale,
                    seed, 0.92f, 0.58f, 0.20f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            int rocks = heavyShrapnel ? 8 : 5;
            for (int i = 0; i < rocks; i++) {
                double ang = seed + i * (Math.PI * 2.0 / rocks);
                double r = (0.35 + 1.85 * t) * scale;
                double arcY = Math.sin(t * Math.PI) * (1.25 + (i % 2) * 0.55) * Math.min(2.2, scale);
                Vec3 rPos = center.add(Math.cos(ang) * r, 0.18 + arcY, Math.sin(ang) * r);
                float sz = (0.28f + (i % 3) * 0.08f) * Math.min(2.0f, scale) * fade;
                VfxMeshBuilder.drawRockBoulder(poseStack, rPos, sz, timeSec * 4.5f + i, timeSec * 3.2f + i * 1.4f,
                        seed + i * 2.1f, 0.84f, 0.76f, 0.68f, 0.96f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    (0.8f + 2.5f * expand) * scale, t * 2.0f, 0.88f, 0.58f, 0.22f, fade * 0.68f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 2: Обвал Валуна
    private static class EarthBoulderEffect implements VfxEffect {
        Vec3 pos, prevPos, vel;
        final float scale;
        final float seed;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        EarthBoulderEffect(Vec3 origin, Vec3 vel, float scale) {
            this.pos = origin;
            this.prevPos = origin;
            this.vel = vel;
            this.scale = scale;
            this.seed = RNG.nextFloat() * 12.0f;
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            vel = vel.add(0, -0.075, 0);
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 12) trail.remove(0);

            if (age % 2 == 0) {
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.6, (RNG.nextDouble() - 0.5) * 0.6, (RNG.nextDouble() - 0.5) * 0.6),
                        new Vec3(0, -0.04, 0), 0.12f, 14, 0.72f, 0.60f, 0.44f);
            }
            return age < 32;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 32f);

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawRockBoulder(poseStack, cur, scale, timeSec * 5.5f, timeSec * 4.2f, seed,
                    0.86f, 0.78f, 0.70f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            if (trail.size() >= 2) {
                VfxMeshBuilder.beginAdditive(ModShaders.EARTH_STONE);
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.36f * scale * fade, 0.80f, 0.56f, 0.24f, 0.42f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // EARTH VFX 3: Гряда Клыков (остроконечные 5-гранные базальтовые клыки + боковые осколки)
    private static class EarthSpikeEffect implements VfxEffect {
        final Vec3 base, axis;
        final float scale;
        final float seed;
        int age = 0;

        EarthSpikeEffect(Vec3 base, Vec3 dir, float scale) {
            this.base = base;
            Vec3 lean = new Vec3(dir.x * 0.28, 1.0, dir.z * 0.28);
            this.axis = lean.normalize();
            this.scale = scale;
            this.seed = RNG.nextFloat() * 6.28f;
            for (int i = 0; i < 14; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.08 + RNG.nextDouble() * 0.18;
                spawnEmber(base.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.24, Math.sin(a) * sp),
                        0.12f, 18, 0.82f, 0.62f, 0.32f);
            }
        }

        @Override public boolean tick() { return ++age < 34; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 4.0f);
            float sink = cur > 24f ? Math.max(0f, 1f - (cur - 24f) / 10f) : 1f;
            float env = rise * sink;

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, base.add(0, 0.07, 0), 1.75f * scale * rise, seed,
                    0.90f, 0.56f, 0.20f, 0.82f * sink);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.25, 0), axis,
                    3.5f * scale * env, 0.76f * scale, seed, 0.86f, 0.78f, 0.70f, 0.96f * sink);
            Vec3 sideA = axis.add(Math.cos(seed) * 0.55, -0.15, Math.sin(seed) * 0.55).normalize();
            Vec3 sideB = axis.add(-Math.cos(seed) * 0.55, -0.15, -Math.sin(seed) * 0.55).normalize();
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.2, 0), sideA,
                    2.0f * scale * env, 0.46f * scale, seed + 1.2f, 0.80f, 0.74f, 0.66f, 0.94f * sink);
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.2, 0), sideB,
                    1.8f * scale * env, 0.42f * scale, seed + 2.6f, 0.80f, 0.74f, 0.66f, 0.94f * sink);
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 4: «ГРЕБЕНЬ СКАЛЫ» — зубчатая гряда из 7 острых 5-гранных скальных пиков разной высоты (никаких коробок!)
    private static class EarthRampartEffect implements VfxEffect {
        final Vec3 center, normal, right;
        final int maxAge;
        int age = 0;

        EarthRampartEffect(Vec3 center, Vec3 normal, int duration) {
            this.center = center;
            this.normal = normal.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : normal.normalize();
            this.right = this.normal.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 5 == 0) {
                double off = (RNG.nextDouble() - 0.5) * 5.2;
                spawnEmber(center.add(right.scale(off)).add(0, 0.25, 0), new Vec3(0, 0.06, 0),
                        0.11f, 18, 0.76f, 0.62f, 0.42f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 6.5f);
            float easeRise = 1f - (1f - rise) * (1f - rise);
            float fallT = cur > (maxAge - 9f) ? Math.min(1f, (cur - (maxAge - 9f)) / 9.0f) : 0f;
            float alpha = cur > (maxAge - 4f) ? Math.max(0f, 1f - (cur - (maxAge - 4f)) / 4.0f) : 1f;

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            // 7 перекрывающихся скульптурных скальных пиков разной высоты и наклона!
            float[] heights = {2.35f, 3.05f, 3.55f, 3.95f, 3.45f, 2.95f, 2.25f};
            float[] widths  = {0.72f, 0.84f, 0.92f, 1.02f, 0.90f, 0.82f, 0.70f};
            for (int i = -3; i <= 3; i++) {
                int idx = i + 3;
                double curveBack = -Math.abs(i) * 0.22 + ((i % 2 == 0) ? 0.08 : -0.08);
                double fallFwd = fallT * fallT * 2.2;
                float hNow = heights[idx] * easeRise * (1.0f - fallT * 0.35f);

                Vec3 peakBase = center
                        .add(right.scale(i * 0.92))
                        .add(normal.scale(curveBack + fallFwd))
                        .add(0, -0.15, 0);

                float leanSide = i * 0.06f;
                float leanFwd = 0.08f + fallT * 0.95f;
                float tiltX = (float) (normal.x * leanFwd + right.x * leanSide);
                float tiltZ = (float) (normal.z * leanFwd + right.z * leanSide);

                VfxMeshBuilder.drawCragMonolith(poseStack, peakBase, widths[idx], widths[idx] * 0.56f, hNow,
                        idx * 1.15f, tiltX, tiltZ, 0.86f, 0.78f, 0.70f, 0.96f * alpha);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.07, 0), 3.6f * easeRise, 0.4f,
                    0.88f, 0.56f, 0.20f, 0.65f * alpha);
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 5: Подземный Рывок
    private static class EarthBurrowEffect implements VfxEffect {
        final int entityId, maxAge;
        final List<Vec3> ridge = new ArrayList<>();
        Vec3 lastPos;
        int age = 0;

        EarthBurrowEffect(int entityId, int duration, Vec3 start) {
            this.entityId = entityId;
            this.maxAge = duration;
            this.lastPos = start;
            ridge.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent != null && ent.isAlive()) {
                    lastPos = ent.position();
                    ridge.add(lastPos);
                    if (ridge.size() > 14) ridge.remove(0);
                    for (int i = 0; i < 3; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2.0;
                        spawnEmber(lastPos.add(Math.cos(a) * 0.8, 0.2, Math.sin(a) * 0.8),
                                new Vec3(Math.cos(a) * 0.12, 0.22 + RNG.nextDouble() * 0.18, Math.sin(a) * 0.12),
                                0.13f, 16, 0.82f, 0.64f, 0.38f);
                    }
                }
            }
            return age < maxAge + 8;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur > maxAge ? Math.max(0f, 1f - (cur - maxAge) / 8f) : 1f;

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            for (int i = 0; i < ridge.size(); i++) {
                float f = (float) (i + 1) / ridge.size();
                Vec3 p = ridge.get(i);
                VfxMeshBuilder.drawRockBoulder(poseStack, p.add(0, 0.35 * f, 0), 0.72f * f * fade,
                        timeSec * 3.0f + i, i * 0.9f, i * 1.7f, 0.86f, 0.78f, 0.68f, 0.94f * f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, lastPos.add(0, 0.08, 0), 2.3f * fade, timeSec * 1.5f,
                    0.90f, 0.58f, 0.22f, 0.78f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 6: Молот Титана
    private static class GaiaHammerEffect implements VfxEffect {
        final Vec3 impact, dir, right;
        final int maxAge;
        int age = 0;

        GaiaHammerEffect(Vec3 impact, Vec3 dir, int duration) {
            this.impact = impact;
            this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
            this.right = this.dir.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 10) {
                for (int i = 0; i < 32; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.16 + RNG.nextDouble() * 0.34;
                    spawnEmber(impact.add(0, 0.3, 0), new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.32, Math.sin(a) * sp),
                            0.15f, 22, 0.90f, 0.64f, 0.28f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur > 16f ? Math.max(0f, 1f - (cur - 16f) / (maxAge - 16f)) : 1f;

            float swingAngle;
            if (cur < 6f) {
                swingAngle = -0.35f - 0.65f * (cur / 6f);
            } else if (cur < 10f) {
                float p = (cur - 6f) / 4f;
                swingAngle = -1.0f + 2.45f * (p * p);
            } else {
                swingAngle = 1.45f;
            }

            Vec3 pivot = impact.subtract(dir.scale(3.6)).add(0, 1.2, 0);
            Vec3 shaftDir = new Vec3(dir.x * Math.sin(swingAngle), Math.cos(swingAngle), dir.z * Math.sin(swingAngle)).normalize();
            Vec3 headPos = pivot.add(shaftDir.scale(4.2));
            Vec3 headUp = shaftDir;
            Vec3 headFwd = right.cross(headUp).normalize();

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            // Гранёная каменная рукоять + многослойный боёк с ударными валунами по торцам!
            VfxMeshBuilder.drawStoneSlab(poseStack, pivot.add(shaftDir.scale(2.0)), headFwd, headUp,
                    0.20f, 2.05f, 0.20f, 0.72f, 0.62f, 0.50f, 0.95f * fade);
            VfxMeshBuilder.drawStoneSlab(poseStack, headPos, headFwd, headUp,
                    0.92f, 0.84f, 1.42f, 0.88f, 0.78f, 0.68f, 0.98f * fade);
            VfxMeshBuilder.drawRockBoulder(poseStack, headPos.add(headFwd.scale(1.35)), 0.78f, 0.4f, 0.2f, 1.2f,
                    0.82f, 0.74f, 0.64f, 0.96f * fade);
            VfxMeshBuilder.drawRockBoulder(poseStack, headPos.subtract(headFwd.scale(1.35)), 0.78f, -0.4f, -0.2f, 3.4f,
                    0.82f, 0.74f, 0.64f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            if (cur >= 9.5f) {
                float p = Math.min(1f, (cur - 9.5f) / 14f);
                VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
                VfxMeshBuilder.drawSeismicDisc(poseStack, impact.add(0, 0.09, 0), 1.8f + 4.8f * p, 0.7f,
                        0.90f, 0.58f, 0.20f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // EARTH VFX 7: Тектонический Разлом
    private static class EarthquakeFaultEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        EarthquakeFaultEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 8) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    spawnEmber(center.add(Math.cos(a) * r, 0.15, Math.sin(a) * r),
                            new Vec3(0, 0.16 + RNG.nextDouble() * 0.24, 0),
                            0.13f, 20, 0.86f, 0.62f, 0.28f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 14f)));

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.09, 0), radius * env, 0.2f,
                    0.90f, 0.58f, 0.20f, 0.84f * env);
            float pulseRing = (timeSec * 0.95f) % 1.0f;
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.14, 0), radius * (0.25f + 0.75f * pulseRing) * env, 1.6f,
                    0.94f, 0.68f, 0.26f, (1f - pulseRing) * 0.68f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            for (int i = 0; i < 8; i++) {
                double ang = i * (Math.PI * 0.25) + 0.35;
                double r = radius * (i % 2 == 0 ? 0.65 : 0.38) * env;
                double bounce = Math.abs(Math.sin(timeSec * 4.5 + i * 1.1)) * 0.95;
                Vec3 pos = center.add(Math.cos(ang) * r, 0.3 + bounce, Math.sin(ang) * r);
                VfxMeshBuilder.drawRockBoulder(poseStack, pos, 0.52f * env, timeSec * 2.5f + i, timeSec * 1.8f,
                        i * 2.3f, 0.86f, 0.78f, 0.68f, 0.94f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.45f, 0.88f, 0.58f, 0.22f, 0.65f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 8: «ГНЕВ МОНОЛИТОВ» — 6 заострённых 5-гранных скальных обелисков в небе (никаких прямоугольных коробок!)
    private static class MonolithCataclysmEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        static final int[] SLAM_TICKS = {24, 40, 56, 72, 88, 108};
        int age = 0;

        MonolithCataclysmEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10 && age % 2 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(0, 0.22 + RNG.nextDouble() * 0.16, 0), 0.13f, 22, 0.86f, 0.62f, 0.26f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 12f), Math.min(1f, (maxAge - cur) / 14f)));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.55f, 0.88f, 0.58f, 0.22f, 0.72f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 9.2, 0), new Vec3(0, 1, 0),
                    radius * 0.82f * env, -timeSec * 0.85f, 0.94f, 0.72f, 0.30f, 0.65f * env);
            VfxMeshBuilder.endAdditive();

            // 6 заострённых 5-гранных скальных монолитов в небе!
            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            for (int i = 0; i < 6; i++) {
                int slamTick = SLAM_TICKS[i];
                if (cur > slamTick + 1) continue;

                boolean isFinal = (i == 5);
                double ang = i * (Math.PI * 2.0 / 5.0);
                Vec3 landPos = isFinal ? center : center.add(Math.cos(ang) * 4.4, 0, Math.sin(ang) * 4.4);

                float dropT = cur < (slamTick - 6f) ? 0f : Math.min(1f, (cur - (slamTick - 6f)) / 6.0f);
                float dropEase = dropT * dropT;
                float hoverH = (isFinal ? 9.5f : 7.0f) + (float) Math.sin(timeSec * 2.4 + i) * 0.40f;
                float yPos = hoverH * (1f - dropEase);
                float sc = isFinal ? 1.48f : 1.0f;

                VfxMeshBuilder.drawCragMonolith(poseStack, landPos.add(0, yPos, 0),
                        0.95f * sc * env, 0.56f * sc * env, 4.4f * sc * env,
                        (float) ang + i * 0.6f, 0.03f, -0.03f,
                        0.88f, 0.80f, 0.70f, 0.96f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // EARTH VFX 9: Впечатанный в землю заострённый 5-гранный скальный Монолит с кратером!
    private static class MonolithSlamEffect implements VfxEffect {
        final Vec3 pos, dir;
        final boolean isFinal;
        final float scale;
        int age = 0;
        static final int MAX_AGE = 42;

        MonolithSlamEffect(Vec3 pos, Vec3 dir, boolean isFinal, float scale) {
            this.pos = pos;
            this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : dir.normalize();
            this.isFinal = isFinal;
            this.scale = scale;
            int cnt = isFinal ? 40 : 20;
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.14 + RNG.nextDouble() * 0.30) * scale;
                spawnEmber(pos.add(0, 0.4, 0), new Vec3(Math.cos(a) * sp, 0.20 + RNG.nextDouble() * 0.36, Math.sin(a) * sp),
                        0.14f, 22, 0.88f, 0.64f, 0.26f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur > 26f ? Math.max(0f, 1f - (cur - 26f) / (MAX_AGE - 26f)) : 1f;
            float expand = Math.min(1f, cur / 12f);

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, pos.add(0, 0.10, 0), (1.8f + 3.4f * expand) * scale,
                    scale * 2.1f, 0.90f, 0.58f, 0.20f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();

            float sink = cur > 26f ? (cur - 26f) / (MAX_AGE - 26f) * 2.2f : 0f;
            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawCragMonolith(poseStack, pos.add(0, -0.15 - sink, 0),
                    0.92f * scale, 0.54f * scale, 4.1f * scale,
                    scale * 1.9f, (float) (dir.x * 0.08), (float) (dir.z * 0.08),
                    0.88f, 0.80f, 0.70f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            if (cur < 18f) {
                float wt = cur / 18f;
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, 0.14, 0), new Vec3(0, 1, 0),
                        (1.2f + 4.4f * wt) * scale, wt * 2.4f, 0.90f, 0.64f, 0.24f, (1f - wt) * 0.78f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // =========================================================================
    // MYTHIC VOID SCHOOL VFX v0.11.1 — ИЗМЕРЕНИЕ ПУСТОТЫ, ВРАТА, РАЗРЕЗЫ И КРАХ
    // =========================================================================

    private static void renderVoidStatuses(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientVoidStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientVoidStatusManager.VoidClientEntry ve : list) {
            Entity ent = mc.level.getEntity(ve.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            // 1. Для других игроков в мультиплеере — эфирный силуэт странника в Разломе
            if (ve.realmTicks > 0 && living != mc.player) {
                float fade = Math.min(1f, ve.realmTicks / 8f);
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
                VfxMeshBuilder.drawCameraBillboard(poseStack, new Vec3(x, y + 1.0, z), activeCamRot, 1.15f * fade,
                        1.00f, 0.20f, 0.60f, 0.75f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. Эрозия Пустоты: 1..4 вращающихся глянцевых 3D-осколка + тонкое малиново-бирюзовое кольцо
            if (ve.erosionTicks > 0 && ve.erosionStacks > 0) {
                float fade = Math.min(1f, ve.erosionTicks / 10f);
                int stacks = Math.min(4, ve.erosionStacks);
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                for (int i = 0; i < stacks; i++) {
                    double ang = timeSec * 2.8 + i * (Math.PI * 2.0 / stacks) + ve.entityId;
                    double rad = w * 0.94 + 0.28;
                    Vec3 sPos = new Vec3(x + Math.cos(ang) * rad, y + h * 0.56 + Math.sin(timeSec * 3.8 + i * 1.5) * 0.20, z + Math.sin(ang) * rad);
                    Vec3 axis = new Vec3(-Math.sin(ang) * 0.35, 1.0, Math.cos(ang) * 0.35).normalize();
                    VfxMeshBuilder.drawVoidShard(poseStack, sPos, axis, 0.40f * fade, 0.14f * fade, timeSec * 4.2f + i,
                            1.00f, 0.20f, 0.60f, 0.96f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.09, z), new Vec3(0, 1, 0),
                        w * (0.85f + stacks * 0.12f), timeSec * (1.2f + stacks * 0.5f),
                        1.00f, 0.18f, 0.58f, 0.45f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 3. Изгнание в Бездну: парящий 3D-ромб расколотой пустоты + параллакс-око + луч в небо!
            if (ve.exileTicks > 0) {
                float fade = Math.min(1f, ve.exileTicks / 8f);
                Vec3 mid = new Vec3(x, y + h * 0.55 + Math.sin(timeSec * 3.0 + ve.entityId) * 0.15, z);

                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
                VfxMeshBuilder.drawCameraBillboard(poseStack, mid, activeCamRot, (w * 0.98f + 0.52f) * fade,
                        1.00f, 0.18f, 0.60f, 0.98f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                VfxMeshBuilder.drawVoidShard(poseStack, mid, new Vec3(0, 1, 0), (h * 0.72f + 0.4f) * fade,
                        (w * 0.68f + 0.22f) * fade, timeSec * 2.4f, 0.42f, 0.96f, 1.00f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
                VfxMeshBuilder.drawBeam(poseStack, mid, mid.add(0, 5.5, 0), 0.14f * fade, 0.36f, 0.96f, 1.00f, 0.58f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.10, z), new Vec3(0, 1, 0),
                        w * 1.40f * fade, timeSec * 3.5f, 1.00f, 0.20f, 0.60f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 4. Зеркало Ничто: 6 изящных иридесцентных зеркал Пустоты + сияющие нити связи!
            if (ve.mirrorTicks > 0) {
                float fade = Math.min(1f, ve.mirrorTicks / 12f);
                Vec3[] mirrorPts = new Vec3[6];
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                for (int i = 0; i < 6; i++) {
                    double ang = timeSec * 1.55 + i * (Math.PI / 3.0);
                    double rad = w * 1.20 + 0.52;
                    Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                    Vec3 pPos = new Vec3(x + out.x * rad, y + h * 0.56 + Math.sin(timeSec * 3.2 + i * 1.05) * 0.14, z + out.z * rad);
                    mirrorPts[i] = pPos;
                    VfxMeshBuilder.drawVoidPortalDisc(poseStack, pPos, out, 0.44f * fade, 0.78f * fade,
                            timeSec * 0.5f, 0.38f, 0.96f, 1.00f, 0.86f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
                for (int i = 0; i < 6; i++) {
                    VfxMeshBuilder.drawBeam(poseStack, mirrorPts[i], mirrorPts[(i + 1) % 6], 0.045f * fade,
                            0.36f, 0.96f, 1.00f, 0.65f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.12, z), new Vec3(0, 1, 0),
                        w * 1.50f + 0.45f, -timeSec * 2.1f, 1.00f, 0.20f, 0.62f, 0.86f * fade);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.18, z), new Vec3(0, 1, 0),
                        w * 1.10f + 0.25f, timeSec * 2.9f, 0.36f, 0.96f, 1.00f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // VOID VFX 0: ВЕЛИЧЕСТВЕННЫЕ ВРАТА В ИЗМЕРЕНИЕ ПУСТОТЫ (вертикальный 3D-портал со звёздным параллаксом, двойной печатью и 6 осколками-аркой!)
    private static class VoidPortalGateEffect implements VfxEffect {
        final Vec3 center, normal, right;
        final int maxAge;
        final float scale;
        int age = 0;

        VoidPortalGateEffect(Vec3 center, Vec3 normal, int duration, float scale) {
            this.center = center;
            Vec3 n = new Vec3(normal.x, 0, normal.z);
            this.normal = n.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : n.normalize();
            this.right = this.normal.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = Math.max(24, duration);
            this.scale = scale;

            for (int i = 0; i < 36; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double sp = (0.08 + RNG.nextDouble() * 0.22) * scale;
                boolean cyan = (i % 2 == 0);
                spawnEmber(center.add(right.scale(Math.cos(a) * 0.9 * scale)).add(0, Math.sin(a) * 1.4 * scale, 0),
                        normal.scale((RNG.nextDouble() - 0.5) * 0.22).add(Math.cos(a) * sp, Math.sin(a) * sp, 0),
                        0.14f, 22 + RNG.nextInt(12),
                        cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 6 && age % 2 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                Vec3 edge = center.add(right.scale(Math.cos(a) * 1.15 * scale)).add(0, Math.sin(a) * 1.75 * scale, 0);
                boolean cyan = (age % 4 == 0);
                spawnEmber(edge, normal.scale((RNG.nextDouble() - 0.5) * 0.08).add(0, 0.04, 0),
                        0.12f, 18, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.22f, cyan ? 1.00f : 0.64f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float openT = Math.min(1f, cur / 7.0f);
            // Лёгкий «отскок» при разрыве портала!
            float openScale = 1f - (1f - openT) * (1f - openT) * (1f - openT);
            float closeT = cur > (maxAge - 10f) ? Math.max(0f, 1f - (cur - (maxAge - 10f)) / 10.0f) : 1f;
            float env = openScale * closeT;

            float rx = 1.25f * scale * env;
            float ry = 2.05f * scale * env;

            // 1. Двойной параллакс-портал звёздной Бездны (выглядит как окно в глубокий космос с обеих сторон!)
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, center, normal, rx, ry, 0.0f,
                    1.00f, 0.20f, 0.62f, 0.99f * closeT);
            VfxMeshBuilder.endAdditive();

            // 2. Двойные вращающиеся вертикальные рунические кольца-обрамление + земное отражение портала!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.subtract(normal.scale(0.08)), normal,
                    1.75f * scale * env, timeSec * 1.8f, 1.00f, 0.20f, 0.62f, 0.92f * closeT);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(normal.scale(0.08)), normal,
                    1.32f * scale * env, -timeSec * 2.6f, 0.36f, 0.96f, 1.00f, 0.88f * closeT);
            // Отражение на земле прямо под Вратами
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -1.36, 0), new Vec3(0, 1, 0),
                    1.85f * scale * env, timeSec * 1.4f, 0.68f, 0.30f, 1.00f, 0.72f * closeT);
            VfxMeshBuilder.endAdditive();

            // 3. 6 острых 3D кристаллов-осколков разбитой реальности, обрамляющих арку портала!
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            for (int i = 0; i < 6; i++) {
                double ang = i * (Math.PI / 3.0) + timeSec * 0.95;
                Vec3 shardPos = center
                        .add(right.scale(Math.cos(ang) * 1.48 * scale * env))
                        .add(0, Math.sin(ang) * 2.15 * scale * env, 0)
                        .add(normal.scale(Math.sin(timeSec * 3.0 + i) * 0.18));
                Vec3 tangent = right.scale(-Math.sin(ang)).add(0, Math.cos(ang), 0).normalize();
                VfxMeshBuilder.drawVoidShard(poseStack, shardPos, tangent, 0.48f * scale * env, 0.14f * scale * env,
                        timeSec * 3.2f + i,
                        i % 2 == 0 ? 1.00f : 0.36f, i % 2 == 0 ? 0.22f : 0.96f, i % 2 == 0 ? 0.64f : 1.00f,
                        0.94f * closeT);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 1: Взрыв Пустоты / схлопывание реальности (параллакс-око + осколки + двойная звёздная волна!)
    private static class VoidBurstEffect implements VfxEffect {
        final Vec3 center;
        final boolean shockFlash;
        final float scale;
        int age = 0;

        VoidBurstEffect(Vec3 center, boolean shockFlash, float scale) {
            this.center = center;
            this.shockFlash = shockFlash;
            this.scale = scale;
            int cnt = Math.min(58, (int) (24 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double sp = (0.12 + RNG.nextDouble() * 0.30) * Math.min(2.2, scale);
                boolean cyan = (i % 3 == 0);
                boolean pearl = (i % 5 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, (RNG.nextDouble() - 0.3) * 0.32, Math.sin(a) * sp),
                        0.15f, 20 + RNG.nextInt(12),
                        pearl ? 1.00f : (cyan ? 0.36f : 1.00f),
                        pearl ? 0.95f : (cyan ? 0.96f : 0.20f),
                        pearl ? 1.00f : (cyan ? 1.00f : 0.62f));
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawCameraBillboard(poseStack, center, activeCamRot, (0.75f + 2.05f * expand) * scale,
                    1.00f, 0.20f, 0.62f, fade * 0.96f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            int shards = shockFlash ? 10 : 6;
            for (int i = 0; i < shards; i++) {
                double ang = i * (Math.PI * 2.0 / shards) + t * 1.1;
                double elev = ((i % 2 == 0) ? 0.38 : -0.26);
                Vec3 dir = new Vec3(Math.cos(ang), elev, Math.sin(ang)).normalize();
                Vec3 p = center.add(dir.scale((0.4 + 2.35 * expand) * scale));
                VfxMeshBuilder.drawVoidShard(poseStack, p, dir, 0.62f * Math.min(2.0f, scale) * fade,
                        0.18f * Math.min(2.0f, scale) * fade, timeSec * 5f + i,
                        i % 2 == 0 ? 1.00f : 0.36f, i % 2 == 0 ? 0.20f : 0.96f, i % 2 == 0 ? 0.62f : 1.00f,
                        0.96f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.8f + 3.0f * expand) * scale, t * 4.2f, 1.00f, 0.20f, 0.62f, fade);
            if (shockFlash) {
                VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                        (0.5f + 3.7f * expand) * scale, -t * 5.2f, 0.36f, 0.96f, 1.00f, fade * 0.88f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 2: Разрез Реальности (трёхслойный бритвенный разрез + парящие стеклянные осколки + звёздная вспышка схлопывания!)
    private static class RiftSlashEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale, seed;
        int age = 0;
        static final int MAX_AGE = 24;

        RiftSlashEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
            this.seed = RNG.nextFloat() * 12.0f;
            for (int i = 0; i < 20; i++) {
                double f = RNG.nextDouble();
                Vec3 p = start.lerp(end, f);
                boolean cyan = (i % 3 == 0);
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.14, (RNG.nextDouble() - 0.5) * 0.14, (RNG.nextDouble() - 0.5) * 0.14),
                        0.13f, 18, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age == 11) {
                for (int i = 0; i < 24; i++) {
                    Vec3 p = start.lerp(end, RNG.nextDouble());
                    boolean cyan = (i % 2 == 0);
                    spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.26, (RNG.nextDouble() - 0.5) * 0.26, (RNG.nextDouble() - 0.5) * 0.26),
                            0.15f, 16, cyan ? 0.42f : 1.00f, cyan ? 0.98f : 0.92f, 1.00f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float openFrac;
            float alpha;
            if (cur < 4f) {
                openFrac = cur / 4f;
                alpha = 1f;
            } else if (cur < 11f) {
                openFrac = 1.05f + (float) Math.sin(cur * 1.4f) * 0.14f;
                alpha = 1f;
            } else {
                float cT = (cur - 11f) / (MAX_AGE - 11f);
                openFrac = Math.max(0.05f, 1.55f * (1f - cT * cT));
                alpha = Math.max(0f, 1f - cT);
            }

            // 1. Главный глубокий чёрно-звёздный разлом со стеклянными гранями
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            VfxMeshBuilder.drawVoidRiftTear(poseStack, start, end, camPos, 0.78f * scale, openFrac, seed,
                    1.00f, 0.20f, 0.62f, 0.98f * alpha);
            // 4 парящих осколка разбитой реальности вдоль трещины!
            Vec3 lineDir = end.subtract(start).normalize();
            for (int i = 1; i <= 4; i++) {
                double f = i / 5.0;
                Vec3 sp = start.lerp(end, f).add(0, Math.sin(timeSec * 5.0 + i * 2.0 + seed) * 0.35, 0);
                VfxMeshBuilder.drawVoidShard(poseStack, sp, lineDir, 0.34f * scale * alpha, 0.10f * scale * alpha,
                        timeSec * 4.5f + i, 0.38f, 0.96f, 1.00f, 0.90f * alpha);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Ослепительное бирюзово-белое ядро разреза
            VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
            VfxMeshBuilder.drawVoidRiftTear(poseStack, start, end, camPos, 0.32f * scale, openFrac, seed + 0.5f,
                    0.42f, 0.98f, 1.00f, alpha * 0.95f);
            VfxMeshBuilder.endAdditive();

            // 3. Звёздная вспышка в центре в момент схлопывания (тики 10..18)
            if (cur >= 10f && cur < 18f) {
                float fl = 1f - (cur - 10f) / 8f;
                Vec3 mid = start.lerp(end, 0.5);
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawStar3D(poseStack, mid, 1.15f * scale * fl, timeSec * 4.0f,
                        0.72f, 0.96f, 1.00f, fl);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // VOID VFX 3: Резервный парный портал
    private static class VoidBlinkPortalsEffect implements VfxEffect {
        final Vec3 entryPos, exitPos, dir;
        int age = 0;
        static final int MAX_AGE = 26;

        VoidBlinkPortalsEffect(Vec3 entryPos, Vec3 exitPos) {
            this.entryPos = entryPos;
            this.exitPos = exitPos;
            Vec3 d = exitPos.subtract(entryPos);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = Math.max(0f, 1f - cur / MAX_AGE);
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, entryPos, dir, 1.25f * fade, 1.85f * fade,
                    timeSec * 0.8f, 1.00f, 0.20f, 0.62f, 0.98f * fade);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, exitPos, dir, 1.25f * fade, 1.85f * fade,
                    -timeSec * 1.1f, 0.36f, 0.96f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 4: Луч разрыва Пустоты (глянцевый чёрный стержень + бирюзовое ядро + звёздная искра на конце)
    private static class VoidBeamEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale;
        int age = 0;

        VoidBeamEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
        }

        @Override public boolean tick() { return ++age < 14; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 14f;
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.30f * scale * fade, 1.00f, 0.18f, 0.60f, fade * 0.96f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.13f * scale * fade, 0.40f, 0.98f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawStar3D(poseStack, end, 0.42f * scale * fade, timeSec * 5f, 0.72f, 0.96f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 5: Врата Бездны (3 парящих звёздных портала с руническими ореолами и вращающимися осколками!)
    private static class RiftTurretEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        int age = 0;

        RiftTurretEffect(Vec3 center, int duration) {
            this.center = center;
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0) {
                double ang = RNG.nextDouble() * Math.PI * 2.0;
                boolean cyan = (age % 4 == 0);
                spawnEmber(center.add(Math.cos(ang) * 2.4, 2.8, Math.sin(ang) * 2.4),
                        new Vec3(0, 0.05, 0), 0.12f, 18,
                        cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 12f)));
            double baseRot = cur * 0.04;

            for (int p = 0; p < 3; p++) {
                double ang = baseRot + p * (Math.PI * 2.0 / 3.0);
                Vec3 pos = center.add(Math.cos(ang) * 2.4, 2.8 + Math.sin(cur * 0.15 + p * 2.0) * 0.35, Math.sin(ang) * 2.4);
                Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));

                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
                VfxMeshBuilder.drawCameraBillboard(poseStack, pos, activeCamRot, 1.22f * env,
                        1.00f, 0.20f, 0.62f, 0.98f * env);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, pos, out, 1.38f * env, timeSec * (p % 2 == 0 ? 2.4f : -2.4f),
                        0.36f, 0.96f, 1.00f, 0.78f * env);
                VfxMeshBuilder.endAdditive();
            }

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    3.05f * env, timeSec * 1.3f, 1.00f, 0.20f, 0.62f, 0.78f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0),
                    1.95f * env, -timeSec * 2.0f, 0.36f, 0.96f, 1.00f, 0.65f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 6: Стирание (гигантское 3-кольцевое Око Бездны + 3-слойный луч Аннигиляции со спиралью!)
    private static class AnnihilationRayEffect implements VfxEffect {
        final Vec3 start, end, dir, right, up;
        int age = 0;
        static final int MAX_AGE = 28;

        AnnihilationRayEffect(Vec3 start, Vec3 end) {
            this.start = start;
            this.end = end;
            Vec3 d = end.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.right = dir.cross(ref).normalize();
            this.up = right.cross(dir).normalize();
            for (int i = 0; i < 42; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                boolean cyan = (i % 3 == 0);
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.24, (RNG.nextDouble() - 0.5) * 0.24, (RNG.nextDouble() - 0.5) * 0.24),
                        0.15f, 20, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur < 13f ? 1f : Math.max(0f, 1f - (cur - 13f) / (MAX_AGE - 13f));
            float charge = Math.min(1f, cur / 4.5f);

            // 1. Колоссальное 3-кольцевое Око Бездны
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, start, dir, 2.25f * charge * fade, 2.25f * charge * fade,
                    timeSec * 1.4f, 1.00f, 0.20f, 0.62f, 0.99f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, start.add(dir.scale(0.15)), dir, 2.65f * charge * fade,
                    timeSec * 3.0f, 1.00f, 0.20f, 0.62f, 0.92f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, start.add(dir.scale(0.32)), dir, 1.75f * charge * fade,
                    -timeSec * 4.5f, 0.36f, 0.96f, 1.00f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();

            // 2. Трёхслойный луч Аннигиляции + обвивающая его иридесцентная спираль-лента!
            if (cur >= 3.0f) {
                float beamW = (cur < 11f ? 1.0f : fade);
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                VfxMeshBuilder.drawBeam(poseStack, start, end, 0.95f * beamW, 1.00f, 0.18f, 0.60f, 0.96f * fade);
                VfxMeshBuilder.endAdditive();

                // Спиральная лента-вихрь вокруг всего луча
                List<Vec3> helix = new ArrayList<>();
                int steps = 28;
                for (int i = 0; i <= steps; i++) {
                    double f = (double) i / steps;
                    double ang = f * Math.PI * 8.0 - timeSec * 16.0;
                    double rad = (0.75 + 0.35 * Math.sin(f * Math.PI)) * beamW;
                    helix.add(start.lerp(end, f).add(right.scale(Math.cos(ang) * rad)).add(up.scale(Math.sin(ang) * rad)));
                }
                VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
                VfxMeshBuilder.drawBeam(poseStack, start, end, 0.38f * beamW, 0.44f, 0.98f, 1.00f, fade);
                VfxMeshBuilder.drawRibbon(poseStack, helix, camPos, 0.34f * beamW, 1.00f, 0.24f, 0.68f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                for (int i = 1; i <= 4; i++) {
                    Vec3 rp = start.lerp(end, i * 0.20);
                    VfxMeshBuilder.drawMagicRing(poseStack, rp, dir, (1.70f - i * 0.20f) * beamW,
                            timeSec * (i % 2 == 0 ? 5.5f : -5.5f),
                            i % 2 == 0 ? 0.36f : 1.00f, i % 2 == 0 ? 0.96f : 0.20f, i % 2 == 0 ? 1.00f : 0.62f,
                            fade * 0.92f);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // VOID VFX 7: Шторм Разломов (небесная Корона Разрыва + 8 обелисков осколков + двойная руническая арена!)
    private static class RiftStormEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        RiftStormEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 6) {
                for (int i = 0; i < 7; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean cyan = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(a) * r, 0.4 + RNG.nextDouble() * 5.5, Math.sin(a) * r),
                            new Vec3(0, 0.06, 0), 0.14f, 20,
                            cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 12f), Math.min(1f, (maxAge - cur) / 12f)));

            // 1. Огромный звёздный портал-корона в небе над ареной!
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, center.add(0, 6.8, 0), new Vec3(0, 1, 0),
                    radius * 0.62f * env, radius * 0.62f * env, timeSec * 0.45f,
                    1.00f, 0.20f, 0.62f, 0.92f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.85f, 1.00f, 0.20f, 0.62f, 0.90f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 6.6, 0), new Vec3(0, 1, 0),
                    radius * 0.84f * env, -timeSec * 1.25f, 0.36f, 0.96f, 1.00f, 0.84f * env);
            VfxMeshBuilder.endAdditive();

            // 2. 8 парящих чёрно-хрустальных осколков-обелисков по периметру шторма!
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            for (int i = 0; i < 8; i++) {
                double ang = i * (Math.PI * 0.25) + timeSec * 0.58;
                Vec3 p = center.add(Math.cos(ang) * radius * 0.68 * env, 4.4 + Math.sin(timeSec * 2.4 + i) * 0.65, Math.sin(ang) * radius * 0.68 * env);
                VfxMeshBuilder.drawVoidShard(poseStack, p, new Vec3(0, 1, 0), 1.45f * env, 0.42f * env, timeSec * 2.5f + i,
                        i % 2 == 0 ? 1.00f : 0.36f, i % 2 == 0 ? 0.20f : 0.96f, i % 2 == 0 ? 0.62f : 1.00f,
                        0.95f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 8: МИФИЧЕСКАЯ УЛЬТА «КРАХ РЕАЛЬНОСТИ» — ЗВЁЗДНЫЙ КУПОЛ ИЗМЕРЕНИЯ + 8 РАЗЛОМОВ + ОКО КОЛЛАПСА!
    private static class RealityCollapseEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        RealityCollapseEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < 98) {
                for (int i = 0; i < 9; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double r = radius * (0.35 + RNG.nextDouble() * 0.65);
                    Vec3 p = center.add(Math.cos(a) * r, 0.5 + RNG.nextDouble() * 5.5, Math.sin(a) * r);
                    Vec3 toCenter = center.add(0, 2.4, 0).subtract(p).normalize().scale(0.35);
                    boolean cyan = (i % 3 == 0);
                    spawnEmber(p, toCenter, 0.15f, 18,
                            cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;

            if (cur < 98f) {
                float openEnv = Math.min(1f, cur / 16f);
                float collapseFrac = cur < 84f ? 1.0f : Math.max(0.06f, 1.0f - (cur - 84f) / 14f);
                float domeR = radius * openEnv * collapseFrac;

                // 1. Внешний купол Звёздного Измерения Пустоты (авроры + звёзды + сетка реальности!)
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_DIMENSION);
                VfxMeshBuilder.drawShockwaveDome(poseStack, center, domeR, 0.92f, timeSec * 0.8f,
                        1.00f, 0.92f, 1.00f, 0.78f * openEnv);
                VfxMeshBuilder.endAdditive();

                // 2. Внутренняя пульсирующая корона Ока Коллапса
                float eyeR = (1.35f + (cur / 98f) * 3.1f) * openEnv;
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
                VfxMeshBuilder.drawCameraBillboard(poseStack, center.add(0, 2.8, 0), activeCamRot, eyeR,
                        1.00f, 0.20f, 0.62f, 0.99f * openEnv);
                VfxMeshBuilder.endAdditive();

                // 3. 8 меридианных 3D-разрезов реальности + 10 закручивающихся внутрь осколков мира!
                VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
                for (int i = 0; i < 8; i++) {
                    double ang = i * (Math.PI * 0.25) + timeSec * 0.40;
                    Vec3 rim = center.add(Math.cos(ang) * domeR, 0.25, Math.sin(ang) * domeR);
                    Vec3 apex = center.add(0, domeR * 0.84 + 0.9, 0);
                    VfxMeshBuilder.drawVoidRiftTear(poseStack, rim, apex, camPos, 0.54f, openEnv, i * 1.5f,
                            i % 2 == 0 ? 1.00f : 0.36f, i % 2 == 0 ? 0.20f : 0.96f, i % 2 == 0 ? 0.62f : 1.00f, 0.90f * openEnv);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                for (int i = 0; i < 10; i++) {
                    double ang = i * (Math.PI * 0.20) - timeSec * (1.2 + (cur / 98f) * 2.5);
                    double r = domeR * 0.72;
                    Vec3 sp = center.add(Math.cos(ang) * r, 1.2 + (i % 4) * 1.15, Math.sin(ang) * r);
                    VfxMeshBuilder.drawVoidShard(poseStack, sp, center.add(0, 2.8, 0).subtract(sp).normalize(),
                            0.95f * openEnv, 0.26f * openEnv, timeSec * 3.5f + i,
                            1.00f, 0.22f, 0.64f, 0.94f * openEnv);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                        domeR, timeSec * 1.2f, 1.00f, 0.20f, 0.62f, 0.94f * openEnv);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.22, 0), new Vec3(0, 1, 0),
                        domeR * 0.65f, -timeSec * 1.9f, 0.36f, 0.96f, 1.00f, 0.84f * openEnv);
                VfxMeshBuilder.endAdditive();
            } else {
                // Пост-взрыв (98..116): ослепительная двойная иридесцентная волна восстановленной реальности!
                float pt = (cur - 98f) / (maxAge - 98f);
                float fade = Math.max(0f, 1f - pt * pt);
                float waveR = 1.6f + radius * 1.45f * pt;

                VfxMeshBuilder.beginAdditive(ModShaders.VOID_RIFT);
                VfxMeshBuilder.drawShockwaveDome(poseStack, center, waveR, 0.60f, timeSec * 3.2f,
                        0.42f, 0.96f, 1.00f, fade * 0.90f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawStar3D(poseStack, center.add(0, 2.6, 0), (1.8f + 5.5f * pt) * fade, timeSec * 3.5f,
                        0.92f, 0.96f, 1.00f, fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.18, 0), new Vec3(0, 1, 0),
                        waveR, -timeSec * 3.5f, 1.00f, 0.20f, 0.62f, fade);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.34, 0), new Vec3(0, 1, 0),
                        waveR * 0.78f, timeSec * 4.5f, 0.36f, 0.96f, 1.00f, fade * 0.88f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    /**
     * Рендерер настоящего Космоса Измерения Пустоты (v0.12.0):
     * - 100% НЕПРОЗРАЧНЫЙ 360° звёздный космос Пустоты с туманностями и Млечным Путём (обычный мир НЕ ВИДНО!).
     * - Бесконечный зеркальный пол со звёздной решёткой прямо под ногами (привязан к мировым координатам).
     * - Парящие в пространстве 3D-монолиты и осколки реальности на детерминированной сетке (честный параллакс при ходьбе!).
     */
    private static void renderVoidDimensionEnvironment(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        if (ClientRuneStatusManager.isLocalPlayerImprisoned()) return;
        boolean inRealVoidDim = mc.level.dimension().location().equals(AetheriumMod.id("void_realm"));
        boolean inVirtualFallback = !inRealVoidDim && ClientVoidStatusManager.isLocalPlayerInRealm();
        if (!inRealVoidDim && !inVirtualFallback) return;

        double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partialTick;
        double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partialTick;
        double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partialTick;
        double floorY = inRealVoidDim ? 64.03 : (py + 0.03);

        // 1. 100% НЕПРОЗРАЧНАЯ 360° сфера глубокого космоса Пустоты вокруг камеры (скрывает обычный мир полностью!)
        VfxMeshBuilder.beginOpaqueNoDepth(ModShaders.VOID_DIMENSION);
        VfxMeshBuilder.drawPlasmaSphere(poseStack, camPos, 42.0f, 18, 28, timeSec * 0.08f,
                1.00f, 1.00f, 1.00f, 1.00f);
        VfxMeshBuilder.endNoDepth();

        // 2. Зеркальный звёздный пол измерения Пустоты под ногами (привязан к мировым координатам!)
        if (inVirtualFallback) {
            VfxMeshBuilder.beginTranslucentNoDepth(ModShaders.VOID_FLOOR);
        } else {
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_FLOOR);
        }
        VfxMeshBuilder.drawVoidFloorPlane(poseStack, px, floorY, pz, 24.0f, 12, 0.92f);
        if (inVirtualFallback) VfxMeshBuilder.endNoDepth();
        else VfxMeshBuilder.endAdditive();

        // 3. Мировые парящие 3D-осколки и обелиски Пустоты (привязаны к сетке 9x9 бл. — проплывают мимо при ходьбе!)
        int gxCenter = (int) Math.floor(px / 9.0);
        int gzCenter = (int) Math.floor(pz / 9.0);
        if (inVirtualFallback) {
            VfxMeshBuilder.beginTranslucentNoDepth(ModShaders.VOID_RIFT);
        } else {
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int gx = gxCenter + dx;
                int gz = gzCenter + dz;
                int h = (gx * 73856093) ^ (gz * 19349663);
                float f1 = ((h & 0xFF) / 255.0f);
                float f2 = (((h >> 8) & 0xFF) / 255.0f);
                float f3 = (((h >> 16) & 0xFF) / 255.0f);

                double sx = (gx + 0.2 + f1 * 0.6) * 9.0;
                double sz = (gz + 0.2 + f2 * 0.6) * 9.0;
                double dist = Math.hypot(sx - px, sz - pz);
                if (dist < 2.2 || dist > 23.0) continue;

                float distFade = (float) Math.max(0.0, Math.min(1.0, (23.0 - dist) / 6.0));
                double sy = floorY + 1.8 + f3 * 6.5 + Math.sin(timeSec * (1.2 + f1) + f2 * 6.28) * 0.55;
                float len = 0.85f + f3 * 1.45f;
                float wid = 0.22f + f1 * 0.26f;
                boolean cyan = (h & 1) == 0;
                Vec3 axis = new Vec3((f1 - 0.5) * 0.28, 1.0, (f2 - 0.5) * 0.28).normalize();
                VfxMeshBuilder.drawVoidShard(poseStack, new Vec3(sx, sy, sz), axis, len, wid,
                        timeSec * (cyan ? 0.9f : -0.9f) + f1 * 6.0f,
                        cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.22f, cyan ? 1.00f : 0.64f, 0.90f * distFade);
            }
        }
        if (inVirtualFallback) VfxMeshBuilder.endNoDepth();
        else VfxMeshBuilder.endAdditive();

        // 4. Двойной рунический компас под ногами странника в Пустоте
        if (inVirtualFallback) {
            VfxMeshBuilder.beginTranslucentNoDepth(ModShaders.MAGIC_RING);
        } else {
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        }
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(px, floorY + 0.05, pz), new Vec3(0, 1, 0),
                1.90f, timeSec * 1.6f, 1.00f, 0.22f, 0.64f, 0.86f);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(px, floorY + 0.09, pz), new Vec3(0, 1, 0),
                1.18f, -timeSec * 2.4f, 0.36f, 0.96f, 1.00f, 0.80f);
        if (inVirtualFallback) VfxMeshBuilder.endNoDepth();
        else VfxMeshBuilder.endAdditive();
    }

    // VOID VFX 9: ИЗВЕРЖЕНИЕ ПУСТОТЫ — Землю разрывает гигантская пасть Бездны, из неё вылезают 8 щупалец и разлом захлопывается!
    private static class VoidEruptionEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        VoidEruptionEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = Math.max(50, duration);
            this.radius = radius;
            for (int i = 0; i < 32; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.14 + RNG.nextDouble() * 0.26;
                boolean cyan = (i % 3 == 0);
                spawnEmber(center.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.22 + RNG.nextDouble() * 0.26, Math.sin(a) * sp),
                        0.15f, 22, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < 46) {
                for (int i = 0; i < 5; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean cyan = (i % 3 == 0);
                    spawnEmber(center.add(Math.cos(a) * r, 0.18, Math.sin(a) * r),
                            new Vec3(-Math.cos(a) * 0.08, 0.14 + RNG.nextDouble() * 0.12, -Math.sin(a) * 0.08),
                            0.13f, 18, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            // Фаза 1 (0..12): разлом раскрывается -> Фаза 2 (12..44): щупальца бушуют и тянут внутрь -> Фаза 3 (44..54): резкое захлопывание!
            float openT = Math.min(1f, cur / 11f);
            float openEase = 1f - (1f - openT) * (1f - openT);
            float closeT = cur < 44f ? 1f : Math.max(0f, 1f - (cur - 44f) / 10f);
            float mouthScale = openEase * (closeT * closeT);
            if (mouthScale <= 0.01f) return;

            // 1. Гигантская звёздная пасть разрыва Пустоты прямо на земле!
            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, center.add(0, 0.09, 0), new Vec3(0, 1, 0),
                    radius * mouthScale, radius * mouthScale, timeSec * 0.55f,
                    1.00f, 0.20f, 0.62f, 0.98f * closeT);
            VfxMeshBuilder.endAdditive();

            // 2. Светящиеся трещины разрыва земли вокруг пасти
            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.07, 0), radius * 1.28f * mouthScale, 0.8f,
                    1.00f, 0.18f, 0.62f, 0.90f * closeT);
            VfxMeshBuilder.endAdditive();

            // 3. 8 огромных извивающихся 3D-щупалец Пустоты, вырывающихся из разлома и затягивающих всё внутрь!
            if (cur >= 9f && cur <= 52f) {
                float tentRise = Math.min(1f, (cur - 9f) / 7f);
                // С 30-го тика щупальца резко втягиваются обратно в центр пасти!
                float retract = cur < 30f ? 0f : Math.min(1f, (cur - 30f) / 18f);
                float reachR = radius * (1.28f * (1f - retract * 0.82f));
                float reachH = 3.8f * (1f - retract * 0.78f);

                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                for (int i = 0; i < 8; i++) {
                    double ang = i * (Math.PI * 0.25) + timeSec * 0.42;
                    Vec3 root = center.add(Math.cos(ang) * radius * 0.25 * mouthScale, -0.25, Math.sin(ang) * radius * 0.25 * mouthScale);
                    double tipY = Math.max(0.2, reachH + Math.sin(timeSec * 4.5 + i * 1.4) * 1.05);
                    Vec3 tip = center.add(Math.cos(ang) * reachR, tipY, Math.sin(ang) * reachR);
                    boolean cyan = (i % 2 == 1);
                    VfxMeshBuilder.drawVoidTentacle(poseStack, root, tip, 0.46f * mouthScale, tentRise,
                            timeSec, i * 1.7f,
                            cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f, 0.96f * closeT);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 4. Рунические кольца разлома
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    radius * 1.15f * mouthScale, timeSec * 1.4f, 1.00f, 0.20f, 0.62f, 0.88f * closeT);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.20, 0), new Vec3(0, 1, 0),
                    radius * 0.72f * mouthScale, -timeSec * 2.2f, 0.36f, 0.96f, 1.00f, 0.78f * closeT);
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 10: Индивидуальное 3D-щупальце Пустоты, хватающее конкретную цель и утаскивающее её в разлом!
    private static class VoidTentacleGrabEffect implements VfxEffect {
        final Vec3 riftRoot;
        final int targetEntityId;
        final int maxAge;
        final float seed;
        Vec3 lastTargetPos;
        int age = 0;

        VoidTentacleGrabEffect(Vec3 riftRoot, int targetEntityId, int duration) {
            this.riftRoot = riftRoot;
            this.targetEntityId = targetEntityId;
            this.maxAge = Math.max(12, duration);
            this.seed = RNG.nextFloat() * 12.0f;
            this.lastTargetPos = riftRoot.add(0, 2.0, 0);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(targetEntityId);
                if (ent != null && ent.isAlive()) {
                    lastTargetPos = ent.position().add(0, ent.getBbHeight() * 0.55, 0);
                    if (age % 3 == 0) {
                        spawnEmber(lastTargetPos, new Vec3(0, 0.06, 0), 0.12f, 14, 1.00f, 0.20f, 0.62f);
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 tgt = lastTargetPos;
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(targetEntityId);
                if (ent != null && ent.isAlive()) {
                    tgt = new Vec3(
                            ent.xo + (ent.getX() - ent.xo) * partialTick,
                            ent.yo + (ent.getY() - ent.yo) * partialTick + ent.getBbHeight() * 0.55,
                            ent.zo + (ent.getZ() - ent.zo) * partialTick
                    );
                }
            }

            float cur = age + partialTick;
            float extend = Math.min(1f, cur / 4.5f);
            float fade = cur > (maxAge - 5f) ? Math.max(0f, 1f - (cur - (maxAge - 5f)) / 5f) : 1f;

            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
            VfxMeshBuilder.drawVoidTentacle(poseStack, riftRoot, tgt, 0.36f * fade, extend, timeSec * 1.25f, seed,
                    1.00f, 0.18f, 0.60f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();

            // Кольцо-захват вокруг схваченного врага!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, tgt, new Vec3(0, 1, 0), 0.95f * fade,
                    timeSec * 5.0f, 0.36f, 0.96f, 1.00f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // VOID VFX 11: Разлом Выброса возле мага, из которого фонтаном вылетают поглощённые враги!
    private static class VoidEjectPortalEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        int age = 0;

        VoidEjectPortalEffect(Vec3 center, Vec3 dir, int duration) {
            this.center = center;
            this.maxAge = Math.max(24, duration);
        }

        @Override
        public boolean tick() {
            age++;
            if (age >= 5 && age <= 16) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.16 + RNG.nextDouble() * 0.28;
                    boolean cyan = (i % 2 == 0);
                    spawnEmber(center.add(0, 0.25, 0), new Vec3(Math.cos(a) * sp, 0.28 + RNG.nextDouble() * 0.26, Math.sin(a) * sp),
                            0.15f, 20, cyan ? 0.36f : 1.00f, cyan ? 0.96f : 0.20f, cyan ? 1.00f : 0.62f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 6f);
            float close = cur > (maxAge - 12f) ? Math.max(0f, 1f - (cur - (maxAge - 12f)) / 12f) : 1f;
            float env = open * close;

            VfxMeshBuilder.beginTranslucent(ModShaders.VOID_TEAR);
            VfxMeshBuilder.drawVoidPortalDisc(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    3.8f * env, 3.8f * env, -timeSec * 1.4f, 0.36f, 0.96f, 1.00f, 0.98f * close);
            VfxMeshBuilder.endAdditive();

            // 5 коротких щупалец выталкивают врагов вверх в момент выброса!
            if (cur >= 5f && cur <= 26f) {
                float burst = (float) Math.sin(Math.min(1f, (cur - 5f) / 21f) * Math.PI);
                VfxMeshBuilder.beginTranslucent(ModShaders.VOID_RIFT);
                for (int i = 0; i < 5; i++) {
                    double a = i * (Math.PI * 2.0 / 5.0) + timeSec * 1.2;
                    Vec3 root = center.add(Math.cos(a) * 0.8, -0.1, Math.sin(a) * 0.8);
                    Vec3 tip = center.add(Math.cos(a) * 3.2, 3.2 * burst + 0.4, Math.sin(a) * 3.2);
                    VfxMeshBuilder.drawVoidTentacle(poseStack, root, tip, 0.34f * burst, burst, timeSec * 1.6f, i * 2.1f,
                            1.00f, 0.22f, 0.64f, 0.95f * burst);
                }
                VfxMeshBuilder.endAdditive();
            }

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    4.2f * env, timeSec * 2.8f, 1.00f, 0.20f, 0.62f, 0.92f * close);
            VfxMeshBuilder.endAdditive();
        }
    }

    /**
     * Живая шейдерная аура экипированного одеяния Архимага (Шляпа + Плащ):
     * - При полном комплекте: у ног вращается изящная полупрозрачная руническая печать (в цвете активного Гримуара),
     *   а у кончика шляпы (в 3-м лице / на других игроках) мерцает маленькая 3D-звёздочка!
     */
    private static void renderArchmageEquipmentAuras(PoseStack poseStack, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        boolean firstPerson = mc.options.getCameraType().isFirstPerson();

        for (Player pl : mc.level.players()) {
            if (!pl.isAlive() || pl.isInvisible()) continue;
            if (mc.player != null && pl.distanceToSqr(mc.player) > 2304.0) continue;

            boolean hasHat = ArcaneEquipmentHelper.hasWizardHat(pl);
            boolean hasFullSet = ArcaneEquipmentHelper.hasFullArchmageSet(pl);
            boolean hasLantern = ArcaneEquipmentHelper.hasSoulLantern(pl);
            boolean holdingCube = ArcaneEquipmentHelper.hasInHands(pl, com.aetherium.arcana.registry.ModItems.CHRONO_CUBE.get());

            boolean fullDeath = ArcaneEquipmentHelper.hasFullAshenLichSet(pl);
            boolean fullSeraph = ArcaneEquipmentHelper.hasFullSolarSeraphSet(pl);
            boolean fullAstral = ArcaneEquipmentHelper.hasFullAstralOracleSet(pl);
            boolean fullGlacial = ArcaneEquipmentHelper.hasFullGlacialKnightSet(pl);
            boolean hasAstralHat = ArcaneEquipmentHelper.hasAstralDiadem(pl);

            if (!hasHat && !hasFullSet && !hasLantern && !holdingCube
                    && !fullDeath && !fullSeraph && !fullAstral && !fullGlacial && !hasAstralHat) continue;

            double x = pl.xo + (pl.getX() - pl.xo) * partialTick;
            double y = pl.yo + (pl.getY() - pl.yo) * partialTick;
            double z = pl.zo + (pl.getZ() - pl.zo) * partialTick;

            ItemStack grim = ClientInputHandler.findHeldGrimoire(pl);
            MagicSchool sch = !grim.isEmpty() ? GrimoireItem.getData(grim).getSchool() : MagicSchool.NONE;
            float r = sch != MagicSchool.NONE ? sch.getR() : 0.72f;
            float g = sch != MagicSchool.NONE ? sch.getG() : 0.44f;
            float b = sch != MagicSchool.NONE ? sch.getB() : 1.00f;

            // 1. Полный комплект (Шляпа + Плащ): изящное руническое кольцо Архимага у ног
            if (hasFullSet) {
                float pulse = 0.85f + 0.15f * (float) Math.sin(timeSec * 3.0f + pl.getId());
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.05, z), new Vec3(0, 1, 0),
                        1.08f * pulse, timeSec * 0.9f, r, g, b, 0.42f);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.72f, -timeSec * 1.4f, 1.00f, 0.88f, 0.48f, 0.34f);
                VfxMeshBuilder.endAdditive();
            }

            // 1B. Фонарь Блуждающих Душ: 2 живых парящих 3D-огонька-хранителя вокруг владельца!
            if (hasLantern) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                for (int wIdx = 0; wIdx < 2; wIdx++) {
                    double ang = timeSec * 1.65 + wIdx * Math.PI + pl.getId();
                    Vec3 wp = new Vec3(x + Math.cos(ang) * 1.25, y + 1.35 + Math.sin(timeSec * 2.8 + wIdx * 2.2) * 0.28, z + Math.sin(ang) * 1.25);
                    VfxMeshBuilder.drawPlasmaSphere(poseStack, wp, 0.16f, 8, 10, timeSec * 2.5f, 0.28f, 0.96f, 0.92f, 0.92f);
                    VfxMeshBuilder.drawStar3D(poseStack, wp, 0.28f, timeSec * 3.0f + wIdx, 0.65f, 1.00f, 0.98f, 0.90f);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 1C. Хроно-Куб в руке: миниатюрное золотисто-бирюзовое хроно-кольцо вокруг мага!
            if (holdingCube && !(pl == mc.player && firstPerson)) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawArmillarySphere(poseStack, new Vec3(x, y + 1.15, z), 1.18f, timeSec * 1.35f,
                        1.00f, 0.88f, 0.42f, 0.44f);
                VfxMeshBuilder.endAdditive();
            }

            // 2. В 3-м лице или на других игроках — мягкая мерцающая золотая 3D-звёздочка у полумесяца на шляпе!
            boolean isLocalFirst = (pl == mc.player && firstPerson);
            if (hasHat && !isLocalFirst) {
                double headYaw = Math.toRadians(pl.yHeadRotO + (pl.yHeadRot - pl.yHeadRotO) * partialTick);
                double backX = Math.sin(headYaw) * 0.38;
                double backZ = -Math.cos(headYaw) * 0.38;
                double sideX = -Math.cos(headYaw) * 0.28;
                double sideZ = -Math.sin(headYaw) * 0.28;
                Vec3 starPos = new Vec3(x + backX + sideX, y + pl.getBbHeight() + 0.62 + Math.sin(timeSec * 3.2) * 0.06, z + backZ + sideZ);
                float starSz = 0.11f + 0.03f * (float) Math.sin(timeSec * 5.0f);
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawStar3D(poseStack, starPos, starSz, timeSec * 2.2f, 1.00f, 0.92f, 0.54f, 0.85f);
                VfxMeshBuilder.endAdditive();
            }

            // === 3. УНИКАЛЬНЫЕ МАГИЧЕСКИЕ КРУГИ И 3D-АУРЫ ДЛЯ ВСЕХ 4 НОВЫХ 2-ЧАСТНЫХ СЕТОВ! ===

            // 3A. ПОВЕЛИТЕЛЬ СМЕРТИ (2/2): чистый идеально-круглый двойной серебряно-пепельный круг (НОЛЬ квадрата!) + 2 духа!
            if (fullDeath) {
                float pulse = 0.88f + 0.12f * (float) Math.sin(timeSec * 2.6f + pl.getId());
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.05, z), new Vec3(0, 1, 0),
                        1.14f * pulse, timeSec * 0.75f, 0.56f, 0.68f, 0.84f, 0.46f);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.74f, -timeSec * 1.35f, 0.86f, 0.92f, 1.00f, 0.38f);
                VfxMeshBuilder.endAdditive();

                if (!isLocalFirst) {
                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    for (int k = 0; k < 2; k++) {
                        double a = timeSec * 1.45 + k * Math.PI + pl.getId();
                        Vec3 wp = new Vec3(x + Math.cos(a) * 0.96, y + 1.15 + Math.sin(timeSec * 2.4 + k * 2.1) * 0.24, z + Math.sin(a) * 0.96);
                        VfxMeshBuilder.drawStar3D(poseStack, wp, 0.16f, timeSec * 2.4f + k, 0.80f, 0.90f, 1.00f, 0.78f);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3B. СОЛНЕЧНЫЙ СЕРАФИМ (2/2): сияющий золотисто-лазурный круг солнца у ног + 2 орбитальных солнечных огонька!
            if (fullSeraph) {
                float pulse = 0.88f + 0.12f * (float) Math.sin(timeSec * 3.0f + pl.getId());
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.05, z), new Vec3(0, 1, 0),
                        1.14f * pulse, timeSec * 0.85f, 1.00f, 0.86f, 0.36f, 0.44f);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.74f, -timeSec * 1.45f, 0.44f, 0.92f, 1.00f, 0.36f);
                VfxMeshBuilder.endAdditive();

                if (!isLocalFirst) {
                    VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                    for (int k = 0; k < 2; k++) {
                        double a = -timeSec * 1.6 + k * Math.PI + pl.getId();
                        Vec3 sp = new Vec3(x + Math.cos(a) * 1.02, y + 1.45 + Math.sin(timeSec * 2.8 + k * 2.4) * 0.22, z + Math.sin(a) * 1.02);
                        VfxMeshBuilder.drawStar3D(poseStack, sp, 0.17f, timeSec * 3.0f + k, 1.00f, 0.90f, 0.42f, 0.84f);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3C. ЗВЁЗДНЫЙ ОРАКУЛ (2/2): двойной звёздный круг у ног + 3 орбитальные 3D-звезды + звезда на шляпе!
            if (fullAstral) {
                float pulse = 0.88f + 0.12f * (float) Math.sin(timeSec * 2.8f + pl.getId());
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.05, z), new Vec3(0, 1, 0),
                        1.14f * pulse, timeSec * 0.90f, 0.56f, 0.38f, 1.00f, 0.44f);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.75f, -timeSec * 1.50f, 1.00f, 0.86f, 0.40f, 0.38f);
                VfxMeshBuilder.endAdditive();

                if (!isLocalFirst) {
                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    for (int k = 0; k < 3; k++) {
                        double a = timeSec * 1.55 + k * (Math.PI * 2.0 / 3.0) + pl.getId();
                        Vec3 sp = new Vec3(x + Math.cos(a) * 0.98, y + 1.05 + Math.sin(timeSec * 2.6 + k * 2.0) * 0.28, z + Math.sin(a) * 0.98);
                        VfxMeshBuilder.drawStar3D(poseStack, sp, 0.15f, timeSec * 2.8f + k,
                                k == 0 ? 1.00f : 0.72f, k == 0 ? 0.88f : 0.48f, k == 0 ? 0.42f : 1.00f, 0.86f);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }
            if (hasAstralHat && !isLocalFirst) {
                double headYaw = Math.toRadians(pl.yHeadRotO + (pl.yHeadRot - pl.yHeadRotO) * partialTick);
                Vec3 starPos = new Vec3(
                        x + Math.sin(headYaw) * 0.36 - Math.cos(headYaw) * 0.26,
                        y + pl.getBbHeight() + 0.64 + Math.sin(timeSec * 3.4) * 0.06,
                        z - Math.cos(headYaw) * 0.36 - Math.sin(headYaw) * 0.26
                );
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawStar3D(poseStack, starPos, 0.12f, timeSec * 2.5f, 1.00f, 0.90f, 0.48f, 0.88f);
                VfxMeshBuilder.endAdditive();
            }

            // 3D. ЛЕДНИКОВЫЙ АРХИМАГ (2/2): резная 6-лучевая 3D-Снежинка + ледяное кольцо у ног + 2 парящих кристалла льда!
            if (fullGlacial) {
                float pulse = 0.90f + 0.10f * (float) Math.sin(timeSec * 2.4f + pl.getId());
                VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawFrostSnowflake(poseStack, new Vec3(x, y + 0.05, z), new Vec3(0, 1, 0),
                        1.10f * pulse, timeSec * 0.65f, 0.46f, 0.92f, 1.00f, 0.42f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.82f, -timeSec * 1.25f, 0.78f, 0.96f, 1.00f, 0.34f);
                VfxMeshBuilder.endAdditive();

                if (!isLocalFirst) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
                    for (int k = 0; k < 2; k++) {
                        double a = timeSec * 1.40 + k * Math.PI + pl.getId();
                        Vec3 cp = new Vec3(x + Math.cos(a) * 0.94, y + 1.28 + Math.sin(timeSec * 2.5 + k * 2.2) * 0.20, z + Math.sin(a) * 0.94);
                        VfxMeshBuilder.drawIceLance(poseStack, cp, new Vec3(0, 1, 0), 0.34f, 0.07f,
                                timeSec * 3.0f + k, 0.56f, 0.94f, 1.00f, 0.86f);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }
        }
    }

    // =========================================================================
    // EPIC STAR SCHOOL VFX v0.14.2 — ZERO CLOUD BLOBS!
    // ЖИВАЯ СПИРАЛЬНАЯ ГАЛАКТИКА, 3D-ЛУК С ВИБРАЦИЕЙ ТЕТИВЫ, НЕБЕСНАЯ АСТРОЛЯБИЯ
    // ЗВЕЗДОПАДА, ПЫЛАЮЩИЕ 3D-КОМЕТЫ, ДВОЙНАЯ СПИРАЛЬ НИТИ СУДЬБЫ И РЕЛЯТИВИСТСКИЙ ПУЛЬСАР!
    // =========================================================================

    private static void updateOrSpawnBinaryStar(int vfxId, Vec3 newPos, int remTicks, boolean stopNow) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof BinaryStarEffect bse && bse.vfxId == vfxId) {
                bse.targetPos = newPos;
                if (stopNow || remTicks <= 0) bse.forceEnd = true;
                return;
            }
        }
        if (!stopNow && remTicks > 0) {
            EFFECTS.add(new BinaryStarEffect(vfxId, newPos, remTicks + 6));
        }
    }

    private static void updateOrSpawnStarfallCursor(int vfxId, Vec3 newPos, int remTicks, float radius) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof StarfallCursorEffect sce && sce.vfxId == vfxId) {
                sce.targetPos = newPos;
                return;
            }
        }
        if (remTicks > 0) {
            EFFECTS.add(new StarfallCursorEffect(vfxId, newPos, remTicks + 8, radius));
        }
    }

    private static void renderStarStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientStarStatusManager.getAll();
        if (list.isEmpty()) return;

        List<Vec3> markedCenters = new ArrayList<>();

        for (ClientStarStatusManager.StarClientEntry se : list) {
            Entity ent = mc.level.getEntity(se.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            // 1. Звёздная Метка: золотая 3D-звезда над головой + астральное кольцо под ногами
            if (se.markTicks > 0) {
                float fade = Math.min(1f, se.markTicks / 10f);
                Vec3 mid = new Vec3(x, y + h * 0.55, z);
                markedCenters.add(mid);

                Vec3 crown = new Vec3(x, y + h + 0.58 + Math.sin(timeSec * 3.0 + se.entityId) * 0.10, z);
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawStar3D(poseStack, crown, 0.30f * fade, timeSec * 1.8f + se.entityId,
                        1.00f, 0.88f, 0.42f, 0.96f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.08, z), new Vec3(0, 1, 0),
                        w * 1.10f * fade, timeSec * 1.4f, 1.00f, 0.86f, 0.38f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. Звёздная Привязка
            if (se.bindTicks > 0) {
                float fade = Math.min(1f, se.bindTicks / 8f);
                double rad = w * 1.22 + 0.35;
                Vec3[] corners = new Vec3[3];
                for (int k = 0; k < 3; k++) {
                    double ang = timeSec * 1.2 + k * (Math.PI * 2.0 / 3.0) + se.entityId;
                    corners[k] = new Vec3(x + Math.cos(ang) * rad, y + h * 0.50, z + Math.sin(ang) * rad);
                }
                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                for (int k = 0; k < 3; k++) {
                    VfxMeshBuilder.drawConstellationLine(poseStack, corners[k], corners[(k + 1) % 3], camPos,
                            0.12f * fade, 1.00f, 0.88f, 0.42f, 0.95f * fade);
                    VfxMeshBuilder.drawConstellationLine(poseStack, new Vec3(corners[k].x, y + 0.08, corners[k].z),
                            new Vec3(corners[k].x, y + h + 0.35, corners[k].z), camPos,
                            0.09f * fade, 0.36f, 0.80f, 1.00f, 0.88f * fade);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 3. Нить Судьбы: двойная вьющаяся спираль-нить между партнёрами + бегающий туда-сюда звёздный импульс!
            if (se.linkPartnerId > 0 && se.entityId < se.linkPartnerId) {
                Entity partnerEnt = mc.level.getEntity(se.linkPartnerId);
                if (partnerEnt instanceof LivingEntity partner && partner.isAlive()) {
                    double px = partner.xo + (partner.getX() - partner.xo) * partialTick;
                    double py = partner.yo + (partner.getY() - partner.yo) * partialTick + partner.getBbHeight() * 0.55;
                    double pz = partner.zo + (partner.getZ() - partner.zo) * partialTick;
                    Vec3 pA = new Vec3(x, y + h * 0.55, z);
                    Vec3 pB = new Vec3(px, py, pz);
                    Vec3 diff = pB.subtract(pA);
                    double dist = Math.max(0.2, diff.length());
                    Vec3 dir = diff.scale(1.0 / dist);
                    Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
                    Vec3 rA = dir.cross(ref).normalize();
                    Vec3 rB = rA.cross(dir).normalize();

                    float tension = (float) Math.max(0.0, Math.min(1.0, (dist - 2.5) / 3.0));

                    List<Vec3> strand1 = new ArrayList<>(18);
                    List<Vec3> strand2 = new ArrayList<>(18);
                    for (int s = 0; s <= 16; s++) {
                        double f = s / 16.0;
                        double ang = f * Math.PI * 5.0 - timeSec * 8.0;
                        double amp = 0.22 * Math.sin(f * Math.PI) * (1.0 - tension * 0.5);
                        Vec3 base = pA.lerp(pB, f);
                        strand1.add(base.add(rA.scale(Math.cos(ang) * amp)).add(rB.scale(Math.sin(ang) * amp)));
                        strand2.add(base.add(rA.scale(-Math.cos(ang) * amp)).add(rB.scale(-Math.sin(ang) * amp)));
                    }

                    VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                    VfxMeshBuilder.drawConstellationLine(poseStack, pA, pB, camPos, 0.12f + tension * 0.08f,
                            1.00f, 0.86f - tension * 0.32f, 0.40f + tension * 0.35f, 0.96f);
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                    VfxMeshBuilder.drawRibbon(poseStack, strand1, camPos, 0.09f, 1.00f, 0.88f, 0.42f, 0.88f);
                    VfxMeshBuilder.drawRibbon(poseStack, strand2, camPos, 0.09f, 0.36f, 0.86f, 1.00f, 0.88f);
                    // Бегущая туда-сюда звёздная сфера связи
                    float shuttle = 0.5f + 0.5f * (float) Math.sin(timeSec * 4.2f);
                    VfxMeshBuilder.drawStar3D(poseStack, pA.lerp(pB, shuttle), 0.32f + tension * 0.16f, timeSec * 4.5f,
                            1.00f, 0.94f, 0.62f, 0.98f);
                    VfxMeshBuilder.endAdditive();
                }
            }
        }

        // Живые линии Созвездия между всеми мечеными врагами в радиусе 12 бл.
        if (markedCenters.size() >= 2) {
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            int drawn = 0;
            for (int i = 0; i < markedCenters.size() && drawn < 18; i++) {
                Vec3 a = markedCenters.get(i);
                for (int j = i + 1; j < markedCenters.size() && drawn < 18; j++) {
                    Vec3 b = markedCenters.get(j);
                    double distSq = a.distanceToSqr(b);
                    if (distSq <= 144.0 && distSq > 0.25) {
                        VfxMeshBuilder.drawConstellationLine(poseStack, a, b, camPos, 0.10f,
                                1.00f, 0.86f, 0.42f, 0.72f);
                        drawn++;
                    }
                }
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 1: 3D-ЛУК СТРЕЛЬЦА с живым натяжением и вибрацией тетивы после каждого выстрела!
    private static class CelestialBowEffect implements VfxEffect {
        final int casterId, maxAge;
        int age = 0;

        CelestialBowEffect(int casterId, int duration) {
            this.casterId = casterId;
            this.maxAge = Math.max(30, duration);
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && age % 2 == 0) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive()) {
                    Vec3 look = ent.getLookAngle().normalize();
                    Vec3 p = ent.getEyePosition().add(look.scale(1.25)).add((RNG.nextDouble() - 0.5) * 0.75, (RNG.nextDouble() - 0.5) * 0.85, (RNG.nextDouble() - 0.5) * 0.75);
                    boolean blue = (age % 4 == 0);
                    spawnEmber(p, new Vec3(0, 0.03, 0), 0.10f, 14,
                            blue ? 0.38f : 1.00f, blue ? 0.84f : 0.90f, blue ? 1.00f : 0.46f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 4f), Math.min(1f, (maxAge - cur) / 8f)));

            Vec3 eye = ent.getEyePosition(partialTick);
            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 upRef = Math.abs(look.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 right = look.cross(upRef).normalize();

            boolean isLocalFirst = (ent == mc.player && mc.options.getCameraType().isFirstPerson());
            Vec3 bowPos = eye
                    .add(look.scale(isLocalFirst ? 1.32 : 1.15))
                    .add(right.scale(isLocalFirst ? 0.36 : 0.25))
                    .add(0, -0.14, 0);

            float draw = 0.0f;
            float recoil = 0.0f;
            if (cur <= 4.0f) {
                draw = Math.min(1.0f, cur / 3.6f);
            } else if (cur < 7.0f) {
                float dt = cur - 4.0f;
                recoil = (float) (Math.sin(dt * 8.5) * Math.exp(-dt * 0.9));
            } else if (cur <= 15.0f) {
                draw = Math.min(1.0f, (cur - 7.0f) / 7.8f);
            } else if (cur < 18.0f) {
                float dt = cur - 15.0f;
                recoil = (float) (Math.sin(dt * 8.5) * Math.exp(-dt * 0.9));
            } else if (cur <= 26.0f) {
                draw = Math.min(1.0f, (cur - 18.0f) / 7.8f);
            } else if (cur < 30.0f) {
                float dt = cur - 26.0f;
                recoil = (float) (Math.sin(dt * 8.5) * Math.exp(-dt * 0.9));
            }
            float bowScale = (isLocalFirst ? 0.84f : 1.06f) * env;

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawCelestialBow(poseStack, bowPos, look, camPos, draw, recoil, bowScale, timeSec,
                    1.00f, 0.88f, 0.42f, 0.98f * env);
            VfxMeshBuilder.endAdditive();

            if (draw > 0.15f) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, bowPos.add(look.scale(0.55)), look,
                        (0.32f + draw * 0.48f) * bowScale, timeSec * 4.5f, 0.38f, 0.84f, 1.00f, 0.74f * draw * env);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // STAR VFX 2: ЖИВАЯ ВРАЩАЮЩАЯСЯ 3D-СПИРАЛЬНАЯ ГАЛАКТИКА (ZERO ОБЛАКОВ! 3 вьющихся рукава + 10 звёзд!)
    private static class StarNebulaEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 driftVel;
        final int maxAge;
        final float radius;
        int age = 0;

        StarNebulaEffect(Vec3 startPos, Vec3 driftVel, int duration, float radius) {
            this.pos = startPos;
            this.prevPos = startPos;
            this.driftVel = driftVel;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(driftVel);
            if (age % 2 == 0) {
                for (int i = 0; i < 4; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.5 + Math.sqrt(RNG.nextDouble()) * (radius * 0.9);
                    int cType = i % 3;
                    spawnEmber(pos.add(Math.cos(a) * r, (RNG.nextDouble() - 0.5) * 1.1, Math.sin(a) * r),
                            new Vec3(-Math.sin(a) * 0.08, 0.02, Math.cos(a) * 0.08), 0.12f, 22,
                            cType == 0 ? 1.00f : (cType == 1 ? 0.24f : 0.98f),
                            cType == 0 ? 0.88f : (cType == 1 ? 0.90f : 0.36f),
                            cType == 0 ? 0.38f : (cType == 1 ? 1.00f : 0.84f));
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, t / 10f), Math.min(1f, (maxAge - t) / 14f)));
            float breathe = 0.94f + 0.06f * (float) Math.sin(timeSec * 3.2f);
            float rNow = radius * env * breathe;

            // Наклонённая ось вращения 3D-галактики, медленно прецессирующая в пространстве!
            Vec3 tiltNormal = new Vec3(Math.sin(timeSec * 0.45) * 0.38, 0.92, Math.cos(timeSec * 0.45) * 0.38).normalize();
            Vec3 right = tiltNormal.cross(new Vec3(1, 0, 0)).normalize();
            Vec3 fwd = right.cross(tiltNormal).normalize();

            // 1. Вращающиеся 3D-рукава и мягкие галактические диски (чистое сияние в additive — никаких облаков!)
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_NEBULA);
            VfxMeshBuilder.drawSpiralGalaxyArms(poseStack, cur, tiltNormal, camPos, rNow, timeSec * 1.35f, timeSec,
                    1.00f, 0.94f, 1.00f, 0.92f * env);
            VfxMeshBuilder.endAdditive();

            // 2. Сияющее ядро галактики + 10 новорождённых 3D-звёзд, скользящих вдоль спиральных рукавов!
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 0.58f * env, 10, 14, timeSec * 2.5f,
                    1.00f, 0.95f, 0.72f, 0.95f * env);
            VfxMeshBuilder.drawStar3D(poseStack, cur, 1.15f * env, timeSec * 2.4f,
                    1.00f, 0.92f, 0.56f, 0.96f * env);

            for (int i = 0; i < 10; i++) {
                float armFrac = (i % 5 + 1) / 5.5f;
                int arm = i % 3;
                double ang = timeSec * 1.35 + arm * (Math.PI * 2.0 / 3.0) + armFrac * 3.0;
                double rad = rNow * (0.20 + 0.80 * armFrac);
                double hOff = Math.sin(timeSec * 3.0 + i * 1.7) * 0.32;
                Vec3 sp = cur.add(right.scale(Math.cos(ang) * rad)).add(fwd.scale(Math.sin(ang) * rad)).add(tiltNormal.scale(hOff));
                float sz = (0.16f + 0.08f * (float) Math.sin(timeSec * 6.0 + i * 1.3)) * env;
                boolean blue = (i % 2 == 0);
                VfxMeshBuilder.drawStar3D(poseStack, sp, sz, timeSec * 3.0f + i,
                        blue ? 0.36f : 1.00f, blue ? 0.90f : 0.90f, blue ? 1.00f : 0.44f, 0.96f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 3. Тонкий золотой орбитальный обод галактики
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur, tiltNormal, rNow * 0.96f, timeSec * 0.9f,
                    0.38f, 0.84f, 1.00f, 0.58f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 3: АСТРАЛЬНАЯ РОКИРОВКА (двойная спираль обмена + сжимающееся Звёздное Эхо на враге!)
    private static class AstralSwapEffect implements VfxEffect {
        final Vec3 posA, posB, dir, right, up;
        final float scale;
        int age = 0;
        static final int MAX_AGE = 24;

        AstralSwapEffect(Vec3 posA, Vec3 posB, float scale) {
            this.posA = posA;
            this.posB = posB;
            Vec3 d = posB.subtract(posA);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.right = dir.cross(ref).normalize();
            this.up = right.cross(dir).normalize();
            this.scale = scale;

            for (int i = 0; i < 28; i++) {
                Vec3 p = posA.lerp(posB, RNG.nextDouble());
                boolean blue = (i % 2 == 0);
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.16, 0.08 + RNG.nextDouble() * 0.14, (RNG.nextDouble() - 0.5) * 0.16),
                        0.13f, 18, blue ? 0.36f : 1.00f, blue ? 0.84f : 0.90f, blue ? 1.00f : 0.44f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float t = cur / MAX_AGE;
            float fade = Math.max(0f, 1f - t * t);

            List<Vec3> goldHelix = new ArrayList<>();
            List<Vec3> blueHelix = new ArrayList<>();
            int steps = 24;
            for (int i = 0; i <= steps; i++) {
                double f = (double) i / steps;
                double ang = f * Math.PI * 5.0 - timeSec * 12.0;
                double rad = 0.65 * Math.sin(f * Math.PI) * scale;
                Vec3 base = posA.lerp(posB, f).add(0, Math.sin(f * Math.PI) * 0.85, 0);
                goldHelix.add(base.add(right.scale(Math.cos(ang) * rad)).add(up.scale(Math.sin(ang) * rad)));
                blueHelix.add(base.add(right.scale(-Math.cos(ang) * rad)).add(up.scale(-Math.sin(ang) * rad)));
            }

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawRibbon(poseStack, goldHelix, camPos, 0.28f * fade, 1.00f, 0.88f, 0.42f, 0.92f * fade);
            VfxMeshBuilder.drawRibbon(poseStack, blueHelix, camPos, 0.28f * fade, 0.36f, 0.84f, 1.00f, 0.92f * fade);
            VfxMeshBuilder.drawStar3D(poseStack, posB, 0.85f * fade, -timeSec * 4.0f, 0.40f, 0.86f, 1.00f, fade);
            // Заряжающееся Звёздное Эхо на старом месте игрока (тики 0..12, потом взрывается!)
            if (cur <= 12.5f) {
                float echoP = cur / 12.0f;
                VfxMeshBuilder.drawStar3D(poseStack, posA, 0.55f + echoP * 0.85f, timeSec * 7.0f, 1.00f, 0.90f, 0.46f, 1.0f);
                VfxMeshBuilder.drawArmillarySphere(poseStack, posA, 1.65f * (1.0f - echoP * 0.55f), timeSec * 4.0f,
                        1.00f, 0.86f, 0.38f, 0.95f);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            if (cur <= 12.5f) {
                float echoP = cur / 12.0f;
                VfxMeshBuilder.drawMagicRing(poseStack, posA.add(0, -0.85, 0), new Vec3(0, 1, 0),
                        3.6f * (1.0f - echoP * 0.65f), timeSec * 5.0f, 1.00f, 0.88f, 0.40f, 0.95f);
            }
            VfxMeshBuilder.drawMagicRing(poseStack, posB.add(0, -0.85, 0), new Vec3(0, 1, 0),
                    (1.1f + 1.4f * t) * scale, -timeSec * 3.5f, 0.38f, 0.82f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 4: СОЗВЕЗДИЕ-ЛОВУШКА (3 парящих звёздных обелиска + 3-уровневые лазерные стены + зодиакальный пол!)
    private static class ConstellationCageEffect implements VfxEffect {
        final Vec3 center;
        final float yaw, radius;
        final int maxAge;
        int age = 0;

        ConstellationCageEffect(Vec3 center, float yaw, int duration, float radius) {
            this.center = center;
            this.yaw = yaw;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 3 == 0 && age < maxAge - 4) {
                int v = age % 3;
                double a = yaw + v * (Math.PI * 2.0 / 3.0);
                spawnEmber(center.add(Math.cos(a) * radius, 0.4 + RNG.nextDouble() * 2.4, Math.sin(a) * radius),
                        new Vec3(0, 0.06, 0), 0.12f, 18, 1.00f, 0.88f, 0.42f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 7f);
            float collapse = cur < (maxAge - 10f) ? 1.0f : Math.max(0.06f, 1.0f - (cur - (maxAge - 10f)) / 10.0f);
            float rNow = radius * open * collapse;
            float fade = cur > (maxAge - 3f) ? Math.max(0f, 1f - (cur - (maxAge - 3f)) / 3f) : 1f;

            Vec3[] baseVerts = new Vec3[3];
            for (int i = 0; i < 3; i++) {
                double a = yaw + i * (Math.PI * 2.0 / 3.0);
                baseVerts[i] = center.add(Math.cos(a) * rNow, 0, Math.sin(a) * rNow);
            }

            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            float[] heights = {0.45f, 1.55f, 2.65f};
            for (int i = 0; i < 3; i++) {
                Vec3 a = baseVerts[i];
                Vec3 b = baseVerts[(i + 1) % 3];
                for (float hh : heights) {
                    VfxMeshBuilder.drawConstellationLine(poseStack, a.add(0, hh, 0), b.add(0, hh, 0), camPos,
                            0.14f, 1.00f, 0.88f, 0.42f, 0.92f * fade);
                }
                VfxMeshBuilder.drawConstellationLine(poseStack, a.add(0, 0.45, 0), b.add(0, 2.65, 0), camPos,
                        0.09f, 0.36f, 0.82f, 1.00f, 0.68f * fade);
                VfxMeshBuilder.drawConstellationLine(poseStack, a.add(0, 0.08, 0), a.add(0, 3.6, 0), camPos,
                        0.17f, 1.00f, 0.90f, 0.48f, 0.96f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 3 сияющие звёздные вершины с собственными мини-астролябиями!
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            for (int i = 0; i < 3; i++) {
                Vec3 top = baseVerts[i].add(0, 3.65, 0);
                VfxMeshBuilder.drawStar3D(poseStack, top, 0.58f * open, timeSec * 2.6f + i, 1.00f, 0.92f, 0.52f, fade);
                VfxMeshBuilder.drawArmillarySphere(poseStack, top, 0.78f * open, timeSec * 1.8f + i, 0.42f, 0.84f, 1.00f, 0.78f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    rNow, timeSec * 0.9f, 0.38f, 0.80f, 1.00f, 0.76f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    rNow * 0.52f, -timeSec * 1.5f, 1.00f, 0.88f, 0.42f, 0.68f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 5: ДВОЙНАЯ ЗВЕЗДА (ускоряющийся танец Голубого Гиганта и Золотого Карлика + плазменный мост!)
    private static class BinaryStarEffect implements VfxEffect {
        final int vfxId, maxAge;
        Vec3 pos, prevPos, targetPos;
        final List<Vec3> blueTrail = new ArrayList<>();
        final List<Vec3> goldTrail = new ArrayList<>();
        boolean forceEnd = false;
        int age = 0;

        BinaryStarEffect(int vfxId, Vec3 startPos, int duration) {
            this.vfxId = vfxId;
            this.pos = startPos;
            this.prevPos = startPos;
            this.targetPos = startPos;
            this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.35);

            double tSec = age / 20.0;
            double orbitAng = tSec * 6.5 + tSec * tSec * 1.6;
            double orbitR = Math.max(0.22, 1.75 - (age / (double) maxAge) * 0.95);
            Vec3 bluePos = pos.add(Math.cos(orbitAng) * orbitR, Math.sin(orbitAng * 0.8) * 0.55, Math.sin(orbitAng) * orbitR);
            Vec3 goldPos = pos.add(-Math.cos(orbitAng) * orbitR, -Math.sin(orbitAng * 0.8) * 0.55, -Math.sin(orbitAng) * orbitR);

            blueTrail.add(bluePos);
            goldTrail.add(goldPos);
            if (blueTrail.size() > 24) blueTrail.remove(0);
            if (goldTrail.size() > 24) goldTrail.remove(0);

            if (age % 2 == 0) {
                spawnEmber(bluePos, new Vec3(0, 0.03, 0), 0.12f, 14, 0.36f, 0.84f, 1.00f);
                spawnEmber(goldPos, new Vec3(0, 0.03, 0), 0.12f, 14, 1.00f, 0.88f, 0.40f);
            }
            return !forceEnd && age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            double t = (age + partialTick) / 20.0;
            double orbitAng = t * 6.5 + t * t * 1.6;
            double orbitR = Math.max(0.18, 1.75 - ((age + partialTick) / (double) maxAge) * 1.05);

            Vec3 bluePos = cur.add(Math.cos(orbitAng) * orbitR, Math.sin(orbitAng * 0.8) * 0.55, Math.sin(orbitAng) * orbitR);
            Vec3 goldPos = cur.add(-Math.cos(orbitAng) * orbitR, -Math.sin(orbitAng * 0.8) * 0.55, -Math.sin(orbitAng) * orbitR);

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, bluePos, 0.58f, 10, 14, timeSec * 2.5f, 0.32f, 0.82f, 1.00f, 0.96f);
            VfxMeshBuilder.drawStar3D(poseStack, bluePos, 0.98f, timeSec * 4.5f, 0.55f, 0.92f, 1.00f, 0.95f);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, goldPos, 0.48f, 10, 14, -timeSec * 3.0f, 1.00f, 0.86f, 0.34f, 0.98f);
            VfxMeshBuilder.drawStar3D(poseStack, goldPos, 0.84f, -timeSec * 5.0f, 1.00f, 0.94f, 0.58f, 0.96f);

            if (blueTrail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, blueTrail, camPos, 0.30f, 0.34f, 0.82f, 1.00f, 0.84f);
            }
            if (goldTrail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, goldTrail, camPos, 0.28f, 1.00f, 0.86f, 0.36f, 0.86f);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            VfxMeshBuilder.drawConstellationLine(poseStack, bluePos, goldPos, camPos, 0.24f, 1.00f, 0.92f, 0.64f, 0.96f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur, new Vec3(0, 1, 0), (float) (orbitR + 0.55),
                    (float) orbitAng * 0.5f, 1.00f, 0.88f, 0.44f, 0.58f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 6: «ЗВЕЗДОПАД СУДЬБЫ» — ВЕЛИЧЕСТВЕННАЯ НЕБЕСНАЯ АСТРОЛЯБИЯ-ПОРТАЛ НАД ПРИЦЕЛОМ (ZERO ОБЛАКОВ!)
    private static class StarfallCursorEffect implements VfxEffect {
        final int vfxId, maxAge;
        final float radius;
        Vec3 pos, prevPos, targetPos;
        int age = 0;

        StarfallCursorEffect(int vfxId, Vec3 startPos, int duration, float radius) {
            this.vfxId = vfxId;
            this.pos = startPos;
            this.prevPos = startPos;
            this.targetPos = startPos;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.lerp(targetPos, 0.45);
            if (age % 2 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * radius;
                boolean blue = (age % 4 == 0);
                spawnEmber(pos.add(Math.cos(a) * r, 0.25, Math.sin(a) * r), new Vec3(0, 0.08, 0),
                        0.12f, 16, blue ? 0.38f : 1.00f, blue ? 0.84f : 0.88f, blue ? 1.00f : 0.42f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, t / 8f), Math.min(1f, (maxAge - t) / 10f)));
            Vec3 skyCenter = cur.add(0, 12.2, 0);

            // 1. Вращающийся наземный 3D-прицел-астролябия прямо под курсором игрока!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 1.8f, 1.00f, 0.88f, 0.40f, 0.94f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(0, 0.18, 0), new Vec3(0, 1, 0),
                    radius * 0.56f * env, -timeSec * 3.0f, 0.38f, 0.84f, 1.00f, 0.88f * env);
            // Небесные рунические кольца-врата звездопада!
            VfxMeshBuilder.drawMagicRing(poseStack, skyCenter, new Vec3(0, 1, 0),
                    5.6f * env, timeSec * 0.9f, 1.00f, 0.88f, 0.42f, 0.92f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, skyCenter.add(0, -0.35, 0), new Vec3(0, 1, 0),
                    3.6f * env, -timeSec * 1.7f, 0.36f, 0.86f, 1.00f, 0.86f * env);
            VfxMeshBuilder.endAdditive();

            // 2. Перекрестие прицела на земле + вертикальный тонкий звёздный луч наведения
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            for (int i = 0; i < 4; i++) {
                double a = i * (Math.PI * 0.5) + timeSec * 0.8;
                Vec3 inner = cur.add(Math.cos(a) * 0.55, 0.16, Math.sin(a) * 0.55);
                Vec3 outer = cur.add(Math.cos(a) * (radius * 1.18 * env), 0.16, Math.sin(a) * (radius * 1.18 * env));
                VfxMeshBuilder.drawConstellationLine(poseStack, inner, outer, camPos, 0.12f, 1.00f, 0.90f, 0.46f, 0.92f * env);
            }
            VfxMeshBuilder.drawConstellationLine(poseStack, cur.add(0, 0.15, 0), skyCenter, camPos,
                    0.14f * env, 0.42f, 0.86f, 1.00f, 0.55f * env);
            VfxMeshBuilder.endAdditive();

            // 3. НЕБЕСНАЯ СПИРАЛЬНАЯ ГАЛАКТИКА-ПОРТАЛ В НЕБЕ (ZERO облаков — чистый сияющий спиральный вихрь + 6 звёзд!)
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_NEBULA);
            VfxMeshBuilder.drawSpiralGalaxyArms(poseStack, skyCenter, new Vec3(0, 1, 0), camPos,
                    5.4f * env, timeSec * 1.4f, timeSec, 1.00f, 0.95f, 1.00f, 0.88f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawArmillarySphere(poseStack, skyCenter, 2.25f * env, timeSec * 1.6f,
                    1.00f, 0.88f, 0.42f, 0.85f * env);
            for (int i = 0; i < 6; i++) {
                double a = i * (Math.PI / 3.0) + timeSec * 0.9;
                Vec3 node = skyCenter.add(Math.cos(a) * 5.2 * env, 0, Math.sin(a) * 5.2 * env);
                VfxMeshBuilder.drawStar3D(poseStack, node, 0.45f * env, timeSec * 3.0f + i,
                        i % 2 == 0 ? 1.00f : 0.42f, i % 2 == 0 ? 0.92f : 0.88f, i % 2 == 0 ? 0.50f : 1.00f, 0.94f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 7: РЕЛЯТИВИСТСКИЙ ПУЛЬСАР-МАЯК (ZERO ОБЛАКОВ! Аккреционная галактика + магнитные кольца + 4 луча со спиралями!)
    private static class StarPulsarEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float beamLen;
        static final int QUASAR_TICK = 92;
        int age = 0;

        StarPulsarEffect(Vec3 center, int duration, float beamLen) {
            this.center = center;
            this.maxAge = duration;
            this.beamLen = beamLen;
        }

        @Override
        public boolean tick() {
            age++;
            Vec3 core = center.add(0, 1.9, 0);
            if (age < QUASAR_TICK) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = 1.5 + RNG.nextDouble() * 5.0;
                    boolean blue = (i % 2 == 0);
                    spawnEmber(core.add(Math.cos(a) * r, (RNG.nextDouble() - 0.5) * 2.2, Math.sin(a) * r),
                            new Vec3(-Math.sin(a) * 0.16, 0.04, Math.cos(a) * 0.16),
                            0.13f, 18, blue ? 0.36f : 1.00f, blue ? 0.84f : 0.88f, blue ? 1.00f : 0.42f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 14f)));
            Vec3 core = center.add(0, 1.9, 0);

            // 1. Вращающийся спиральный галактический аккреционный диск вокруг Нейтронной Звезды (ZERO облаков!)
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_NEBULA);
            VfxMeshBuilder.drawSpiralGalaxyArms(poseStack, core, new Vec3(0, 1, 0), camPos,
                    5.2f * env, timeSec * 2.1f, timeSec, 1.00f, 0.94f, 1.00f, 0.88f * env);
            VfxMeshBuilder.endAdditive();

            // 2. Ослепительное ядро Нейтронной Звезды + двойные магнитные полярные кольца + 3D-астролябия!
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, core, 0.92f * env, 12, 16, timeSec * 4.0f,
                    0.52f, 0.92f, 1.00f, 0.98f * env);
            VfxMeshBuilder.drawStar3D(poseStack, core, 2.25f * env, timeSec * 4.2f,
                    1.00f, 0.95f, 0.64f, env);
            VfxMeshBuilder.drawArmillarySphere(poseStack, core, 2.55f * env, timeSec * 2.5f,
                    1.00f, 0.86f, 0.38f, 0.94f * env);
            // Вертикальный магнитный луч-ось Пульсара вверх в небо
            VfxMeshBuilder.drawBeam(poseStack, center.add(0, 0.1, 0), core.add(0, 9.5 * env, 0), 0.24f * env,
                    0.38f, 0.88f, 1.00f, 0.72f * env);
            VfxMeshBuilder.endAdditive();

            // 3. 4 гигантских вращающихся 14-бл. релятивистских луча со спиралями вокруг каждого луча!
            if (cur >= 6f && cur <= QUASAR_TICK) {
                float beamOpen = Math.min(1f, (cur - 6f) / 6f);
                float lenNow = beamLen * beamOpen;
                double tSec = cur / 20.0;
                double angle = tSec * 1.45 + 0.28 * tSec * tSec;

                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                for (int b = 0; b < 4; b++) {
                    double ba = angle + b * (Math.PI * 0.5);
                    Vec3 dir = new Vec3(Math.cos(ba), 0, Math.sin(ba));
                    Vec3 side = new Vec3(-Math.sin(ba), 0, Math.cos(ba));
                    Vec3 tip = core.add(dir.scale(lenNow));
                    boolean blue = (b % 2 == 1);

                    VfxMeshBuilder.drawBeam(poseStack, core, tip, 0.48f * beamOpen,
                            blue ? 0.32f : 1.00f, blue ? 0.86f : 0.88f, blue ? 1.00f : 0.38f, 0.88f);
                    VfxMeshBuilder.drawStar3D(poseStack, tip, 0.72f * beamOpen, timeSec * 6f + b,
                            1.00f, 0.96f, 0.68f, 0.98f);

                    // Спиральная плазменная лента вокруг каждого вращающегося луча!
                    List<Vec3> coil = new ArrayList<>(14);
                    for (int s = 0; s <= 12; s++) {
                        float f = s / 12.0f;
                        double ca = f * Math.PI * 5.0 - timeSec * 14.0 + b;
                        double cr = 0.48 * Math.sin(f * Math.PI) * beamOpen;
                        coil.add(core.lerp(tip, f).add(side.scale(Math.cos(ca) * cr)).add(0, Math.sin(ca) * cr, 0));
                    }
                    VfxMeshBuilder.drawRibbon(poseStack, coil, camPos, 0.16f * beamOpen,
                            blue ? 1.00f : 0.38f, blue ? 0.88f : 0.86f, blue ? 0.42f : 1.00f, 0.82f);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                for (int b = 0; b < 4; b++) {
                    double ba = angle + b * (Math.PI * 0.5);
                    Vec3 tip = core.add(Math.cos(ba) * lenNow, 0, Math.sin(ba) * lenNow);
                    VfxMeshBuilder.drawConstellationLine(poseStack, core, tip, camPos, 0.22f * beamOpen,
                            1.00f, 0.97f, 0.84f, 0.98f);
                }
                VfxMeshBuilder.endAdditive();
            }

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    beamLen * env, timeSec * 0.8f, 0.38f, 0.82f, 1.00f, 0.68f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 8: ФИНАЛЬНЫЙ КВАЗАРНЫЙ ЛУЧ ПУЛЬСАРА
    private static class QuasarBeamEffect implements VfxEffect {
        final Vec3 start, end, dir, right, up;
        final float scale;
        int age = 0;
        static final int MAX_AGE = 26;

        QuasarBeamEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            Vec3 d = end.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : d.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.right = dir.cross(ref).normalize();
            this.up = right.cross(dir).normalize();
            this.scale = scale;

            for (int i = 0; i < 44; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                boolean blue = (i % 2 == 0);
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.28, (RNG.nextDouble() - 0.5) * 0.28, (RNG.nextDouble() - 0.5) * 0.28),
                        0.16f, 20, blue ? 0.38f : 1.00f, blue ? 0.86f : 0.92f, blue ? 1.00f : 0.46f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / MAX_AGE;
            float fade = Math.max(0f, 1f - t * t);

            List<Vec3> helix = new ArrayList<>();
            int steps = 28;
            for (int i = 0; i <= steps; i++) {
                double f = (double) i / steps;
                double a = f * Math.PI * 9.0 - timeSec * 18.0;
                double r = (1.05 + 0.35 * Math.sin(f * Math.PI)) * fade;
                helix.add(start.lerp(end, f).add(right.scale(Math.cos(a) * r)).add(up.scale(Math.sin(a) * r)));
            }

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 1.05f * scale * fade, 0.36f, 0.82f, 1.00f, 0.85f * fade);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.52f * scale * fade, 1.00f, 0.92f, 0.52f, fade);
            VfxMeshBuilder.drawRibbon(poseStack, helix, camPos, 0.36f * fade, 1.00f, 0.88f, 0.44f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int i = 1; i <= 4; i++) {
                Vec3 rp = start.lerp(end, i * 0.20);
                VfxMeshBuilder.drawMagicRing(poseStack, rp, dir, (1.95f - i * 0.22f) * scale * fade,
                        timeSec * (i % 2 == 0 ? 6.0f : -6.0f), 1.00f, 0.88f, 0.42f, fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 9: Звёздная Вспышка / Килонова (с двойным полярным гамма-джетом и спиральным кольцом туманности!)
    private static class StarBurstEffect implements VfxEffect {
        final Vec3 center;
        final boolean megaNova;
        final float scale;
        int age = 0;

        StarBurstEffect(Vec3 center, boolean megaNova, float scale) {
            this.center = center;
            this.megaNova = megaNova;
            this.scale = scale;
            int cnt = Math.min(64, (int) (24 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double sp = (0.14 + RNG.nextDouble() * 0.30) * Math.min(2.2, scale);
                boolean blue = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, (RNG.nextDouble() - 0.3) * 0.34, Math.sin(a) * sp),
                        0.15f, 22 + RNG.nextInt(12),
                        blue ? 0.38f : 1.00f, blue ? 0.80f : 0.88f, blue ? 1.00f : 0.40f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 28f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawStar3D(poseStack, center, (0.65f + 1.65f * expand) * scale, timeSec * 3.2f,
                    1.00f, 0.90f, 0.48f, fade);
            if (megaNova) {
                VfxMeshBuilder.drawPlasmaSphere(poseStack, center, (0.8f + 2.2f * expand) * scale, 12, 16, timeSec * 2.0f,
                        0.45f, 0.84f, 1.00f, fade * 0.65f);
                VfxMeshBuilder.drawArmillarySphere(poseStack, center, (1.1f + 2.8f * expand) * scale, timeSec * 1.8f,
                        1.00f, 0.88f, 0.42f, fade * 0.88f);
                // Двойной вертикальный гамма-джет Килоновой!
                VfxMeshBuilder.drawBeam(poseStack, center.add(0, -1.5 * scale, 0), center.add(0, 4.2 * scale, 0),
                        0.38f * scale * fade, 0.45f, 0.90f, 1.00f, fade * 0.92f);
            }
            VfxMeshBuilder.endAdditive();

            if (megaNova) {
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_NEBULA);
                VfxMeshBuilder.drawAccretionDisk(poseStack, center, new Vec3(0, 1, 0),
                        (0.4f + 1.4f * expand) * scale, (1.2f + 3.2f * expand) * scale, timeSec * 2.2f, 32,
                        1.00f, 0.94f, 1.00f, fade * 0.85f);
                VfxMeshBuilder.endAdditive();
            }

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.8f + 3.0f * expand) * scale, t * 3.6f, 1.00f, 0.86f, 0.38f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.5f + 2.4f * expand) * scale, -t * 4.4f, 0.38f, 0.80f, 1.00f, fade * 0.82f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 10: Звёздная Стрела из Лука Стрельца (3D-звезда-комета со светящейся комой и лентой!)
    private static class StarDartEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        StarDartEffect(Vec3 origin, Vec3 vel) {
            this.pos = origin;
            this.prevPos = origin;
            this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 16) trail.remove(0);

            for (int i = 0; i < 2; i++) {
                boolean blue = (i == 0);
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.30, (RNG.nextDouble() - 0.5) * 0.30, (RNG.nextDouble() - 0.5) * 0.30),
                        vel.scale(-0.08), 0.12f, 14,
                        blue ? 0.38f : 1.00f, blue ? 0.84f : 0.90f, blue ? 1.00f : 0.44f);
            }
            return age < 22;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 22f);

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawCometComa(poseStack, cur, dir, 2.2f, 0.34f * fade, timeSec, 1.00f, 0.88f, 0.44f, 0.92f * fade);
            VfxMeshBuilder.drawStar3D(poseStack, cur, 0.44f * fade, timeSec * 6.0f, 1.00f, 0.94f, 0.58f, fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.26f * fade, 0.42f, 0.86f, 1.00f, 0.84f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.subtract(dir.scale(0.35)), dir, 0.58f * fade,
                    timeSec * 6.0f, 1.00f, 0.86f, 0.38f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 11: Изогнутая падающая мини-звезда / импульс по линии Созвездия!
    private static class StarLinkPulseEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale;
        int age = 0;

        StarLinkPulseEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
        }

        @Override public boolean tick() { return ++age < 15; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 15f;
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            VfxMeshBuilder.drawConstellationLine(poseStack, start, end, camPos, 0.24f * scale * fade,
                    1.00f, 0.88f, 0.42f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            Vec3 pulsePos = start.lerp(end, Math.min(1f, t * 1.5f));
            VfxMeshBuilder.drawStar3D(poseStack, pulsePos, 0.34f * scale * fade, timeSec * 6.5f,
                    1.00f, 0.95f, 0.65f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 12: Столб детонации Звёздной Метки
    private static class ZodiacPillarEffect implements VfxEffect {
        final Vec3 base;
        final float scale;
        int age = 0;

        ZodiacPillarEffect(Vec3 base, float scale) {
            this.base = base;
            this.scale = scale;
            for (int i = 0; i < 24; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.12 + RNG.nextDouble() * 0.24;
                boolean blue = (i % 3 == 0);
                spawnEmber(base.add(0, 0.4, 0), new Vec3(Math.cos(a) * sp, 0.25 + RNG.nextDouble() * 0.30, Math.sin(a) * sp),
                        0.14f, 20, blue ? 0.38f : 1.00f, blue ? 0.82f : 0.88f, blue ? 1.00f : 0.42f);
            }
        }

        @Override public boolean tick() { return ++age < 26; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f;
            float fade = Math.max(0f, 1f - t * t);
            float h = 11.5f * scale;

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base, h, 0.85f * scale * (1f - t * 0.35f), timeSec * 2.5f,
                    0.38f, 0.80f, 1.00f, fade * 0.78f);
            VfxMeshBuilder.drawBeam(poseStack, base.add(0, h, 0), base, 0.32f * scale * fade,
                    1.00f, 0.92f, 0.56f, fade);
            VfxMeshBuilder.drawStar3D(poseStack, base.add(0, 1.2, 0), (0.85f + 0.75f * t) * scale, timeSec * 4.5f,
                    1.00f, 0.90f, 0.48f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    (1.0f + 2.2f * t) * scale, t * 4.0f, 1.00f, 0.88f, 0.40f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // STAR VFX 13: НАСТОЯЩАЯ ПЫЛАЮЩАЯ 3D-КОМЕТА «ЗВЕЗДОПАДА СУДЬБЫ» (летит 6 тиков с обтекаемой комой и взрывается в кадр удара!)
    private static class StarLanceDropEffect implements VfxEffect {
        final Vec3 start, impact, flightDir;
        final float scale;
        final List<Vec3> tailPts = new ArrayList<>();
        int age = 0;
        static final int FLIGHT_TICKS = 6;
        static final int MAX_AGE = 20;

        StarLanceDropEffect(Vec3 start, Vec3 impact, float scale) {
            this.start = start;
            this.impact = impact;
            Vec3 d = impact.subtract(start);
            this.flightDir = d.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : d.normalize();
            this.scale = scale;
            tailPts.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= FLIGHT_TICKS) {
                float f = (float) age / FLIGHT_TICKS;
                Vec3 head = start.lerp(impact, f * f * 0.35f + f * 0.65f);
                tailPts.add(head);
                for (int i = 0; i < 3; i++) {
                    boolean blue = (i == 0);
                    spawnEmber(head, flightDir.scale(-0.14).add((RNG.nextDouble() - 0.5) * 0.12, (RNG.nextDouble() - 0.5) * 0.12, (RNG.nextDouble() - 0.5) * 0.12),
                            0.14f * Math.min(1.6f, scale), 16,
                            blue ? 0.36f : 1.00f, blue ? 0.86f : 0.90f, blue ? 1.00f : 0.44f);
                }
            }
            if (age == FLIGHT_TICKS) {
                int cnt = Math.min(44, (int) (18 * scale));
                for (int i = 0; i < cnt; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.12 + RNG.nextDouble() * 0.28) * Math.min(2.0, scale);
                    boolean blue = (i % 3 == 0);
                    spawnEmber(impact.add(0, 0.25, 0), new Vec3(Math.cos(a) * sp, 0.16 + RNG.nextDouble() * 0.28, Math.sin(a) * sp),
                            0.14f * Math.min(1.5f, scale), 20, blue ? 0.36f : 1.00f, blue ? 0.86f : 0.90f, blue ? 1.00f : 0.44f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;

            if (cur <= FLIGHT_TICKS + 0.5f) {
                // ФАЗА ПОЛЁТА ПЫЛАЮЩЕЙ 3D-КОМЕТЫ С НЕБЕСНОЙ АСТРОЛЯБИИ!
                float f = Math.min(1.0f, cur / FLIGHT_TICKS);
                float ease = f * f * 0.35f + f * 0.65f;
                Vec3 head = start.lerp(impact, ease);
                Vec3 tailAnchor = start.lerp(impact, Math.max(0.0f, ease - 0.52f));

                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                // Обтекаемый светящийся газовый конус-кома кометы + пылающая звезда-ядро!
                VfxMeshBuilder.drawCometComa(poseStack, head, flightDir, 3.8f * scale, 0.55f * scale, timeSec,
                        1.00f, 0.88f, 0.44f, 0.96f);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, head, 0.36f * scale, 8, 12, timeSec * 4.0f,
                        1.00f, 0.97f, 0.78f, 0.98f);
                VfxMeshBuilder.drawStar3D(poseStack, head, 0.78f * scale, timeSec * 7.0f,
                        1.00f, 0.94f, 0.58f, 1.0f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                VfxMeshBuilder.drawConstellationLine(poseStack, tailAnchor, head, camPos, 0.28f * scale,
                        0.42f, 0.88f, 1.00f, 0.92f);
                VfxMeshBuilder.endAdditive();
            } else {
                // ФАЗА ВЗРЫВА КОМЕТЫ НА ЗЕМЛЕ!
                float pt = Math.min(1f, (cur - FLIGHT_TICKS) / (MAX_AGE - FLIGHT_TICKS));
                float fade = Math.max(0f, 1f - pt * pt);
                float expand = 1f - (1f - pt) * (1f - pt);

                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawStar3D(poseStack, impact.add(0, 0.55, 0), (0.65f + 1.35f * expand) * scale, timeSec * 5.0f,
                        1.00f, 0.92f, 0.50f, fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.STAR_NEBULA);
                VfxMeshBuilder.drawAccretionDisk(poseStack, impact.add(0, 0.14, 0), new Vec3(0, 1, 0),
                        (0.25f + 0.9f * expand) * scale, (0.95f + 2.35f * expand) * scale, timeSec * 2.8f, 24,
                        1.00f, 0.92f, 1.00f, fade * 0.85f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, impact.add(0, 0.10, 0), new Vec3(0, 1, 0),
                        (0.8f + 2.8f * expand) * scale, timeSec * 4.0f, 1.00f, 0.88f, 0.42f, fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // Legacy compatibility stubs
    private static class ConstellationBindEffect implements VfxEffect {
        final Vec3 c; final int m; final float r; int a = 0;
        ConstellationBindEffect(Vec3 c, int m, float r) { this.c = c; this.m = Math.min(20, m); this.r = r; }
        @Override public boolean tick() { return ++a < m; }
        @Override public void render(PoseStack ps, Vec3 cam, float pt, float ts) {}
    }
    private static class PolarisBeaconEffect extends ConstellationBindEffect {
        PolarisBeaconEffect(Vec3 c, int m, float r) { super(c, m, r); }
    }
    private static class AstralShiftEffect extends ConstellationBindEffect {
        AstralShiftEffect(Vec3 c, int m, float r) { super(c, m, r); }
    }
    private static class CelestialOrreryEffect extends ConstellationBindEffect {
        CelestialOrreryEffect(Vec3 c, int m, float r) { super(c, m, r); }
    }
    private static class StarSupernovaEffect extends ConstellationBindEffect {
        StarSupernovaEffect(Vec3 c, int m, float r) { super(c, m, r); }
    }

    // =========================================================================
    // ARCANE FORGE & 8 ARTIFACTS 3D VFX (v0.15.0)
    // =========================================================================

    // ARTIFACT VFX 1: Ритуал ковки в Арканной Кузне (золотой столп + ударная волна + звёздная вспышка!)
    private static class ForgeCraftEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        ForgeCraftEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 42; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.24;
                boolean violet = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, 0.14 + RNG.nextDouble() * 0.26, Math.sin(a) * sp),
                        0.13f, 24 + RNG.nextInt(14),
                        violet ? 0.72f : 1.00f, violet ? 0.42f : 0.84f, violet ? 1.00f : 0.34f);
            }
        }

        @Override public boolean tick() { return ++age < 38; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 38f;
            float alpha = (float) Math.sin(t * Math.PI);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.15 + t * 2.2, 0), new Vec3(0, 1, 0),
                    (1.0f + 1.8f * t) * scale, timeSec * 3.8f, 1.00f, 0.82f, 0.32f, alpha);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0),
                    (0.7f + 2.4f * t) * scale, -timeSec * 4.6f, 0.74f, 0.46f, 1.00f, alpha * 0.88f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, center.add(0, -0.3, 0), 3.8f * scale, 0.55f * alpha * scale,
                    timeSec * 2.4f, 1.00f, 0.84f, 0.36f, alpha * 0.85f);
            VfxMeshBuilder.drawStar3D(poseStack, center.add(0, 0.45, 0), (0.55f + 0.75f * alpha) * scale,
                    timeSec * 4.0f, 1.00f, 0.94f, 0.58f, alpha);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 2: Клинок Звёздного Рассвета — летящая 3D-дуга звёздной плазмы!
    private static class AstralSlashEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        int age = 0;

        AstralSlashEffect(Vec3 origin, Vec3 vel, float scale) {
            this.pos = origin;
            this.prevPos = origin;
            this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            for (int i = 0; i < 3; i++) {
                boolean blue = (i == 0);
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 1.4, (RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 1.4),
                        vel.scale(-0.08), 0.12f, 14, blue ? 0.38f : 1.00f, blue ? 0.86f : 0.90f, blue ? 1.00f : 0.46f);
            }
            return age < 12;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 12f);

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawCrescentBlade(poseStack, cur, dir, 3.4f * scale, 0.52f * scale,
                    0.42f, 0.86f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.drawCrescentBlade(poseStack, cur.add(dir.scale(0.18)), dir, 2.8f * scale, 0.24f * scale,
                    1.00f, 0.92f, 0.56f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 3: Хроно-Куб Эфира — 6.5-бл. золотисто-бирюзовый купол Замедления Времени с 3D-стрелками часов!
    private static class ChronoDomeEffect implements VfxEffect {
        final Vec3 center;
        final int maxAge;
        final float radius;
        int age = 0;

        ChronoDomeEffect(Vec3 center, int duration, float radius) {
            this.center = center;
            this.maxAge = duration;
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                boolean gold = (age % 4 == 0);
                spawnEmber(center.add(Math.cos(a) * r, 0.3 + RNG.nextDouble() * 4.0, Math.sin(a) * r),
                        new Vec3(0, 0.015, 0), 0.11f, 26,
                        gold ? 1.00f : 0.38f, gold ? 0.88f : 0.90f, gold ? 0.42f : 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));
            float rNow = radius * env;

            // Циферблат времени на земле + две вращающиеся стрелки часов!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    rNow, timeSec * 0.35f, 1.00f, 0.86f, 0.38f, 0.90f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.15, 0), new Vec3(0, 1, 0),
                    rNow * 0.68f, -timeSec * 0.85f, 0.38f, 0.90f, 1.00f, 0.82f * env);
            VfxMeshBuilder.endAdditive();

            // Вращающиеся 3D-стрелки часов на циферблате (минутная и часовая, крутятся назад во времени!)
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            double minAng = -timeSec * 2.2;
            double hrAng = -timeSec * 0.45;
            Vec3 cFloor = center.add(0, 0.18, 0);
            VfxMeshBuilder.drawConstellationLine(poseStack, cFloor, cFloor.add(Math.cos(minAng) * rNow * 0.86, 0, Math.sin(minAng) * rNow * 0.86),
                    camPos, 0.18f, 1.00f, 0.92f, 0.50f, 0.95f * env);
            VfxMeshBuilder.drawConstellationLine(poseStack, cFloor, cFloor.add(Math.cos(hrAng) * rNow * 0.56, 0, Math.sin(hrAng) * rNow * 0.56),
                    camPos, 0.24f, 0.42f, 0.92f, 1.00f, 0.95f * env);
            VfxMeshBuilder.endAdditive();

            // Полупрозрачный хроно-купол + парящая армиллярная сфера над центром
            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, rNow, 0.82f, -timeSec * 0.35f,
                    0.38f, 0.86f, 1.00f, 0.30f * env);
            VfxMeshBuilder.drawArmillarySphere(poseStack, center.add(0, 4.2, 0), 1.65f * env, -timeSec * 1.4f,
                    1.00f, 0.88f, 0.42f, 0.85f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 4: Амулет Кровавой Луны — багровая волна (scale >= 2) или поток высасывания жизни (scale < 2)!
    private static class CrimsonSiphonEffect implements VfxEffect {
        final Vec3 a, b;
        final float scale;
        final boolean isWave;
        int age = 0;

        CrimsonSiphonEffect(Vec3 a, Vec3 b, float scale) {
            this.a = a;
            this.b = b;
            this.scale = scale;
            this.isWave = scale >= 2.0f;
            if (isWave) {
                for (int i = 0; i < 32; i++) {
                    double ang = RNG.nextDouble() * Math.PI * 2.0, sp = 0.14 + RNG.nextDouble() * 0.25;
                    spawnEmber(a, new Vec3(Math.cos(ang) * sp, 0.08 + RNG.nextDouble() * 0.14, Math.sin(ang) * sp),
                            0.14f, 20, 1.00f, 0.16f, 0.34f);
                }
            }
        }

        @Override public boolean tick() { return ++age < 20; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 20f;
            float fade = Math.max(0f, 1f - t * t);

            if (isWave) {
                float rNow = 0.8f + scale * (1f - (1f - t) * (1f - t));
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, a.add(0, -0.75, 0), new Vec3(0, 1, 0),
                        rNow, timeSec * 2.8f, 1.00f, 0.16f, 0.36f, fade);
                VfxMeshBuilder.drawMagicRing(poseStack, a.add(0, -0.65, 0), new Vec3(0, 1, 0),
                        rNow * 0.72f, -timeSec * 3.6f, 1.00f, 0.42f, 0.56f, fade * 0.82f);
                VfxMeshBuilder.endAdditive();
            } else {
                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                VfxMeshBuilder.drawConstellationLine(poseStack, a, b, camPos, 0.22f * fade, 1.00f, 0.18f, 0.38f, fade);
                VfxMeshBuilder.endAdditive();
                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, a.lerp(b, Math.min(1f, t * 1.4f)), 0.24f * fade, 8, 10,
                        timeSec * 3f, 1.00f, 0.22f, 0.42f, fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // ARTIFACT VFX 5: Сапоги Небесного Зефира — двойное воздушное кольцо Двойного Прыжка!
    private static class ZephyrJumpEffect implements VfxEffect {
        final Vec3 center;
        final float scale;
        int age = 0;

        ZephyrJumpEffect(Vec3 center, float scale) {
            this.center = center;
            this.scale = scale;
            for (int i = 0; i < 20; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.18;
                boolean gold = (i % 2 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, -0.04, Math.sin(a) * sp),
                        0.12f, 16, gold ? 1.00f : 0.46f, gold ? 0.90f : 0.92f, gold ? 0.44f : 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 16; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 16f;
            float fade = Math.max(0f, 1f - t * t);
            float expand = 1f - (1f - t) * (1f - t);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.65f + 2.0f * expand) * scale,
                    timeSec * 5.0f, 0.52f, 0.94f, 1.00f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.18 * t, 0), new Vec3(0, 1, 0), (0.45f + 1.45f * expand) * scale,
                    -timeSec * 6.0f, 1.00f, 0.90f, 0.46f, fade * 0.88f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 6: Посох Призматического Грома — радужно-бирюзовая ветвящаяся цепная молния!
    private static class PrismaticArcEffect implements VfxEffect {
        final Vec3 start, end;
        final float scale;
        final long seed;
        int age = 0;

        PrismaticArcEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
            this.seed = RNG.nextLong();
            for (int i = 0; i < 14; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.12 + RNG.nextDouble() * 0.22;
                boolean violet = (i % 2 == 0);
                spawnEmber(end, new Vec3(Math.cos(a) * sp, 0.12 + RNG.nextDouble() * 0.20, Math.sin(a) * sp),
                        0.12f, 14, violet ? 0.82f : 0.36f, violet ? 0.48f : 0.94f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 13; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 13f;
            float fade = Math.max(0f, 1f - t * t);
            long jitter = seed + (age / 2) * 29L;

            VfxMeshBuilder.beginAdditive(ModShaders.STORM_BOLT);
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.28f * scale * fade, 10, jitter,
                    0.78f, 0.44f, 1.00f, fade * 0.94f);
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.12f * scale * fade, 10, jitter,
                    0.56f, 0.98f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawStar3D(poseStack, end, 0.55f * scale * fade, timeSec * 7.0f, 0.72f, 0.94f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 7: Фонарь Блуждающих Душ — бирюзовый 3D-огонёк души, летящий по дуге к цели!
    private static class SoulWispFlightEffect implements VfxEffect {
        final Vec3 start, end, arcMid;
        final float scale;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;
        static final int MAX_AGE = 16;

        SoulWispFlightEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start;
            this.end = end;
            this.scale = scale;
            Vec3 mid = start.lerp(end, 0.5);
            this.arcMid = mid.add((RNG.nextDouble() - 0.5) * 2.2, 1.4 + RNG.nextDouble() * 1.2, (RNG.nextDouble() - 0.5) * 2.2);
            trail.add(start);
        }

        private Vec3 bezier(float t) {
            float mt = 1f - t;
            return start.scale(mt * mt).add(arcMid.scale(2f * mt * t)).add(end.scale(t * t));
        }

        @Override
        public boolean tick() {
            age++;
            float f = Math.min(1f, (float) age / 10f);
            Vec3 p = bezier(f);
            trail.add(p);
            if (trail.size() > 10) trail.remove(0);
            if (age <= 10) {
                spawnEmber(p, new Vec3(0, 0.04, 0), 0.11f, 14, 0.30f, 0.98f, 0.92f);
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float f = Math.min(1f, cur / 10f);
            float fade = cur <= 10f ? 1f : Math.max(0f, 1f - (cur - 10f) / (MAX_AGE - 10f));
            Vec3 head = bezier(f);

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, head, 0.24f * scale * fade, 8, 10, timeSec * 4.0f,
                    0.26f, 0.98f, 0.92f, 0.96f * fade);
            VfxMeshBuilder.drawStar3D(poseStack, head, 0.42f * scale * fade, timeSec * 6.0f,
                    0.76f, 1.00f, 0.98f, fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.18f * scale * fade, 0.28f, 0.96f, 0.90f, 0.85f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // ARTIFACT VFX 8: Вечный Эликсир Арканы / Прилив Эфира — восходящий вихрь исцеления и маны!
    private static class ElixirHealEffect implements VfxEffect {
        final Vec3 center;
        final boolean manaSurge;
        final float scale;
        int age = 0;

        ElixirHealEffect(Vec3 center, boolean manaSurge, float scale) {
            this.center = center;
            this.manaSurge = manaSurge;
            this.scale = scale;
            for (int i = 0; i < 28; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.4 + RNG.nextDouble() * 1.1;
                spawnEmber(center.add(Math.cos(a) * r, -0.5 + RNG.nextDouble() * 1.2, Math.sin(a) * r),
                        new Vec3(0, 0.08 + RNG.nextDouble() * 0.06, 0), 0.12f, 20,
                        manaSurge ? 0.36f : 0.42f, manaSurge ? 0.88f : 1.00f, manaSurge ? 1.00f : 0.72f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 24f;
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.75 + t * 2.0, 0), new Vec3(0, 1, 0),
                    (0.95f + 0.85f * t) * scale, timeSec * 4.2f,
                    manaSurge ? 0.36f : 0.36f, manaSurge ? 0.88f : 1.00f, manaSurge ? 1.00f : 0.70f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, -0.70, 0), new Vec3(0, 1, 0),
                    (1.1f + 1.2f * t) * scale, -timeSec * 3.2f, 1.00f, 0.88f, 0.44f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // SECRET RUNE & GOLEMANCY SCHOOLS 3D VFX (v0.16.1 OVERHAUL!)
    // - 3D Рунические Цепи Оцепенения, Багровая Руна Смерти + 3D-Гильотина,
    //   Руническое Копьё, Зеркальный Щит за взглядом, Безумие, Клятва Крови!
    // - Големы теперь НАСТОЯЩИЕ 3D-мобы ArcaneGolemEntity (здесь только их спецэффекты и Экзо-Броня!).
    // =========================================================================

    private static void updateOrSpawnGolemConstruct(int id, int packedFlags, Vec3 pos, float yaw, int remTicks) {
        // Legacy no-op: golems are now real 3D ArcaneGolemEntity mobs!
    }

    private static void renderRuneAndGolemStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        List<Vec3> petrifiedCenters = new ArrayList<>();

        // 1. Статусы Тайной Школы Рун (Оцепенение в 3D-цепях, Багровая Руна Смерти, Руна Раздора, Клеймо)
        for (ClientRuneStatusManager.RuneClientEntry re : ClientRuneStatusManager.getAll()) {
            Entity ent = mc.level.getEntity(re.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            // A. РУНА ОЦЕПЕНЕНИЯ: 4 перекрёстных 3D-рунических цепи от земли к телу врага + светящийся ошейник!
            if (re.petrifyTicks > 0) {
                float fade = Math.min(1f, re.petrifyTicks / 8f);
                Vec3 mid = new Vec3(x, y + h * 0.52, z);
                petrifiedCenters.add(mid);

                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                for (int k = 0; k < 4; k++) {
                    double ang = k * (Math.PI * 0.5) + 0.4 + re.entityId;
                    Vec3 anchor = new Vec3(x + Math.cos(ang) * (w + 0.95), y + 0.08, z + Math.sin(ang) * (w + 0.95));
                    Vec3 bindPt = new Vec3(x + Math.cos(ang + 0.6) * (w * 0.55), y + h * (0.35 + (k % 2) * 0.35), z + Math.sin(ang + 0.6) * (w * 0.55));
                    VfxMeshBuilder.drawConstellationLine(poseStack, anchor, bindPt, camPos, 0.14f * fade,
                            0.20f, 0.98f, 0.68f, 0.96f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.08, z), new Vec3(0, 1, 0),
                        w * 1.45f * fade, timeSec * 1.2f, 0.20f, 0.98f, 0.68f, 0.92f * fade);
                VfxMeshBuilder.drawMagicRing(poseStack, mid, new Vec3(0, 1, 0),
                        w * 0.92f * fade, -timeSec * 2.2f, 1.00f, 0.88f, 0.38f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // B. БАГРОВАЯ РУНА СМЕРТИ: сжимающееся роковое кольцо и багровая 3D-скрижаль над головой цели!
            if (re.deathTicks > 0) {
                float frac = Math.min(1f, re.deathTicks / 56.0f);
                Vec3 crown = new Vec3(x, y + h + 0.95, z);

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                // Сжимающееся роковое кольцо отсчёта
                VfxMeshBuilder.drawMagicRing(poseStack, crown, new Vec3(0, 1, 0),
                        0.45f + 1.45f * frac, timeSec * 4.5f, 1.00f, 0.12f, 0.24f, 0.98f);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.10, z), new Vec3(0, 1, 0),
                        w * (0.85f + 0.9f * frac), -timeSec * 3.5f, 1.00f, 0.14f, 0.28f, 0.90f);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
                VfxMeshBuilder.drawRuneTablet(poseStack, crown.add(0, 0.25, 0),
                        new Vec3(Math.cos(timeSec * 3.2), 0, Math.sin(timeSec * 3.2)),
                        0.48f, 0.68f, 0.06f, 1.00f, 0.14f, 0.26f, 0.96f);
                VfxMeshBuilder.endAdditive();
            }

            // C. РУНА ВЕЛИКАНА: исполинские рунические кольца у ног + парящие скрижали вокруг гигантского мага!
            if (re.giantTicks > 0) {
                float fade = Math.min(1f, re.giantTicks / 14f);
                float rBase = Math.max(1.85f, w * 1.45f);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.12, z), new Vec3(0, 1, 0),
                        rBase * fade, timeSec * 1.2f, 0.22f, 0.98f, 0.68f, 0.85f * fade);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.20, z), new Vec3(0, 1, 0),
                        rBase * 0.68f * fade, -timeSec * 1.8f, 1.00f, 0.88f, 0.36f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();

                if (!(living == mc.player && mc.options.getCameraType().isFirstPerson())) {
                    VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
                    for (int k = 0; k < 3; k++) {
                        double ang = timeSec * 1.4 + k * (Math.PI * 2.0 / 3.0);
                        Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                        Vec3 tabPos = new Vec3(x + out.x * (rBase * 0.95), y + h * 0.58 + Math.sin(timeSec * 2.4 + k * 2.0) * 0.35, z + out.z * (rBase * 0.95));
                        VfxMeshBuilder.drawRuneTablet(poseStack, tabPos, out, 0.42f * fade, 0.62f * fade, 0.06f,
                                k == 1 ? 1.00f : 0.22f, k == 1 ? 0.88f : 0.98f, k == 1 ? 0.38f : 0.68f, 0.88f * fade);
                    }
                    VfxMeshBuilder.endAdditive();
                }
            }

            // D. Обычное Руническое Клеймо
            if (re.brandTicks > 0 && re.deathTicks <= 0) {
                float fade = Math.min(1f, re.brandTicks / 10f);
                Vec3 top = new Vec3(x, y + h + 0.55 + Math.sin(timeSec * 3.0 + re.entityId) * 0.10, z);
                VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
                VfxMeshBuilder.drawRuneTablet(poseStack, top, new Vec3(Math.cos(timeSec * 1.8), 0, Math.sin(timeSec * 1.8)),
                        0.26f * fade, 0.34f * fade, 0.05f, 0.24f, 0.96f, 0.70f, 0.95f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }

        // Связываем всех скованных Руной Оцепенения между собой светящимися 3D-цепями!
        if (petrifiedCenters.size() >= 2) {
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            for (int i = 0; i < petrifiedCenters.size(); i++) {
                Vec3 a = petrifiedCenters.get(i);
                Vec3 b = petrifiedCenters.get((i + 1) % petrifiedCenters.size());
                if (a.distanceToSqr(b) <= 144.0) {
                    VfxMeshBuilder.drawConstellationLine(poseStack, a, b, camPos, 0.12f, 1.00f, 0.88f, 0.38f, 0.85f);
                }
            }
            VfxMeshBuilder.endAdditive();
        }

        // 2. Руническая Каменная Защита Голема (3 парящие резные мшистые каменные плиты-щиты вокруг мага!)
        for (ClientGolemStatusManager.GolemClientEntry ge : ClientGolemStatusManager.getAll()) {
            Entity ent = mc.level.getEntity(ge.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;
            if (living == mc.player && mc.options.getCameraType().isFirstPerson()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float fade = Math.min(1f, ge.exoTicks / 12f);

            VfxMeshBuilder.beginTranslucent(ModShaders.GOLEM_FORGE);
            for (int k = 0; k < 3; k++) {
                double ang = timeSec * 1.45 + k * (Math.PI * 2.0 / 3.0);
                Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                Vec3 slabPos = new Vec3(x + out.x * 1.05, y + 1.05 + Math.sin(timeSec * 2.6 + k * 2.1) * 0.14, z + out.z * 1.05);
                VfxMeshBuilder.drawStoneSlab(poseStack, slabPos, out, new Vec3(0, 1, 0),
                        0.38f * fade, 0.56f * fade, 0.14f * fade, 0.85f, 0.88f, 0.90f, 0.94f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.08, z), new Vec3(0, 1, 0),
                    1.35f * fade, timeSec * 1.1f, 1.00f, 0.78f, 0.28f, 0.72f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // --- NEW RUNE SCHOOL 3D VFX ---

    // RUNE VFX 1: Руна Копья (парящая 3D-Скрижаль старта + стремительное пронзающее Руническое Копьё!)
    private static class RuneSpearEffect implements VfxEffect {
        final Vec3 origin, vel, dir;
        Vec3 pos, prevPos;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        RuneSpearEffect(Vec3 origin, Vec3 vel) {
            this.origin = origin;
            this.pos = origin;
            this.prevPos = origin;
            this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 10) trail.remove(0);
            spawnEmber(pos, vel.scale(-0.08), 0.12f, 14, 0.22f, 0.98f, 0.68f);
            return age < 14;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 14f);

            // Стартовая 3D-скрижаль, из которой вылетает копьё
            if (age < 8) {
                float sf = 1f - (age + partialTick) / 8f;
                VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
                VfxMeshBuilder.drawRuneTablet(poseStack, origin, dir, 0.68f, 0.95f, 0.05f, 0.22f, 0.98f, 0.68f, sf * 0.92f);
                VfxMeshBuilder.endAdditive();
            }

            // Само 3D Руническое Копьё + золотой шлейф!
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawIceLance(poseStack, cur, dir, 2.6f, 0.24f, timeSec * 8f, 0.22f, 0.98f, 0.70f, fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.28f * fade, 1.00f, 0.88f, 0.38f, 0.82f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX 2: Руна Оцепенения — гигантская нефритовая печать на земле с вылетающими вверх цепями!
    private static class RuneChainsBurstEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;
        RuneChainsBurstEffect(Vec3 center, int duration, float radius) { this.center = center; this.maxAge = duration; this.radius = radius; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 6f), Math.min(1f, (maxAge - cur) / 10f)));
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 0.8f, 0.22f, 0.96f, 0.69f, 0.88f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0), radius * 0.58f * env,
                    -timeSec * 1.4f, 1.00f, 0.88f, 0.38f, 0.76f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX 3: РУНА СМЕРТИ — Падающая с небес гигантская багровая 3D Руническая Гильотина!
    private static class RuneDeathGuillotineEffect implements VfxEffect {
        final Vec3 base; final float scale; int age = 0;
        static final int MAX_AGE = 26;

        RuneDeathGuillotineEffect(Vec3 base, float scale) {
            this.base = base; this.scale = scale;
            for (int i = 0; i < 42; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.14 + RNG.nextDouble() * 0.30) * scale;
                boolean gold = (i % 4 == 0);
                spawnEmber(base.add(0, 0.6, 0), new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.32, Math.sin(a) * sp),
                        0.15f, 22, gold ? 1.00f : 1.00f, gold ? 0.86f : 0.12f, gold ? 0.36f : 0.26f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float drop = Math.min(1f, cur / 4.0f);
            float fade = Math.max(0f, 1f - (cur / MAX_AGE) * (cur / MAX_AGE));
            double bladeY = 10.0 * (1.0 - drop * drop) + 1.8 * (drop * drop);

            // Огромный вертикальный багровый 3D-клинок-скрижаль гильотины!
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawRuneTablet(poseStack, base.add(0, bladeY, 0), new Vec3(1, 0, 0),
                    1.65f * scale, 2.8f * scale, 0.12f, 1.00f, 0.12f, 0.24f, fade);
            VfxMeshBuilder.drawRuneTablet(poseStack, base.add(0, bladeY, 0), new Vec3(0, 0, 1),
                    1.65f * scale, 2.8f * scale, 0.12f, 1.00f, 0.16f, 0.28f, fade);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base, 14.0f, 0.95f * scale * fade, timeSec * 4f,
                    1.00f, 0.12f, 0.24f, fade * 0.88f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    (1.2f + 3.0f * (cur / MAX_AGE)) * scale, timeSec * 4.5f, 1.00f, 0.14f, 0.26f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX 4: Руна Зеркала — 3D-Скрижаль, плавно следующая ПЕРЕД взглядом игрока!
    private static class RuneMirrorFollowEffect implements VfxEffect {
        final int casterId, maxAge; int age = 0;
        RuneMirrorFollowEffect(int casterId, int duration) { this.casterId = casterId; this.maxAge = duration; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 6f), Math.min(1f, (maxAge - cur) / 10f)));

            Vec3 eye = ent.getEyePosition(partialTick);
            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 shieldPos = eye.add(look.scale(2.15)).add(0, -0.22, 0);
            boolean firstP = (ent == mc.player && mc.options.getCameraType().isFirstPerson());

            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawRuneTablet(poseStack, shieldPos, look, 1.35f * env, 1.05f * env, 0.05f,
                    0.24f, 0.96f, 0.72f, (firstP ? 0.34f : 0.78f) * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, shieldPos.add(look.scale(0.08)), look, 1.25f * env,
                    timeSec * 2.2f, 1.00f, 0.88f, 0.38f, (firstP ? 0.45f : 0.88f) * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class RuneBurstEffect implements VfxEffect {
        final Vec3 center; final boolean major; final float scale; int age = 0;
        RuneBurstEffect(Vec3 center, boolean major, float scale) {
            this.center = center; this.major = major; this.scale = scale;
            int cnt = Math.min(54, (int) (20 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.12 + RNG.nextDouble() * 0.26) * Math.min(2.2, scale);
                boolean gold = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, 0.14 + RNG.nextDouble() * 0.28, Math.sin(a) * sp),
                        0.14f, 20, gold ? 1.00f : 0.22f, gold ? 0.88f : 0.96f, gold ? 0.38f : 0.69f);
            }
        }
        @Override public boolean tick() { return ++age < 26; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f, expand = 1f - (1f - t) * (1f - t), fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, center.add(0, -0.3, 0), (3.5f + 4.5f * expand) * Math.min(2.2f, scale),
                    (0.55f + 0.55f * expand) * Math.min(2.2f, scale), timeSec * 2.5f, 0.22f, 0.96f, 0.69f, fade * 0.90f);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.8f + 2.6f * expand) * scale,
                    t * 3.5f, 0.22f, 0.96f, 0.69f, fade);
            if (major) {
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.2, 0), new Vec3(0, 1, 0), (0.6f + 3.2f * expand) * scale,
                        -t * 4.5f, 1.00f, 0.88f, 0.38f, fade * 0.88f);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class RuneMineEffect implements VfxEffect {
        final Vec3 pos; final int maxAge; final float radius; int age = 0;
        RuneMineEffect(Vec3 pos, int duration, float radius) { this.pos = pos; this.maxAge = Math.min(40, duration); this.radius = radius; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override public void render(PoseStack ps, Vec3 cam, float pt, float ts) {}
    }

    private static class RuneWardEffect implements VfxEffect {
        final Vec3 c, n; final int m; int a = 0;
        RuneWardEffect(Vec3 c, Vec3 n, int m) { this.c = c; this.n = n; this.m = Math.min(40, m); }
        @Override public boolean tick() { return ++a < m; }
        @Override public void render(PoseStack ps, Vec3 cam, float pt, float ts) {}
    }

    private static class RuneSilenceEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;
        RuneSilenceEffect(Vec3 center, int duration, float radius) { this.center = center; this.maxAge = duration; this.radius = radius; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 0.9f, 0.96f, 0.20f, 0.92f, 0.86f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 2.4, 0), new Vec3(0, 1, 0), radius * 0.58f * env,
                    -timeSec * 1.4f, 0.22f, 0.96f, 0.69f, 0.72f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class RuneWaypointEffect implements VfxEffect {
        final Vec3 pos; final int maxAge; final float radius; int age = 0;
        RuneWaypointEffect(Vec3 pos, int duration, float radius) { this.pos = pos; this.maxAge = duration; this.radius = radius; }
        @Override public boolean tick() {
            age++;
            if (age % 3 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(pos.add(Math.cos(a) * radius * 0.7, 0.2, Math.sin(a) * radius * 0.7), new Vec3(0, 0.08, 0),
                        0.11f, 20, 0.24f, 0.96f, 0.72f);
            }
            return age < maxAge;
        }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawRuneTablet(poseStack, pos.add(0, 1.35 + Math.sin(timeSec * 2.4) * 0.16, 0),
                    new Vec3(Math.cos(timeSec * 1.4), 0, Math.sin(timeSec * 1.4)), 0.45f * env, 0.78f * env, 0.07f,
                    0.24f, 0.96f, 0.72f, 0.92f * env);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, pos.add(0, 0.10, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 1.5f, 1.00f, 0.88f, 0.38f, 0.90f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class RuneOverchargeEffect implements VfxEffect {
        final Vec3 c; final int m; final float r; int a = 0;
        RuneOverchargeEffect(Vec3 c, int m, float r) { this.c = c; this.m = Math.min(40, m); this.r = r; }
        @Override public boolean tick() { return ++a < m; }
        @Override public void render(PoseStack ps, Vec3 cam, float pt, float ts) {}
    }

    private static class RuneBeamEffect implements VfxEffect {
        final Vec3 start, end; final float scale; int age = 0;
        RuneBeamEffect(Vec3 start, Vec3 end, float scale) { this.start = start; this.end = end; this.scale = scale; }
        @Override public boolean tick() { return ++age < 15; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 15f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.24f * scale * fade, 0.22f, 0.96f, 0.70f, fade);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            VfxMeshBuilder.drawConstellationLine(poseStack, start, end, camPos, 0.14f * scale * fade, 1.00f, 0.90f, 0.42f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX 5: Руна Клятвы Крови (парящий над магом Древний Глиф, к которому тянутся золотые 3D-цепи от врагов!)
    private static class RuneSanctumEffect implements VfxEffect {
        final int casterId; final int maxAge; final float radius; Vec3 lastPos; int age = 0;
        RuneSanctumEffect(Vec3 startPos, int duration, float radius) {
            this.lastPos = startPos; this.casterId = -1; this.maxAge = duration; this.radius = radius;
        }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 center = (mc.player != null) ? mc.player.getPosition(partialTick) : lastPos;
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 12f)));
            Vec3 top = center.add(0, 2.75, 0);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, top, new Vec3(0, 1, 0), 1.65f * env, timeSec * 1.8f, 0.22f, 0.96f, 0.69f, 0.90f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, top.add(0, 0.15, 0), new Vec3(0, 1, 0), 1.05f * env, -timeSec * 2.8f, 1.00f, 0.88f, 0.38f, 0.86f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX 6: Слово Сотворения — 3-тактная небесная симфония (Оковы -> Гром -> Обвал Небесной Скрижали!)
    private static class RuneWordOfPowerEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;
        static final int SLAM_TICK = 38;
        RuneWordOfPowerEffect(Vec3 center, int duration, float radius) { this.center = center; this.maxAge = duration; this.radius = radius; }
        @Override public boolean tick() { return ++age < maxAge; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            if (cur < SLAM_TICK) {
                float p = cur / SLAM_TICK;
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 11.5 - p * 4.5, 0), new Vec3(0, 1, 0),
                        radius * (0.4f + 0.6f * p), timeSec * 2.0f, 0.22f, 0.96f, 0.69f, 0.95f);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 9.5 - p * 3.5, 0), new Vec3(0, 1, 0),
                        radius * 0.72f * (0.4f + 0.6f * p), -timeSec * 2.8f, 1.00f, 0.88f, 0.38f, 0.92f);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                        radius * p, timeSec * 1.4f, 0.22f, 0.96f, 0.69f, 0.88f);
                VfxMeshBuilder.endAdditive();
            } else {
                float pt = Math.min(1f, (cur - SLAM_TICK) / (maxAge - SLAM_TICK));
                float fade = Math.max(0f, 1f - pt * pt);
                VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, center, 16.0f, radius * 0.58f * (1f - pt * 0.3f),
                        timeSec * 3.2f, 0.24f, 0.96f, 0.72f, fade * 0.94f);
                VfxMeshBuilder.endAdditive();
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                        radius * (0.8f + 0.6f * pt), timeSec * 3.0f, 1.00f, 0.88f, 0.38f, fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // --- GOLEMANCY SCHOOL 3D VFX (supporting the REAL 3D ArcaneGolemEntity mobs!) ---
    private static class GolemBurstEffect implements VfxEffect {
        final Vec3 center; final boolean major; final float scale; final float seed; int age = 0;
        GolemBurstEffect(Vec3 center, boolean major, float scale) {
            this.center = center; this.major = major; this.scale = scale; this.seed = RNG.nextFloat() * 10.0f;
            int cnt = Math.min(54, (int) (22 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.14 + RNG.nextDouble() * 0.28) * Math.min(2.2, scale);
                boolean moss = (i % 4 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.30, Math.sin(a) * sp),
                        0.14f, 20, moss ? 0.36f : 1.00f, moss ? 0.78f : 0.76f, moss ? 0.34f : 0.24f);
            }
        }
        @Override public boolean tick() { return ++age < 26; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 26f, expand = 1f - (1f - t) * (1f - t), fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.GOLEM_FORGE);
            int rocks = major ? 8 : 5;
            for (int i = 0; i < rocks; i++) {
                double a = seed + i * (Math.PI * 2.0 / rocks);
                double rad = (0.35 + 1.95 * expand) * scale;
                double arcY = Math.sin(t * Math.PI) * (1.25 + (i % 2) * 0.55) * Math.min(2.0, scale);
                Vec3 rp = center.add(Math.cos(a) * rad, 0.15 + arcY, Math.sin(a) * rad);
                VfxMeshBuilder.drawRockBoulder(poseStack, rp, (0.30f + (i % 3) * 0.08f) * Math.min(1.8f, scale) * fade,
                        timeSec * 4.2f + i, timeSec * 3.0f + i, seed + i * 1.7f, 0.84f, 0.86f, 0.88f, 0.96f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, -0.5, 0), (1.0f + 2.4f * expand) * scale,
                    seed, 1.00f, 0.78f, 0.26f, fade * 0.88f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.7f + 2.7f * expand) * scale,
                    -timeSec * 3.0f, 1.00f, 0.78f, 0.28f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // Снаряд Голема-Чародея: летящий заряженный рунный осколок камня с золотым шлейфом!
    private static class GolemBoltEffect implements VfxEffect {
        final Vec3 start, end; final float scale; int age = 0;
        GolemBoltEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end; this.scale = scale;
            for (int i = 0; i < 8; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p, new Vec3(0, 0.04, 0), 0.11f, 12, 1.00f, 0.80f, 0.30f);
            }
        }
        @Override public boolean tick() { return ++age < 10; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 10f, fade = Math.max(0f, 1f - t * t);
            Vec3 cur = start.lerp(end, Math.min(1f, t * 1.65f));
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            VfxMeshBuilder.drawConstellationLine(poseStack, start, cur, camPos, 0.18f * scale * fade, 1.00f, 0.78f, 0.26f, fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.GOLEM_FORGE);
            VfxMeshBuilder.drawRockBoulder(poseStack, cur, 0.34f * scale * fade, timeSec * 9.0f, timeSec * 6.5f,
                    scale * 3.0f, 0.96f, 0.82f, 0.45f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // Кулак Титана: массивный рунический каменный кулак с костяшками и ударным кольцом!
    private static class GolemTitanPunchEffect implements VfxEffect {
        final Vec3 start, end, dir, right; final float scale; int age = 0;
        GolemTitanPunchEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end;
            Vec3 d = end.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
            Vec3 r = this.dir.cross(new Vec3(0, 1, 0));
            this.right = r.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : r.normalize();
            this.scale = scale;
        }
        @Override public boolean tick() { return ++age < 15; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 15f, fade = Math.max(0f, 1f - t * t);
            Vec3 fist = start.lerp(end, Math.min(1f, t * 2.1f));

            VfxMeshBuilder.beginTranslucent(ModShaders.GOLEM_FORGE);
            // Основная каменная глыба-кулак + 3 вытесанные костяшки спереди
            VfxMeshBuilder.drawStoneSlab(poseStack, fist, dir, new Vec3(0, 1, 0), 0.92f * scale, 0.88f * scale, 1.05f * scale,
                    0.86f, 0.88f, 0.90f, 0.96f * fade);
            for (int k = -1; k <= 1; k++) {
                Vec3 knuckle = fist.add(dir.scale(0.95 * scale)).add(right.scale(k * 0.54 * scale));
                VfxMeshBuilder.drawRockBoulder(poseStack, knuckle, 0.36f * scale, timeSec * 1.5f, k, k * 2.1f,
                        0.96f, 0.82f, 0.42f, 0.96f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, fist.subtract(dir.scale(0.65)), dir, (1.15f + 1.5f * t) * scale,
                    timeSec * 5.0f, 1.00f, 0.78f, 0.28f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // Алтарь Ваяния (вместо механической Фабрики с шестернями!): 3 древних резных каменных монолита + парящий рунный кристалл!
    private static class GolemFactoryEffect implements VfxEffect {
        final Vec3 center; final int maxAge; int age = 0;
        GolemFactoryEffect(Vec3 center, int duration) { this.center = center; this.maxAge = duration; }
        @Override public boolean tick() {
            age++;
            if (age % 3 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                boolean moss = (age % 9 == 0);
                spawnEmber(center.add(Math.cos(a) * 2.0, 0.35, Math.sin(a) * 2.0), new Vec3(0, 0.09, 0),
                        0.12f, 20, moss ? 0.40f : 1.00f, moss ? 0.84f : 0.80f, moss ? 0.38f : 0.28f);
            }
            return age < maxAge;
        }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick, env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 12f)));

            // 1. Три древних стоящих рунических монолита вокруг круга ваяния + центральный парящий рунный камень!
            VfxMeshBuilder.beginTranslucent(ModShaders.GOLEM_FORGE);
            for (int i = 0; i < 3; i++) {
                double ang = i * (Math.PI * 2.0 / 3.0) + 0.35;
                Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                Vec3 pillarPos = center.add(out.scale(2.35)).add(0, 1.55 * env, 0);
                VfxMeshBuilder.drawStoneSlab(poseStack, pillarPos, out, new Vec3(0, 1, 0),
                        0.48f * env, 1.65f * env, 0.38f * env, 0.84f, 0.86f, 0.88f, 0.96f * env);
            }
            // Парящее сердце-монолит в центре алтаря
            Vec3 heartPos = center.add(0, 2.35 + Math.sin(timeSec * 2.6) * 0.22, 0);
            VfxMeshBuilder.drawRockBoulder(poseStack, heartPos, 0.62f * env, timeSec * 1.4f, timeSec * 0.9f, 4.2f,
                    1.00f, 0.80f, 0.32f, 0.96f * env);
            VfxMeshBuilder.endAdditive();

            // 2. Рунный круг пробуждения и сияющие лучи от монолитов к центру
            VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
            for (int i = 0; i < 3; i++) {
                double ang = i * (Math.PI * 2.0 / 3.0) + 0.35;
                Vec3 top = center.add(Math.cos(ang) * 2.35, 3.05 * env, Math.sin(ang) * 2.35);
                VfxMeshBuilder.drawConstellationLine(poseStack, top, heartPos, camPos, 0.11f * env, 1.00f, 0.80f, 0.30f, 0.88f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0), 2.95f * env,
                    timeSec * 0.85f, 1.00f, 0.78f, 0.28f, 0.88f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0), 1.85f * env,
                    -timeSec * 1.4f, 0.44f, 0.88f, 0.42f, 0.70f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static class GolemStompEffect implements VfxEffect {
        final Vec3 center; final float radius; int age = 0;
        GolemStompEffect(Vec3 center, float radius) { this.center = center; this.radius = radius; }
        @Override public boolean tick() { return ++age < 22; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 22f, fade = Math.max(0f, 1f - t * t), expand = 1f - (1f - t) * (1f - t);
            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center, radius * expand, 0.5f, 1.00f, 0.76f, 0.26f, fade * 0.94f);
            VfxMeshBuilder.endAdditive();
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.06, 0), new Vec3(0, 1, 0), radius * expand,
                    timeSec * 2.4f, 1.00f, 0.82f, 0.34f, fade * 0.90f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // RARE LIGHTNING SCHOOL 3D VFX (v0.19.0):
    // СТАТИЧЕСКИЙ ЗАРЯД, ГРОМОВОЕ КОПЬЁ, ШАГ МОЛНИИ, КАТУШКА ТЕСЛЫ, РЕЛЬСОТРОН,
    // МАГНИТНЫЙ ПОЛЮС, ШАРОВАЯ МОЛНИЯ, СУД ГРОМОВЕРЖЦА И 3D-ГРОЗОВОЙ ДРАКОН!
    // =========================================================================

    private static void renderLightningStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientLightningStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientLightningStatusManager.LightningClientEntry le : list) {
            Entity ent = mc.level.getEntity(le.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            // 1..2 стака Статического Заряда: живые потрескивающие дуги тока вокруг тела цели!
            if (le.chargeTicks > 0 && le.chargeStacks > 0) {
                float fade = Math.min(1f, le.chargeTicks / 8f);
                int bolts = Math.min(3, le.chargeStacks + 1);
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                for (int k = 0; k < bolts; k++) {
                    double a0 = timeSec * 4.2 + k * (Math.PI * 2.0 / bolts) + le.entityId;
                    double a1 = a0 + 1.85;
                    Vec3 p0 = new Vec3(x + Math.cos(a0) * (w * 0.85), y + h * 0.22, z + Math.sin(a0) * (w * 0.85));
                    Vec3 p1 = new Vec3(x + Math.cos(a1) * (w * 0.85), y + h * 0.88, z + Math.sin(a1) * (w * 0.85));
                    VfxMeshBuilder.drawLightningBolt(poseStack, p0, p1, camPos, 0.08f * fade, 5,
                            (long) (timeSec * 22) + k * 31L + le.entityId,
                            0.24f, 0.88f, 1.00f, 0.90f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.09, z), new Vec3(0, 1, 0),
                        w * (0.95f + le.chargeStacks * 0.18f), timeSec * 3.5f, 0.24f, 0.88f, 1.00f, 0.65f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // Электрическое Оглушение: белое коротящее кольцо-корона над головой!
            if (le.stunTicks > 0) {
                float fade = Math.min(1f, le.stunTicks / 6f);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + h + 0.35, z), new Vec3(0, 1, 0),
                        w * 0.92f, -timeSec * 6.5f, 0.84f, 0.72f, 1.00f, 0.95f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // LIGHTNING VFX 1: Электрический взрыв / Перегрузка (радиальные ветвящиеся молнии + электро-купол!)
    private static class LightningBurstEffect implements VfxEffect {
        final Vec3 center; final boolean overload; final float scale; final long seed; int age = 0;

        LightningBurstEffect(Vec3 center, boolean overload, float scale) {
            this.center = center; this.overload = overload; this.scale = scale; this.seed = RNG.nextLong();
            int cnt = Math.min(64, (int) (24 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.16 + RNG.nextDouble() * 0.34) * Math.min(2.2, scale);
                boolean violet = (i % 3 == 0);
                spawnEmber(center, new Vec3(Math.cos(a) * sp, (RNG.nextDouble() - 0.25) * 0.36, Math.sin(a) * sp),
                        0.14f, 16 + RNG.nextInt(12), violet ? 0.78f : 0.24f, violet ? 0.56f : 0.92f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 22; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 22f, expand = 1f - (1f - t) * (1f - t), fade = Math.max(0f, 1f - t * t);
            long jitter = seed + (age / 2) * 37L;

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            if (overload) {
                VfxMeshBuilder.drawShockwaveDome(poseStack, center.add(0, -0.4, 0), (0.6f + 2.2f * expand) * scale, 0.65f,
                        timeSec * 4.5f, 0.30f, 0.86f, 1.00f, fade * 0.72f);
            }
            int arcs = overload ? 8 : 5;
            for (int i = 0; i < arcs; i++) {
                double a = i * (Math.PI * 2.0 / arcs) + 0.3;
                Vec3 end = center.add(Math.cos(a) * (1.2 + 2.4 * expand) * scale,
                        Math.sin(i * 1.7) * 0.9 * scale,
                        Math.sin(a) * (1.2 + 2.4 * expand) * scale);
                VfxMeshBuilder.drawLightningBolt(poseStack, center, end, camPos, 0.16f * Math.min(1.8f, scale) * fade,
                        6, jitter + i * 19L, i % 2 == 0 ? 0.24f : 0.78f, i % 2 == 0 ? 0.90f : 0.62f, 1.00f, fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.7f + 2.9f * expand) * scale,
                    t * 4.5f, 0.24f, 0.90f, 1.00f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.3, 0.9, -0.25), (0.5f + 2.2f * expand) * scale,
                    -t * 5.5f, 0.80f, 0.68f, 1.00f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 2: Живая ветвящаяся дуга высокого напряжения между A и B!
    private static class LightningArcBeamEffect implements VfxEffect {
        final Vec3 start, end; final float scale; final long seed; int age = 0;
        LightningArcBeamEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end; this.scale = scale; this.seed = RNG.nextLong();
        }
        @Override public boolean tick() { return ++age < 11; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 11f, fade = Math.max(0f, 1f - t * t);
            long jitter = seed + (age / 2) * 29L;
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.24f * scale * fade, 9, jitter,
                    0.22f, 0.86f, 1.00f, fade * 0.95f);
            VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.10f * scale * fade, 9, jitter,
                    0.96f, 0.98f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 3: ГРОМОВОЕ КОПЬЁ (полёт 3D-копья молнии -> вонзённый в землю Громоотвод на 4с!)
    private static class ThunderJavelinEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        boolean planted = false;
        Vec3 rodBase;
        int age = 0, plantedAge = 0;
        final List<Vec3> trail = new ArrayList<>();

        ThunderJavelinEffect(Vec3 origin, Vec3 vel) {
            this.pos = origin; this.prevPos = origin; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            if (!planted) {
                prevPos = pos;
                Vec3 next = pos.add(vel);
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(next)).isAir()) {
                    planted = true;
                    rodBase = pos;
                } else {
                    pos = next;
                    trail.add(pos);
                    if (trail.size() > 12) trail.remove(0);
                    spawnEmber(pos, vel.scale(-0.1), 0.12f, 10, 0.30f, 0.92f, 1.00f);
                    if (age >= 12) { planted = true; rodBase = pos; }
                }
                return true;
            }
            plantedAge++;
            if (plantedAge % 3 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(rodBase.add(Math.cos(a) * 0.5, 1.5 + RNG.nextDouble(), Math.sin(a) * 0.5),
                        new Vec3(0, 0.06, 0), 0.11f, 14, 0.36f, 0.94f, 1.00f);
            }
            return plantedAge < 80;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            if (!planted) {
                Vec3 cur = prevPos.lerp(pos, partialTick);
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                if (trail.size() >= 2) {
                    VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.24f, 0.24f, 0.88f, 1.00f, 0.92f);
                }
                VfxMeshBuilder.drawThunderJavelin(poseStack, cur, dir, 2.4f, 0.18f, timeSec * 14f, 0.42f, 0.94f, 1.00f, 0.98f);
                VfxMeshBuilder.endAdditive();
            } else {
                float fade = plantedAge > 70 ? Math.max(0f, 1f - (plantedAge - 70 + partialTick) / 10f) : 1f;
                Vec3 rodCenter = rodBase.add(0, 1.25, 0);
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                VfxMeshBuilder.drawThunderJavelin(poseStack, rodCenter, new Vec3(0, -1, 0), 2.5f, 0.18f, timeSec * 4.5f,
                        0.32f, 0.92f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.drawLightningBolt(poseStack, rodBase.add(0, 2.3, 0),
                        rodBase.add(Math.cos(timeSec * 7.0) * 0.7, 0.1, Math.sin(timeSec * 7.0) * 0.7),
                        camPos, 0.09f * fade, 5, (long) (timeSec * 20), 0.78f, 0.68f, 1.00f, 0.85f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, rodBase.add(0, 0.10, 0), new Vec3(0, 1, 0),
                        1.45f * fade, timeSec * 3.8f, 0.24f, 0.88f, 1.00f, 0.85f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // LIGHTNING VFX 4: ШАГ МОЛНИИ (2.5с живая стена из переплетающихся высоковольтных молний на пути рывка!)
    private static class VoltStepTrailEffect implements VfxEffect {
        final Vec3 start, end; final int maxAge; final long seed; int age = 0;

        VoltStepTrailEffect(Vec3 start, Vec3 end, int duration) {
            this.start = start; this.end = end; this.maxAge = Math.max(20, duration); this.seed = RNG.nextLong();
            for (int i = 0; i < 24; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.16, 0.08 + RNG.nextDouble() * 0.12, (RNG.nextDouble() - 0.5) * 0.16),
                        0.13f, 18, i % 2 == 0 ? 0.24f : 0.80f, i % 2 == 0 ? 0.90f : 0.64f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur < maxAge - 12f ? 1.0f : Math.max(0f, 1f - (cur - (maxAge - 12f)) / 12f);
            long jitter = seed + (age / 2) * 31L;

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            // 3 параллельных этажа стены молний (нижний, средний и верхний разряд!)
            for (int row = 0; row < 3; row++) {
                double yOff = (row - 1) * 0.68;
                VfxMeshBuilder.drawLightningBolt(poseStack, start.add(0, yOff, 0), end.add(0, yOff, 0), camPos,
                        (row == 1 ? 0.24f : 0.14f) * fade, 11, jitter + row * 41L,
                        row == 1 ? 0.30f : 0.78f, row == 1 ? 0.92f : 0.62f, 1.00f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            Vec3 dir = end.subtract(start);
            VfxMeshBuilder.drawMagicRing(poseStack, start, dir, 1.15f * fade, timeSec * 5.0f, 0.26f, 0.88f, 1.00f, 0.85f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, end, dir, 1.35f * fade, -timeSec * 5.0f, 0.82f, 0.68f, 1.00f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 5: КАТУШКА ТЕСЛЫ (парящий 3D-пилон-резонатор с плазменной сферой и 3 кольцами намотки!)
    private static class TeslaPylonEffect implements VfxEffect {
        final Vec3 base; final int maxAge; int age = 0;

        TeslaPylonEffect(Vec3 base, int duration) {
            this.base = base; this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0 && age < maxAge - 6) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(base.add(Math.cos(a) * 0.9, 2.6 + (RNG.nextDouble() - 0.5) * 0.6, Math.sin(a) * 0.9),
                        new Vec3(0, 0.05, 0), 0.11f, 14, age % 4 == 0 ? 0.80f : 0.24f, age % 4 == 0 ? 0.64f : 0.90f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 10f)));
            Vec3 orb = base.add(0, 2.75 + Math.sin(timeSec * 4.0) * 0.14, 0);

            // 1. Хрустально-рунический шпиль основания + плазменная сфера Теслы наверху!
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            VfxMeshBuilder.drawCrystalPrism(poseStack, base, 0.42f * env, 0.24f * env, 2.35f * env,
                    6, timeSec * 1.4f, 0, 0, 0.22f, 0.84f, 1.00f, 0.86f * env);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, orb, 0.42f * env, 10, 14, timeSec * 4.5f,
                    0.50f, 0.94f, 1.00f, 0.98f * env);
            // 3 дуги коронного разряда от сферы к земле вокруг пилона!
            for (int k = 0; k < 3; k++) {
                double a = timeSec * 3.0 + k * (Math.PI * 2.0 / 3.0);
                Vec3 groundPt = base.add(Math.cos(a) * 1.45, 0.12, Math.sin(a) * 1.45);
                VfxMeshBuilder.drawLightningBolt(poseStack, orb, groundPt, camPos, 0.08f * env, 6,
                        (long) (timeSec * 22) + k * 23L, 0.78f, 0.66f, 1.00f, 0.82f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 2. 3 вращающихся кольца катушки по высоте + широкий радиус захвата на земле
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int r = 0; r < 3; r++) {
                VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.85 + r * 0.62, 0), new Vec3(0, 1, 0),
                        (1.15f - r * 0.16f) * env, timeSec * (r % 2 == 0 ? 3.5f : -4.2f),
                        r == 1 ? 0.80f : 0.24f, r == 1 ? 0.66f : 0.90f, 1.00f, 0.88f * env);
            }
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    2.05f * env, -timeSec * 1.5f, 0.24f, 0.88f, 1.00f, 0.76f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 6: ЭЛЕКТРОМАГНИТНЫЙ РЕЛЬСОТРОН (5 магнитных колец ускорения -> гиперзвуковой луч!)
    private static class RailgunSurgeEffect implements VfxEffect {
        final Vec3 start, end, dir, right, up;
        int age = 0;
        static final int FIRE_TICK = 8;
        static final int MAX_AGE = 26;

        RailgunSurgeEffect(Vec3 start, Vec3 end) {
            this.start = start; this.end = end;
            Vec3 d = end.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
            Vec3 ref = Math.abs(dir.y) > 0.94 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            this.right = dir.cross(ref).normalize();
            this.up = right.cross(dir).normalize();
        }

        @Override
        public boolean tick() {
            age++;
            if (age == FIRE_TICK) {
                for (int i = 0; i < 36; i++) {
                    Vec3 p = start.lerp(end, RNG.nextDouble());
                    spawnEmber(p, new Vec3((RNG.nextDouble() - 0.5) * 0.24, (RNG.nextDouble() - 0.5) * 0.24, (RNG.nextDouble() - 0.5) * 0.24),
                            0.14f, 16, i % 3 == 0 ? 0.82f : 0.28f, i % 3 == 0 ? 0.66f : 0.94f, 1.00f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur < FIRE_TICK ? 1.0f : Math.max(0f, 1f - (cur - FIRE_TICK) / (MAX_AGE - FIRE_TICK));

            // 1. 5 выстроенных в линию электромагнитных колец-ускорителей перед магом!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int i = 0; i < 5; i++) {
                float appear = i * 1.1f;
                if (cur < appear) continue;
                float pop = Math.min(1f, (cur - appear) / 2.2f);
                Vec3 rPos = start.add(dir.scale(0.8 + i * 1.15));
                float rSize = (1.35f - i * 0.14f) * pop * (cur >= FIRE_TICK ? (1.0f + (1f - fade) * 0.45f) : 1.0f);
                VfxMeshBuilder.drawMagicRing(poseStack, rPos, dir, rSize,
                        timeSec * (i % 2 == 0 ? 6.5f : -6.5f),
                        i % 2 == 0 ? 0.24f : 0.82f, i % 2 == 0 ? 0.90f : 0.68f, 1.00f, 0.94f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Тонкий луч прицеливания до выстрела -> КОЛОССАЛЬНЫЙ ГИПЕРЗВУКОВОЙ ЗАЛП РЕЛЬСОТРОНА!
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            if (cur < FIRE_TICK) {
                float ch = cur / FIRE_TICK;
                VfxMeshBuilder.drawBeam(poseStack, start, end, 0.04f + 0.08f * ch, 0.36f, 0.92f, 1.00f, 0.65f);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, start.add(dir.scale(0.6)), 0.22f + 0.48f * ch, 8, 12,
                        timeSec * 6f, 0.72f, 0.96f, 1.00f, 0.95f);
            } else {
                VfxMeshBuilder.drawBeam(poseStack, start, end, 0.78f * fade, 0.22f, 0.86f, 1.00f, 0.92f * fade);
                VfxMeshBuilder.drawBeam(poseStack, start, end, 0.30f * fade, 0.96f, 0.99f, 1.00f, fade);
                VfxMeshBuilder.drawLightningBolt(poseStack, start, end, camPos, 0.32f * fade, 14,
                        (long) (timeSec * 28), 0.82f, 0.66f, 1.00f, 0.95f * fade);

                // Спиральная волна Маха вокруг гиперзвукового луча!
                List<Vec3> helix = new ArrayList<>(26);
                for (int s = 0; s <= 24; s++) {
                    double f = s / 24.0;
                    double a = f * Math.PI * 10.0 - timeSec * 20.0;
                    double rad = 0.78 * fade;
                    helix.add(start.lerp(end, f).add(right.scale(Math.cos(a) * rad)).add(up.scale(Math.sin(a) * rad)));
                }
                VfxMeshBuilder.drawRibbon(poseStack, helix, camPos, 0.22f * fade, 0.42f, 0.94f, 1.00f, 0.86f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 7: МАГНИТНЫЙ ПОЛЮС (схлопывающееся биполярное магнитное поле голубого и сиреневого тока!)
    private static class MagneticPolarityEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        MagneticPolarityEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float pull = Math.min(1f, cur / 12.0f);
            float fade = cur < 13f ? 1.0f : Math.max(0f, 1f - (cur - 13f) / (maxAge - 13f));
            float rNow = radius * (1.0f - pull * 0.82f);

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0), rNow,
                    timeSec * 4.5f, 0.22f, 0.88f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.35, 0), new Vec3(0, 1, 0), rNow * 0.76f,
                    -timeSec * 6.0f, 0.84f, 0.52f, 1.00f, 0.92f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            for (int k = 0; k < 6; k++) {
                double a = k * (Math.PI / 3.0) + timeSec * 1.8;
                Vec3 outer = center.add(Math.cos(a) * rNow, 0.8, Math.sin(a) * rNow);
                VfxMeshBuilder.drawLightningBolt(poseStack, outer, center.add(0, 1.0, 0), camPos,
                        0.12f * fade, 5, (long) (timeSec * 24) + k * 19L,
                        k % 2 == 0 ? 0.24f : 0.82f, k % 2 == 0 ? 0.90f : 0.54f, 1.00f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 8: ШАРОВАЯ МОЛНИЯ (пульсирующая плазменная сфера с 3 гиро-кольцами и дикими дугами!)
    private static class BallLightningEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel;
        final int maxAge;
        int age = 0;

        BallLightningEffect(Vec3 start, Vec3 vel, int duration) {
            this.pos = start; this.prevPos = start; this.vel = vel; this.maxAge = duration;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            Vec3 next = pos.add(vel);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.level.getBlockState(BlockPos.containing(next)).isAir()) {
                pos = next;
            }
            if (age % 2 == 0) {
                double th = RNG.nextDouble() * Math.PI * 2.0, ph = (RNG.nextDouble() - 0.5) * Math.PI;
                spawnEmber(pos.add(Math.cos(th) * Math.cos(ph) * 0.9, Math.sin(ph) * 0.9, Math.sin(th) * Math.cos(ph) * 0.9),
                        new Vec3(0, 0.04, 0), 0.12f, 12, age % 4 == 0 ? 0.80f : 0.24f, age % 4 == 0 ? 0.64f : 0.92f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, t / 6f), Math.min(1f, (maxAge - t) / 6f)));
            float charge = t / maxAge;
            float pulse = (0.82f + charge * 0.45f + 0.12f * (float) Math.sin(timeSec * 18.0)) * env;

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 0.72f * pulse, 12, 16, timeSec * 5.0f,
                    0.92f, 0.98f, 1.00f, 0.98f * env);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 1.15f * pulse, 10, 14, -timeSec * 3.5f,
                    0.24f, 0.86f, 1.00f, 0.62f * env);
            for (int k = 0; k < 5; k++) {
                double a = timeSec * 5.5 + k * (Math.PI * 2.0 / 5.0);
                double el = Math.sin(timeSec * 7.0 + k * 2.1);
                Vec3 tip = cur.add(Math.cos(a) * 2.2 * pulse, el * 1.4 * pulse, Math.sin(a) * 2.2 * pulse);
                VfxMeshBuilder.drawLightningBolt(poseStack, cur, tip, camPos, 0.11f * env, 5,
                        (long) (timeSec * 24) + k * 29L, k % 2 == 0 ? 0.30f : 0.80f, k % 2 == 0 ? 0.92f : 0.64f, 1.00f, 0.90f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawArmillarySphere(poseStack, cur, 1.38f * pulse, timeSec * 2.8f,
                    0.34f, 0.90f, 1.00f, 0.78f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 9: СУД ГРОМОВЕРЖЦА (7 небесных копий молнии парят в небе и по очереди падают в арену!)
    private static class JudgmentSpearsEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        JudgmentSpearsEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0 && age < maxAge - 6) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                spawnEmber(center.add(Math.cos(a) * r, 0.3, Math.sin(a) * r), new Vec3(0, 0.25, 0),
                        0.13f, 18, 0.32f, 0.92f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 10f)));

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0), radius * env,
                    timeSec * 0.9f, 0.24f, 0.88f, 1.00f, 0.90f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 12.0, 0), new Vec3(0, 1, 0), radius * 0.85f * env,
                    -timeSec * 1.4f, 0.80f, 0.66f, 1.00f, 0.86f * env);
            VfxMeshBuilder.endAdditive();

            // 7 гигантских 3D-Копий Молнии в небе, срывающихся вниз по очереди (на тиках 12, 18, 24, 30, 36, 42, 48)!
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            for (int i = 0; i < 7; i++) {
                float dropTick = 12f + i * 6f;
                double a = (i + 1) * (Math.PI * 2.0 / 7.0);
                double rad = (i == 6) ? 0.0 : (radius * 0.62);
                Vec3 land = center.add(Math.cos(a) * rad, 0, Math.sin(a) * rad);

                float yNow;
                if (cur < dropTick - 4f) {
                    yNow = 12.2f + (float) Math.sin(timeSec * 4.0 + i) * 0.35f;
                } else if (cur < dropTick) {
                    float f = (cur - (dropTick - 4f)) / 4.0f;
                    yNow = 12.2f * (1f - f * f) + 1.8f * (f * f);
                } else {
                    yNow = 1.8f;
                }
                VfxMeshBuilder.drawThunderJavelin(poseStack, land.add(0, yNow, 0), new Vec3(0, -1, 0),
                        4.2f * env, 0.30f * env, timeSec * 5.0f + i, 0.34f, 0.92f, 1.00f, 0.96f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // LIGHTNING VFX 10: УЛЬТА «ГНЕВ ГРОЗОВОГО ДРАКОНА» — КОЛОССАЛЬНЫЙ 3D-ДРАКОН ИЗ ЧИСТОЙ МОЛНИИ ПИКИРУЕТ С НЕБЕС!
    private static class ThunderDragonEffect implements VfxEffect {
        final Vec3 target, flatDir, right;
        final int maxAge;
        final float radius;
        static final int IMPACT_TICK = 34;
        int age = 0;

        ThunderDragonEffect(Vec3 target, Vec3 flatDir, int duration, float radius) {
            this.target = target;
            Vec3 f = new Vec3(flatDir.x, 0, flatDir.z);
            this.flatDir = f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
            this.right = this.flatDir.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = Math.max(46, duration);
            this.radius = radius;
        }

        private Vec3 dragonCurve(float u) {
            // u in [0..1]: от небесного разрыва позади-сверху (18м назад, 18м вверх) величественной S-дугой прямо в target!
            Vec3 skyStart = target.subtract(flatDir.scale(19.0)).add(0, 18.5, 0);
            double ease = u * u * 0.38 + u * 0.62;
            Vec3 base = skyStart.lerp(target, ease);
            double archY = Math.sin(u * Math.PI) * 4.2;
            double snakeX = Math.sin(u * Math.PI * 2.6) * 3.6 * Math.sin(u * Math.PI);
            return base.add(right.scale(snakeX)).add(0, archY, 0);
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= IMPACT_TICK) {
                float p = Math.min(1f, age / (float) IMPACT_TICK);
                Vec3 head = dragonCurve(p);
                for (int i = 0; i < 6; i++) {
                    boolean violet = (i % 3 == 0);
                    spawnEmber(head.add((RNG.nextDouble() - 0.5) * 2.5, (RNG.nextDouble() - 0.5) * 2.0, (RNG.nextDouble() - 0.5) * 2.5),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.18, 0.08, (RNG.nextDouble() - 0.5) * 0.18),
                            0.18f, 18, violet ? 0.80f : 0.24f, violet ? 0.64f : 0.92f, 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur < IMPACT_TICK ? 1.0f : Math.max(0f, 1f - (cur - IMPACT_TICK) / (maxAge - IMPACT_TICK));

            // 1. Небесные врата призыва Дракона + целевой грозовой круг на земле
            Vec3 skyGate = dragonCurve(0.0f);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, skyGate, flatDir.add(0, -0.7, 0).normalize(),
                    6.2f * fade, timeSec * 2.4f, 0.26f, 0.88f, 1.00f, 0.92f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * Math.min(1f, cur / 12f), -timeSec * 1.8f, 0.24f, 0.88f, 1.00f, 0.90f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, target.add(0, 0.24, 0), new Vec3(0, 1, 0),
                    radius * 0.62f * Math.min(1f, cur / 12f), timeSec * 3.0f, 0.82f, 0.68f, 1.00f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();

            // 2. САМ КОЛОССАЛЬНЫЙ 3D-ГРОЗОВОЙ ДРАКОН (пикирует с 0 по 34 тик, затем растворяется вспышкой!)
            if (cur <= IMPACT_TICK + 6f) {
                float headU = Math.min(1.0f, cur / (float) IMPACT_TICK);
                float tailU = Math.max(0.0f, headU - 0.56f);
                float dragonAlpha = cur <= IMPACT_TICK ? 1.0f : Math.max(0f, 1f - (cur - IMPACT_TICK) / 6.0f);

                if (headU - tailU > 0.04f) {
                    int segs = 20;
                    List<Vec3> spine = new ArrayList<>(segs + 1);
                    for (int i = 0; i <= segs; i++) {
                        float f = (float) i / segs;
                        float u = tailU + (headU - tailU) * f;
                        Vec3 pt = dragonCurve(u);
                        // Живое змеевидное извивание тела дракона в полёте!
                        double slither = Math.sin(f * Math.PI * 3.0 - timeSec * 14.0) * 0.55 * Math.sin(f * Math.PI);
                        spine.add(pt.add(right.scale(slither)));
                    }

                    VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                    VfxMeshBuilder.drawLightningDragon(poseStack, spine, camPos, 1.35f, timeSec,
                            0.26f, 0.90f, 1.00f, 0.98f * dragonAlpha);
                    // Вторая яркая белая спинная молния вдоль всего хребта дракона
                    VfxMeshBuilder.drawRibbon(poseStack, spine, camPos, 0.55f, 0.88f, 0.96f, 1.00f, 0.86f * dragonAlpha);
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3. Пост-ударный электромагнитный купол и столб небесного грома (тики 34..56)!
            if (cur >= IMPACT_TICK) {
                float pt = (cur - IMPACT_TICK) / (maxAge - IMPACT_TICK);
                float pFade = Math.max(0f, 1f - pt * pt);
                float expand = 1f - (1f - pt) * (1f - pt);

                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                VfxMeshBuilder.drawShockwaveDome(poseStack, target, 1.5f + radius * 1.15f * expand, 0.72f,
                        -timeSec * 4.0f, 0.26f, 0.88f, 1.00f, pFade * 0.88f);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, target, 16.0f, 2.2f * pFade, timeSec * 3.5f,
                        0.45f, 0.94f, 1.00f, pFade * 0.90f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // =========================================================================
    // RUNE SCHOOL v0.21.0 VFX: КРУТЯЩИЙСЯ 3D-РУННЫЙ ТОПОР, ШАГ ВЕЛИКАНА,
    // 60-СЕКУНДНЫЙ РИТУАЛ ЗАПЕЧАТЫВАНИЯ И 360° КРИСТАЛЬНАЯ КАМЕРА АЛМАЗА!
    // =========================================================================

    private static void updateOrSpawnSealRitual(int ritualId, int targetEntityId, int casterEntityId, Vec3 pos, float progress) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof RuneSealRitualEffect sre && sre.ritualId == ritualId) {
                if (progress < 0.0f) {
                    sre.forceEnd = true;
                } else {
                    sre.progress = progress;
                    sre.lastPos = pos;
                    sre.staleTicks = 0;
                }
                return;
            }
        }
        if (progress >= 0.0f) {
            EFFECTS.add(new RuneSealRitualEffect(ritualId, targetEntityId, casterEntityId, pos, progress));
        }
    }

    /**
     * 360° Кристальная Камера внутри «Алмаза Заточения» для запечатанного игрока!
     */
    private static void renderDiamondPrisonEnvironment(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!ClientRuneStatusManager.isLocalPlayerImprisoned()) return;

        double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partialTick;
        double py = mc.player.yo + (mc.player.getY() - mc.player.yo) * partialTick;
        double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partialTick;
        Vec3 center = new Vec3(px, py + 1.2, pz);

        // 1. Глубокий бирюзово-сапфировый кристальный фон-оболочка вокруг узника
        VfxMeshBuilder.beginOpaqueNoDepth(ModShaders.VOID_DIMENSION);
        VfxMeshBuilder.drawPlasmaSphere(poseStack, camPos, 32.0f, 16, 24, timeSec * 0.05f,
                0.28f, 0.92f, 1.00f, 1.00f);
        VfxMeshBuilder.endNoDepth();

        // 2. Гранёные полупрозрачные стенки огромного Алмаза, в котором заперт узник!
        VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
        VfxMeshBuilder.drawIceBoulderPrison(poseStack, center, 4.8f, timeSec * 0.14f, 0.0f,
                0.42f, 0.96f, 1.00f, 0.56f);
        VfxMeshBuilder.endAdditive();

        // 3. Рунические печати заточения под ногами и над головой внутри Алмаза
        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(px, 64.06, pz), new Vec3(0, 1, 0),
                4.2f, timeSec * 0.65f, 0.22f, 0.98f, 0.72f, 0.92f);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(px, 64.12, pz), new Vec3(0, 1, 0),
                2.6f, -timeSec * 1.15f, 0.44f, 0.94f, 1.00f, 0.85f);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(px, 68.2, pz), new Vec3(0, 1, 0),
                3.6f, -timeSec * 0.85f, 1.00f, 0.88f, 0.40f, 0.82f);
        VfxMeshBuilder.endAdditive();
    }

    // RUNE VFX A: Крутящийся 3D-Рунный Топор (variant: 0=Огненный, 1=Ледяной, 2=Бритвенный!)
    private static class RuneAxeEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final int variant;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        RuneAxeEffect(Vec3 origin, Vec3 vel, int variant) {
            this.pos = origin; this.prevPos = origin; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.variant = variant;
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 10) trail.remove(0);

            float er = variant == 0 ? 1.00f : (variant == 1 ? 0.45f : 0.28f);
            float eg = variant == 0 ? 0.56f : (variant == 1 ? 0.94f : 1.00f);
            float eb = variant == 0 ? 0.14f : (variant == 1 ? 1.00f : 0.74f);
            for (int i = 0; i < 2; i++) {
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.45, (RNG.nextDouble() - 0.5) * 0.45, (RNG.nextDouble() - 0.5) * 0.45),
                        vel.scale(-0.08), 0.13f, 14, er, eg, eb);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 15;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float curAge = age + partialTick;
            float fade = Math.max(0f, 1f - curAge / 15f);
            float spin = curAge * (variant == 2 ? 1.45f : 1.15f);

            var shader = variant == 0 ? ModShaders.FIRE_PLASMA
                    : (variant == 1 ? ModShaders.FROST_CRYSTAL : ModShaders.RUNE_GLYPH);
            float r = variant == 0 ? 1.00f : (variant == 1 ? 0.46f : 0.24f);
            float g = variant == 0 ? 0.54f : (variant == 1 ? 0.94f : 1.00f);
            float b = variant == 0 ? 0.12f : (variant == 1 ? 1.00f : 0.74f);

            VfxMeshBuilder.beginAdditive(shader);
            VfxMeshBuilder.drawSpinningRuneAxe(poseStack, cur, dir, spin, variant == 2 ? 1.38f : 1.24f, r, g, b, 0.98f * fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, variant == 2 ? 0.46f * fade : 0.36f * fade, r, g, b, 0.85f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // Сверкающий обод вращения топора
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur, dir.cross(new Vec3(0, 1, 0)).lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : dir.cross(new Vec3(0, 1, 0)),
                    1.05f * fade, spin, variant == 2 ? 1.00f : r, variant == 2 ? 0.90f : g, variant == 2 ? 0.42f : b, 0.72f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX B: Сейсмическая волна шага/прыжка Руны Великана!
    private static class RuneGiantStompEffect implements VfxEffect {
        final Vec3 center; final float radius; int age = 0;

        RuneGiantStompEffect(Vec3 center, float radius) {
            this.center = center; this.radius = radius;
            for (int i = 0; i < 28; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.14 + RNG.nextDouble() * 0.26);
                boolean gold = (i % 2 == 0);
                spawnEmber(center.add(0, 0.2, 0), new Vec3(Math.cos(a) * sp, 0.20 + RNG.nextDouble() * 0.24, Math.sin(a) * sp),
                        0.15f, 20, gold ? 1.00f : 0.22f, gold ? 0.88f : 0.98f, gold ? 0.36f : 0.68f);
            }
        }

        @Override public boolean tick() { return ++age < 22; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 22f, expand = 1f - (1f - t) * (1f - t), fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    radius * expand, timeSec * 2.4f, 0.22f, 0.98f, 0.68f, fade * 0.95f);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0),
                    radius * 0.68f * expand, -timeSec * 3.2f, 1.00f, 0.88f, 0.36f, fade * 0.86f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.05, 0), radius * expand, 0.7f,
                    0.26f, 0.98f, 0.70f, fade * 0.78f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // RUNE VFX C: 60-секундный Ритуал «Рунического Запечатывания» (растущий 3D-Алмаз + 4 скрижали + рунические цепи!)
    private static class RuneSealRitualEffect implements VfxEffect {
        final int ritualId, targetId, casterId;
        Vec3 lastPos;
        float progress;
        boolean forceEnd = false;
        int staleTicks = 0;

        RuneSealRitualEffect(int ritualId, int targetId, int casterId, Vec3 startPos, float progress) {
            this.ritualId = ritualId;
            this.targetId = targetId;
            this.casterId = casterId;
            this.lastPos = startPos;
            this.progress = progress;
        }

        @Override
        public boolean tick() {
            staleTicks++;
            if (forceEnd || staleTicks > 30) return false;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity tgt = mc.level.getEntity(targetId);
                if (tgt != null && tgt.isAlive()) {
                    lastPos = tgt.position();
                    if (staleTicks % 2 == 0) {
                        double a = RNG.nextDouble() * Math.PI * 2.0;
                        double r = 2.6 - progress * 1.4;
                        boolean cyan = RNG.nextBoolean();
                        spawnEmber(lastPos.add(Math.cos(a) * r, 0.2 + RNG.nextDouble() * 2.4, Math.sin(a) * r),
                                new Vec3(-Math.cos(a) * 0.05, 0.06, -Math.sin(a) * 0.05),
                                0.12f, 18, cyan ? 0.36f : 0.22f, cyan ? 0.94f : 0.98f, cyan ? 1.00f : 0.68f);
                    }
                }
            }
            return true;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            Vec3 tgtBase = lastPos;
            float tgtH = 1.9f;
            Vec3 casterPos = null;

            if (mc.level != null) {
                Entity tgt = mc.level.getEntity(targetId);
                if (tgt != null && tgt.isAlive()) {
                    tgtBase = new Vec3(
                            tgt.xo + (tgt.getX() - tgt.xo) * partialTick,
                            tgt.yo + (tgt.getY() - tgt.yo) * partialTick,
                            tgt.zo + (tgt.getZ() - tgt.zo) * partialTick
                    );
                    tgtH = Math.max(1.4f, tgt.getBbHeight());
                }
                Entity cast = mc.level.getEntity(casterId);
                if (cast != null && cast.isAlive()) {
                    casterPos = new Vec3(
                            cast.xo + (cast.getX() - cast.xo) * partialTick,
                            cast.yo + (cast.getY() - cast.yo) * partialTick + 1.2,
                            cast.zo + (cast.getZ() - cast.zo) * partialTick
                    );
                }
            }

            Vec3 tgtMid = tgtBase.add(0, tgtH * 0.55, 0);
            float p = Math.max(0.02f, Math.min(1.0f, progress));
            float ringRad = 3.2f - p * 1.35f; // Медленно сжимается за 60 секунд!

            // 1. Вращающиеся концентрические печати заточения снизу и сверху
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, tgtBase.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    ringRad, timeSec * (1.2f + p * 3.5f), 0.22f, 0.96f, 0.72f, 0.92f);
            VfxMeshBuilder.drawMagicRing(poseStack, tgtBase.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    ringRad * 0.65f, -timeSec * (1.8f + p * 4.5f), 0.36f, 0.92f, 1.00f, 0.88f);
            VfxMeshBuilder.drawMagicRing(poseStack, tgtBase.add(0, tgtH + 0.85, 0), new Vec3(0, 1, 0),
                    ringRad * 0.78f, timeSec * (2.2f + p * 4.0f), 1.00f, 0.88f, 0.38f, 0.82f);
            VfxMeshBuilder.endAdditive();

            // 2. Постепенно материализующийся и сжимающийся 3D-АЛМАЗ ЗАТОЧЕНИЯ вокруг жертвы!
            float prismRad = (1.65f - p * 0.42f) * Math.max(0.75f, tgtH * 0.55f);
            float prismAlpha = 0.20f + p * 0.55f;
            VfxMeshBuilder.beginTranslucent(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawIceBoulderPrison(poseStack, tgtMid, prismRad, timeSec * (0.65f + p * 2.2f), 0.0f,
                    0.34f, 0.94f, 1.00f, prismAlpha);
            VfxMeshBuilder.endAdditive();

            // 3. 4 парящие рунические скрижали вокруг жертвы + связующий луч от мага!
            VfxMeshBuilder.beginAdditive(ModShaders.RUNE_GLYPH);
            for (int k = 0; k < 4; k++) {
                double a = timeSec * (0.9 + p * 2.4) + k * (Math.PI * 0.5);
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 tab = tgtMid.add(out.scale(ringRad * 0.85)).add(0, Math.sin(timeSec * 3.0 + k * 1.5) * 0.22, 0);
                VfxMeshBuilder.drawRuneTablet(poseStack, tab, out, 0.36f, 0.54f, 0.05f,
                        0.22f, 0.98f, 0.72f, 0.70f + p * 0.28f);
            }
            VfxMeshBuilder.endAdditive();

            if (casterPos != null) {
                VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
                VfxMeshBuilder.drawConstellationLine(poseStack, casterPos, tgtMid, camPos,
                        0.12f + p * 0.10f, 0.30f, 0.96f, 0.82f, 0.85f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // =========================================================================
    // EPIC ILLUSION SCHOOL 3D VFX (v0.22.0):
    // ПРИЗМАТИЧЕСКИЕ ЗЕРКАЛА, 3D-КЛОНЫ, ПСИХИЧЕСКИЕ КЛЕТКИ, ОКО СНА, ЛАБИРИНТ!
    // =========================================================================

    private static void updatePhantomClone(int cloneId, Vec3 newPos, int remTicks, float yawRad) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof PhantomCloneEffect pce && pce.cloneId == cloneId) {
                pce.targetPos = newPos;
                pce.targetYaw = yawRad;
                if (remTicks <= 0) pce.forceEnd = true;
                return;
            }
        }
    }

    private static void renderIllusionStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientIllusionStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientIllusionStatusManager.IllusionClientEntry ie : list) {
            Entity ent = mc.level.getEntity(ie.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            double x = living.xo + (living.getX() - living.xo) * partialTick;
            double y = living.yo + (living.getY() - living.yo) * partialTick;
            double z = living.zo + (living.getZ() - living.zo) * partialTick;
            float h = living.getBbHeight();
            float w = Math.max(0.65f, living.getBbWidth());

            // 1. ЗАТУМАНИВАНИЕ РАЗУМА: парящие осколки зеркал и переливающееся кольцо тумана вокруг головы!
            if (ie.hazeTicks > 0) {
                float fade = Math.min(1f, ie.hazeTicks / 10f);
                VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
                for (int k = 0; k < 3; k++) {
                    double ang = timeSec * 2.4 + k * (Math.PI * 2.0 / 3.0) + ie.entityId;
                    double rad = w * 0.92;
                    Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                    Vec3 shardP = new Vec3(x + out.x * rad, y + h + 0.12 + Math.sin(timeSec * 3.5 + k * 2.0) * 0.12, z + out.z * rad);
                    VfxMeshBuilder.drawMirrorGlassPane(poseStack, shardP, out, 0.16f * fade, 0.24f * fade, 0.03f,
                            0.94f, 0.44f, 1.00f, 0.85f * fade);
                }
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + h + 0.18, z), new Vec3(0, 1, 0),
                        w * 0.98f * fade, -timeSec * 2.6f, 0.92f, 0.42f, 1.00f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. ПСИХИЧЕСКИЙ СОН: вращающееся Всевидящее Гипнотическое Око прямо над спящей целью!
            if (ie.dreamTicks > 0) {
                float fade = Math.min(1f, ie.dreamTicks / 10f);
                Vec3 eyePos = new Vec3(x, y + h + 0.78 + Math.sin(timeSec * 2.6 + ie.entityId) * 0.12, z);
                Vec3 toCam = camPos.subtract(eyePos);
                toCam = toCam.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toCam.normalize();

                VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
                VfxMeshBuilder.drawHypnoticEye3D(poseStack, eyePos, toCam, 0.78f * fade, 0.0f,
                        0.96f, 0.48f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.08, z), new Vec3(0, 1, 0),
                        w * 1.25f * fade, timeSec * 1.4f, 0.40f, 0.95f, 1.00f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 3. ПСИХИЧЕСКАЯ КЛЕТКА УЖАСА (подмена восприятия: жертва видит вокруг пылающую бездну и смертельные шипы!)
            if (ie.cageTicks > 0) {
                float fade = Math.min(1f, ie.cageTicks / 10f);
                Vec3 anchor = ie.cageAnchor != null ? ie.cageAnchor : new Vec3(x, y, z);
                boolean isLocalVictim = (living == mc.player);

                if (isLocalVictim) {
                    // ЭКСКЛЮЗИВНОЕ ВОСПРИЯТИЕ ЖЕРТВЫ: пылающая стена иллюзорного пламени, 12 смертельных шипов и бездна прямо вокруг ног!
                    float trapR = 2.05f;
                    VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
                    VfxMeshBuilder.drawPlasmaPillar(poseStack, anchor.add(0, -0.1, 0), 3.1f * fade, trapR,
                            timeSec * 1.6f, 0.96f, 0.14f, 0.38f, 0.82f * fade);
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
                    for (int k = 0; k < 12; k++) {
                        double a = k * (Math.PI / 6.0) + Math.sin(timeSec * 2.8 + k) * 0.06;
                        Vec3 basePt = anchor.add(Math.cos(a) * (trapR + 0.18), -0.05, Math.sin(a) * (trapR + 0.18));
                        float leanIn = -0.34f - 0.08f * (float) Math.sin(timeSec * 5.0 + k);
                        VfxMeshBuilder.drawCrystalPrism(poseStack, basePt, 0.32f * fade, 0.18f * fade,
                                (2.45f + (k % 2) * 0.55f) * fade, 5, (float) a,
                                (float) (Math.cos(a) * leanIn), (float) (Math.sin(a) * leanIn),
                                1.00f, 0.16f, 0.42f, 0.90f * fade);
                    }
                    VfxMeshBuilder.endAdditive();

                    // Иллюзия мрачной бездны под ногами и зловещие наблюдающие очи сверху
                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(poseStack, anchor.add(0, 0.06, 0), new Vec3(0, 1, 0),
                            trapR * 1.15f * fade, timeSec * 2.4f, 1.00f, 0.12f, 0.32f, 0.95f * fade);
                    VfxMeshBuilder.drawMagicRing(poseStack, anchor.add(0, 0.10, 0), new Vec3(0, 1, 0),
                            trapR * 1.85f * fade, -timeSec * 1.6f, 0.52f, 0.06f, 0.28f, 0.85f * fade);
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
                    VfxMeshBuilder.drawHypnoticEye3D(poseStack, anchor.add(0, 3.6, 0), new Vec3(0, -1, 0),
                            2.2f * fade, timeSec * 0.8f, 1.00f, 0.20f, 0.48f, 0.90f * fade);
                    VfxMeshBuilder.endAdditive();
                } else {
                    // Вид со стороны: зловещий круг иллюзорного огня и 8 сходящихся внутрь призрачных шипов-челюстей!
                    float trapR = Math.max(1.30f, w * 1.35f);
                    VfxMeshBuilder.beginAdditive(ModShaders.FIRE_PLASMA);
                    VfxMeshBuilder.drawPlasmaPillar(poseStack, anchor, (h * 0.85f + 0.5f) * fade, trapR,
                            timeSec * 1.8f, 0.96f, 0.18f, 0.46f, 0.56f * fade);
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
                    for (int k = 0; k < 8; k++) {
                        double a = k * (Math.PI * 0.25) + timeSec * 0.35;
                        Vec3 basePt = anchor.add(Math.cos(a) * trapR, -0.05, Math.sin(a) * trapR);
                        float leanIn = -0.30f;
                        VfxMeshBuilder.drawCrystalPrism(poseStack, basePt, 0.24f * fade, 0.14f * fade,
                                (h * 1.05f + 0.45f) * fade, 5, (float) a,
                                (float) (Math.cos(a) * leanIn), (float) (Math.sin(a) * leanIn),
                                0.98f, 0.22f, 0.52f, 0.82f * fade);
                    }
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                    VfxMeshBuilder.drawMagicRing(poseStack, anchor.add(0, 0.08, 0), new Vec3(0, 1, 0),
                            trapR * 1.15f * fade, timeSec * 2.6f, 1.00f, 0.18f, 0.46f, 0.92f * fade);
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3b. ПАРАДОКС ТЕССЕРАКТА на поражённом враге: миниатюрный 4D-куб без граней вращается вокруг его головы!
            if (ie.paradoxTicks > 0 && living != mc.player) {
                float fade = Math.min(1f, ie.paradoxTicks / 10f);
                Vec3 headP = new Vec3(x, y + h + 0.55, z);
                VfxMeshBuilder.beginAdditive(ModShaders.ILLUSION_PRISM);
                VfxMeshBuilder.drawImpossibleTesseract(poseStack, headP, 0.46f * fade,
                        timeSec * 1.6f + ie.entityId,
                        0.94f, 0.40f, 1.00f, 0.36f, 0.96f, 1.00f, 0.90f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 4. ПРИЗРАЧНАЯ НЕВИДИМОСТЬ: тонкое перламутровое кольцо и осколки под ногами мага (только для союзников/3-го лица)
            if (ie.stealthTicks > 0 && !(living == mc.player && mc.options.getCameraType().isFirstPerson())) {
                float fade = Math.min(1f, ie.stealthTicks / 10f);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(x, y + 0.07, z), new Vec3(0, 1, 0),
                        0.85f * fade, timeSec * 2.0f, 0.56f, 0.94f, 1.00f, 0.45f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // ILLUSION VFX 1: Калейдоскопный зеркальный взрыв / раскол призмы!
    private static class IllusionBurstEffect implements VfxEffect {
        final Vec3 center; final boolean major; final float scale; int age = 0;

        IllusionBurstEffect(Vec3 center, boolean major, float scale) {
            this.center = center; this.major = major; this.scale = scale;
            int cnt = Math.min(72, (int) (28 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, ph = (RNG.nextDouble() - 0.3) * Math.PI;
                double spd = (0.16 + RNG.nextDouble() * 0.36) * Math.min(2.0, scale);
                boolean aqua = (i % 3 == 0);
                boolean pearl = (i % 5 == 0);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(ph) * spd, Math.sin(ph) * spd + 0.10, Math.sin(th) * Math.cos(ph) * spd),
                        0.13f, 18 + RNG.nextInt(14),
                        pearl ? 1.00f : (aqua ? 0.34f : 0.94f),
                        pearl ? 0.96f : (aqua ? 0.96f : 0.36f),
                        1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 24; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 24f, expand = 1f - (float) Math.pow(1f - t, 3.0), fade = Math.max(0f, 1f - t * t);

            // Разлетающиеся во все стороны 3D-осколки зеркального стекла!
            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            int shards = major ? 10 : 6;
            for (int i = 0; i < shards; i++) {
                double a = i * (Math.PI * 2.0 / shards) + 0.25;
                Vec3 dir = new Vec3(Math.cos(a), (i % 2 == 0 ? 0.35 : -0.15), Math.sin(a)).normalize();
                Vec3 p = center.add(dir.scale((0.35f + 2.45f * expand) * scale));
                VfxMeshBuilder.drawMirrorGlassPane(poseStack, p, dir,
                        0.28f * scale * fade, 0.44f * scale * fade, 0.04f,
                        i % 2 == 0 ? 0.94f : 0.38f, i % 2 == 0 ? 0.40f : 0.96f, 1.00f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.65f + 2.8f * expand) * scale,
                    t * 3.5f, 0.94f, 0.40f, 1.00f, fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.35, 0.85, -0.35), (0.5f + 2.1f * expand) * scale,
                    -t * 5.0f, 0.36f, 0.96f, 1.00f, fade * 0.85f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 2: Психический Клинок (стремительное 3D-лезвие + двойной хроматический шлейф!)
    private static class PsychicLanceEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        PsychicLanceEffect(Vec3 origin, Vec3 vel) {
            this.pos = origin; this.prevPos = origin; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 10) trail.remove(0);
            spawnEmber(pos, vel.scale(-0.08), 0.12f, 12, age % 2 == 0 ? 0.94f : 0.36f, age % 2 == 0 ? 0.40f : 0.96f, 1.00f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 13;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 13f);
            VfxMeshBuilder.beginAdditive(ModShaders.ILLUSION_PRISM);
            VfxMeshBuilder.drawPsychicBlade(poseStack, cur, dir, 2.35f, 0.22f, timeSec * 12f, 0.94f, 0.44f, 1.00f, fade);
            // Призрачный двойник-отголосок клинка чуть позади (эффект хроматического смещения!)
            VfxMeshBuilder.drawPsychicBlade(poseStack, cur.subtract(dir.scale(0.55)), dir, 1.85f, 0.18f, -timeSec * 10f, 0.36f, 0.96f, 1.00f, fade * 0.65f);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.32f * fade, 0.92f, 0.44f, 1.00f, 0.82f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 3: Живой анимированный 3D-Призрачный Клон (бежит, размахивает руками и оставляет зеркальные отголоски!)
    private static class PhantomCloneEffect implements VfxEffect {
        final int cloneId, maxAge;
        final float scale;
        Vec3 pos, prevPos, targetPos;
        float yaw, targetYaw, walkCycle = 0f;
        boolean forceEnd = false;
        int age = 0;

        PhantomCloneEffect(int cloneId, Vec3 startPos, int duration, float startYaw, float scale) {
            this.cloneId = cloneId;
            this.pos = startPos; this.prevPos = startPos; this.targetPos = startPos;
            this.maxAge = duration;
            this.yaw = startYaw; this.targetYaw = startYaw;
            this.scale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            double moved = pos.distanceTo(targetPos);
            pos = pos.lerp(targetPos, 0.45);
            yaw = yaw + (float) Math.atan2(Math.sin(targetYaw - yaw), Math.cos(targetYaw - yaw)) * 0.35f;
            walkCycle += (float) Math.max(0.22, Math.min(0.85, moved * 1.4));
            if (age % 3 == 0) {
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.6, 0.4 + RNG.nextDouble() * 1.3, (RNG.nextDouble() - 0.5) * 0.6),
                        new Vec3(0, 0.04, 0), 0.10f, 14, age % 6 == 0 ? 0.36f : 0.94f, age % 6 == 0 ? 0.96f : 0.40f, 1.00f);
            }
            return !forceEnd && age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, t / 5f), Math.min(1f, (maxAge - t) / 6f)));

            // 1. Основной 3D-голографический Клон + смещённый циановый мираж-отголосок!
            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            VfxMeshBuilder.drawPhantomClone(poseStack, cur, yaw, walkCycle + partialTick * 0.35f,
                    scale, 0.92f, 0.44f, 1.00f, 0.88f * env);
            Vec3 ghostShift = new Vec3(Math.cos(timeSec * 6.0) * 0.14, 0.02, Math.sin(timeSec * 6.0) * 0.14);
            VfxMeshBuilder.drawPhantomClone(poseStack, cur.add(ghostShift), yaw, walkCycle + partialTick * 0.35f - 0.4f,
                    scale * 1.02f, 0.36f, 0.96f, 1.00f, 0.42f * env);

            // 2 парящих осколка зеркала вокруг клона
            for (int k = 0; k < 2; k++) {
                double a = timeSec * 3.0 + k * Math.PI + cloneId;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                VfxMeshBuilder.drawMirrorGlassPane(poseStack, cur.add(out.scale(0.85)).add(0, 1.15 + Math.sin(timeSec * 4.0 + k) * 0.2, 0),
                        out, 0.16f * env, 0.28f * env, 0.03f, 0.88f, 0.56f, 1.00f, 0.86f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cur.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    0.95f * env, timeSec * 2.5f, 0.92f, 0.42f, 1.00f, 0.82f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 4: Туман Разума (переливающийся купол-дымка + 6 парящих зеркал-миражей + гипнотические кольца!)
    private static class MindFogEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        MindFogEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 8) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean aqua = (i % 2 == 0);
                    spawnEmber(center.add(Math.cos(a) * r, 0.2 + RNG.nextDouble() * 2.6, Math.sin(a) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.06, 0.03, (RNG.nextDouble() - 0.5) * 0.06),
                            0.18f, 24, aqua ? 0.36f : 0.94f, aqua ? 0.96f : 0.38f, 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 14f)));

            // 1. Полупрозрачный радужно-дымчатый купол тумана разума + 6 парящих осколков зеркал по периметру
            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            VfxMeshBuilder.drawShockwaveDome(poseStack, center, radius * env, 0.48f, timeSec * 0.55f,
                    0.88f, 0.42f, 1.00f, 0.40f * env);
            for (int k = 0; k < 6; k++) {
                double a = timeSec * 0.55 + k * (Math.PI / 3.0);
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 p = center.add(out.scale(radius * 0.88 * env)).add(0, 1.55 + Math.sin(timeSec * 2.0 + k * 1.4) * 0.35, 0);
                VfxMeshBuilder.drawMirrorGlassPane(poseStack, p, out, 0.48f * env, 0.92f * env, 0.05f,
                        k % 2 == 0 ? 0.94f : 0.38f, k % 2 == 0 ? 0.40f : 0.96f, 1.00f, 0.78f * env);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Гипнотическая спираль на земле + ленты тумана
            VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * 0.82f * env, timeSec * 0.45f, 0.94f, 0.42f, 1.00f, 0.68f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    radius * env, -timeSec * 0.9f, 0.36f, 0.96f, 1.00f, 0.85f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 5: Гипнотический Сон (гигантское Всевидящее 3D-Око в небе + опускающиеся кольца гипноза!)
    private static class HypnoticEyeEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        HypnoticEyeEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 8f), Math.min(1f, (maxAge - cur) / 12f)));
            Vec3 eyeCenter = center.add(0, 3.85 + Math.sin(timeSec * 2.2) * 0.18, 0);
            Vec3 toCam = camPos.subtract(eyeCenter);
            toCam = toCam.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toCam.normalize();

            // 1. Гигантское Всевидящее Гипнотическое Око, смотрящее на мир и на землю!
            VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, eyeCenter, toCam, 2.35f * env, 0.0f,
                    0.96f, 0.44f, 1.00f, 0.98f * env);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, center.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    radius * 0.90f * env, timeSec * 0.6f, 0.42f, 0.94f, 1.00f, 0.78f * env);
            VfxMeshBuilder.endAdditive();

            // 2. 3 нисходящих гипнотических кольца-волны от Ока к земле!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            for (int i = 0; i < 3; i++) {
                float ph = (timeSec * 1.45f + i / 3.0f) % 1.0f;
                float yRing = 3.8f * (1f - ph) + 0.15f * ph;
                float rRing = (0.8f + radius * 0.95f * ph) * env;
                float aRing = (float) Math.sin(ph * Math.PI) * 0.88f * env;
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, yRing, 0), new Vec3(0, 1, 0),
                        rRing, timeSec * (i % 2 == 0 ? 2.4f : -2.4f),
                        i % 2 == 0 ? 0.94f : 0.36f, i % 2 == 0 ? 0.40f : 0.96f, 1.00f, aRing);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 6: Психический луч-рикошет между зеркалами / клонами
    private static class PsychicBeamEffect implements VfxEffect {
        final Vec3 start, end; final float scale; int age = 0;
        PsychicBeamEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end; this.scale = scale;
        }
        @Override public boolean tick() { return ++age < 12; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 12f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.ILLUSION_PRISM);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.24f * scale * fade, 0.94f, 0.40f, 1.00f, fade * 0.95f);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.10f * scale * fade, 0.56f, 0.98f, 1.00f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 7: Раскол Сознания — огромное зеркало открывается за врагом и разбивается осколками прямо сквозь него!
    private static class MindShatterMirrorEffect implements VfxEffect {
        final Vec3 center, dir; final float scale; int age = 0;
        static final int SHATTER_TICK = 7;
        static final int MAX_AGE = 24;

        MindShatterMirrorEffect(Vec3 center, Vec3 dir, float scale) {
            this.center = center;
            this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
            this.scale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            if (age == SHATTER_TICK) {
                for (int i = 0; i < 24; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.15 + RNG.nextDouble() * 0.28) * scale;
                    spawnEmber(center, new Vec3(Math.cos(a) * sp, (RNG.nextDouble() - 0.3) * 0.28, Math.sin(a) * sp),
                            0.14f, 16, i % 2 == 0 ? 0.94f : 0.36f, i % 2 == 0 ? 0.40f : 0.96f, 1.00f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            if (cur < SHATTER_TICK) {
                float p = cur / SHATTER_TICK;
                VfxMeshBuilder.drawMirrorGlassPane(poseStack, center, dir, 1.05f * scale * p, 1.65f * scale * p, 0.08f,
                        0.96f, 0.44f, 1.00f, 0.95f);
            } else {
                float st = (cur - SHATTER_TICK) / (MAX_AGE - SHATTER_TICK);
                float fade = Math.max(0f, 1f - st * st);
                for (int k = 0; k < 8; k++) {
                    double a = k * (Math.PI * 0.25) + 0.3;
                    Vec3 out = new Vec3(Math.cos(a), Math.sin(k * 1.4) * 0.45, Math.sin(a)).normalize();
                    Vec3 sp = center.add(out.scale(2.8f * scale * st));
                    VfxMeshBuilder.drawMirrorGlassPane(poseStack, sp, out,
                            0.32f * scale * fade, 0.48f * scale * fade, 0.04f,
                            k % 2 == 0 ? 0.96f : 0.38f, k % 2 == 0 ? 0.42f : 0.96f, 1.00f, 0.92f * fade);
                }
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
            float eyeFade = Math.max(0f, 1f - cur / MAX_AGE);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, center.add(0, 1.1 * scale, 0), camPos.subtract(center),
                    (0.7f + 0.8f * (cur / MAX_AGE)) * scale, 0f, 0.96f, 0.42f, 1.00f, eyeFade * 0.90f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 8: Вспышка ухода в Невидимость (рассыпающийся мираж-дымка)
    private static class IllusionStealthPuffEffect implements VfxEffect {
        final Vec3 center; final float scale; int age = 0;
        IllusionStealthPuffEffect(Vec3 center, float scale) {
            this.center = center; this.scale = scale;
            for (int i = 0; i < 24; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.08 + RNG.nextDouble() * 0.16;
                spawnEmber(center.add(0, (RNG.nextDouble() - 0.5) * 1.2, 0),
                        new Vec3(Math.cos(a) * sp, 0.06 + RNG.nextDouble() * 0.10, Math.sin(a) * sp),
                        0.15f, 18, i % 2 == 0 ? 0.94f : 0.36f, i % 2 == 0 ? 0.44f : 0.96f, 1.00f);
            }
        }
        @Override public boolean tick() { return ++age < 16; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 16f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0, 1, 0), (0.6f + 1.8f * t) * scale,
                    timeSec * 4.5f, 0.40f, 0.96f, 1.00f, fade * 0.90f);
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 9: УЛЬТА «ЗЕРКАЛЬНЫЙ ЛАБИРИНТ» — ЗАЛ ИЗ 8 ГИГАНТСКИХ ЗЕРКАЛ, ВСЕВИДЯЩЕЕ ОКО И 5 ТАНЦУЮЩИХ КЛОНОВ!
    private static class MirrorLabyrinthEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius;
        static final int SHATTER_TICK = 116;
        int age = 0;

        MirrorLabyrinthEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 6) {
                for (int i = 0; i < 7; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * radius;
                    boolean aqua = (i % 2 == 0);
                    spawnEmber(center.add(Math.cos(a) * r, 0.4 + RNG.nextDouble() * 5.2, Math.sin(a) * r),
                            new Vec3((RNG.nextDouble() - 0.5) * 0.05, 0.04, (RNG.nextDouble() - 0.5) * 0.05),
                            0.14f, 24, aqua ? 0.36f : 0.94f, aqua ? 0.96f : 0.38f, 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 12.0f);
            float postFade = cur < SHATTER_TICK ? 1.0f : Math.max(0f, 1f - (cur - SHATTER_TICK) / (maxAge - SHATTER_TICK));
            float env = Math.max(0f, Math.min(rise, postFade));
            float rNow = radius * (0.35f + 0.65f * rise);

            // 1. Калейдоскопный гипнотический пол + гигантское Всевидящее Око над всем Залом Зеркал!
            VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, center.add(0, 0.09, 0), new Vec3(0, 1, 0),
                    rNow * 0.92f, timeSec * 0.35f, 0.92f, 0.40f, 1.00f, 0.78f * env);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, center.add(0, 8.6f, 0), new Vec3(0, -1, 0),
                    rNow * 0.58f, -timeSec * 0.55f, 0.42f, 0.96f, 1.00f, 0.90f * env);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    rNow, timeSec * 0.7f, 0.94f, 0.40f, 1.00f, 0.90f * env);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.20, 0), new Vec3(0, 1, 0),
                    rNow * 0.60f, -timeSec * 1.25f, 0.36f, 0.96f, 1.00f, 0.85f * env);
            VfxMeshBuilder.endAdditive();

            // 2. 8 ГИГАНТСКИХ ЗЕРКАЛЬНЫХ МОНОЛИТОВ ПО КРУГУ (вырастают спиралью, а в финале летят и схлопываются внутрь!)
            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            float implodeT = cur < (SHATTER_TICK - 8f) ? 0f
                    : (cur < SHATTER_TICK ? (cur - (SHATTER_TICK - 8f)) / 8.0f : 1.0f);
            float implodeEase = implodeT * implodeT;

            for (int k = 0; k < 8; k++) {
                float appearAt = k * 1.1f;
                if (cur < appearAt) continue;
                float mRise = Math.min(1f, (cur - appearAt) / 6.0f);
                double ang = k * (Math.PI / 4.0) + timeSec * 0.12;
                Vec3 out = new Vec3(Math.cos(ang), 0, Math.sin(ang));
                double dist = rNow * (1.0 - implodeEase * 0.86);
                double hoverY = 2.85 * mRise + Math.sin(timeSec * 2.0 + k * 0.9) * 0.25;

                VfxMeshBuilder.drawMirrorGlassPane(poseStack,
                        center.add(out.scale(dist)).add(0, hoverY, 0),
                        out, 1.55f * mRise, 3.05f * mRise, 0.12f,
                        k % 2 == 0 ? 0.94f : 0.40f, k % 2 == 0 ? 0.42f : 0.96f, 1.00f, 0.90f * postFade);
            }

            // 3. 5 танцующих между зеркалами призрачных 3D-клонов!
            if (cur < SHATTER_TICK) {
                for (int c = 0; c < 5; c++) {
                    double a = timeSec * 1.15 + c * (Math.PI * 2.0 / 5.0);
                    double rad = rNow * (0.48 + 0.18 * Math.sin(timeSec * 2.1 + c * 1.7));
                    Vec3 cPos = center.add(Math.cos(a) * rad, 0.05, Math.sin(a) * rad);
                    float cYaw = (float) (a + Math.PI * 0.5);
                    VfxMeshBuilder.drawPhantomClone(poseStack, cPos, cYaw, timeSec * 7.5f + c * 1.3f,
                            1.02f, c % 2 == 0 ? 0.94f : 0.40f, c % 2 == 0 ? 0.44f : 0.96f, 1.00f, 0.72f * rise);
                }
            }
            VfxMeshBuilder.endAdditive();

            // 4. Финальный калейдоскопный импульс схлопывания всех 8 зеркал!
            if (cur >= SHATTER_TICK) {
                float wt = (cur - SHATTER_TICK) / (maxAge - SHATTER_TICK);
                float wFade = Math.max(0f, 1f - wt * wt);
                VfxMeshBuilder.beginAdditive(ModShaders.ILLUSION_PRISM);
                VfxMeshBuilder.drawShockwaveDome(poseStack, center, 1.5f + radius * 1.25f * wt, 0.65f,
                        timeSec * 4.0f, 0.94f, 0.44f, 1.00f, wFade * 0.90f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // ILLUSION VFX 10: «ЗЕРКАЛЬНЫЙ БЛИЦ» — 5 изящных фантомов в мантии 3 раза перекрёстно прорезают арену!
    private static class PhantomBlitzEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius;
        int age = 0;

        PhantomBlitzEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = duration; this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age % 2 == 0 && age < maxAge - 4) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * radius;
                spawnEmber(center.add(Math.cos(a) * r, 0.8 + RNG.nextDouble() * 1.4, Math.sin(a) * r),
                        new Vec3(0, 0.05, 0), 0.12f, 14, age % 4 == 0 ? 0.36f : 0.94f, age % 4 == 0 ? 0.96f : 0.40f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 5f), Math.min(1f, (maxAge - cur) / 8f)));

            // Опорное руническо-зеркальное кольцо арены блица
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 1.6f, 0.94f, 0.40f, 1.00f, 0.82f * env);
            VfxMeshBuilder.endAdditive();

            // 3 фазы перекрёстных рывков (тики 0..16, 16..32, 32..48) — каждый из 5 фантомов проносится сквозь звезду!
            int phase = Math.min(2, (int) (cur / 14.0f));
            float phaseLocal = Math.min(1.0f, (cur - phase * 14.0f) / 14.0f);
            // Стремительный рывок в середине каждой фазы (ease in-out)
            float dash = phaseLocal < 0.25f ? 0f
                    : (phaseLocal > 0.85f ? 1f : (phaseLocal - 0.25f) / 0.60f);
            float dashEase = dash * dash * (3f - 2f * dash);

            VfxMeshBuilder.beginTranslucent(ModShaders.ILLUSION_PRISM);
            for (int i = 0; i < 5; i++) {
                double aStart = ((i + phase * 2) % 5) * (Math.PI * 2.0 / 5.0) + phase * 0.42;
                double aEnd   = ((i + 2 + phase * 2) % 5) * (Math.PI * 2.0 / 5.0) + phase * 0.42;

                Vec3 pStart = center.add(Math.cos(aStart) * radius, 0.0, Math.sin(aStart) * radius);
                Vec3 pEnd   = center.add(Math.cos(aEnd) * radius, 0.0, Math.sin(aEnd) * radius);
                Vec3 curPos = pStart.lerp(pEnd, dashEase);
                Vec3 moveDir = pEnd.subtract(pStart);
                float yaw = (float) Math.atan2(-moveDir.x, moveDir.z);

                // Сам изящный 3D-фантом в мантии!
                VfxMeshBuilder.drawPhantomClone(poseStack, curPos, yaw, timeSec * 8.0f + i,
                        1.02f * env, i % 2 == 0 ? 0.94f : 0.40f, i % 2 == 0 ? 0.44f : 0.96f, 1.00f, 0.90f * env);

                // Яркий перекрёстный росчерк-лента во время стремительного рывка сквозь центр!
                if (dash > 0.02f && dash < 0.98f) {
                    Vec3 tail = pStart.lerp(pEnd, Math.max(0f, dashEase - 0.55f));
                    VfxMeshBuilder.drawBeam(poseStack, tail.add(0, 1.15, 0), curPos.add(0, 1.15, 0),
                            0.24f * env, i % 2 == 0 ? 0.94f : 0.36f, i % 2 == 0 ? 0.42f : 0.96f, 1.00f, 0.88f * env);
                }
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // ILLUSION VFX 11: УЛЬТА «ПАРАДОКС ТЕССЕРАКТА» — ЗАМЫСЛОВАТАЯ 4D-ИЛЛЮЗИЯ КУБА БЕЗ ГРАНЕЙ НАД ГОЛОВОЙ МАГА!
    private static class TesseractParadoxEffect implements VfxEffect {
        final int casterId, maxAge;
        final float radius;
        int age = 0;

        TesseractParadoxEffect(int casterId, int duration, float radius) {
            this.casterId = casterId;
            this.maxAge = Math.max(40, duration);
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && age < maxAge - 6) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive()) {
                    Vec3 cubePos = ent.position().add(0, ent.getBbHeight() + 1.85, 0);
                    for (int i = 0; i < 3; i++) {
                        double a = RNG.nextDouble() * Math.PI * 2.0, el = (RNG.nextDouble() - 0.5) * Math.PI;
                        double r = 1.4 + RNG.nextDouble() * 1.0;
                        boolean aqua = (i % 2 == 0);
                        spawnEmber(cubePos.add(Math.cos(a) * Math.cos(el) * r, Math.sin(el) * r, Math.sin(a) * Math.cos(el) * r),
                                new Vec3(0, 0.03, 0), 0.11f, 18, aqua ? 0.36f : 0.94f, aqua ? 0.96f : 0.40f, 1.00f);
                    }
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float open = Math.min(1f, cur / 12.0f);
            float openEase = 1f - (1f - open) * (1f - open);
            float close = cur > (maxAge - 10f) ? Math.max(0f, 1f - (cur - (maxAge - 10f)) / 10.0f) : 1.0f;
            float env = openEase * close;

            double px = ent.xo + (ent.getX() - ent.xo) * partialTick;
            double py = ent.yo + (ent.getY() - ent.yo) * partialTick;
            double pz = ent.zo + (ent.getZ() - ent.zo) * partialTick;

            Vec3 ground = new Vec3(px, py + 0.10, pz);
            // Парит высоко прямо над головой игрока (выше камеры 1-го лица, отлично виден в 3-м лице и всем врагам вокруг!)
            Vec3 cubeCenter = new Vec3(px, py + ent.getBbHeight() + 2.05 + Math.sin(timeSec * 2.2) * 0.18, pz);

            // 1. САМ ЗАМЫСЛОВАТЫЙ 4D-ТЕССЕРАКТ БЕЗ ГРАНЕЙ (32 выворачивающихся ребра гиперкуба + внутренний октаэдр!)
            VfxMeshBuilder.beginAdditive(ModShaders.ILLUSION_PRISM);
            VfxMeshBuilder.drawImpossibleTesseract(poseStack, cubeCenter, 1.55f * env, timeSec,
                    0.94f, 0.38f, 1.00f,
                    0.34f, 0.96f, 1.00f,
                    0.96f * close);
            VfxMeshBuilder.endAdditive();

            // 2. Тонкие гипнотические оптические кольца вокруг Тессеракта + широкое поле искажения восприятия (11 бл.) на земле!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawArmillarySphere(poseStack, cubeCenter, 2.25f * env, timeSec * 1.1f,
                    0.82f, 0.56f, 1.00f, 0.55f * close);
            VfxMeshBuilder.drawMagicRing(poseStack, ground, new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.45f, 0.92f, 0.40f, 1.00f, 0.78f * close);
            VfxMeshBuilder.drawMagicRing(poseStack, ground.add(0, 0.06, 0), new Vec3(0, 1, 0),
                    radius * 0.62f * env, -timeSec * 0.85f, 0.36f, 0.96f, 1.00f, 0.68f * close);
            VfxMeshBuilder.endAdditive();

            // 3. Деликатное Всевидящее Око прямо внутри ядра Тессеракта (смотрит в камеру!)
            Vec3 toCam = camPos.subtract(cubeCenter);
            toCam = toCam.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toCam.normalize();
            VfxMeshBuilder.beginAdditive(ModShaders.MIND_EYE);
            VfxMeshBuilder.drawHypnoticEye3D(poseStack, cubeCenter, toCam, 0.62f * env, 0.0f,
                    0.96f, 0.52f, 1.00f, 0.92f * close);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // MYTHIC DEATH SCHOOL v0.27.0 VFX — ZERO VORTEXES, ZERO RINGS, SHARP BONE & ASH!
    // =========================================================================

    private static void renderDeathStatuses(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var list = ClientDeathStatusManager.getAll();
        if (list.isEmpty()) return;

        for (ClientDeathStatusManager.DeathClientEntry de : list) {
            Entity ent = mc.level.getEntity(de.entityId);
            if (!(ent instanceof LivingEntity living) || !living.isAlive()) continue;

            // ПЕЧАТЬ СМЕРТИ: чёткий парящий Х-образный знак казни из двух острых скрещённых клинков над головой врага!
            if (de.chainTicks > 0) {
                double x = living.xo + (living.getX() - living.xo) * partialTick;
                double y = living.yo + (living.getY() - living.yo) * partialTick;
                double z = living.zo + (living.getZ() - living.zo) * partialTick;
                float h = living.getBbHeight();
                float fade = Math.min(1f, de.chainTicks / 10f);

                Vec3 markPos = new Vec3(x, y + h + 0.65 + Math.sin(timeSec * 3.0 + de.entityId) * 0.08, z);
                Vec3 toCam = camPos.subtract(markPos);
                Vec3 fwd = toCam.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : toCam.normalize();
                Vec3 right = fwd.cross(new Vec3(0, 1, 0));
                right = right.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : right.normalize();
                Vec3 up = right.cross(fwd).normalize();

                float sz = 0.36f * fade;
                Vec3 top = markPos.add(up.scale(sz * 1.35f));
                Vec3 bot = markPos.subtract(up.scale(sz * 1.35f));
                Vec3 lft = markPos.subtract(right.scale(sz * 0.85f));
                Vec3 rgt = markPos.add(right.scale(sz * 0.85f));

                VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
                VfxMeshBuilder.drawBeam(poseStack, top, rgt, 0.036f * fade, 0.90f, 0.95f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.drawBeam(poseStack, rgt, bot, 0.036f * fade, 0.90f, 0.95f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.drawBeam(poseStack, bot, lft, 0.036f * fade, 0.90f, 0.95f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.drawBeam(poseStack, lft, top, 0.036f * fade, 0.90f, 0.95f, 1.00f, 0.96f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 1. «КОСТЯНОЕ КОПЬЁ» — стремительное гранёное 3D-копьё из выбеленной кости + тонкий чёрный росчерк!
    private static class BoneSpearProjEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        BoneSpearProjEffect(Vec3 origin, Vec3 vel, float scale) {
            this.pos = origin; this.prevPos = origin; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
            trail.add(origin);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 7) trail.remove(0);
            spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.18, (RNG.nextDouble() - 0.5) * 0.18, (RNG.nextDouble() - 0.5) * 0.18),
                    vel.scale(-0.06), 0.09f, 10, 0.82f, 0.88f, 0.96f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 12;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 12f);

            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            VfxMeshBuilder.drawIceLance(poseStack, cur, dir, 2.75f * scale, 0.17f * scale,
                    timeSec * 12f, 0.92f, 0.95f, 1.00f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();

            if (trail.size() >= 2) {
                VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.16f * scale * fade, 0.80f, 0.86f, 0.94f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 2. Стрела Пепельного Стрелка (быстрый острый костяной дротик от точки А к точке Б)
    private static class BoneDartShotEffect implements VfxEffect {
        final Vec3 start, end, dir;
        final float scale;
        int age = 0;
        static final int MAX_AGE = 6;

        BoneDartShotEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end; this.scale = scale;
            Vec3 d = end.subtract(start);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : d.normalize();
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = Math.min(1f, (age + partialTick) / MAX_AGE);
            Vec3 cur = start.lerp(end, t);
            float fade = 1f - t * 0.35f;

            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            VfxMeshBuilder.drawIceLance(poseStack, cur, dir, 1.45f * scale, 0.10f * scale,
                    timeSec * 14f, 0.92f, 0.96f, 1.00f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
            VfxMeshBuilder.drawBeam(poseStack, start.lerp(end, Math.max(0f, t - 0.38f)), cur,
                    0.045f * scale * fade, 0.82f, 0.88f, 0.96f, 0.75f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 3. «КОСТЯНОЙ ШИП» — наклонный острый костяной шип + 2 боковых осколка, вырывающиеся из трещины (НОЛЬ вихрей!)
    private static class BoneSpikeEruptEffect implements VfxEffect {
        final Vec3 base, axis;
        final float scale, seed;
        int age = 0;

        BoneSpikeEruptEffect(Vec3 base, Vec3 dir, float scale) {
            this.base = base;
            this.axis = new Vec3(dir.x * 0.30, 1.0, dir.z * 0.30).normalize();
            this.scale = scale;
            this.seed = RNG.nextFloat() * 6.28f;
            for (int i = 0; i < 8; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.06 + RNG.nextDouble() * 0.14;
                spawnEmber(base.add(0, 0.15, 0), new Vec3(Math.cos(a) * sp, 0.16 + RNG.nextDouble() * 0.18, Math.sin(a) * sp),
                        0.10f, 15, i % 2 == 0 ? 0.86f : 0.24f, i % 2 == 0 ? 0.90f : 0.28f, i % 2 == 0 ? 0.96f : 0.36f);
            }
        }

        @Override public boolean tick() { return ++age < 30; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 3.5f);
            float ease = 1f - (1f - rise) * (1f - rise);
            float sink = cur > 20f ? Math.max(0f, 1f - (cur - 20f) / 10f) : 1f;
            float env = ease * sink;

            // Плоская тёмная трещина в земле под шипом
            VfxMeshBuilder.beginTranslucent(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, base.add(0, 0.05, 0), 1.45f * scale * ease, seed,
                    0.42f, 0.48f, 0.56f, 0.72f * sink);
            VfxMeshBuilder.endAdditive();

            // Главный острый костяной клык + 2 коротких боковых костяных осколка!
            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.22, 0), axis,
                    3.35f * scale * env, 0.42f * scale, seed, 0.92f, 0.95f, 1.00f, 0.98f * sink);
            Vec3 s1 = axis.add(Math.cos(seed) * 0.52, -0.15, Math.sin(seed) * 0.52).normalize();
            Vec3 s2 = axis.add(-Math.cos(seed) * 0.48, -0.18, -Math.sin(seed) * 0.48).normalize();
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.18, 0), s1,
                    1.75f * scale * env, 0.24f * scale, seed + 1.4f, 0.84f, 0.88f, 0.94f, 0.94f * sink);
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0, -0.18, 0), s2,
                    1.55f * scale * env, 0.22f * scale, seed + 2.9f, 0.84f, 0.88f, 0.94f, 0.94f * sink);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 4. «ПЕЧАТЬ СМЕРТИ» — мгновенный Х-образный чёрно-серебряный росчерк-печать по земле (НОЛЬ вихрей и кругов!)
    private static class CurseCrossMarkEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        CurseCrossMarkEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = Math.max(14, duration); this.radius = radius;
            for (int i = 0; i < 20; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = RNG.nextDouble() * radius * 0.85;
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(0, 0.08 + RNG.nextDouble() * 0.08, 0), 0.11f, 18, 0.84f, 0.90f, 0.98f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float grow = Math.min(1f, t * 3.5f);
            float fade = Math.max(0f, 1f - t * t);
            double r = radius * grow;

            // Плоская тёмная трещина + скрещённый знак казни по земле!
            VfxMeshBuilder.beginTranslucent(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, 0.05, 0), (float) r, 0.9f,
                    0.46f, 0.52f, 0.62f, 0.68f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
            Vec3 yOff = center.add(0, 0.12, 0);
            VfxMeshBuilder.drawBeam(poseStack, yOff.add(-r * 0.72, 0, -r * 0.72), yOff.add(r * 0.72, 0, r * 0.72),
                    0.22f * fade, 0.90f, 0.95f, 1.00f, 0.94f * fade);
            VfxMeshBuilder.drawBeam(poseStack, yOff.add(-r * 0.72, 0, r * 0.72), yOff.add(r * 0.72, 0, -r * 0.72),
                    0.22f * fade, 0.90f, 0.95f, 1.00f, 0.94f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 5. «ВЗРЫВ ТРУПОВ» / Раскол Кости — 10 острых костяных осколков разлетаются дугами наружу + чёрная трещина (НОЛЬ столбов!)
    private static class BoneShatterBurstEffect implements VfxEffect {
        final Vec3 center; final boolean heavy; final float scale, seed; int age = 0;

        BoneShatterBurstEffect(Vec3 center, boolean heavy, float scale) {
            this.center = center; this.heavy = heavy; this.scale = scale; this.seed = RNG.nextFloat() * 10.0f;
            int cnt = Math.min(54, (int) (22 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, ph = (RNG.nextDouble() - 0.18) * Math.PI;
                double spd = (0.14 + RNG.nextDouble() * 0.30) * Math.min(1.9, scale);
                boolean pale = (i % 2 == 0);
                spawnEmber(center, new Vec3(Math.cos(th) * Math.cos(ph) * spd, Math.abs(Math.sin(ph)) * spd + 0.12, Math.sin(th) * Math.cos(ph) * spd),
                        0.12f, 16 + RNG.nextInt(12),
                        pale ? 0.88f : 0.16f, pale ? 0.92f : 0.20f, pale ? 1.00f : 0.26f);
            }
        }

        @Override public boolean tick() { return ++age < 22; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 22f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            // Тёмный разлом на земле в точке взрыва
            VfxMeshBuilder.beginTranslucent(ModShaders.SEISMIC_CRACK);
            VfxMeshBuilder.drawSeismicDisc(poseStack, center.add(0, -0.25, 0), (0.9f + 2.1f * expand) * scale, seed,
                    0.44f, 0.50f, 0.60f, 0.78f * fade);
            VfxMeshBuilder.endAdditive();

            // Веер разлетающихся по параболе 3D-осколков кости!
            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            int splinters = heavy ? 12 : 7;
            for (int i = 0; i < splinters; i++) {
                double a = seed + i * (Math.PI * 2.0 / splinters);
                double rad = (0.25 + 2.35 * expand) * scale;
                double arcY = Math.sin(t * Math.PI) * (1.25 + (i % 3) * 0.45) * Math.min(1.8, scale);
                Vec3 dir = new Vec3(Math.cos(a), 0.45 - t * 0.9, Math.sin(a)).normalize();
                Vec3 p = center.add(Math.cos(a) * rad, arcY, Math.sin(a) * rad);
                VfxMeshBuilder.drawIceLance(poseStack, p, dir, (0.95f + (i % 2) * 0.35f) * Math.min(1.6f, scale),
                        0.12f * Math.min(1.5f, scale), timeSec * 10f + i, 0.90f, 0.94f, 1.00f, 0.95f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // 6. «ЖАТВА КОСОЙ» & удар Теневого Жнеца — один широкий бритвенный чёрно-серебряный полумесяц (НОЛЬ колец и цилиндров!)
    private static class DeathCrescentEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        int age = 0;

        DeathCrescentEffect(Vec3 origin, Vec3 vel, float scale) {
            this.pos = origin; this.prevPos = origin; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
            for (int i = 0; i < 16; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(origin.add(Math.cos(a) * 1.4, 0.0, Math.sin(a) * 1.4),
                        dir.scale(0.18).add(0, 0.05, 0), 0.11f, 14, i % 2 == 0 ? 0.90f : 0.22f, i % 2 == 0 ? 0.94f : 0.26f, i % 2 == 0 ? 1.00f : 0.34f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel.scale(0.55));
            return age < 10;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = (age + partialTick) / 10f;
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
            VfxMeshBuilder.drawCrescentBlade(poseStack, cur, dir, (2.2f + 1.15f * t) * scale, 1.15f * scale,
                    0.90f, 0.95f, 1.00f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 7. Чистый чёрный след теневого рывка / телепорта Жнеца (НОЛЬ колец!)
    private static class ShadowBlinkWispsEffect implements VfxEffect {
        final Vec3 start, end; final float scale; int age = 0;

        ShadowBlinkWispsEffect(Vec3 start, Vec3 end, float scale) {
            this.start = start; this.end = end; this.scale = scale;
            for (int i = 0; i < 16; i++) {
                Vec3 p = start.lerp(end, RNG.nextDouble());
                spawnEmber(p.add((RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 0.5, (RNG.nextDouble() - 0.5) * 0.4),
                        new Vec3(0, 0.06, 0), 0.12f, 16, i % 3 == 0 ? 0.86f : 0.16f, i % 3 == 0 ? 0.92f : 0.20f, i % 3 == 0 ? 1.00f : 0.28f);
            }
        }

        @Override public boolean tick() { return ++age < 12; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 12f, fade = Math.max(0f, 1f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.BLOOD_CRIMSON);
            VfxMeshBuilder.drawBeam(poseStack, start, end, 0.22f * scale * fade, 0.82f, 0.88f, 0.96f, 0.82f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 8. Прямой призрачный импульс исцеления от врага обратно к магу после «Жатвы Косой»
    private static class SoulHarvestBoltEffect implements VfxEffect {
        final Vec3 start, end; final float scale; int age = 0;
        SoulHarvestBoltEffect(Vec3 start, Vec3 end, float scale) { this.start = start; this.end = end; this.scale = scale; }
        @Override public boolean tick() { return ++age < 10; }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 10f, fade = Math.max(0f, 1f - t * t);
            Vec3 cur = start.lerp(end, t).add(0, Math.sin(t * Math.PI) * 0.7, 0);
            Vec3 dir = end.subtract(start);
            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            VfxMeshBuilder.drawIceLance(poseStack, cur, dir, 0.95f * scale, 0.10f * scale, timeSec * 10f,
                    0.92f, 0.96f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 9. Ненавязчивый маркер павшего трупа (тихая тёмная трещинка + редкий пепельный уголёк — НОЛЬ вихрей и столбов!)
    private static class CorpseSoulWispEffect implements VfxEffect {
        final Vec3 pos; final int maxAge; int age = 0;
        CorpseSoulWispEffect(Vec3 pos, int duration) { this.pos = pos; this.maxAge = duration; }
        @Override public boolean tick() {
            age++;
            if (age % 8 == 0) {
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.45, 0.12, (RNG.nextDouble() - 0.5) * 0.45),
                        new Vec3(0, 0.05, 0), 0.09f, 18, 0.82f, 0.88f, 0.96f);
            }
            return age < maxAge;
        }
        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16f) : 1.0f;
            VfxMeshBuilder.beginTranslucent(ModShaders.NECRO_SOUL);
            VfxMeshBuilder.drawStoneSpike(poseStack, pos.add(0, -0.05, 0), new Vec3(0.15, 1.0, 0.1).normalize(),
                    0.65f, 0.10f, 0.4f, 0.86f, 0.90f, 0.96f, 0.82f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // Legacy compatibility stubs (zero-cost no-ops so old packet IDs never crash)
    private static class DeathBurstEffect implements VfxEffect {
        DeathBurstEffect(Vec3 c, boolean u, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodScytheSweepEffect implements VfxEffect {
        BloodScytheSweepEffect(Vec3 o, Vec3 d, int dur, float l) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class GraveSummonEffect implements VfxEffect {
        GraveSummonEffect(Vec3 b, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class CurseZoneEffect implements VfxEffect {
        CurseZoneEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class CrimsonSpearEffect implements VfxEffect {
        CrimsonSpearEffect(Vec3 b, Vec3 d, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodTendrilEffect implements VfxEffect {
        BloodTendrilEffect(Vec3 s, Vec3 e, float sc) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BoneCatacombEffect implements VfxEffect {
        BoneCatacombEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class HemorrhageNovaEffect implements VfxEffect {
        HemorrhageNovaEffect(Vec3 c, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class NecropolisOverlordEffect implements VfxEffect {
        NecropolisOverlordEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodWhipEffect implements VfxEffect {
        BloodWhipEffect(Vec3 s, Vec3 e) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class VoodooTotemEffect implements VfxEffect {
        VoodooTotemEffect(Vec3 b, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodBoilEffect implements VfxEffect {
        BloodBoilEffect(int id, Vec3 s, int d) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class HeartRuptureEffect implements VfxEffect {
        HeartRuptureEffect(int id, Vec3 s, int d) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodEclipseEffect implements VfxEffect {
        BloodEclipseEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class DevourSkullEffect implements VfxEffect {
        DevourSkullEffect(Vec3 o, Vec3 v, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class TombstoneRiseEffect implements VfxEffect {
        TombstoneRiseEffect(Vec3 b, Vec3 d, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class DeadHandsGraspEffect implements VfxEffect {
        DeadHandsGraspEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class BloodPactCrescentsEffect implements VfxEffect {
        BloodPactCrescentsEffect(Vec3 o, Vec3 d, float m) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class GrimReaperExecEffect implements VfxEffect {
        GrimReaperExecEffect(int id, Vec3 s, int d, float y, float sc) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class CorpsePillarEffect implements VfxEffect {
        CorpsePillarEffect(Vec3 b, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class DeathGateMarchEffect implements VfxEffect {
        DeathGateMarchEffect(Vec3 b, Vec3 d, int dur, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class AriseWaveEffect implements VfxEffect {
        AriseWaveEffect(Vec3 c, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class SoulTetherLinkEffect implements VfxEffect {
        SoulTetherLinkEffect(Vec3 s, Vec3 e, float sc) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class ShadowExchangeLineEffect implements VfxEffect {
        ShadowExchangeLineEffect(Vec3 s, Vec3 e, float sc) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class SoulSiphonBeamEffect implements VfxEffect {
        SoulSiphonBeamEffect(Vec3 s, Vec3 e, float sc) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class AshPillarBlastEffect implements VfxEffect {
        AshPillarBlastEffect(Vec3 b, float s) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class AshenSovereignAuraEffect implements VfxEffect {
        AshenSovereignAuraEffect(int id, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }
    private static class ReaperSummonRiftEffect implements VfxEffect {
        ReaperSummonRiftEffect(Vec3 b, int d, float r) {}
        @Override public boolean tick() { return false; }
        @Override public void render(PoseStack p, Vec3 c, float pt, float t) {}
    }

    /**
     * Визуальная атмосфера карманного измерения «Астральный План» (aetherium:astral_plane):
     * - Парящий золотисто-фиолетовый астральный ореол высоко в небе над островом
     * - 4 деликатных световых маяка по углам 21×21 святилища
     * - Мягкая мерцающая линия границы, плавно проявляющаяся, когда вы подходите к краю 21×21!
     */
    private static void renderAstralPlaneEnvironment(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (!mc.level.dimension().location().equals(AetheriumMod.id("astral_plane"))) return;

        double cx = Math.round(mc.player.getX() / 512.0) * 512.0 + 0.5;
        double cz = 0.5;
        double half = 10.5;

        // 1. Высокий небесный Астральный Венец (Y = 86) — придаёт измерению ощущение настоящего Астрального Плана!
        VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(cx, 86.0, cz), new Vec3(0, 1, 0),
                14.5f, timeSec * 0.14f, 0.58f, 0.36f, 1.00f, 0.32f);
        VfxMeshBuilder.drawMagicRing(poseStack, new Vec3(cx, 86.4, cz), new Vec3(0, 1, 0),
                9.2f, -timeSec * 0.24f, 1.00f, 0.86f, 0.44f, 0.26f);
        VfxMeshBuilder.endAdditive();

        // 2. Парящие звёзды-маяки в 4 углах 21×21 границы (ненавязчиво очерчивают зону застройки!)
        double[][] corners = {
                {cx - half, cz - half}, {cx + half, cz - half},
                {cx + half, cz + half}, {cx - half, cz + half}
        };
        VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
        for (int i = 0; i < 4; i++) {
            double bx = corners[i][0], bz = corners[i][1];
            double by = 66.2 + Math.sin(timeSec * 1.8 + i * 1.57) * 0.45;
            VfxMeshBuilder.drawStar3D(poseStack, new Vec3(bx, by, bz), 0.42f, timeSec * 1.4f + i,
                    0.78f, 0.62f, 1.00f, 0.65f);
        }
        VfxMeshBuilder.endAdditive();

        // 3. Тонкие астральные нити по периметру 21×21 (усиливаются, когда вы подходите ближе к краю!)
        double px = mc.player.xo + (mc.player.getX() - mc.player.xo) * partialTick;
        double pz = mc.player.zo + (mc.player.getZ() - mc.player.zo) * partialTick;
        double edgeDist = Math.max(Math.abs(px - cx), Math.abs(pz - cz));
        float borderAlpha = (float) Math.max(0.16, Math.min(0.75, (edgeDist - 5.5) / 5.5));

        VfxMeshBuilder.beginAdditive(ModShaders.CONSTELLATION);
        for (int i = 0; i < 4; i++) {
            int nxt = (i + 1) % 4;
            Vec3 pA = new Vec3(corners[i][0], 64.15, corners[i][1]);
            Vec3 pB = new Vec3(corners[nxt][0], 64.15, corners[nxt][1]);
            VfxMeshBuilder.drawConstellationLine(poseStack, pA, pB, camPos, 0.08f,
                    0.66f, 0.48f, 1.00f, borderAlpha);
            // Вертикальная тонкая нить в углу до потолка Y = 85
            VfxMeshBuilder.drawConstellationLine(poseStack,
                    new Vec3(corners[i][0], 56.0, corners[i][1]),
                    new Vec3(corners[i][0], 85.0, corners[i][1]),
                    camPos, 0.055f, 0.85f, 0.72f, 1.00f, borderAlpha * 0.65f);
        }
        VfxMeshBuilder.endAdditive();
    }

    // =========================================================================
    // AWAKENED CLOUD SCHOOL & AWAKENING ALTAR 3D VFX (v0.34.0)
    // =========================================================================

    // 1. РИТУАЛ ПРОБУЖДЕНИЯ ШКОЛЫ НА ПРОБУЖДАЮЩЕМ АЛТАРЕ (3.5с: небесный столб света + раздвигающиеся облака + золотые молнии!)
    private static class AwakeningRitualEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float scale; int age = 0;

        AwakeningRitualEffect(Vec3 center, int duration, float scale) {
            this.center = center; this.maxAge = Math.max(40, duration); this.scale = scale;
            for (int i = 0; i < 48; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.5 + RNG.nextDouble() * 3.8;
                boolean gold = (i % 2 == 0);
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(0, 0.20 + RNG.nextDouble() * 0.26, 0), 0.15f, 34,
                        gold ? 1.00f : 0.48f, gold ? 0.90f : 0.92f, gold ? 0.40f : 1.00f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 10 && age % 2 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 1.2 + RNG.nextDouble() * 3.4;
                spawnEmber(center.add(Math.cos(a) * r, 0.3, Math.sin(a) * r),
                        new Vec3(0, 0.18, 0), 0.13f, 24, 1.00f, 0.90f, 0.46f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 10f);
            float fade = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16f) : 1.0f;
            float env = rise * fade;

            // Небесный Солнечный Столп Пробуждения с самой выси!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawSunbeamCone(poseStack, center.add(0, 15.0, 0), center.add(0, -0.2, 0),
                    1.15f * scale * env, 2.85f * scale * env, timeSec * 1.4f, 1.00f, 0.90f, 0.44f, 0.78f * fade);
            VfxMeshBuilder.drawSunbeamCone(poseStack, center.add(0, 15.0, 0), center.add(0, -0.2, 0),
                    0.48f * scale * env, 1.15f * scale * env, -timeSec * 2.2f, 1.00f, 0.98f, 0.88f, 0.88f * fade);
            VfxMeshBuilder.endAdditive();

            // Кольцо золотых и небесных облаков, расходящихся высоко в небе!
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int k = 0; k < 6; k++) {
                double a = timeSec * 0.55 + k * (Math.PI / 3.0);
                double rad = (2.8 + 1.8 * rise) * scale;
                Vec3 cp = center.add(Math.cos(a) * rad, 11.5, Math.sin(a) * rad);
                VfxMeshBuilder.drawCloudCluster(poseStack, cp, 2.2f * env, 1.05f * env, 2.2f * env,
                        4, timeSec, k * 2.1f, 1.00f, 0.94f, 0.76f, 0.88f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // Двойные рунические кольца пробуждения у основания алтаря
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    3.2f * scale * rise, timeSec * 1.2f, 1.00f, 0.88f, 0.40f, 0.92f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    2.0f * scale * rise, -timeSec * 2.0f, 0.46f, 0.92f, 1.00f, 0.88f * fade);
            VfxMeshBuilder.endAdditive();

            // 3 золотые молнии восходят по спирали вокруг столпа!
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            long seed = (long) (timeSec * 15.0f);
            for (int k = 0; k < 3; k++) {
                double a = timeSec * 2.6 + k * (Math.PI * 2.0 / 3.0);
                Vec3 bot = center.add(Math.cos(a) * 1.8 * scale, 0.2, Math.sin(a) * 1.8 * scale);
                Vec3 top = center.add(Math.cos(a + 1.2) * 1.4 * scale, 12.0, Math.sin(a + 1.2) * 1.4 * scale);
                VfxMeshBuilder.drawLightningBolt(poseStack, bot, top, camPos, 0.11f * env, 10, seed + k * 23L,
                        1.00f, 0.92f, 0.48f, 0.88f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // 2. «ГРАД ОБЛАЧНЫХ УДАРОВ» — скоростной 3D-Кулак Грозовых Облаков с золотисто-циановым шлейфом!
    private static class AwakenedCloudFistEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final boolean charged;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        AwakenedCloudFistEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
            this.charged = scale > 1.18f;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 7) trail.remove(0);
            spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 0.4, (RNG.nextDouble() - 0.5) * 0.4),
                    vel.scale(-0.08), 0.11f, 10,
                    charged ? 1.00f : 0.78f, charged ? 0.92f : 0.94f, charged ? 0.44f : 1.00f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 11;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 11f);

            VfxMeshBuilder.beginTranslucent(charged ? ModShaders.STORM_CLOUD : ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudFist(poseStack, cur, dir, 0.85f * scale, timeSec * 1.5f, scale * 7.3f,
                    charged ? 1.00f : 0.92f, charged ? 0.94f : 0.96f, charged ? 0.68f : 1.00f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();

            if (trail.size() >= 2) {
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, (charged ? 0.34f : 0.22f) * fade,
                        charged ? 1.00f : 0.58f, charged ? 0.90f : 0.92f, charged ? 0.44f : 1.00f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 3. «НЕБЕСНЫЙ ОСТРОВ» (v0.35.0: ИСПОЛИНСКИЙ НЕРОВНЫЙ ~23×23 3D-ЛАНДШАФТ ОБЛАКОВ С ХОЛМАМИ И ВПАДИНАМИ!)
    private static class WalkableCloudIslandEffect implements VfxEffect {
        final Vec3 center;
        final float seed;
        final int maxAge;
        final float radius;
        final double[] moundX;
        final double[] moundY;
        final double[] moundZ;
        final float[] moundR;
        int age = 0;

        WalkableCloudIslandEffect(Vec3 center, float seed, int duration, float radius) {
            this.center = center;
            this.seed = seed;
            this.maxAge = Math.max(40, duration);
            this.radius = radius;

            // Предрасчитываем 22 органических облачных холма, точно повторяющих неровный рельеф твёрдых блоков острова!
            int count = 22;
            this.moundX = new double[count];
            this.moundY = new double[count];
            this.moundZ = new double[count];
            this.moundR = new float[count];

            // Центральный высокий облачный купол
            moundX[0] = 0.0; moundZ[0] = 0.0;
            moundY[0] = CloudManager.getOrganicIslandDy(0, 0, radius, seed) - 0.15;
            moundR[0] = radius * 0.36f;

            // Внутреннее кольцо из 7 неровных холмов
            for (int i = 0; i < 7; i++) {
                double a = i * (Math.PI * 2.0 / 7.0) + seed * 0.9;
                double maxR = CloudManager.getOrganicIslandRadius(a, radius, seed);
                double r = maxR * (0.40 + ((i % 2) * 0.12));
                double dx = Math.cos(a) * r, dz = Math.sin(a) * r;
                moundX[1 + i] = dx; moundZ[1 + i] = dz;
                moundY[1 + i] = CloudManager.getOrganicIslandDy(dx, dz, radius, seed) - 0.18;
                moundR[1 + i] = (float) (radius * (0.30 + (i % 3) * 0.04));
            }
            // Внешнее фигурное кольцо из 14 органических облачных выступов и мысов!
            for (int i = 0; i < 14; i++) {
                double a = i * (Math.PI * 2.0 / 14.0) + seed * 0.4;
                double maxR = CloudManager.getOrganicIslandRadius(a, radius, seed);
                double r = maxR * 0.78;
                double dx = Math.cos(a) * r, dz = Math.sin(a) * r;
                moundX[8 + i] = dx; moundZ[8 + i] = dz;
                moundY[8 + i] = CloudManager.getOrganicIslandDy(dx, dz, radius, seed) - 0.24;
                moundR[8 + i] = (float) (radius * (0.24 + (i % 2) * 0.05));
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 16 && age % 2 == 0) {
                // Воздушная дымка, золотые небесные искры и стекающий с краёв острова облачный туман!
                for (int k = 0; k < 2; k++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double maxR = CloudManager.getOrganicIslandRadius(a, radius, seed);
                    boolean rim = (k == 0);
                    double r = rim ? maxR * (0.88 + RNG.nextDouble() * 0.16) : Math.sqrt(RNG.nextDouble()) * maxR * 0.82;
                    double dx = Math.cos(a) * r, dz = Math.sin(a) * r;
                    int dy = CloudManager.getOrganicIslandDy(dx, dz, radius, seed);
                    boolean gold = (age % 6 == 0);
                    spawnEmber(center.add(dx, dy + (rim ? -0.35 : 0.35), dz),
                            new Vec3(rim ? Math.cos(a) * 0.03 : 0, rim ? -0.04 : 0.035, rim ? Math.sin(a) * 0.03 : 0),
                            rim ? 0.16f : 0.12f, 26,
                            gold ? 1.00f : 0.84f, gold ? 0.92f : 0.95f, gold ? 0.56f : 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 12f);
            float ease = 1f - (1f - open) * (1f - open);
            float fade = cur > (maxAge - 20f) ? Math.max(0f, 1f - (cur - (maxAge - 20f)) / 20f) : 1.0f;
            float env = ease * fade;

            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            // 1. Глубокое объёмное грозово-лазурное «брюхо» острова снизу (как у настоящего парящего облака!)
            VfxMeshBuilder.drawCloudCluster(poseStack, center.add(0, -1.65 * env, 0),
                    radius * 0.80f * env, 1.85f * env, radius * 0.80f * env,
                    7, timeSec * 0.45f, seed + 1.7f, 0.62f, 0.78f, 0.96f, 0.92f * fade);

            // 2. 22 органических облачных холма и террасы, точно повторяющих неровный рельеф острова!
            for (int i = 0; i < moundX.length; i++) {
                float bob = (float) Math.sin(timeSec * 1.15f + i * 1.3f) * 0.07f;
                Vec3 mp = center.add(moundX[i] * ease, moundY[i] * env + bob, moundZ[i] * ease);
                float mr = moundR[i] * env;
                float my = (i == 0 ? 1.35f : (i < 8 ? 1.15f : 0.92f)) * env;
                boolean sunlit = (i < 8);
                VfxMeshBuilder.drawCloudPuff(poseStack, mp, mr, my, mr,
                        timeSec * 0.55f, seed + i * 2.1f,
                        sunlit ? 1.00f : 0.92f, sunlit ? 0.97f : 0.95f, sunlit ? 0.90f : 1.00f, 0.94f * fade);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // 4. «ГРОЗОВАЯ ТУЧА СУДА» (v0.35.0: КОЛОССАЛЬНАЯ 30-БЛ. ГРОЗОВАЯ НАКОВАЛЬНЯ ВЫСОКО В НЕБЕ НА +25 БЛОКОВ!)
    private static class ThunderheadStormEffect implements VfxEffect {
        final Vec3 cloudCenter; final int maxAge; final float radius; int age = 0;

        ThunderheadStormEffect(Vec3 cloudCenter, int duration, float radius) {
            this.cloudCenter = cloudCenter; this.maxAge = Math.max(40, duration); this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 12) {
                // Косой штормовой ливень, падающий с 25-метровой высоты к земле + грозовые зарницы!
                for (int i = 0; i < 8; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius * 0.90;
                    boolean spark = (i == 0);
                    spawnEmber(cloudCenter.add(Math.cos(a) * r, -1.8, Math.sin(a) * r),
                            new Vec3(0.04, spark ? -0.15 : -0.95, 0.03),
                            spark ? 0.24f : 0.11f, spark ? 14 : 28,
                            spark ? 1.00f : 0.44f, spark ? 0.92f : 0.78f, spark ? 0.44f : 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 14f);
            float ease = 1f - (1f - open) * (1f - open);
            float fade = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16f) : 1.0f;
            float env = ease * fade;

            // 1. Колоссальное мрачно-индиговое грозовое основание высоко в небе!
            VfxMeshBuilder.beginTranslucent(ModShaders.STORM_CLOUD);
            VfxMeshBuilder.drawCloudCluster(poseStack, cloudCenter,
                    radius * 0.88f * env, 3.6f * env, radius * 0.88f * env,
                    9, timeSec * 0.95f, 3.1f, 0.84f, 0.88f, 1.00f, 0.96f * fade);
            // Второе кольцо тяжёлых штормовых валов по периметру
            for (int k = 0; k < 6; k++) {
                double a = k * (Math.PI / 3.0) + timeSec * 0.08;
                Vec3 wp = cloudCenter.add(Math.cos(a) * radius * 0.56 * ease, -0.6 + Math.sin(timeSec + k) * 0.35, Math.sin(a) * radius * 0.56 * ease);
                VfxMeshBuilder.drawCloudPuff(poseStack, wp, radius * 0.38f * env, 2.5f * env, radius * 0.38f * env,
                        timeSec * 0.85f, k * 2.4f, 0.78f, 0.84f, 0.96f, 0.92f * fade);
            }
            // Высокий серебристо-золотой грозовой купол-наковальня сверху!
            VfxMeshBuilder.drawCloudCluster(poseStack, cloudCenter.add(0, 3.8 * env, 0),
                    radius * 0.65f * env, 2.8f * env, radius * 0.65f * env,
                    7, -timeSec * 0.7f, 7.4f, 1.00f, 0.94f, 0.80f, 0.94f * fade);
            VfxMeshBuilder.endAdditive();

            // 2. Мощные внутренние зарницы-молнии поперёк всего 30-блокового грозового брюха!
            if (((int) (timeSec * 6.0f)) % 2 == 0) {
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                long seed = (long) (timeSec * 14.0f);
                for (int k = 0; k < 2; k++) {
                    double a = (seed * 1.3 + k * 2.1) % (Math.PI * 2.0);
                    Vec3 p1 = cloudCenter.add(Math.cos(a) * radius * 0.62, -1.6, Math.sin(a) * radius * 0.62);
                    Vec3 p2 = cloudCenter.add(Math.cos(a + 2.5) * radius * 0.62, -1.2, Math.sin(a + 2.5) * radius * 0.62);
                    VfxMeshBuilder.drawLightningBolt(poseStack, p1, p2, camPos, 0.28f * env, 10, seed + k * 19L,
                            k == 0 ? 0.54f : 1.00f, k == 0 ? 0.94f : 0.92f, k == 0 ? 1.00f : 0.46f, 0.92f * fade);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 3. Деликатное грозовое кольцо зоны бури внизу на земле (-25 бл.)
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, cloudCenter.add(0, -24.85, 0), new Vec3(0, 1, 0),
                    radius * 0.84f * ease, timeSec * 0.55f, 0.46f, 0.88f, 1.00f, 0.46f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 5. КОЛОССАЛЬНАЯ РАЗВЕТВЛЁННАЯ НЕБЕСНАЯ МЕГА-МОЛНИЯ (ядро + внешняя плазма + 3 боковых ветви + ударное кольцо!)
    private static class MegaLightningStrikeEffect implements VfxEffect {
        final Vec3 top, bottom; final float scale; final long seed; int age = 0;
        static final int MAX_AGE = 14;

        MegaLightningStrikeEffect(Vec3 top, Vec3 bottom, float scale) {
            this.top = top; this.bottom = bottom; this.scale = scale; this.seed = RNG.nextLong();
            int cnt = Math.min(32, (int) (14 * scale));
            for (int i = 0; i < cnt; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.14 + RNG.nextDouble() * 0.30) * Math.min(1.6, scale);
                boolean gold = (i % 2 == 0);
                spawnEmber(bottom.add(0, 0.25, 0), new Vec3(Math.cos(a) * sp, 0.16 + RNG.nextDouble() * 0.25, Math.sin(a) * sp),
                        0.14f, 15, gold ? 1.00f : 0.48f, gold ? 0.92f : 0.94f, gold ? 0.44f : 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / MAX_AGE;
            float fade = Math.max(0f, 1f - t * t);
            long dynSeed = seed + (age / 2);

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            // Внешняя толстая цианово-золотая оболочка мега-молнии
            VfxMeshBuilder.drawLightningBolt(poseStack, top, bottom, camPos, 0.34f * scale * fade, 14, dynSeed,
                    0.46f, 0.92f, 1.00f, 0.92f * fade);
            // Ослепительное золотисто-белое ядро молнии
            VfxMeshBuilder.drawLightningBolt(poseStack, top, bottom, camPos, 0.16f * scale * fade, 14, dynSeed,
                    1.00f, 0.96f, 0.78f, fade);

            // 3 диагональных разветвления-ветви, бьющих в стороны от главного ствола!
            if (scale >= 1.0f) {
                for (int b = 0; b < 3; b++) {
                    double frac = 0.28 + b * 0.22;
                    Vec3 mid = top.lerp(bottom, frac);
                    double ang = (seed % 360) * 0.0174 + b * 2.15;
                    Vec3 branchEnd = mid.add(Math.cos(ang) * 2.8 * scale, -3.2 * scale, Math.sin(ang) * 2.8 * scale);
                    VfxMeshBuilder.drawLightningBolt(poseStack, mid, branchEnd, camPos, 0.12f * scale * fade, 7, dynSeed + b * 41L,
                            b == 0 ? 1.00f : 0.54f, b == 0 ? 0.90f : 0.94f, b == 0 ? 0.46f : 1.00f, 0.85f * fade);
                }
            }
            VfxMeshBuilder.endAdditive();

            // Ударное электрическое кольцо в точке попадания!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, bottom.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    (0.7f + 2.6f * t) * scale, timeSec * 4.5f, 1.00f, 0.92f, 0.52f, 0.88f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 6. «КОЛЫБЕЛЬ ТУМАНА» — плывущая 6.5-бл. сонная лавандово-золотая облачная гряда с парящими звёздами!
    private static class LullabyMistBankEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 drift;
        final int maxAge;
        final float radius;
        int age = 0;

        LullabyMistBankEffect(Vec3 start, Vec3 flatDir, int duration, float radius) {
            this.pos = start; this.prevPos = start;
            Vec3 f = new Vec3(flatDir.x, 0, flatDir.z);
            this.drift = (f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize()).scale(0.11);
            this.maxAge = Math.max(40, duration);
            this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(drift);
            if (age < maxAge - 10 && age % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    boolean gold = (i == 0);
                    spawnEmber(pos.add(Math.cos(a) * r, 0.35 + RNG.nextDouble() * 1.4, Math.sin(a) * r),
                            new Vec3(0, 0.045, 0), 0.12f, 26,
                            gold ? 1.00f : 0.78f, gold ? 0.92f : 0.72f, gold ? 0.52f : 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 curP = prevPos.lerp(pos, partialTick);
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 10f), Math.min(1f, (maxAge - cur) / 14f)));

            // 5 переплетённых мягких сумеречно-лавандовых пуховых облаков сна
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudCluster(poseStack, curP.add(0, 1.05, 0),
                    radius * 0.75f * env, 1.15f * env, radius * 0.75f * env,
                    7, timeSec * 0.5f, 5.2f, 0.74f, 0.68f, 0.98f, 0.78f * env);
            VfxMeshBuilder.endAdditive();

            // 6 плавно парящих золотых 3D-звёзд-колыбельных над туманом!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            for (int k = 0; k < 6; k++) {
                double a = timeSec * 0.85 + k * (Math.PI / 3.0);
                double rad = radius * 0.68 * env;
                Vec3 sp = curP.add(Math.cos(a) * rad, 2.2 + Math.sin(timeSec * 2.2 + k * 1.4) * 0.45, Math.sin(a) * rad);
                VfxMeshBuilder.drawStar3D(poseStack, sp, 0.24f * env, timeSec * 2.0f + k, 1.00f, 0.92f, 0.52f, 0.90f * env);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, curP.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    radius * env, timeSec * 0.45f, 0.82f, 0.72f, 1.00f, 0.62f * env);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static void updateSolarDeityBeam(int beamId, Vec3 newTarget) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof SolarDeityBeamEffect sb && sb.beamId == beamId) {
                sb.updateTarget(newTarget);
                return;
            }
        }
    }

    // 7. «ЛУЧ БОГА СОЛНЦА» (v0.35.1: ОДИН НЕПРЕРЫВНЫЙ ПЛАВНО СКОЛЬЗЯЩИЙ 28-МЕТРОВЫЙ 9-БЛ. СОЛНЕЧНЫЙ СТОЛП!)
    private static class SolarDeityBeamEffect implements VfxEffect {
        final int beamId;
        final int maxAge;
        final float radius;
        Vec3 prevPos, curPos, targetPos;
        final List<Vec3> scorchedTrail = new ArrayList<>();
        int age = 0;

        SolarDeityBeamEffect(int beamId, Vec3 startGround, int duration, float radius) {
            this.beamId = beamId;
            this.maxAge = Math.max(24, duration);
            this.radius = radius;
            this.prevPos = startGround;
            this.curPos = startGround;
            this.targetPos = startGround;
            scorchedTrail.add(startGround.add(0, 0.14, 0));
        }

        void updateTarget(Vec3 newTarget) {
            this.targetPos = newTarget;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = curPos;
            // Шёлковая клиентская интерполяция движения луча к новой цели (0 рывков и телепортов!)
            curPos = curPos.lerp(targetPos, 0.36);

            // Записываем выжженный солнечный след на земле во время скольжения луча!
            if (age >= 7 && age < maxAge - 10 && age % 2 == 0) {
                scorchedTrail.add(curPos.add(0, 0.14, 0));
                if (scorchedTrail.size() > 14) scorchedTrail.remove(0);
            }

            // Богатые восходящие солнечные искры и жар вокруг основания + вдоль выжженного следа!
            if (age < maxAge - 8) {
                int cnt = age >= 8 ? 5 : 2;
                for (int i = 0; i < cnt; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double r = Math.sqrt(RNG.nextDouble()) * radius * 1.15;
                    boolean whiteHot = (i == 0);
                    spawnEmber(curPos.add(Math.cos(a) * r, 0.20 + RNG.nextDouble() * 0.6, Math.sin(a) * r),
                            new Vec3(Math.cos(a) * 0.06, 0.24 + RNG.nextDouble() * 0.28, Math.sin(a) * 0.06),
                            whiteHot ? 0.18f : 0.14f, 18 + RNG.nextInt(10),
                            1.00f, whiteHot ? 0.98f : 0.84f, whiteHot ? 0.82f : 0.28f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 g = prevPos.lerp(curPos, partialTick);
            float cur = age + partialTick;

            // 3-фазная непрерывная анимация (раскрытие небес -> взрывное расширение луча -> плавное угасание!)
            float skyOpen = Math.min(1f, cur / 8.0f);
            float skyEase = 1f - (1f - skyOpen) * (1f - skyOpen);
            float fadeOut = cur > (maxAge - 12f) ? Math.max(0f, 1f - (cur - (maxAge - 12f)) / 12.0f) : 1.0f;
            float fadeEase = fadeOut * fadeOut * (3f - 2f * fadeOut);

            float beamWidth;
            if (cur < 6.5f) {
                // Тонкий прицельный луч-предвестник перед основным залпом!
                beamWidth = 0.12f + 0.14f * (cur / 6.5f);
            } else if (cur < 11.5f) {
                // Взрывное расширение до исполинского 9-блокового столпа!
                float p = (cur - 6.5f) / 5.0f;
                beamWidth = 0.26f + 0.74f * (1f - (1f - p) * (1f - p));
            } else {
                // Живая пульсация солнечной мощи во время ведения луча!
                beamWidth = (1.0f + 0.055f * (float) Math.sin(timeSec * 14.0f)) * fadeEase;
            }

            float skyEnv = skyEase * fadeEase;
            Vec3 skyTop = g.add(0, 28.0, 0);

            // 1. РАЗДВИНУТЫЕ НЕБЕСА: КОЛЬЦО ИЗ 8 ГИГАНТСКИХ ЗОЛОТИСТЫХ ОБЛАКОВ ВЫСОКО НАД ГОЛОВОЙ (+28 БЛ.)!
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int k = 0; k < 8; k++) {
                double a = timeSec * 0.28 + k * (Math.PI * 0.25);
                double ringR = radius * (1.25 + 0.65 * skyEase);
                Vec3 cp = skyTop.add(Math.cos(a) * ringR, -0.4 + Math.sin(timeSec * 1.4 + k) * 0.35, Math.sin(a) * ringR);
                VfxMeshBuilder.drawCloudPuff(poseStack, cp, 3.2f * skyEnv, 1.55f * skyEnv, 3.2f * skyEnv,
                        timeSec * 0.7f, k * 2.3f, 1.00f, 0.92f, 0.64f, 0.90f * fadeEase);
            }
            VfxMeshBuilder.endAdditive();

            // 2. ПЫЛАЮЩЕЕ 3D-СОЛНЦЕ И АСТРОЛЯБИЯ В ЦЕНТРЕ РАЗДВИНУТЫХ ОБЛАКОВ!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, skyTop, 2.75f * skyEnv, 12, 16, timeSec * 2.2f,
                    1.00f, 0.86f, 0.32f, 0.92f * fadeEase);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, skyTop, 1.65f * skyEnv, 10, 14, -timeSec * 3.0f,
                    1.00f, 0.99f, 0.90f, 0.98f * fadeEase);
            VfxMeshBuilder.drawArmillarySphere(poseStack, skyTop, 4.4f * skyEnv, timeSec * 1.25f,
                    1.00f, 0.90f, 0.44f, 0.82f * fadeEase);

            // 3. КОЛОССАЛЬНЫЙ 4-СЛОЙНЫЙ 28-МЕТРОВЫЙ СОЛНЕЧНЫЙ ЛУЧ (ШИРИНА ~9 БЛОКОВ)!
            float bw = Math.max(0.02f, beamWidth);
            // Слой А: широчайшая внешняя янтарно-золотая световая оболочка
            VfxMeshBuilder.drawSunbeamCone(poseStack, skyTop, g.add(0, -0.2, 0),
                    radius * 0.68f * bw, radius * 1.18f * bw, timeSec * 1.4f, 1.00f, 0.78f, 0.24f, 0.56f * fadeEase);
            // Слой Б: мощный контр-вращающийся золотисто-солнечный столб плазмы
            VfxMeshBuilder.drawSunbeamCone(poseStack, skyTop, g.add(0, -0.2, 0),
                    radius * 0.44f * bw, radius * 0.74f * bw, -timeSec * 2.4f, 1.00f, 0.90f, 0.42f, 0.80f * fadeEase);
            // Слой В: ослепительное бело-золотое лазерное ядро в самом центре!
            VfxMeshBuilder.drawSunbeamCone(poseStack, skyTop, g.add(0, -0.2, 0),
                    radius * 0.20f * bw, radius * 0.34f * bw, timeSec * 3.8f, 1.00f, 0.99f, 0.92f, 0.96f * fadeEase);

            // Слой Г: 3 спиральные ленты солнечного пламени, обвивающие столб от Солнца до самой земли!
            if (beamWidth > 0.35f) {
                for (int s = 0; s < 3; s++) {
                    List<Vec3> spiral = new ArrayList<>(20);
                    double basePh = timeSec * 3.4 + s * (Math.PI * 2.0 / 3.0);
                    for (int i = 0; i <= 18; i++) {
                        float f = i / 18.0f;
                        double a = basePh + f * Math.PI * 4.0;
                        double rad = radius * (0.58 + 0.48 * f) * bw;
                        spiral.add(g.add(Math.cos(a) * rad, (1.0 - f) * 27.5, Math.sin(a) * rad));
                    }
                    VfxMeshBuilder.drawRibbon(poseStack, spiral, camPos, 0.48f * bw,
                            1.00f, s == 0 ? 0.96f : 0.86f, s == 0 ? 0.72f : 0.34f, 0.82f * fadeEase);
                }
            }

            // 4. РАСКАЛЁННОЕ ЯДРО УДАРА НА ЗЕМЛЕ + ВЫЖЖЕННЫЙ СОЛНЕЧНЫЙ СЛЕД ЗА ЛУЧОМ!
            VfxMeshBuilder.drawPlasmaSphere(poseStack, g.add(0, 0.35, 0), radius * 0.42f * bw, 8, 12, timeSec * 4.5f,
                    1.00f, 0.96f, 0.76f, 0.92f * fadeEase);
            if (scorchedTrail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, scorchedTrail, camPos, radius * 0.45f * fadeEase,
                        1.00f, 0.82f, 0.30f, 0.72f * fadeEase);
            }
            VfxMeshBuilder.endAdditive();

            // 5. ДВОЙНЫЕ НЕБЕСНЫЕ РУНИЧЕСКИЕ КОЛЬЦА НА ЗЕМЛЕ И В НЕБЕ + ПУЛЬСИРУЮЩАЯ ВОЛНА ЖАРА!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, skyTop.add(0, -0.5, 0), new Vec3(0, 1, 0),
                    radius * 1.55f * skyEnv, -timeSec * 0.9f, 1.00f, 0.90f, 0.44f, 0.75f * fadeEase);
            VfxMeshBuilder.drawMagicRing(poseStack, g.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    radius * 1.28f * Math.max(0.35f, bw), timeSec * 1.9f, 1.00f, 0.86f, 0.36f, 0.92f * fadeEase);
            VfxMeshBuilder.drawMagicRing(poseStack, g.add(0, 0.14, 0), new Vec3(0, 1, 0),
                    radius * 0.82f * Math.max(0.25f, bw), -timeSec * 3.1f, 1.00f, 0.98f, 0.82f, 0.88f * fadeEase);
            // Периодически расходящаяся волна солнечного жара по земле (каждые 10 тиков!)
            if (cur >= 8f) {
                float waveP = ((cur - 8f) % 10f) / 10f;
                VfxMeshBuilder.drawMagicRing(poseStack, g.add(0, 0.16, 0), new Vec3(0, 1, 0),
                        radius * (0.65f + waveP * 1.25f), timeSec * 2.5f, 1.00f, 0.92f, 0.48f, (1f - waveP) * 0.72f * fadeEase);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    // 8. «ШКВАЛ ТЫСЯЧИ КУЛАКОВ» — небесные облачные врата + падающий гигантский 3D-Кулак Грозы + молния!
    private static class CloudGateFistEffect implements VfxEffect {
        final Vec3 gatePos, landPos, dir;
        final float scale;
        final long seed;
        int age = 0;
        static final int DROP_TICKS = 6;
        static final int MAX_AGE = 16;

        CloudGateFistEffect(Vec3 gatePos, Vec3 landPos, float scale) {
            this.gatePos = gatePos; this.landPos = landPos; this.scale = scale; this.seed = RNG.nextLong();
            Vec3 d = landPos.subtract(gatePos);
            this.dir = d.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : d.normalize();
        }

        @Override
        public boolean tick() {
            age++;
            if (age == DROP_TICKS) {
                for (int i = 0; i < 14; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.14 + RNG.nextDouble() * 0.24;
                    spawnEmber(landPos.add(0, 0.3, 0), new Vec3(Math.cos(a) * sp, 0.14 + RNG.nextDouble() * 0.18, Math.sin(a) * sp),
                            0.13f, 14, i % 2 == 0 ? 1.00f : 0.48f, i % 2 == 0 ? 0.92f : 0.92f, i % 2 == 0 ? 0.44f : 1.00f);
                }
            }
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float dropT = Math.min(1f, cur / DROP_TICKS);
            float ease = dropT * dropT;
            float fade = cur > DROP_TICKS ? Math.max(0f, 1f - (cur - DROP_TICKS) / (MAX_AGE - DROP_TICKS)) : 1.0f;

            // Небесное облако-врата, откуда вылетает кулак!
            VfxMeshBuilder.beginTranslucent(ModShaders.STORM_CLOUD);
            VfxMeshBuilder.drawCloudCluster(poseStack, gatePos, 2.2f * fade, 0.95f * fade, 2.2f * fade,
                    5, timeSec, (float) (seed % 10), 0.92f, 0.94f, 1.00f, 0.90f * fade);

            // Сам падающий гигантский 3D-Кулак Грозовых Облаков!
            Vec3 fistPos = gatePos.lerp(landPos.add(0, 0.85, 0), ease);
            VfxMeshBuilder.drawCloudFist(poseStack, fistPos, dir, 1.25f * scale, timeSec * 1.4f, scale * 3.1f,
                    1.00f, 0.95f, 0.78f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            // Молния бьёт вместе с заряженным кулаком!
            if (scale > 1.55f && cur >= DROP_TICKS - 1.5f) {
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                VfxMeshBuilder.drawLightningBolt(poseStack, gatePos, landPos, camPos, 0.22f * fade, 10, seed,
                        0.50f, 0.94f, 1.00f, 0.92f * fade);
                VfxMeshBuilder.endAdditive();
            }

            if (cur >= DROP_TICKS) {
                float post = (cur - DROP_TICKS) / (MAX_AGE - DROP_TICKS);
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, landPos.add(0, 0.08, 0), new Vec3(0, 1, 0),
                        (0.8f + 2.8f * post) * scale, timeSec * 3.5f, 1.00f, 0.90f, 0.46f, 0.86f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    private static void updateSolarApocalypse(int sunId, Vec3 newTarget, int signal) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof SolarApocalypseEffect sa && sa.sunId == sunId) {
                sa.updateTarget(newTarget, signal);
                return;
            }
        }
    }

    // 9. УЛЬТА «ГНЕВ БОГА СОЛНЦА» (v0.36.0):
    //    - ИСПОЛИНСКОЕ Солнце (диаметр ~13 бл. + корона ~19 бл.), медленно плывущее за игроком
    //    - 24 объёмных облака (золотисто-белые, мрачные грозовые с молниями и пролетающие мимо!)
    //    - Стая из 16 живых 3D облачных рыб (небесных карпов), которые плавают вокруг Солнца
    //      и периодически (а также все разом в финале!) красиво разлетаются в разные стороны!
    private static class SolarApocalypseEffect implements VfxEffect {
        final int sunId;
        final int maxAge;
        final float sunRadius;
        Vec3 prevPos, curPos, targetPos;
        int age = 0;
        boolean finaleScatterTriggered = false;

        // 24 облака вокруг Солнца: 0..7 внутренние золотые, 8..17 внешние грозовые тучи, 18..23 пролетающие мимо облака!
        static final int CLOUD_COUNT = 24;
        final float[] clAngle = new float[CLOUD_COUNT];
        final float[] clSpeed = new float[CLOUD_COUNT];
        final float[] clDist  = new float[CLOUD_COUNT];
        final float[] clY     = new float[CLOUD_COUNT];
        final float[] clScale = new float[CLOUD_COUNT];
        final boolean[] clStorm = new boolean[CLOUD_COUNT];
        final float[] clPassPhase = new float[CLOUD_COUNT];

        // 16 облачных рыб вокруг Солнца (каждая может сорваться с орбиты и улететь вдаль!)
        static final int FISH_COUNT = 16;
        final float[] fOrbitAng   = new float[FISH_COUNT];
        final float[] fOrbitSpd   = new float[FISH_COUNT];
        final float[] fOrbitRad   = new float[FISH_COUNT];
        final float[] fOrbitY     = new float[FISH_COUNT];
        final float[] fSize       = new float[FISH_COUNT];
        final float[] fPhase      = new float[FISH_COUNT];
        final int[]   fColorKind  = new int[FISH_COUNT];
        final boolean[] fScattering = new boolean[FISH_COUNT];
        final int[]   fScatterAge = new int[FISH_COUNT];
        final int[]   fScatterMax = new int[FISH_COUNT];
        final Vec3[]  fScatterOrigin = new Vec3[FISH_COUNT];
        final Vec3[]  fScatterDir = new Vec3[FISH_COUNT];
        final int[]   fNextScatterTick = new int[FISH_COUNT];

        SolarApocalypseEffect(int sunId, Vec3 startSunPos, int duration, float sunRadius) {
            this.sunId = sunId;
            this.maxAge = Math.max(80, duration);
            this.sunRadius = Math.max(4.5f, sunRadius);
            this.prevPos = startSunPos;
            this.curPos = startSunPos;
            this.targetPos = startSunPos;

            Random r = new Random(sunId * 9187L + 1337L);
            for (int i = 0; i < CLOUD_COUNT; i++) {
                clAngle[i] = r.nextFloat() * (float) (Math.PI * 2.0);
                clPassPhase[i] = r.nextFloat();
                if (i < 8) {
                    // Внутренние пушистые солнечно-белые облака
                    clStorm[i] = false;
                    clDist[i] = sunRadius * (1.55f + r.nextFloat() * 0.72f);
                    clY[i] = (r.nextFloat() - 0.5f) * 8.5f;
                    clScale[i] = 2.6f + r.nextFloat() * 1.9f;
                    clSpeed[i] = (0.14f + r.nextFloat() * 0.14f) * (i % 2 == 0 ? 1f : -1f);
                } else if (i < 18) {
                    // Внешние тяжёлые грозовые тучи с молниями!
                    clStorm[i] = true;
                    clDist[i] = sunRadius * (2.15f + r.nextFloat() * 0.95f);
                    clY[i] = -6.2f + r.nextFloat() * 8.8f;
                    clScale[i] = 3.4f + r.nextFloat() * 2.4f;
                    clSpeed[i] = (0.09f + r.nextFloat() * 0.11f) * (i % 3 == 0 ? -1f : 1f);
                } else {
                    // Пролетающие мимо Солнца облака (иногда проплывают сквозь горизонт и тают!)
                    clStorm[i] = (i % 2 == 0);
                    clDist[i] = sunRadius * (1.35f + r.nextFloat() * 1.35f);
                    clY[i] = -5.0f + r.nextFloat() * 10.5f;
                    clScale[i] = 3.2f + r.nextFloat() * 2.2f;
                    clSpeed[i] = 0.09f + r.nextFloat() * 0.08f;
                }
            }

            for (int i = 0; i < FISH_COUNT; i++) {
                fOrbitAng[i] = (float) (i * (Math.PI * 2.0 / FISH_COUNT)) + r.nextFloat() * 0.4f;
                fOrbitSpd[i] = (0.48f + r.nextFloat() * 0.42f) * (i % 3 == 0 ? -1f : 1f);
                fOrbitRad[i] = sunRadius * (1.42f + r.nextFloat() * 1.25f);
                fOrbitY[i] = -5.5f + r.nextFloat() * 11.5f;
                fSize[i] = 1.65f + r.nextFloat() * 1.35f;
                fPhase[i] = r.nextFloat() * 6.28f;
                fColorKind[i] = i % 4; // 0=жемчужно-золотая, 1=небесно-голубая, 2=лавандовая, 3=серебристо-белая
                fScattering[i] = false;
                fNextScatterTick[i] = 28 + r.nextInt(140);
                fScatterOrigin[i] = startSunPos;
                fScatterDir[i] = new Vec3(1, 0, 0);
            }
        }

        void updateTarget(Vec3 newTarget, int signal) {
            this.targetPos = newTarget;
            if (signal == 2 && !finaleScatterTriggered) {
                finaleScatterTriggered = true;
                for (int i = 0; i < FISH_COUNT; i++) {
                    triggerFishScatter(i, curPos, age * 0.05f, true);
                }
            }
        }

        private Vec3 computeFishOrbitPos(int i, Vec3 sunC, float timeSec, float ease) {
            double ang = fOrbitAng[i] + timeSec * fOrbitSpd[i];
            double rad = fOrbitRad[i] * ease * (0.94 + 0.08 * Math.sin(timeSec * 0.9 + fPhase[i]));
            double yy = fOrbitY[i] * ease + Math.sin(timeSec * 1.65 + fPhase[i]) * 1.45;
            return sunC.add(Math.cos(ang) * rad, yy, Math.sin(ang) * rad);
        }

        private void triggerFishScatter(int i, Vec3 sunC, float approxTime, boolean radialBurst) {
            Vec3 pos = computeFishOrbitPos(i, sunC, approxTime, 1.0f);
            Vec3 out = pos.subtract(sunC);
            if (out.lengthSqr() < 1e-4) out = new Vec3(Math.cos(i), 0.1, Math.sin(i));
            out = out.normalize();
            double pitchJitter = (RNG.nextDouble() - 0.42) * (radialBurst ? 0.55 : 0.70);
            double yawJitter = (RNG.nextDouble() - 0.5) * (radialBurst ? 0.45 : 0.95);
            double ca = Math.cos(yawJitter), sa = Math.sin(yawJitter);
            Vec3 dir = new Vec3(out.x * ca - out.z * sa, out.y * 0.5 + pitchJitter, out.x * sa + out.z * ca).normalize();

            fScattering[i] = true;
            fScatterAge[i] = 0;
            fScatterMax[i] = radialBurst ? 28 : (38 + RNG.nextInt(26));
            fScatterOrigin[i] = pos.subtract(sunC); // смещение относительно Солнца
            fScatterDir[i] = dir;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = curPos;
            // Шёлковое плавное следование Солнца за игроком (0 рывков!)
            curPos = curPos.lerp(targetPos, 0.14);

            float approxTime = age * 0.05f;
            // Периодически отдельные облачные рыбы срываются с орбиты и разлетаются в разные стороны!
            for (int i = 0; i < FISH_COUNT; i++) {
                if (fScattering[i]) {
                    fScatterAge[i]++;
                    if (!finaleScatterTriggered && fScatterAge[i] >= fScatterMax[i]) {
                        fScattering[i] = false;
                        fNextScatterTick[i] = age + 55 + RNG.nextInt(110);
                    }
                } else if (!finaleScatterTriggered && age < maxAge - 34 && age >= fNextScatterTick[i]) {
                    triggerFishScatter(i, curPos, approxTime, false);
                }
            }

            // Мягкие золотые солнечные искры и грозовые брызги вокруг Солнца
            if (age < maxAge - 12 && age % 2 == 0) {
                for (int k = 0; k < 5; k++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double r = sunRadius * (0.9 + RNG.nextDouble() * 1.9);
                    double yy = (RNG.nextDouble() - 0.5) * 10.0;
                    boolean stormRain = (k == 4);
                    spawnEmber(curPos.add(Math.cos(a) * r, yy, Math.sin(a) * r),
                            new Vec3(0, stormRain ? -0.45 : 0.08, 0),
                            stormRain ? 0.12f : 0.18f, 24,
                            stormRain ? 0.50f : 1.00f, stormRain ? 0.88f : 0.90f, stormRain ? 1.00f : 0.42f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 sunC = prevPos.lerp(curPos, partialTick);
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 22.0f);
            float ease = 1f - (1f - open) * (1f - open) * (1f - open);
            float fade = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16.0f) : 1.0f;
            float env = ease * fade;

            float pulse = 1.0f + 0.03f * (float) Math.sin(timeSec * 3.2f);
            float novaBoost = cur > (maxAge - 20f) ? (1.0f + ((cur - (maxAge - 20f)) / 20.0f) * 1.25f) : 1.0f;
            float rSun = sunRadius * env * pulse * novaBoost;

            // 1. ИСПОЛИНСКОЕ СОЛНЦЕ (чёткое раскалённое ядро + кипящая фотосфера + широчайшая корона!)
            // Плотная золотисто-оранжевая фотосфера (beginTranslucent -> читается ярко и мощно даже днём!)
            VfxMeshBuilder.beginTranslucent(ModShaders.FIRE_PLASMA);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 0.92f, 16, 24, timeSec * 1.4f,
                    1.00f, 0.76f, 0.20f, 0.94f * fade);
            VfxMeshBuilder.endAdditive();

            // Ослепительное бело-золотое внутреннее ядро + многослойная солнечная корона + 2 кольца-астролябии!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 0.70f, 12, 18, -timeSec * 2.2f,
                    1.00f, 0.99f, 0.88f, 0.96f * fade);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 1.18f, 14, 20, timeSec * 1.8f,
                    1.00f, 0.86f, 0.32f, 0.62f * fade);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 1.48f, 12, 18, -timeSec * 1.1f,
                    1.00f, 0.72f, 0.22f, 0.28f * fade);
            VfxMeshBuilder.drawArmillarySphere(poseStack, sunC, sunRadius * 1.38f * env, timeSec * 0.55f,
                    1.00f, 0.90f, 0.44f, 0.52f * fade);
            VfxMeshBuilder.endAdditive();

            // 2. ОБЛАКА ВОКРУГ СОЛНЦА (10 грозовых туч + 8 золотых пушистых + 6 пролетающих мимо!)
            // 2a. Золотисто-белые освещённые Солнцем облака (ModShaders.CLOUD_FLUFF)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int i = 0; i < CLOUD_COUNT; i++) {
                if (clStorm[i]) continue;
                renderSingleCloud(poseStack, i, sunC, ease, fade, timeSec, false);
            }
            VfxMeshBuilder.endAdditive();

            // 2b. Тяжёлые тёмные грозовые тучи со вспышками молний внутри (ModShaders.STORM_CLOUD)
            VfxMeshBuilder.beginTranslucent(ModShaders.STORM_CLOUD);
            for (int i = 0; i < CLOUD_COUNT; i++) {
                if (!clStorm[i]) continue;
                renderSingleCloud(poseStack, i, sunC, ease, fade, timeSec, true);
            }
            VfxMeshBuilder.endAdditive();

            // 2c. Вспыхивающие зарницы между грозовыми тучами в кольце Солнца!
            if (((int) (timeSec * 5.5f)) % 2 == 0) {
                VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
                long seed = (long) (timeSec * 12.0f) + sunId * 17L;
                int sIdx = 8 + (int) (Math.abs(seed) % 9);
                int sNxt = (sIdx == 17) ? 8 : (sIdx + 1);
                Vec3 p1 = getOrbitCloudPos(sIdx, sunC, ease, timeSec);
                Vec3 p2 = getOrbitCloudPos(sNxt, sunC, ease, timeSec);
                VfxMeshBuilder.drawLightningBolt(poseStack, p1, p2, camPos, 0.28f * env, 9, seed,
                        0.52f, 0.94f, 1.00f, 0.86f * fade);
                VfxMeshBuilder.endAdditive();
            }

            // 3. СТАЯ ИЗ 16 ГРАЦИОЗНЫХ 3D ОБЛАЧНЫХ РЫБ (кружатся вокруг Солнца и разлетаются в стороны!)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            for (int i = 0; i < FISH_COUNT; i++) {
                Vec3 fPos;
                Vec3 fDir;
                float fAlpha = 0.94f * fade;
                float swimRate = fScattering[i] ? 10.5f : 5.8f;

                if (fScattering[i]) {
                    float sp = Math.min(1f, (fScatterAge[i] + partialTick) / Math.max(1f, (float) fScatterMax[i]));
                    float travel = sp * (finaleScatterTriggered ? 34.0f : 26.0f);
                    // Лёгкая плавная дуга в полёте
                    Vec3 side = fScatterDir[i].cross(new Vec3(0, 1, 0));
                    if (side.lengthSqr() < 1e-4) side = new Vec3(1, 0, 0);
                    else side = side.normalize();
                    double curve = Math.sin(sp * Math.PI * 2.0) * 1.45;
                    fPos = sunC.add(fScatterOrigin[i]).add(fScatterDir[i].scale(travel)).add(side.scale(curve));
                    fDir = fScatterDir[i];
                    fAlpha *= (sp > 0.65f ? Math.max(0f, 1f - (sp - 0.65f) / 0.35f) : 1.0f);
                } else {
                    fPos = computeFishOrbitPos(i, sunC, timeSec, ease);
                    Vec3 ahead = computeFishOrbitPos(i, sunC, timeSec + 0.08f, ease);
                    fDir = ahead.subtract(fPos);
                    // Плавное появление рыбы обратно на орбите после разлёта
                    if (age > 30 && fNextScatterTick[i] - age > 40) {
                        fAlpha *= Math.min(1f, ease);
                    }
                }

                float fr, fg, fb;
                switch (fColorKind[i]) {
                    case 0 -> { fr = 1.00f; fg = 0.94f; fb = 0.72f; } // жемчужно-золотая
                    case 1 -> { fr = 0.76f; fg = 0.94f; fb = 1.00f; } // небесно-голубая
                    case 2 -> { fr = 0.90f; fg = 0.84f; fb = 1.00f; } // нежно-лавандовая
                    default -> { fr = 0.98f; fg = 0.98f; fb = 1.00f; } // чисто-облачная белая
                }

                VfxMeshBuilder.drawCloudFish3D(poseStack, fPos, fDir, fSize[i] * env,
                        timeSec * swimRate + fPhase[i], fr, fg, fb, fAlpha);
            }
            VfxMeshBuilder.endAdditive();

            // 4. Мягкий широкий золотистый ореол Солнца далеко внизу под ним (лёгкий акцент без спама!)
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, sunC.add(0, -sunRadius * 0.15, 0), new Vec3(0, 1, 0),
                    sunRadius * 1.85f * env, timeSec * 0.25f, 1.00f, 0.88f, 0.42f, 0.34f * fade);
            VfxMeshBuilder.endAdditive();
        }

        private Vec3 getOrbitCloudPos(int i, Vec3 sunC, float ease, float timeSec) {
            double ang = clAngle[i] + timeSec * clSpeed[i];
            double dist = clDist[i] * ease;
            double yy = clY[i] * ease + Math.sin(timeSec * 0.9 + i * 1.7) * 0.65;
            return sunC.add(Math.cos(ang) * dist, yy, Math.sin(ang) * dist);
        }

        private void renderSingleCloud(PoseStack poseStack, int i, Vec3 sunC, float ease, float fade, float timeSec, boolean storm) {
            Vec3 cp;
            float localFade = fade;
            if (i < 18) {
                cp = getOrbitCloudPos(i, sunC, ease, timeSec);
            } else {
                // Пролетающие мимо Солнца облака (цикл 0..1 -> плавно выплывают, проходят рядом и исчезают!)
                float cycle = (clPassPhase[i] + timeSec * clSpeed[i]) % 1.0f;
                float passFade = (float) Math.sin(cycle * Math.PI);
                localFade *= passFade;
                double windAng = clAngle[i];
                Vec3 windDir = new Vec3(Math.cos(windAng), 0, Math.sin(windAng));
                Vec3 windSide = new Vec3(-Math.sin(windAng), 0, Math.cos(windAng));
                double along = (cycle - 0.5) * (sunRadius * 7.2);
                double lateral = ((i % 2 == 0) ? 1.0 : -1.0) * clDist[i] * 0.72;
                cp = sunC.add(windDir.scale(along)).add(windSide.scale(lateral)).add(0, clY[i] * ease, 0);
            }

            float sc = clScale[i] * ease * fade;
            if (sc <= 0.1f || localFade <= 0.02f) return;

            if (storm) {
                VfxMeshBuilder.drawCloudCluster(poseStack, cp, sc, sc * 0.52f, sc,
                        4, timeSec * 0.85f, i * 3.1f + sunId, 0.84f, 0.88f, 1.00f, 0.92f * localFade);
            } else {
                VfxMeshBuilder.drawCloudCluster(poseStack, cp, sc, sc * 0.48f, sc,
                        4, timeSec * 0.65f, i * 2.3f + sunId, 1.00f, 0.95f, 0.84f, 0.88f * localFade);
            }
        }
    }

    // 9B. СЕРВЕРНАЯ РАЗЛЕТАЮЩАЯСЯ 3D ОБЛАЧНАЯ РЫБА (летит от Солнца в разные стороны со шлейфом сияющего тумана!)
    private static class CloudFishProjectileEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final float phase;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        CloudFishProjectileEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
            this.phase = RNG.nextFloat() * 6.28f;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 11) trail.remove(0);
            if (age % 2 == 0) {
                boolean gold = (age % 4 == 0);
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.45, (RNG.nextDouble() - 0.5) * 0.45, (RNG.nextDouble() - 0.5) * 0.45),
                        vel.scale(-0.06).add(0, 0.02, 0), 0.12f, 14,
                        gold ? 1.00f : 0.72f, gold ? 0.94f : 0.94f, gold ? 0.56f : 1.00f);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 30;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = (age + partialTick) / 30.0f;
            float fade = t > 0.70f ? Math.max(0f, 1f - (t - 0.70f) / 0.30f) : 1.0f;

            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCloudFish3D(poseStack, cur, dir, scale * 1.15f,
                    timeSec * 12.0f + phase, 1.00f, 0.95f, 0.78f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();

            if (trail.size() >= 2) {
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.26f * scale * fade,
                        0.84f, 0.94f, 1.00f, 0.72f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 10. СХОДЯЩАЯ С НЕБЕС ТИТАНИЧЕСКАЯ МОЛНИЯ (окно захвата 1.2с — можно схватить [Shift]/[ПКМ]!)
    private static class DescendingSkyBoltEffect implements VfxEffect {
        final Vec3 skyTop, groundTarget;
        final int maxAge;
        final long seed;
        int age = 0;

        DescendingSkyBoltEffect(Vec3 skyTop, Vec3 groundTarget, int duration) {
            this.skyTop = skyTop; this.groundTarget = groundTarget;
            this.maxAge = Math.max(12, duration); this.seed = RNG.nextLong();
        }

        @Override
        public boolean tick() {
            age++;
            float p = Math.min(1f, age / (float) maxAge);
            Vec3 tip = skyTop.lerp(groundTarget, 0.12 + p * 0.72);
            for (int i = 0; i < 3; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                spawnEmber(tip.add(Math.cos(a) * 1.1, (RNG.nextDouble() - 0.5) * 1.2, Math.sin(a) * 1.1),
                        new Vec3(Math.cos(a) * 0.08, -0.10, Math.sin(a) * 0.08), 0.16f, 12,
                        i == 0 ? 1.00f : 0.50f, i == 0 ? 0.92f : 0.94f, i == 0 ? 0.42f : 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float p = Math.min(1f, cur / maxAge);
            float ease = p * p * (3f - 2f * p);
            Vec3 curTip = skyTop.lerp(groundTarget, 0.12 + ease * 0.72);
            long dynSeed = seed + (age / 2);

            // Огромный спускающийся с неба зигзаг молнии (нарастает в толщине по мере падения!)
            float thick = 0.36f + p * 0.32f;
            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            VfxMeshBuilder.drawLightningBolt(poseStack, skyTop, curTip, camPos, thick, 14, dynSeed,
                    0.46f, 0.92f, 1.00f, 0.92f);
            VfxMeshBuilder.drawLightningBolt(poseStack, skyTop, curTip, camPos, thick * 0.48f, 14, dynSeed,
                    1.00f, 0.96f, 0.74f, 0.98f);
            VfxMeshBuilder.endAdditive();

            // Яркая золотисто-циановая сфера-наконечник на острие сходящей молнии + кольцо предупреждения на земле!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, curTip, 0.65f + p * 0.45f, 8, 12, timeSec * 4.5f,
                    1.00f, 0.92f, 0.48f, 0.92f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, groundTarget.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    5.2f * (1.0f - p * 0.45f), timeSec * 3.8f, 1.00f, 0.90f, 0.44f, 0.78f * p);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 11. ТИТАНИЧЕСКАЯ НЕБЕСНАЯ МОЛНИЯ (ГИГАНТСКИЙ 26-МЕТРОВЫЙ СТОЛП-РАЗРЯД + 5 ОГРОМНЫХ ВЕТВЕЙ + 2 УДАРНЫХ КОЛЬЦА!)
    private static class TitanicLightningEffect implements VfxEffect {
        final Vec3 skyTop, ground; final float scale; final long seed; int age = 0;
        static final int MAX_AGE = 20;

        TitanicLightningEffect(Vec3 skyTop, Vec3 ground, float scale) {
            this.skyTop = skyTop; this.ground = ground; this.scale = scale; this.seed = RNG.nextLong();
            for (int i = 0; i < 64; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = (0.18 + RNG.nextDouble() * 0.48) * Math.min(1.6, scale * 0.7);
                boolean gold = (i % 2 == 0);
                spawnEmber(ground.add(0, 0.35, 0), new Vec3(Math.cos(a) * sp, 0.22 + RNG.nextDouble() * 0.42, Math.sin(a) * sp),
                        0.18f, 18 + RNG.nextInt(14),
                        gold ? 1.00f : 0.46f, gold ? 0.92f : 0.94f, gold ? 0.42f : 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / MAX_AGE;
            float fade = Math.max(0f, 1f - t * t);
            long dynSeed = seed + (age / 2);

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            // 1. Внешняя колоссальная электрическая аура-столп!
            VfxMeshBuilder.drawLightningBolt(poseStack, skyTop, ground, camPos, 0.95f * fade, 18, dynSeed,
                    0.42f, 0.90f, 1.00f, 0.88f * fade);
            // 2. Мощный золотистый средний слой!
            VfxMeshBuilder.drawLightningBolt(poseStack, skyTop, ground, camPos, 0.54f * fade, 18, dynSeed + 7L,
                    1.00f, 0.92f, 0.48f, 0.95f * fade);
            // 3. Ослепительное белое ядро титанической молнии!
            VfxMeshBuilder.drawLightningBolt(poseStack, skyTop, ground, camPos, 0.28f * fade, 18, dynSeed,
                    1.00f, 1.00f, 0.96f, fade);

            // 4. ПЯТЬ огромных разветвляющихся боковых молний от неба к земле!
            for (int b = 0; b < 5; b++) {
                double frac = 0.16 + b * 0.16;
                Vec3 mid = skyTop.lerp(ground, frac);
                double ang = (seed % 360) * 0.0174 + b * 1.38;
                double reach = 4.2 + (b % 2) * 2.4;
                Vec3 branchEnd = mid.add(Math.cos(ang) * reach, -6.2 - (b % 3) * 1.8, Math.sin(ang) * reach);
                VfxMeshBuilder.drawLightningBolt(poseStack, mid, branchEnd, camPos, 0.26f * fade, 9, dynSeed + b * 43L,
                        b % 2 == 0 ? 1.00f : 0.48f, b % 2 == 0 ? 0.90f : 0.94f, b % 2 == 0 ? 0.42f : 1.00f, 0.90f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 5. Ослепительная вспышка-столп и 2 гигантских ударных кольца в эпицентре!
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, ground.add(0, 0.8, 0), (1.2f + 2.8f * t) * fade, 10, 14, timeSec * 4f,
                    1.00f, 0.95f, 0.72f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, ground.add(0, 0.10, 0), new Vec3(0, 1, 0),
                    1.2f + 6.8f * t, timeSec * 3.2f, 1.00f, 0.90f, 0.42f, 0.94f * fade);
            VfxMeshBuilder.drawMagicRing(poseStack, ground.add(0, 0.18, 0), new Vec3(0, 1, 0),
                    0.8f + 4.4f * t, -timeSec * 4.8f, 0.46f, 0.94f, 1.00f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 12. МЕТНУТАЯ ИГРОКОМ ГИГАНТСКАЯ МОЛНИЯ — летящее со страшной скоростью 6-метровое копьё молнии со шлейфом!
    private static class ThrownGiantLightningEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final long seed;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        ThrownGiantLightningEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale; this.seed = RNG.nextLong();
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 10) trail.remove(0);
            for (int i = 0; i < 4; i++) {
                boolean gold = (i % 2 == 0);
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 1.2, (RNG.nextDouble() - 0.5) * 1.2, (RNG.nextDouble() - 0.5) * 1.2),
                        vel.scale(-0.08), 0.16f, 12,
                        gold ? 1.00f : 0.48f, gold ? 0.92f : 0.94f, gold ? 0.44f : 1.00f);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 17;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 17f);
            Vec3 tail = cur.subtract(dir.scale(6.2));
            Vec3 tip  = cur.add(dir.scale(1.6));
            long dynSeed = seed + age * 13L;

            VfxMeshBuilder.beginAdditive(ModShaders.LIGHTNING_ARC);
            VfxMeshBuilder.drawLightningBolt(poseStack, tail, tip, camPos, 0.52f * fade, 12, dynSeed,
                    0.46f, 0.92f, 1.00f, 0.95f * fade);
            VfxMeshBuilder.drawLightningBolt(poseStack, tail, tip, camPos, 0.25f * fade, 12, dynSeed,
                    1.00f, 0.96f, 0.72f, fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.48f * fade, 1.00f, 0.90f, 0.44f, 0.80f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 0.55f * fade, 8, 10, timeSec * 5f,
                    1.00f, 0.96f, 0.76f, 0.92f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // AWAKENED ICE SCHOOL 3D VFX (v0.38.0 — COLOSSAL TRANSLUCENT ICE AGE!)
    // =========================================================================

    // 1. РИТУАЛ ПРОБУЖДЕНИЯ ШКОЛЫ ЛЬДА (6 прозрачных 8-м пик + снежинка + свет!)
    private static class IceAwakeningRitualEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float scale; int age = 0;

        IceAwakeningRitualEffect(Vec3 center, int duration, float scale) {
            this.center = center; this.maxAge = Math.max(40, duration); this.scale = scale;
            for (int i = 0; i < 48; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.5 + RNG.nextDouble() * 4.2;
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(0, 0.20 + RNG.nextDouble() * 0.24, 0), 0.14f, 34, 0.90f, 0.98f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 10f);
            float ease = 1f - (1f - rise) * (1f - rise);
            float fade = cur > (maxAge - 16f) ? Math.max(0f, 1f - (cur - (maxAge - 16f)) / 16f) : 1.0f;
            float env = ease * fade;

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            for (int k = 0; k < 6; k++) {
                double a = k * (Math.PI / 3.0) + timeSec * 0.22;
                Vec3 pb = center.add(Math.cos(a) * 3.0 * scale * ease, -0.3, Math.sin(a) * 3.0 * scale * ease);
                Vec3 axis = new Vec3(-Math.cos(a) * 0.20, 1.0, -Math.sin(a) * 0.20).normalize();
                VfxMeshBuilder.drawClearIcePike3D(poseStack, pb, axis, 6.2f * scale * env,
                        0.68f * scale, 0.42f * scale, 5, (float) a, 0.94f, 0.99f, 1.00f, 0.98f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    4.0f * scale * ease, timeSec * 0.75f, 0.78f, 0.98f, 1.00f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 2. «ПЕЧАТЬ ХОЛОДА» — стремительное прозрачное хрустальное копьё!
    private static class FrostSealSpearEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        FrostSealSpearEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : vel.normalize();
            this.scale = scale;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 9) trail.remove(0);
            for (int i = 0; i < 2; i++) {
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 0.35, (RNG.nextDouble() - 0.5) * 0.35, (RNG.nextDouble() - 0.5) * 0.35),
                        vel.scale(-0.06), 0.12f, 12, 0.92f, 0.99f, 1.00f);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 14;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0f, 1f - (age + partialTick) / 14f);

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawClearIcePike3D(poseStack, cur.subtract(dir.scale(1.8 * scale)), dir,
                    3.8f * scale, 0.24f * scale, 0.30f * scale, 6, timeSec * 10f, 0.96f, 1.00f, 1.00f, 1.00f * fade);
            VfxMeshBuilder.endAdditive();

            if (trail.size() >= 2) {
                VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.26f * scale * fade, 0.82f, 0.98f, 1.00f, 0.78f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 3. «ЛЕДЯНОЕ ДРЕВО ПЕЧАТИ» — 10-м прозрачное Ледяное Древо, вырастающее из 12 пик и копий (с дрожью перед расколом!)
    private static class FrostSealTreeEffect implements VfxEffect {
        final Vec3 base; final float seed; final int maxAge; final float height; int age = 0;

        FrostSealTreeEffect(Vec3 base, float seed, int duration, float height) {
            this.base = base; this.seed = seed; this.maxAge = Math.max(30, duration); this.height = height;
            for (int i = 0; i < 28; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.5 + RNG.nextDouble() * 2.8;
                spawnEmber(base.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(Math.cos(a) * 0.08, 0.18 + RNG.nextDouble() * 0.22, Math.sin(a) * 0.08),
                        0.13f, 22, 0.94f, 0.99f, 1.00f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 4 && age % 3 == 0) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 1.0 + RNG.nextDouble() * (height * 0.44);
                spawnEmber(base.add(Math.cos(a) * r, height * 0.68 + RNG.nextDouble() * 1.8, Math.sin(a) * r),
                        new Vec3(0, -0.04, 0), 0.12f, 26, 0.95f, 0.99f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float grow = Math.min(1.0f, cur / 22.0f);
            Vec3 drawBase = base;
            float alpha = 1.0f;
            float crackGlow = 0.0f;
            if (cur > maxAge - 14f) {
                crackGlow = (cur - (maxAge - 14f)) / 14.0f;
                float shake = crackGlow * 0.14f;
                drawBase = base.add(Math.sin(timeSec * 58.0) * shake, 0, Math.cos(timeSec * 52.0) * shake);
                if (cur > maxAge - 3f) alpha = Math.max(0f, (maxAge - cur) / 3.0f);
            }

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, base.add(0, 0.06, 0), new Vec3(0, 1, 0),
                    (3.2f + crackGlow * 1.0f) * Math.min(1f, grow * 1.8f), seed + timeSec * 0.12f,
                    0.82f + crackGlow * 0.18f, 0.98f, 1.00f, (0.68f + crackGlow * 0.30f) * alpha);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawIceSealTree3D(poseStack, drawBase, height, grow, timeSec, seed,
                    0.92f + crackGlow * 0.08f, 0.98f, 1.00f, 1.00f * alpha);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 4. РАСКОЛ ЛЬДА — фонтан вращающихся прозрачных 3D-осколков льда!
    private static class IceTreeShatterEffect implements VfxEffect {
        final Vec3 center; final boolean heavy; final float scale, seed; int age = 0;

        IceTreeShatterEffect(Vec3 center, boolean heavy, float scale) {
            this.center = center; this.heavy = heavy; this.scale = scale; this.seed = RNG.nextFloat() * 10f;
            int cnt = Math.min(80, (int) (30 * scale));
            for (int i = 0; i < cnt; i++) {
                double th = RNG.nextDouble() * Math.PI * 2.0, ph = (RNG.nextDouble() - 0.10) * Math.PI;
                double spd = (0.18 + RNG.nextDouble() * 0.42) * Math.min(2.2, scale * 0.85);
                spawnEmber(center.add(0, RNG.nextDouble() * 2.0, 0),
                        new Vec3(Math.cos(th) * Math.cos(ph) * spd, Math.abs(Math.sin(ph)) * spd + 0.18, Math.sin(th) * Math.cos(ph) * spd),
                        0.15f, 18 + RNG.nextInt(14), 0.94f, 0.99f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < 28; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / 28f;
            float expand = 1f - (1f - t) * (1f - t);
            float fade = Math.max(0f, 1f - t * t);

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            int splinters = heavy ? 18 : 9;
            for (int i = 0; i < splinters; i++) {
                double a = seed + i * (Math.PI * 2.0 / splinters);
                double rad = (0.4 + 3.4 * expand) * Math.min(3.2, scale);
                double arcY = (0.8 + (i % 3) * 1.1) + Math.sin(t * Math.PI) * (2.4 + (i % 2) * 1.4) * Math.min(2.2, scale * 0.85);
                Vec3 dir = new Vec3(Math.cos(a), 0.60 - t * 1.25, Math.sin(a)).normalize();
                Vec3 p = center.add(Math.cos(a) * rad, arcY, Math.sin(a) * rad);
                float len = (1.6f + (i % 3) * 0.6f) * Math.min(2.2f, scale * 0.72f);
                float br = 0.24f * Math.min(2.2f, scale * 0.72f);
                VfxMeshBuilder.drawClearIcePike3D(poseStack, p, dir, len, br, br * 0.8f,
                        5, timeSec * 10f + i, 0.96f, 1.00f, 1.00f, 0.98f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, center.add(0, -0.25, 0), new Vec3(0, 1, 0),
                    (1.2f + 2.8f * expand) * scale, timeSec * 1.2f, 0.82f, 0.98f, 1.00f, 0.78f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 5. «ХРЕБЕТ ЛЕДНИКА» — исполинский наклонный кластер прозрачных ледяных пик (от 4.5 до 12.3 м!)
    private static class GlacierRidgeSpireEffect implements VfxEffect {
        final Vec3 base, dir; final float height, width, seed; int age = 0;
        static final int MAX_AGE = 86;

        GlacierRidgeSpireEffect(Vec3 base, Vec3 flatDir, float height, float width) {
            this.base = base;
            Vec3 f = new Vec3(flatDir.x, 0, flatDir.z);
            this.dir = f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
            this.height = height; this.width = width; this.seed = RNG.nextFloat() * 10f;
            for (int i = 0; i < 16; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.22;
                spawnEmber(base.add(0, 0.25, 0), new Vec3(Math.cos(a) * sp, 0.22 + RNG.nextDouble() * 0.28, Math.sin(a) * sp),
                        0.14f, 18, 0.94f, 0.99f, 1.00f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1f, cur / 6.0f);
            float ease = 1f - (1f - rise) * (1f - rise) * (1f - rise);
            float sink = cur > (MAX_AGE - 14f) ? Math.max(0f, 1f - (cur - (MAX_AGE - 14f)) / 14f) : 1.0f;
            float yOff = -height * 0.55f * (1f - ease) - height * 0.35f * (1f - sink);

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawGlacierSpireCluster3D(poseStack, base.add(0, yOff, 0),
                    dir.scale(0.32), height * ease, width, seed, 1.00f * sink);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostSnowflake(poseStack, base.add(0, 0.06, 0), new Vec3(0, 1, 0),
                    width * 1.45f * ease, seed, 0.80f, 0.98f, 1.00f, 0.62f * sink);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 6. «КОНУС ХОЛОДА» (v0.42.0: 26 БЛ., 86° — 100% СПЛОШНОЙ 3-СЛОЙНЫЙ ЛЕДЯНОЙ ПОЛ + 44 ХРУСТАЛЬНЫХ ПЛИТКИ + 20 ПИК!)
    private static class ConeOfColdEffect implements VfxEffect {
        final Vec3 origin, dir, right;
        final int maxAge;
        final float range;
        static final float HALF_ANGLE = (float) Math.toRadians(43.0);
        static final int RINGS = 18;
        static final int SLICES = 28;
        final float[][] gridY = new float[RINGS + 1][SLICES + 1];

        static final int FACETS = 44;
        final double[] fAng = new double[FACETS];
        final double[] fDist = new double[FACETS];
        final float[] fRad = new float[FACETS];
        final float[] fYaw = new float[FACETS];
        final float[] fY = new float[FACETS];
        int age = 0;

        ConeOfColdEffect(Vec3 origin, Vec3 flatDir, int duration, float range) {
            this.origin = origin;
            Vec3 f = new Vec3(flatDir.x, 0, flatDir.z);
            this.dir = f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
            this.right = this.dir.cross(new Vec3(0, 1, 0)).normalize();
            this.maxAge = Math.max(50, duration);
            this.range = range;

            // Надёжное локальное сканирование высоты пола (работает на плоском мире, под крышей и на холмах!)
            Minecraft mc = Minecraft.getInstance();
            for (int ri = 0; ri <= RINGS; ri++) {
                float rf = (float) ri / (float) RINGS;
                double d = 0.2 + rf * (range - 0.2);
                for (int ai = 0; ai <= SLICES; ai++) {
                    float af = (float) ai / (float) SLICES;
                    double ang = (af * 2.0 - 1.0) * HALF_ANGLE;
                    double wx = origin.x + (dir.x * Math.cos(ang) + right.x * Math.sin(ang)) * d;
                    double wz = origin.z + (dir.z * Math.cos(ang) + right.z * Math.sin(ang)) * d;
                    gridY[ri][ai] = sampleLocalFloorY(mc, wx, wz, (float) origin.y);
                }
            }

            // 44 плотно перекрывающиеся хрустальные плитки поверх сплошного ледяного пола (эффект гранёного льда!)
            Random r = new Random((long) (origin.x * 53 + origin.z * 97) + 420L);
            for (int i = 0; i < FACETS; i++) {
                double af = r.nextDouble();
                fAng[i] = (af * 2.0 - 1.0) * (HALF_ANGLE * 0.94);
                fDist[i] = 1.4 + Math.sqrt(r.nextDouble()) * (range - 1.8);
                fRad[i] = 1.95f + r.nextFloat() * 1.85f;
                fYaw[i] = r.nextFloat() * 6.28318f;
                double wx = origin.x + (dir.x * Math.cos(fAng[i]) + right.x * Math.sin(fAng[i])) * fDist[i];
                double wz = origin.z + (dir.z * Math.cos(fAng[i]) + right.z * Math.sin(fAng[i])) * fDist[i];
                fY[i] = sampleLocalFloorY(mc, wx, wz, (float) origin.y);
            }

            for (int i = 0; i < 72; i++) {
                double a = (RNG.nextDouble() - 0.5) * (HALF_ANGLE * 2.0);
                Vec3 rd = dir.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
                double spd = 0.55 + RNG.nextDouble() * 1.15;
                spawnEmber(origin.add(rd.scale(0.9)).add(0, 0.7 + RNG.nextDouble() * 1.2, 0),
                        rd.scale(spd).add(0, (RNG.nextDouble() - 0.35) * 0.14, 0),
                        0.17f, 20 + RNG.nextInt(14), i % 2 == 0 ? 0.94f : 0.76f, 0.99f, 1.00f);
            }
        }

        private static float sampleLocalFloorY(Minecraft mc, double wx, double wz, float fallbackY) {
            if (mc.level == null) return fallbackY;
            int bx = (int) Math.floor(wx);
            int bz = (int) Math.floor(wz);
            int baseY = (int) Math.floor(fallbackY);
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos below = new BlockPos(bx, baseY + dy - 1, bz);
                BlockPos at = new BlockPos(bx, baseY + dy, bz);
                if (!mc.level.getBlockState(below).getCollisionShape(mc.level, below).isEmpty()
                        && mc.level.getBlockState(at).getCollisionShape(mc.level, at).isEmpty()) {
                    return (float) (baseY + dy);
                }
            }
            return fallbackY;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < 26) {
                for (int i = 0; i < 6; i++) {
                    double a = (RNG.nextDouble() - 0.5) * (HALF_ANGLE * 2.0);
                    Vec3 rd = dir.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
                    double spd = 0.75 + RNG.nextDouble() * 1.05;
                    spawnEmber(origin.add(rd.scale(0.8)).add(0, 0.85, 0), rd.scale(spd), 0.16f, 18, 0.94f, 0.99f, 1.00f);
                }
            } else if (age < maxAge - 16 && age % 2 == 0) {
                double a = (RNG.nextDouble() - 0.5) * (HALF_ANGLE * 1.92);
                double d = 1.5 + Math.sqrt(RNG.nextDouble()) * (range - 1.5);
                Vec3 rd = dir.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
                spawnEmber(origin.add(rd.scale(d)).add(0, 0.28, 0), new Vec3(0, 0.045, 0), 0.12f, 24, 0.95f, 0.99f, 1.00f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float spread = Math.min(1.0f, cur / 12.0f);
            float spreadEase = 1.0f - (1.0f - spread) * (1.0f - spread);
            float fade = cur > (maxAge - 20.0f) ? Math.max(0.0f, (maxAge - cur) / 20.0f) : 1.0f;
            float curReach = range * spreadEase;

            // 1. Слой А: 100% ГАРАНТИРОВАННАЯ сплошная морозно-белая корка (POSITION_COLOR -> ноль просветов травы!)
            VfxMeshBuilder.drawSolidIceConeFloorBase3D(poseStack, origin, dir, curReach, range, HALF_ANGLE,
                    RINGS, SLICES, gridY, 0.08f, 0.84f * fade);

            // 2. Слой Б: Сверкающая хрустальная глазурь с трещинами и Френелем (UV строго [0..1]!)
            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawSolidIceConeFloor3D(poseStack, origin, dir, curReach, range, HALF_ANGLE,
                    RINGS, SLICES, gridY, 0.12f, 0.92f, 0.99f, 1.00f, 0.72f * fade);

            // 3. Слой В: 44 перекрывающиеся гранёные шестиугольные плитки льда поверх глазури (живой рельеф льда!)
            for (int i = 0; i < FACETS; i++) {
                if (fDist[i] > curReach) continue;
                float pop = Math.min(1.0f, (float) ((curReach - fDist[i]) / 2.2) + 0.15f);
                Vec3 rd = dir.scale(Math.cos(fAng[i])).add(right.scale(Math.sin(fAng[i])));
                Vec3 tp = new Vec3(origin.x + rd.x * fDist[i], fY[i] + 0.15f, origin.z + rd.z * fDist[i]);
                VfxMeshBuilder.drawHexIceTile(poseStack, tp, fRad[i] * pop, 0.08f,
                        fYaw[i], 0.0f, 0.90f, 0.98f, 1.00f, 0.86f * fade);
            }

            // 20 острых прозрачных пик инея по внешнему краю 26-блокового конуса!
            if (curReach > 4.0f) {
                for (int k = 0; k < 20; k++) {
                    float af = ((float) k + 0.5f) / 20.0f;
                    double ang = (af * 2.0 - 1.0) * HALF_ANGLE * 0.95;
                    double d = curReach * (0.88 + (k % 3) * 0.05);
                    Vec3 rd = dir.scale(Math.cos(ang)).add(right.scale(Math.sin(ang)));
                    int ai = Math.min(SLICES, Math.round(af * SLICES));
                    int ri = Math.min(RINGS, Math.round(spreadEase * RINGS));
                    Vec3 sp = new Vec3(origin.x + rd.x * d, gridY[ri][ai] - 0.04f, origin.z + rd.z * d);
                    Vec3 axis = rd.scale(0.32).add(0, 1.0, 0).normalize();
                    VfxMeshBuilder.drawClearIcePike3D(poseStack, sp, axis, (1.55f + (k % 3) * 0.70f) * fade,
                            0.30f, 0.15f, 5, (float) ang, 0.96f, 1.00f, 1.00f, 0.96f * fade);
                }
            }
            VfxMeshBuilder.endAdditive();

            // 4. Колоссальный вырывающийся объёмный конус ледяного дыхания (26 бл., первые 28 тиков!)
            if (cur < 28.0f) {
                float bf = 1.0f - (cur / 28.0f);
                VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
                Vec3 tip = origin.add(0, 1.15, 0);
                Vec3 end = origin.add(dir.scale(curReach)).add(0, 1.55, 0);
                VfxMeshBuilder.drawSunbeamCone(poseStack, tip, end, 0.42f, curReach * 0.72f,
                        timeSec * 3.8f, 0.80f, 0.98f, 1.00f, 0.64f * bf);
                VfxMeshBuilder.drawSunbeamCone(poseStack, tip, end, 0.20f, curReach * 0.40f,
                        -timeSec * 5.2f, 0.96f, 1.00f, 1.00f, 0.80f * bf);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
                for (int k = 0; k < 8; k++) {
                    double frac = 0.16 + k * 0.11;
                    if (frac > spreadEase) continue;
                    double a = Math.sin(timeSec * 4.2 + k * 1.9) * (HALF_ANGLE * 0.55);
                    Vec3 rd = dir.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
                    Vec3 cp = origin.add(rd.scale(range * frac)).add(0, 1.1, 0);
                    float cr = (float) (1.6 + frac * 4.6);
                    VfxMeshBuilder.drawCloudPuff(poseStack, cp, cr, 1.35f, cr, timeSec * 1.4f, k * 2.1f,
                            0.90f, 0.98f, 1.00f, 0.58f * bf);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 6B. ЛЕДЯНЫЕ ОКОВЫ НА НОГАХ ВРАГА (для «Конуса Холода» и «Короны Северного Сияния»!)
    private static class FrostFootLockEffect implements VfxEffect {
        final Vec3 base; final int maxAge; final float width; int age = 0;

        FrostFootLockEffect(Vec3 base, int duration, float width) {
            this.base = base; this.maxAge = Math.max(20, duration); this.width = width;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float env = Math.max(0f, Math.min(Math.min(1f, cur / 4f), Math.min(1f, (maxAge - cur) / 8f)));
            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawHexIceTile(poseStack, base.add(0, 0.08, 0), width * 0.95f * env, 0.22f, 0.2f, 0f,
                    0.92f, 0.99f, 1.00f, 0.96f * env);
            for (int k = 0; k < 6; k++) {
                double a = k * (Math.PI / 3.0) + 0.3;
                Vec3 pb = base.add(Math.cos(a) * width * 0.62, -0.05, Math.sin(a) * width * 0.62);
                Vec3 axis = new Vec3(-Math.cos(a) * 0.36, 1.0, -Math.sin(a) * 0.36).normalize();
                VfxMeshBuilder.drawClearIcePike3D(poseStack, pb, axis, (0.95f + (k % 2) * 0.35f) * env,
                        0.18f, 0.10f, 5, (float) a, 0.96f, 1.00f, 1.00f, 0.98f * env);
            }
            VfxMeshBuilder.endAdditive();
        }
    }

    private static void updateBlizzardTornado(int vfxId, Vec3 newPos) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof BlizzardTornadoEffect bt && bt.vfxId == vfxId) {
                bt.targetPos = newPos;
                return;
            }
        }
    }

    // 7. «СНЕЖНЫЙ СМЕРЧ» (v0.41.0): ИСПОЛИНСКИЙ 28-М СНЕЖНЫЙ ТОРНАДО, ПЛАВНО ПОЛЗУЩИЙ ЗА ВЗГЛЯДОМ!
    private static class BlizzardTornadoEffect implements VfxEffect {
        final int vfxId, maxAge;
        final float height;
        Vec3 prevPos, curPos, targetPos;
        int age = 0;

        static final int DEBRIS_COUNT = 20;
        final float[] dPhase = new float[DEBRIS_COUNT];
        final float[] dSpeed = new float[DEBRIS_COUNT];
        final float[] dSize = new float[DEBRIS_COUNT];
        final float[] dRoll = new float[DEBRIS_COUNT];
        final float[] dHOff = new float[DEBRIS_COUNT];

        BlizzardTornadoEffect(int vfxId, Vec3 startPos, int duration, float height) {
            this.vfxId = vfxId;
            this.maxAge = Math.max(60, duration);
            this.height = Math.max(18.0f, height);
            this.prevPos = startPos;
            this.curPos = startPos;
            this.targetPos = startPos;

            Random r = new Random(vfxId * 7919L + 2026L);
            for (int i = 0; i < DEBRIS_COUNT; i++) {
                dPhase[i] = r.nextFloat() * 6.28318f;
                dSpeed[i] = 2.6f + r.nextFloat() * 2.4f;
                dSize[i] = 1.15f + r.nextFloat() * 1.45f;
                dRoll[i] = r.nextFloat() * 6.28318f;
                dHOff[i] = r.nextFloat();
            }
        }

        private Vec3 spineAt(Vec3 base, float t, float swayAmp, float timeSec) {
            float sw = swayAmp * t * (1.0f - 0.15f * t);
            return new Vec3(
                    base.x + Math.sin(t * 3.2 - timeSec * 0.85) * sw,
                    base.y + t * height,
                    base.z + Math.cos(t * 2.7 - timeSec * 0.65) * sw
            );
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = curPos;
            curPos = curPos.lerp(targetPos, 0.24);

            if (age < maxAge - 14) {
                // Густая вьюга: 10 вихрящихся снежинок каждый тик по всей высоте исполинского смерча!
                for (int i = 0; i < 10; i++) {
                    float f = RNG.nextFloat();
                    double rad = (2.8 + Math.pow(f, 1.45) * 10.5) * (0.85 + RNG.nextDouble() * 0.35);
                    double ang = RNG.nextDouble() * Math.PI * 2.0;
                    double tx = -Math.sin(ang) * (0.45 + f * 0.35);
                    double tz = Math.cos(ang) * (0.45 + f * 0.35);
                    Vec3 sp = curPos.add(Math.cos(ang) * rad, f * height, Math.sin(ang) * rad);
                    boolean bright = (i % 3 != 0);
                    spawnEmber(sp, new Vec3(tx, 0.26 + RNG.nextDouble() * 0.22, tz),
                            bright ? 0.16f : 0.13f, 20 + RNG.nextInt(14),
                            bright ? 0.96f : 0.72f, bright ? 0.99f : 0.94f, 1.00f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 base = prevPos.lerp(curPos, partialTick);
            float cur = age + partialTick;
            float open = Math.min(1.0f, cur / 18.0f);
            float ease = 1.0f - (1.0f - open) * (1.0f - open) * (1.0f - open);
            float fade = cur > (maxAge - 16.0f) ? Math.max(0.0f, (maxAge - cur) / 16.0f) : 1.0f;
            float env = ease * fade;

            float baseR = 3.2f * env;
            float topR = 12.2f * env;
            float curH = height * ease;
            float swayAmp = 2.4f * ease;

            // 1. Внутреннее более плотное тёмно-ледяное ядро смерча (создаёт драматичную глубину!)
            VfxMeshBuilder.beginTranslucent(ModShaders.STORM_CLOUD);
            VfxMeshBuilder.drawCurvedTornadoFunnel3D(poseStack, base, curH,
                    baseR * 0.56f, topR * 0.58f, swayAmp, timeSec, 2.8f, 1.35f,
                    16, 16, 0.76f, 0.88f, 0.98f, 0.52f * fade);
            // 6 тяжёлых грозово-снежных валов в верхней шапке торнадо (+26..+29 бл.)
            Vec3 topCenter = spineAt(base, 1.0f, swayAmp, timeSec);
            for (int k = 0; k < 6; k++) {
                double a = k * (Math.PI / 3.0) + timeSec * 0.35;
                Vec3 cp = topCenter.add(Math.cos(a) * topR * 0.72, 1.2 + Math.sin(timeSec + k) * 0.5, Math.sin(a) * topR * 0.72);
                VfxMeshBuilder.drawCloudPuff(poseStack, cp, 5.8f * env, 2.6f * env, 5.8f * env,
                        timeSec * 0.8f, k * 2.1f, 0.82f, 0.90f, 0.98f, 0.78f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Внешняя массивная пушистая снежная воронка (CLOUD_FLUFF -> мягкий натуральный снег без засвета!)
            VfxMeshBuilder.beginTranslucent(ModShaders.CLOUD_FLUFF);
            VfxMeshBuilder.drawCurvedTornadoFunnel3D(poseStack, base, curH,
                    baseR, topR, swayAmp, timeSec, 2.2f, 1.05f,
                    18, 18, 0.92f, 0.97f, 1.00f, 0.70f * fade);

            // Широкая клубящаяся снежная «юбка» у самой земли (8 переплетённых облаков снежной пыли!)
            for (int k = 0; k < 8; k++) {
                double a = k * (Math.PI * 0.25) + timeSec * 1.65;
                double r = (baseR + 2.4 + (k % 2) * 1.4) * ease;
                Vec3 gp = base.add(Math.cos(a) * r, 0.95 + Math.sin(timeSec * 2.4 + k) * 0.35, Math.sin(a) * r);
                VfxMeshBuilder.drawCloudPuff(poseStack, gp, 3.4f * env, 1.85f * env, 3.4f * env,
                        timeSec * 1.5f, k * 1.7f, 0.94f, 0.98f, 1.00f, 0.78f * fade);
            }

            // Верхнее широкое снежное кольцо-шапка над воронкой (8 огромных облаков!)
            for (int k = 0; k < 8; k++) {
                double a = k * (Math.PI * 0.25) - timeSec * 0.28;
                Vec3 cp = topCenter.add(Math.cos(a) * topR * 0.98, 2.2 + Math.cos(timeSec * 1.1 + k) * 0.6, Math.sin(a) * topR * 0.98);
                VfxMeshBuilder.drawCloudPuff(poseStack, cp, 6.4f * env, 3.0f * env, 6.4f * env,
                        timeSec * 0.7f, k * 3.1f + 1.0f, 0.95f, 0.98f, 1.00f, 0.84f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 3. 20 вращающихся прозрачных 3D-осколков льда, взмывающих вверх по спирали внутри смерча!
            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            for (int i = 0; i < DEBRIS_COUNT; i++) {
                float hFrac = (dHOff[i] + timeSec * 0.16f) % 1.0f;
                float yFrac = hFrac * ease;
                Vec3 sc = spineAt(base, yFrac, swayAmp, timeSec);
                float rad = (baseR + (topR - baseR) * (float) Math.pow(hFrac, 1.55)) * (0.95f + (i % 3) * 0.14f);
                double ang = dPhase[i] + timeSec * dSpeed[i] + hFrac * 6.0;
                Vec3 dp = sc.add(Math.cos(ang) * rad, 0.0, Math.sin(ang) * rad);
                Vec3 tanDir = new Vec3(-Math.sin(ang), 0.38, Math.cos(ang)).normalize();
                float sz = dSize[i] * env;
                VfxMeshBuilder.drawClearIcePike3D(poseStack, dp, tanDir, sz * 1.45f, sz * 0.24f, sz * 0.16f,
                        5, dRoll[i] + timeSec * 5.0f, 0.96f, 1.00f, 1.00f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // 4. 5 стремительных спиральных лент морозного ветра, обвивающих воронку от земли до неба!
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            for (int s = 0; s < 5; s++) {
                List<Vec3> rib = new ArrayList<>(24);
                double baseA = timeSec * (2.6 + s * 0.25) + s * (Math.PI * 2.0 / 5.0);
                for (int i = 0; i <= 22; i++) {
                    float f = (float) i / 22.0f;
                    Vec3 sc = spineAt(base, f * ease, swayAmp, timeSec);
                    float rad = (baseR + (topR - baseR) * (float) Math.pow(f, 1.55)) * 1.08f;
                    double a = baseA + f * Math.PI * 5.5;
                    rib.add(sc.add(Math.cos(a) * rad, 0.0, Math.sin(a) * rad));
                }
                VfxMeshBuilder.drawRibbon(poseStack, rib, camPos, (0.38f + (s % 2) * 0.18f) * env,
                        s % 2 == 0 ? 0.90f : 0.68f, 0.98f, 1.00f, 0.62f * fade);
            }

            // Деликатная вращающаяся снежинка и кольцо метели на земле (показывают зону затягивания 11.5 бл.!)
            VfxMeshBuilder.drawFrostSnowflake(poseStack, base.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    11.2f * ease, timeSec * 1.45f, 0.78f, 0.98f, 1.00f, 0.42f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    11.5f * ease, -timeSec * 1.85f, 0.84f, 0.98f, 1.00f, 0.56f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static void snapFrostLotus(int vfxId) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof FrostLotusEffect fl && fl.vfxId == vfxId) {
                fl.triggerEarlySnap();
                return;
            }
        }
    }

    // 8. ПЕР-КАДРОВЫЙ РЕНДЕР 3D «ПЕСОЧНЫХ ЧАСОВ ХОЛОДА» (200 ХП)!
    private static void renderQueuedHourglasses(PoseStack poseStack, Vec3 camPos, float timeSec) {
        if (ICE_HOURGLASSES.isEmpty()) return;
        for (IceHourglassRenderEntry hg : ICE_HOURGLASSES) {
            Vec3 drawBase = hg.base;
            if (hg.shake > 0.02f) {
                float s = hg.shake * 0.16f;
                drawBase = drawBase.add(Math.sin(timeSec * 65.0) * s, 0, Math.cos(timeSec * 58.0) * s);
            }
            float midY = hg.height * 0.50f;
            float capH = 0.28f;
            float dmgGlow = 1.0f - hg.hpFrac;

            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            if (hg.timeFrac > 0.03f) {
                float topH = (midY - capH - 0.18f) * hg.timeFrac;
                float topR = hg.radius * 0.72f * (float) Math.sqrt(hg.timeFrac);
                VfxMeshBuilder.drawSunbeamCone(poseStack,
                        drawBase.add(0, midY + 0.08 + topH, 0),
                        drawBase.add(0, midY + 0.06, 0),
                        topR, hg.radius * 0.18f, timeSec * 1.2f, 0.78f, 0.98f, 1.00f, 0.85f);
            }
            if (hg.timeFrac > 0.02f) {
                VfxMeshBuilder.drawBeam(poseStack,
                        drawBase.add(0, midY + 0.15, 0),
                        drawBase.add(0, capH + 0.1, 0),
                        0.08f, 0.94f, 1.00f, 1.00f, 0.95f);
            }
            float botFrac = 1.0f - hg.timeFrac;
            if (botFrac > 0.03f) {
                float botH = (midY - capH - 0.25f) * botFrac * 0.65f;
                float botR = hg.radius * 0.78f * (float) Math.sqrt(botFrac);
                VfxMeshBuilder.drawSunbeamCone(poseStack,
                        drawBase.add(0, capH + 0.05 + botH, 0),
                        drawBase.add(0, capH + 0.05, 0),
                        0.14f, botR, -timeSec * 0.8f, 0.72f, 0.96f, 1.00f, 0.82f);
            }
            VfxMeshBuilder.drawFrostSnowflake(poseStack, drawBase.add(0, 0.06, 0), new Vec3(0, 1, 0),
                    hg.radius * 1.55f, timeSec * 0.45f, 0.80f + dmgGlow * 0.2f, 0.98f, 1.00f, 0.72f + dmgGlow * 0.25f);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawIceHourglassFrameAndGlass3D(poseStack, drawBase, hg.radius, hg.height,
                    hg.hpFrac, timeSec, 1.00f);
            VfxMeshBuilder.endAdditive();
        }
        ICE_HOURGLASSES.clear();
    }

    // 9. «ЛЕДЯНОЙ ЛОТОС» (v0.44.0): 24 гранёных изогнутых лепестка (3 яруса, 13 бл.) —
    //    завязь -> плавный расцвет -> сияние с лентами -> резкое смыкание и раскол на осколки!
    private static class FrostLotusEffect implements VfxEffect {
        final int vfxId;
        final Vec3 center;
        final float baseYaw;
        final float radius;
        int age = 0;
        int snapStartTick = 64;
        boolean snappedEarly = false;

        FrostLotusEffect(int vfxId, Vec3 center, int duration, float baseYaw, float radius) {
            this.vfxId = vfxId;
            this.center = center;
            this.baseYaw = baseYaw;
            this.radius = Math.max(4.5f, radius);
            this.snapStartTick = Math.max(24, duration - 14);

            for (int i = 0; i < 32; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0;
                double r = 0.4 + RNG.nextDouble() * 2.4;
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(Math.cos(a) * 0.09, 0.22 + RNG.nextDouble() * 0.20, Math.sin(a) * 0.09),
                        0.14f, 22, 0.92f, 0.99f, 1.00f);
            }
        }

        void triggerEarlySnap() {
            if (!snappedEarly && age < snapStartTick) {
                snappedEarly = true;
                snapStartTick = Math.max(age, 12);
            }
        }

        private static float smoothstep(float x) {
            float c = Math.max(0.0f, Math.min(1.0f, x));
            return c * c * (3.0f - 2.0f * c);
        }

        @Override
        public boolean tick() {
            age++;
            int endTick = snapStartTick + 12;
            if (age < snapStartTick && age % 2 == 0) {
                for (int i = 0; i < 4; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    double r = 0.8 + Math.sqrt(RNG.nextDouble()) * (radius * 0.92);
                    boolean white = (i % 2 == 0);
                    spawnEmber(center.add(Math.cos(a) * r, 0.4 + RNG.nextDouble() * 2.2, Math.sin(a) * r),
                            new Vec3(-Math.cos(a) * 0.03, 0.09 + RNG.nextDouble() * 0.08, -Math.sin(a) * 0.03),
                            0.13f, 22, white ? 0.95f : 0.62f, 0.99f, 1.00f);
                }
            }
            return age < endTick;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = smoothstep(cur / 9.0f);
            float scale = (radius / 6.5f) * (0.20f + 0.80f * rise);

            float bloomOut = smoothstep((cur - 6.0f) / 16.0f);
            float bloomMid = smoothstep((cur - 10.0f) / 16.0f);
            float bloomIn  = smoothstep((cur - 14.0f) / 16.0f);

            float breathe = (float) Math.sin(timeSec * 3.4f) * 0.04f;
            float snapGlow = 0.0f;
            float alpha = 1.0f;
            Vec3 drawCenter = center;

            if (cur >= (float) snapStartTick) {
                float sp = (cur - (float) snapStartTick) / 10.0f;
                float close = Math.min(1.0f, sp / 0.65f);
                float closeEase = close * close * close;
                bloomOut *= (1.0f - closeEase);
                bloomMid *= (1.0f - closeEase);
                bloomIn  *= (1.0f - closeEase);
                breathe = 0.0f;
                snapGlow = Math.min(1.0f, sp * 1.35f);
                if (sp > 0.55f) {
                    float shake = (sp - 0.55f) * 0.24f;
                    drawCenter = center.add(Math.sin(timeSec * 68.0) * shake, 0.0, Math.cos(timeSec * 62.0) * shake);
                }
                if (sp > 0.90f) {
                    alpha = Math.max(0.0f, 1.0f - (sp - 0.90f) / 0.30f);
                }
            }

            float rotYaw = baseYaw + timeSec * (0.18f + snapGlow * 0.9f);
            float lr = 0.78f + snapGlow * 0.22f;
            float lg = 0.96f + snapGlow * 0.04f;

            // 1. Основной 24-лепестковый прозрачный хрустальный лотос (ModShaders.AURORA_ICE)!
            VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
            VfxMeshBuilder.drawFrostLotus3D(poseStack, drawCenter, rotYaw, scale,
                    Math.max(0.0f, bloomOut + breathe),
                    Math.max(0.0f, bloomMid + breathe),
                    Math.max(0.0f, bloomIn + breathe * 0.7f),
                    lr, lg, 1.00f, 0.98f * alpha);

            Vec3 corePos = drawCenter.add(0.0, (2.15f + bloomIn * 0.85f + (float) Math.sin(timeSec * 3.0f) * 0.18f) * scale, 0.0);
            float coreSc = scale * (0.75f + 0.35f * bloomIn + snapGlow * 0.45f);
            VfxMeshBuilder.drawClearIcePike3D(poseStack, corePos, new Vec3(0.0, 1.0, 0.0),
                    1.65f * coreSc, 0.42f * coreSc, 0.24f * coreSc, 6, timeSec * 2.2f, 0.96f, 1.00f, 1.00f, 0.98f * alpha);
            VfxMeshBuilder.drawClearIcePike3D(poseStack, corePos, new Vec3(0.0, -1.0, 0.0),
                    1.25f * coreSc, 0.40f * coreSc, 0.20f * coreSc, 6, timeSec * 2.2f, 0.92f, 0.99f, 1.00f, 0.96f * alpha);
            VfxMeshBuilder.endAdditive();

            // 2. Тонкое сияние на лепестках, спиральные ленты и приземная печать-снежинка!
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            VfxMeshBuilder.drawFrostLotus3D(poseStack, drawCenter, rotYaw, scale * 1.01f,
                    Math.max(0.0f, bloomOut + breathe),
                    Math.max(0.0f, bloomMid + breathe),
                    Math.max(0.0f, bloomIn + breathe * 0.7f),
                    0.56f + snapGlow * 0.44f, 0.96f, 1.00f, (0.20f + snapGlow * 0.55f) * alpha);

            VfxMeshBuilder.drawFrostSnowflake(poseStack, center.add(0.0, 0.07, 0.0), new Vec3(0.0, 1.0, 0.0),
                    radius * (0.45f + 0.65f * bloomOut), rotYaw * 0.8f, 0.72f + snapGlow * 0.28f, 0.98f, 1.00f, (0.68f + snapGlow * 0.25f) * alpha);

            if (bloomMid > 0.15f && snapGlow < 0.85f) {
                float ribA = bloomMid * (1.0f - snapGlow * 0.8f) * 0.58f * alpha;
                for (int s = 0; s < 4; s++) {
                    List<Vec3> rib = new ArrayList<>(18);
                    double baseA = timeSec * 1.45 + s * (Math.PI * 0.5);
                    for (int i = 0; i <= 16; i++) {
                        float f = (float) i / 16.0f;
                        double a = baseA + f * Math.PI * 2.4;
                        double rad = radius * (0.85 - f * 0.48) * bloomOut;
                        rib.add(drawCenter.add(Math.cos(a) * rad, 0.6 + f * 5.8 * scale, Math.sin(a) * rad));
                    }
                    VfxMeshBuilder.drawRibbon(poseStack, rib, camPos, 0.24f * scale * bloomMid, 0.74f, 0.98f, 1.00f, ribA);
                }
            }
            VfxMeshBuilder.endAdditive();

            // 3. Внешнее руническое кольцо у основания + сияющая звезда-сердце!
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0.0, 0.11, 0.0), new Vec3(0.0, 1.0, 0.0),
                    radius * (0.55f + 0.50f * bloomOut), -timeSec * 0.9f, 0.80f, 0.98f, 1.00f, 0.72f * alpha);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            float pulse = 0.88f + 0.16f * (float) Math.sin(timeSec * 5.0f) + snapGlow * 0.85f;
            VfxMeshBuilder.drawPlasmaSphere(poseStack, corePos, 0.46f * scale * pulse, 8, 12, timeSec * 2.8f,
                    0.68f + snapGlow * 0.32f, 0.97f, 1.00f, 0.92f * alpha);
            VfxMeshBuilder.drawStar3D(poseStack, corePos, 0.88f * scale * pulse, timeSec * 2.5f,
                    0.94f, 0.99f, 1.00f, 0.94f * alpha);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 10. «ВЕЛИКИЙ ЛЕДЯНОЙ ОБСТРЕЛ» (v0.39.0: 15 огромных 2-ярусных порталов-снежинок за спиной мага с парящими копьями!)
    private static class ImperialIceBarrageEffect implements VfxEffect {
        final int casterId, maxAge;
        int age = 0;

        private static final double[][] PORTALS = {
                {-2.8, 0.4, -1.0}, {2.8, 0.4, -1.0},
                {-2.1, 1.3, -1.2}, {2.1, 1.3, -1.2},
                {-1.2, 1.9, -1.3}, {1.2, 1.9, -1.3},
                { 0.0, 2.2, -1.4},
                {-3.6, 1.7, -1.6}, {3.6, 1.7, -1.6},
                {-3.1, 2.8, -1.8}, {3.1, 2.8, -1.8},
                {-2.2, 3.6, -2.0}, {2.2, 3.6, -2.0},
                {-1.0, 4.1, -2.1}, {1.0, 4.1, -2.1}
        };

        ImperialIceBarrageEffect(int casterId, int duration) {
            this.casterId = casterId; this.maxAge = Math.max(40, duration);
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;

            float cur = age + partialTick;
            float open = Math.min(1f, cur / 10.0f);
            float ease = 1f - (1f - open) * (1f - open);
            float fade = cur > (maxAge - 12f) ? Math.max(0f, (maxAge - cur) / 12f) : 1.0f;
            float env = ease * fade;

            Vec3 pPos = new Vec3(
                    ent.xo + (ent.getX() - ent.xo) * partialTick,
                    ent.yo + (ent.getY() - ent.yo) * partialTick + 1.1,
                    ent.zo + (ent.getZ() - ent.zo) * partialTick
            );
            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
            Vec3 right = flat.cross(new Vec3(0, 1, 0)).normalize();

            // 15 светящихся 2-ярусных снежинок-порталов!
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            for (int i = 0; i < PORTALS.length; i++) {
                double[] o = PORTALS[i];
                float delay = (i < 7 ? i : (i - 7)) * 0.6f;
                float lOpen = Math.max(0f, Math.min(1f, (cur - delay) / 6.0f));
                float flare = (cur >= 92f && cur <= 100f) ? 1.45f : 1.0f;
                Vec3 wp = pPos.add(right.scale(o[0] * ease)).add(0, o[1] * ease, 0).add(flat.scale(o[2]));
                VfxMeshBuilder.drawFrostSnowflake(poseStack, wp, flat, (i < 7 ? 0.68f : 0.86f) * lOpen * flare,
                        timeSec * (i % 2 == 0 ? 2.6f : -2.6f) + i, 0.84f, 0.98f, 1.00f, 0.92f * fade);
            }
            VfxMeshBuilder.endAdditive();

            // Внутри каждого портала парит нацеленное прозрачное ледяное копьё!
            if (cur < 96f) {
                VfxMeshBuilder.beginTranslucent(ModShaders.AURORA_ICE);
                for (int i = 0; i < PORTALS.length; i++) {
                    double[] o = PORTALS[i];
                    Vec3 wp = pPos.add(right.scale(o[0] * ease)).add(0, o[1] * ease, 0).add(flat.scale(o[2]));
                    float bob = (float) Math.sin(timeSec * 5.0 + i) * 0.16f;
                    VfxMeshBuilder.drawClearIcePike3D(poseStack, wp.subtract(look.scale(1.1 + bob)), look,
                            2.5f * env, 0.16f, 0.20f, 5, timeSec * 4f + i, 0.96f, 1.00f, 1.00f, 0.92f * fade);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 11. УЛЬТА «КОРОНА СЕВЕРНОГО СИЯНИЯ» (v0.39.0: 14с, 28 БЛ. — 7 величественных шёлковых занавесов Северного Сияния!)
    private static class AuroraBorealisUltEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        AuroraBorealisUltEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = Math.max(80, duration); this.radius = radius;
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 14) {
                // Мягкие мерцающие снежинки и искры северного сияния по всему 28-бл. небу!
                for (int i = 0; i < 10; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * radius;
                    int kind = i % 3;
                    float cr = kind == 0 ? 0.36f : (kind == 1 ? 0.88f : 0.72f);
                    float cg = kind == 0 ? 1.00f : (kind == 1 ? 0.99f : 0.62f);
                    float cb = kind == 0 ? 0.82f : 1.00f;
                    spawnEmber(center.add(Math.cos(a) * r, 4.0 + RNG.nextDouble() * 20.0, Math.sin(a) * r),
                            new Vec3(0.03, -0.16, 0.02), 0.16f, 36, cr, cg, cb);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1f, cur / 24.0f);
            float ease = 1f - (1f - open) * (1f - open);
            float fade = cur > (maxAge - 18f) ? Math.max(0f, (maxAge - cur) / 18f) : 1.0f;
            float env = ease * fade;
            float finaleFlare = (cur >= maxAge - 22f && cur <= maxAge - 10f) ? 1.45f : 1.0f;

            // 1. 7 КОЛОССАЛЬНЫХ ВЫСОКИХ ШЁЛКОВЫХ ЗАНАВЕСОВ СЕВЕРНОГО СИЯНИЯ (ModShaders.AURORA_SKY!)
            VfxMeshBuilder.beginAdditive(ModShaders.AURORA_SKY);
            // 4 широких внешних полотна вокруг 28-бл. горизонта (высотой 20–24 бл.!)
            for (int k = 0; k < 4; k++) {
                double startA = k * (Math.PI * 0.5) + timeSec * (0.04 + k * 0.01);
                VfxMeshBuilder.drawAuroraCurtain3D(poseStack, center, startA, Math.PI * 0.95,
                        radius * (0.78 + (k % 2) * 0.14) * ease, 10.5 + (k % 2) * 2.5,
                        22.0f * env, k * 1.9f, timeSec, 1.0f, 1.0f, 1.0f, Math.min(1f, 0.88f * fade * finaleFlare));
            }
            // 3 парящих внутренних занавеса прямо над головой в центре 28-бл. арены!
            for (int k = 0; k < 3; k++) {
                double startA = k * (Math.PI * 2.0 / 3.0) - timeSec * 0.055;
                VfxMeshBuilder.drawAuroraCurtain3D(poseStack, center, startA, Math.PI * 1.15,
                        radius * (0.36 + k * 0.08) * ease, 15.0 + k * 2.2,
                        18.5f * env, 4.2f + k * 2.3f, timeSec, 0.88f, 1.0f, 0.98f, Math.min(1f, 0.82f * fade * finaleFlare));
            }
            VfxMeshBuilder.endAdditive();

            // 2. Расходящаяся волна заморозки 0 -> 28 бл. (первые 30 тиков!) + гигантская хрустальная снежинка на земле!
            VfxMeshBuilder.beginAdditive(ModShaders.FROST_CRYSTAL);
            if (cur <= 34f) {
                float wp = Math.min(1f, cur / 30.0f);
                float wf = cur > 26f ? Math.max(0f, 1f - (cur - 26f) / 8f) : 1.0f;
                VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.16, 0), new Vec3(0, 1, 0),
                        radius * wp, timeSec * 1.2f, 0.52f, 1.00f, 0.92f, 0.96f * wf);
            }
            VfxMeshBuilder.drawFrostSnowflake(poseStack, center.add(0, 0.08, 0), new Vec3(0, 1, 0),
                    radius * ease, timeSec * 0.08f, 0.62f, 0.98f, 0.96f, 0.44f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center.add(0, 0.12, 0), new Vec3(0, 1, 0),
                    radius * ease, -timeSec * 0.12f, 0.42f, 0.98f, 0.86f, 0.62f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 11B. НИСХОДЯЩИЙ ЛУЧ СЕВЕРНОГО СИЯНИЯ (изумрудно-аква-фиолетовый столб с небес!)
    private static class AuroraSkyBeamEffect implements VfxEffect {
        final Vec3 ground; final int kind, maxAge; final float radius; int age = 0;

        AuroraSkyBeamEffect(Vec3 ground, int kind, int duration, float radius) {
            this.ground = ground; this.kind = kind; this.maxAge = Math.max(12, duration); this.radius = radius;
            for (int i = 0; i < 16; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.10 + RNG.nextDouble() * 0.22;
                spawnEmber(ground.add(0, 0.3, 0), new Vec3(Math.cos(a) * sp, 0.18 + RNG.nextDouble() * 0.22, Math.sin(a) * sp),
                        0.15f, 18, 0.46f, 1.00f, 0.88f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / maxAge;
            float fade = (float) Math.sin(t * Math.PI);
            float r = (kind % 3 == 0) ? 0.30f : ((kind % 3 == 1) ? 0.38f : 0.68f);
            float g = (kind % 3 == 0) ? 1.00f : ((kind % 3 == 1) ? 0.94f : 0.56f);
            float b = (kind % 3 == 0) ? 0.78f : 1.00f;

            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawSunbeamCone(poseStack, ground.add(0, 28.0, 0), ground, radius * 0.55f, radius * 1.1f,
                    timeSec * 2.4f, r, g, b, 0.78f * fade);
            VfxMeshBuilder.drawSunbeamCone(poseStack, ground.add(0, 28.0, 0), ground, radius * 0.22f, radius * 0.45f,
                    -timeSec * 3.2f, 0.94f, 1.00f, 0.98f, 0.92f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // =========================================================================
    // AWAKENED FIRE SCHOOL 3D VFX (v0.46.0 — VOLUMETRIC DAYTIME-PROOF FIRE!)
    // ВСЕ ПЛАМЯ, КРЫЛЬЯ, ХВОСТЫ И СТЕНЫ — ЧЕРЕЗ beginTranslucent (НОЛЬ БЕЛОЙ КАШИ!)
    // =========================================================================

    // 1. РИТУАЛ ПРОБУЖДЕНИЯ ШКОЛЫ ПЛАМЕНИ (насыщенные ало-золотые крылья + магмовый круг!)
    private static class FireAwakeningRitualEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float scale; int age = 0;

        FireAwakeningRitualEffect(Vec3 center, int duration, float scale) {
            this.center = center; this.maxAge = Math.max(40, duration); this.scale = scale;
            for (int i = 0; i < 60; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.5 + RNG.nextDouble() * 4.2;
                boolean gold = (i % 2 == 0);
                spawnEmber(center.add(Math.cos(a) * r, 0.2, Math.sin(a) * r),
                        new Vec3(0.0, 0.24 + RNG.nextDouble() * 0.28, 0.0), 0.16f, 36,
                        1.00f, gold ? 0.78f : 0.24f, gold ? 0.16f : 0.02f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float rise = Math.min(1.0f, cur / 12.0f);
            float ease = 1.0f - (1.0f - rise) * (1.0f - rise);
            float fade = cur > (maxAge - 16.0f) ? Math.max(0.0f, (maxAge - cur) / 16.0f) : 1.0f;

            VfxMeshBuilder.beginTranslucent(ModShaders.MOLTEN_CRUST);
            VfxMeshBuilder.drawMoltenDisc3D(poseStack, center.add(0.0, 0.06, 0.0), 4.0f * scale * ease, timeSec * 0.25f, 1.0f, 1.0f, 1.0f, 0.94f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.FLAME_WALL);
            VfxMeshBuilder.drawFlameWallCurtain3D(poseStack, center, 3.2f * scale * ease, timeSec * 0.6f, 6.28318f,
                    5.5f * ease, 6.0f, 32, 0.92f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawPhoenixWings3D(poseStack, center.add(0.0, 2.2 * ease, 0.0),
                    new Vec3(Math.cos(timeSec * 0.5), 0.0, Math.sin(timeSec * 0.5)), new Vec3(0.0, 1.0, 0.0),
                    4.4f * scale, ease, 0.0f, timeSec * 4.2f, 1.00f, 0.36f, 0.05f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 2. «РОСЧЕРК ФЕНИКСА» — широкий объёмный 3D огненный полумесяц-меч (горизонтальный или X-наклон!)
    private static class FlameSlashProjEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 dir;
        final float rollRad;
        int age = 0;
        static final int MAX_AGE = 15;

        FlameSlashProjEffect(Vec3 start, Vec3 dir, float rollRad) {
            this.pos = start; this.prevPos = start;
            this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : dir.normalize();
            this.rollRad = rollRad;
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(dir.scale(1.95));
            for (int i = 0; i < 3; i++) {
                boolean gold = (i == 0);
                spawnEmber(pos.add((RNG.nextDouble() - 0.5) * 2.4, (RNG.nextDouble() - 0.5) * 0.8, (RNG.nextDouble() - 0.5) * 2.4),
                        dir.scale(-0.10).add(0.0, 0.08, 0.0), 0.15f, 14,
                        1.00f, gold ? 0.80f : 0.28f, gold ? 0.18f : 0.03f);
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < MAX_AGE;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float t = (age + partialTick) / (float) MAX_AGE;
            float fade = t > 0.65f ? Math.max(0.0f, 1.0f - (t - 0.65f) / 0.35f) : Math.min(1.0f, t * 4.5f);
            float grow = 0.85f + t * 0.38f;

            // Плотный сочный ало-оранжевый объёмный полумесяц (beginTranslucent -> НИКАКОГО белого засвета!)
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawVolumetricFlameSlash3D(poseStack, cur.subtract(dir.scale(1.6)), dir,
                    3.2f * grow, 2.35f, 2.15f * grow, rollRad, 1.00f, 0.32f, 0.04f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();

            // Тонкое горячее золотое остриё на передней кромке
            VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
            VfxMeshBuilder.drawVolumetricFlameSlash3D(poseStack, cur.subtract(dir.scale(1.4)), dir,
                    3.28f * grow, 2.15f, 0.48f, rollRad, 1.00f, 0.84f, 0.28f, 0.72f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 3. Падающее золотое перо феникса (для «Возрождения Феникса» — объёмное перо через beginTranslucent!)
    private static class PhoenixFeatherHomingEffect implements VfxEffect {
        Vec3 pos, prevPos, vel;
        final float scale;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        PhoenixFeatherHomingEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel; this.scale = scale;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 7) trail.remove(0);
            if (age % 2 == 0) spawnEmber(pos, vel.scale(-0.05), 0.13f, 12, 1.00f, 0.76f, 0.18f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 24;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            Vec3 dir = vel.lengthSqr() < 1e-6 ? new Vec3(0.0, -1.0, 0.0) : vel.normalize();
            float fade = Math.max(0.0f, 1.0f - (age + partialTick) / 24.0f);

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawFlameFeather3D(poseStack, cur.subtract(dir.scale(0.9f * scale)), dir, new Vec3(0.0, 1.0, 0.0),
                    2.0f * scale, 0.72f * scale, 0.18f, 1.00f, 0.62f, 0.12f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 4. «ОГНИ КИЦУНЭ» — 9 ПЫШНЫХ ОБЪЁМНЫХ 3D-ХВОСТОВ ПЛАМЕНИ (НЕ линии!) + 9 парящих сгустков лисьего огня!
    private static class KitsuneWispsEffect implements VfxEffect {
        final int casterId, maxAge; final float scale; int age = 0;

        KitsuneWispsEffect(int casterId, int duration, float scale) {
            this.casterId = casterId; this.maxAge = Math.max(40, duration); this.scale = scale;
        }

        @Override
        public boolean tick() {
            age++;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && age < maxAge - 10 && age % 3 == 0) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive()) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    spawnEmber(ent.position().add(Math.cos(a) * 2.2, 1.4 + RNG.nextDouble() * 1.4, Math.sin(a) * 2.2),
                            new Vec3(0.0, 0.08, 0.0), 0.14f, 18, 1.00f, 0.42f, 0.06f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;
            boolean isFirst = (ent == mc.player && mc.options.getCameraType().isFirstPerson());

            float cur = age + partialTick;
            float open = Math.min(1.0f, cur / 10.0f);
            float ease = 1.0f - (1.0f - open) * (1.0f - open);
            float fade = cur > (maxAge - 14.0f) ? Math.max(0.0f, (maxAge - cur) / 14.0f) : 1.0f;
            float env = ease * fade;

            Vec3 pPos = new Vec3(
                    ent.xo + (ent.getX() - ent.xo) * partialTick,
                    ent.yo + (ent.getY() - ent.yo) * partialTick + 0.95,
                    ent.zo + (ent.getZ() - ent.zo) * partialTick
            );
            Vec3 look = ent.getViewVector(partialTick);
            Vec3 flat = new Vec3(look.x, 0.0, look.z);
            flat = flat.lengthSqr() < 1e-4 ? new Vec3(0.0, 0.0, 1.0) : flat.normalize();
            Vec3 right = flat.cross(new Vec3(0.0, 1.0, 0.0)).normalize();

            // 1. Девять пышных объёмных 8-гранных 3D-хвостов-факелов веером за спиной (beginTranslucent!)
            if (!isFirst) {
                VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
                for (int tIdx = 0; tIdx < 9; tIdx++) {
                    float norm = (tIdx - 4.0f) / 4.0f; // -1..+1
                    double fanAng = norm * 1.18;
                    float launchTick = 12.0f + (float) tIdx * 6.0f;
                    float flick = (cur >= launchTick - 3.0f && cur <= launchTick + 6.0f)
                            ? (float) Math.sin(((cur - (launchTick - 3.0f)) / 9.0f) * Math.PI) : 0.0f;

                    Vec3[] tp = new Vec3[8];
                    float[] tr = new float[8];
                    float tLen = (3.4f - Math.abs(norm) * 0.45f + flick * 1.2f) * scale * ease;
                    for (int i = 0; i < 8; i++) {
                        float f = (float) i / 7.0f;
                        double sway = Math.sin(f * Math.PI * 1.8 - timeSec * 5.2 + tIdx * 0.85) * 0.24 * f;
                        Vec3 tDir = flat.scale(-Math.cos(fanAng) + flick * 0.85 * f).add(right.scale(Math.sin(fanAng) + sway));
                        if (tDir.lengthSqr() < 1e-4) tDir = flat.scale(-1.0);
                        else tDir = tDir.normalize();
                        double lift = 0.25 + f * (2.25 - Math.abs(norm) * 0.55) + Math.sin(f * Math.PI) * 0.65;
                        tp[i] = pPos.add(tDir.scale(f * tLen)).add(0.0, lift * ease, 0.0);
                        // Пушистая каплевидная толщина лисьего хвоста (толще в середине, острый кончик!)
                        tr[i] = (float) Math.sin(Math.pow(Math.max(0.04, Math.min(0.99, f)), 0.72) * Math.PI) * 0.34f * scale * env;
                    }
                    VfxMeshBuilder.drawFlameBodyTube3D(poseStack, tp, tr, 6,
                            1.00f, tIdx % 2 == 0 ? 0.32f : 0.62f, tIdx % 2 == 0 ? 0.04f : 0.10f, 0.96f * fade);
                }
                VfxMeshBuilder.endAdditive();
            }

            // 2. Девять парящих сгустков лисьего огня (постепенно вылетают каждые 6 тиков!)
            for (int i = 0; i < 9; i++) {
                float launchTick = 12.0f + (float) i * 6.0f;
                if (cur >= launchTick) continue;
                double ang = ((double) i - 4.0) * 0.34;
                double bob = Math.sin(timeSec * 4.5 + i * 1.1) * 0.16;
                Vec3 wp = pPos.add(0.0, 1.35 + Math.abs(i - 4) * 0.14 + bob, 0.0)
                        .add(right.scale(Math.sin(ang) * 2.2 * ease)).subtract(flat.scale(Math.cos(ang) * 0.8));

                VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, wp, 0.36f * env, 8, 10, timeSec * 4.0f + i, 1.00f, 0.36f, 0.05f, 0.95f * fade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, wp, 0.16f * env, 6, 8, -timeSec * 5.0f + i, 1.00f, 0.90f, 0.38f, 0.90f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 5. Летящий объёмный сгусток лисьего огня (Кицунэ-би — сочный ало-золотой огонёк с пламенным хвостом!)
    private static class FoxfireOrbEffect implements VfxEffect {
        Vec3 pos, prevPos, vel;
        final float scale;
        final List<Vec3> trail = new ArrayList<>();
        int age = 0;

        FoxfireOrbEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel; this.scale = scale;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 7) trail.remove(0);
            if (age % 2 == 0) spawnEmber(pos, vel.scale(-0.08), 0.14f, 12, 1.00f, 0.42f, 0.06f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 28;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0.0f, 1.0f - (age + partialTick) / 28.0f);
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 0.42f * scale * fade, 8, 12, timeSec * 5.0f, 1.00f, 0.34f, 0.04f, 0.96f * fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.32f * scale * fade, 1.00f, 0.30f, 0.04f, 0.90f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawPlasmaSphere(poseStack, cur, 0.18f * scale * fade, 6, 8, -timeSec * 6.0f, 1.00f, 0.92f, 0.42f, 0.92f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static void updateMoltenBoulder(int vfxId, Vec3 newPos, Vec3 stateVel) {
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof MoltenBoulderEffect mb && mb.vfxId == vfxId) {
                if (stateVel.y > 90.0) {
                    mb.finishNow();
                } else if (stateVel.y < -90.0) {
                    mb.updateHoverPos(newPos);
                } else {
                    mb.startFlight(newPos, stateVel);
                }
                return;
            }
        }
    }

    // 6A. Узкий одиночный обсидианово-магмовый шип (при вырывании глыбы прямо из-под цели!)
    private static class VolcanicSpikeBurstEffect implements VfxEffect {
        final Vec3 base; final float seed; final int maxAge; int age = 0;

        VolcanicSpikeBurstEffect(Vec3 base, float seed, int duration) {
            this.base = base; this.seed = seed; this.maxAge = Math.max(12, duration);
            for (int i = 0; i < 20; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.08 + RNG.nextDouble() * 0.22;
                spawnEmber(base.add(0.0, 0.3, 0.0),
                        new Vec3(Math.cos(a) * sp, 0.26 + RNG.nextDouble() * 0.34, Math.sin(a) * sp),
                        0.15f, 16, 1.00f, i % 2 == 0 ? 0.78f : 0.26f, i % 2 == 0 ? 0.16f : 0.02f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / (float) maxAge;
            float rise = Math.min(1.0f, t * 4.5f);
            float ease = 1.0f - (1.0f - rise) * (1.0f - rise);
            float fade = t > 0.55f ? Math.max(0.0f, 1.0f - (t - 0.55f) / 0.45f) : 1.0f;

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawStoneSpike(poseStack, base.add(0.0, -0.3, 0.0), new Vec3(0.0, 1.0, 0.0),
                    4.6f * ease, 0.72f, seed, 0.24f, 0.10f, 0.08f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawPlasmaPillar(poseStack, base.add(0.0, -0.1, 0.0), 3.8f * ease, 0.58f * fade,
                    timeSec * 4.5f, 1.00f, 0.36f, 0.04f, 0.85f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 6B. «СЕРДЦЕ ВУЛКАНА» — парящая у плеча и летящая по взгляду угловатая базальтово-магмовая глыба!
    private static class MoltenBoulderEffect implements VfxEffect {
        final int vfxId;
        final int maxHoverAge;
        final float seed, radius;
        Vec3 prevPos, curPos, targetPos, vel;
        boolean hovering = true;
        boolean done = false;
        final List<Vec3> trail = new ArrayList<>(12);
        int age = 0;

        MoltenBoulderEffect(int vfxId, Vec3 startPos, int maxHoverAge, float seed, float radius) {
            this.vfxId = vfxId; this.maxHoverAge = Math.max(30, maxHoverAge);
            this.seed = seed; this.radius = radius;
            this.prevPos = startPos; this.curPos = startPos; this.targetPos = startPos; this.vel = Vec3.ZERO;
        }

        void updateHoverPos(Vec3 pos) {
            if (hovering) this.targetPos = pos;
        }

        void startFlight(Vec3 pos, Vec3 newVel) {
            if (hovering) {
                hovering = false;
                trail.clear();
                trail.add(pos);
                this.prevPos = pos;
                this.curPos = pos;
            }
            this.targetPos = pos;
            this.vel = newVel;
        }

        void finishNow() {
            this.done = true;
        }

        @Override
        public boolean tick() {
            if (done) return false;
            age++;
            prevPos = curPos;
            if (hovering) {
                curPos = curPos.lerp(targetPos, 0.38);
                if (age % 3 == 0) {
                    double a = RNG.nextDouble() * Math.PI * 2.0;
                    spawnEmber(curPos.add(Math.cos(a) * radius * 0.9, (RNG.nextDouble() - 0.5) * radius, Math.sin(a) * radius * 0.9),
                            new Vec3(0.0, 0.08, 0.0), 0.13f, 16, 1.00f, age % 6 == 0 ? 0.80f : 0.34f, 0.06f);
                }
                return age < maxHoverAge + 28;
            } else {
                vel = vel.add(0.0, -0.028, 0.0);
                curPos = curPos.add(vel).lerp(targetPos, 0.25);
                trail.add(curPos);
                if (trail.size() > 11) trail.remove(0);
                for (int i = 0; i < 3; i++) {
                    spawnEmber(curPos.add((RNG.nextDouble() - 0.5) * radius, (RNG.nextDouble() - 0.5) * radius, (RNG.nextDouble() - 0.5) * radius),
                            vel.scale(-0.08).add(0.0, 0.05, 0.0), 0.15f, 14, 1.00f, i == 0 ? 0.84f : 0.32f, 0.04f);
                }
                return age < maxHoverAge + 40;
            }
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 p = prevPos.lerp(curPos, partialTick);
            float spinRate = hovering ? 1.4f : 7.5f;
            float grow = Math.min(1.0f, ((float) age + partialTick) / 8.0f);
            float rNow = radius * (0.45f + 0.55f * grow);

            // 1. Внутреннее раскалённое ядро-лава (PHOENIX_FLAME через beginTranslucent!)
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawMoltenBoulder3D(poseStack, p, rNow * 1.06f,
                    timeSec * spinRate + seed, timeSec * (spinRate * 0.7f), seed + 1.2f,
                    1.00f, 0.44f, 0.06f, 0.88f);
            if (!hovering && trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, rNow * 0.78f, 1.00f, 0.34f, 0.04f, 0.92f);
            }
            VfxMeshBuilder.endAdditive();

            // 2. Тёмная угловатая базальтовая корка поверх (сквозь сколы светится магма!)
            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawMoltenBoulder3D(poseStack, p, rNow * 0.96f,
                    timeSec * spinRate + seed, timeSec * (spinRate * 0.7f), seed,
                    0.26f, 0.12f, 0.10f, 0.96f);
            VfxMeshBuilder.endAdditive();

            // 3. Тонкий золотистый ореол у плеча (подсказывает, что глыба заряжена к броску!)
            if (hovering) {
                VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
                VfxMeshBuilder.drawMagicRing(poseStack, p, camPos.subtract(p).normalize(),
                        rNow * 1.38f, timeSec * 1.8f, 1.00f, 0.58f, 0.12f, 0.55f);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 6C. Рикошетящий обломок раскалённой магмы (реальная гравитация + 2 отскока от земли!)
    private static class BouncingMagmaRockEffect implements VfxEffect {
        Vec3 pos, prevPos, vel;
        final float seed;
        final List<Vec3> trail = new ArrayList<>(8);
        int bounces = 0;
        int age = 0;

        BouncingMagmaRockEffect(Vec3 start, Vec3 vel, float seed) {
            this.pos = start; this.prevPos = start; this.vel = vel; this.seed = seed;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            vel = vel.add(0.0, -0.055, 0.0);
            Vec3 next = pos.add(vel);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(next)).getCollisionShape(mc.level, BlockPos.containing(next)).isEmpty()) {
                bounces++;
                if (bounces >= 3) return false;
                vel = new Vec3(vel.x * 0.74, Math.max(0.24, Math.abs(vel.y) * 0.62), vel.z * 0.74);
                pos = pos.add(0.0, 0.18, 0.0);
            } else {
                pos = next;
            }
            trail.add(pos);
            if (trail.size() > 7) trail.remove(0);
            if (age % 2 == 0) spawnEmber(pos, vel.scale(-0.08), 0.11f, 12, 1.00f, 0.48f, 0.06f);
            return age < 38;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = age > 28 ? Math.max(0.0f, (38.0f - ((float) age + partialTick)) / 10.0f) : 1.0f;

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawMoltenBoulder3D(poseStack, cur, 0.62f * fade, timeSec * 9.0f + seed, timeSec * 6.5f, seed + 0.8f,
                    1.00f, 0.42f, 0.05f, 0.90f * fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.30f * fade, 1.00f, 0.36f, 0.04f, 0.80f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawMoltenBoulder3D(poseStack, cur, 0.56f * fade, timeSec * 9.0f + seed, timeSec * 6.5f, seed,
                    0.24f, 0.11f, 0.09f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 7. «ОБМЕН КИЦУНЭ» — стремительная талисман-стрела, метящая цель А (0 AoE!)
    private static class KitsuneDartEffect implements VfxEffect {
        Vec3 pos, prevPos;
        final Vec3 vel, dir;
        final float scale;
        final List<Vec3> trail = new ArrayList<>(10);
        int age = 0;

        KitsuneDartEffect(Vec3 start, Vec3 vel, float scale) {
            this.pos = start; this.prevPos = start; this.vel = vel;
            this.dir = vel.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : vel.normalize();
            this.scale = scale;
            trail.add(start);
        }

        @Override
        public boolean tick() {
            age++;
            prevPos = pos;
            pos = pos.add(vel);
            trail.add(pos);
            if (trail.size() > 9) trail.remove(0);
            spawnEmber(pos, vel.scale(-0.05), 0.11f, 10, 1.00f, age % 2 == 0 ? 0.80f : 0.36f, 0.10f);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && !mc.level.getBlockState(BlockPos.containing(pos)).isAir()) return false;
            return age < 14;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 cur = prevPos.lerp(pos, partialTick);
            float fade = Math.max(0.0f, 1.0f - ((float) age + partialTick) / 14.0f);

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawKitsuneTalisman3D(poseStack, cur, 0.42f * scale,
                    timeSec * 12.0f, timeSec * 8.0f, 1.00f, 0.42f, 0.06f, 0.98f * fade);
            if (trail.size() >= 2) {
                VfxMeshBuilder.drawRibbon(poseStack, trail, camPos, 0.22f * scale * fade, 1.00f, 0.38f, 0.06f, 0.90f * fade);
            }
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.STAR_LIGHT);
            VfxMeshBuilder.drawStar3D(poseStack, cur, 0.35f * scale * fade, timeSec * 6.0f, 1.00f, 0.92f, 0.42f, fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 7B. Огненная нить-молния между связанными целями (эхо 40% урона и связь между Вратами!)
    private static class KitsuneLinkFlashEffect implements VfxEffect {
        final Vec3 a, b; final float scale; int age = 0;
        static final int MAX_AGE = 14;

        KitsuneLinkFlashEffect(Vec3 a, Vec3 b, float scale) {
            this.a = a; this.b = b; this.scale = scale;
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / (float) MAX_AGE;
            float fade = Math.max(0.0f, 1.0f - t * t);
            List<Vec3> pts = new ArrayList<>(10);
            for (int i = 0; i <= 9; i++) {
                float f = (float) i / 9.0f;
                double arc = Math.sin(f * Math.PI) * (0.45 + scale * 0.25);
                pts.add(a.lerp(b, f).add(0.0, arc, 0.0));
            }
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawRibbon(poseStack, pts, camPos, (0.20f + scale * 0.10f) * fade,
                    1.00f, 0.42f, 0.06f, 0.95f * fade);
            VfxMeshBuilder.endAdditive();
            if (scale > 1.2f) {
                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawBeam(poseStack, a, b, 0.09f * fade, 1.00f, 0.86f, 0.30f, 0.88f * fade);
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 7C. Парящая метка-талисман Кицунэ над головой связанного врага!
    private static class KitsuneMarkEffect implements VfxEffect {
        Vec3 fallbackPos; final int maxAge, entityId; int age = 0;

        KitsuneMarkEffect(Vec3 start, int duration, int entityId) {
            this.fallbackPos = start; this.maxAge = Math.max(20, duration); this.entityId = entityId;
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Vec3 drawPos = fallbackPos;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(entityId);
                if (ent == null || !ent.isAlive()) return;
                drawPos = new Vec3(
                        ent.xo + (ent.getX() - ent.xo) * partialTick,
                        ent.yo + (ent.getY() - ent.yo) * partialTick + ent.getBbHeight() + 0.85,
                        ent.zo + (ent.getZ() - ent.zo) * partialTick
                );
                fallbackPos = drawPos;
            }
            float cur = age + partialTick;
            float fade = cur > (maxAge - 10.0f) ? Math.max(0.0f, (maxAge - cur) / 10.0f) : Math.min(1.0f, cur / 5.0f);
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawKitsuneTalisman3D(poseStack, drawPos, 0.46f * fade,
                    timeSec * 3.0f, timeSec * 5.0f, 1.00f, 0.48f, 0.08f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    private static void triggerPhoenixSwoopVfx(Vec3 pos, Vec3 dir, int vfxId) {
        EFFECTS.add(new PhoenixSwoopConeEffect(pos, dir));
        for (VfxEffect eff : EFFECTS) {
            if (eff instanceof PhoenixFlightWingsEffect pf && pf.vfxId == vfxId) {
                pf.startSwoop();
                return;
            }
        }
    }

    // 8A. «ПОЛЁТ ФЕНИКСА» — огромные 12-бл. машущие крылья, которые складываются в стрелу во время рывка!
    private static class PhoenixFlightWingsEffect implements VfxEffect {
        final int casterId, maxAge, vfxId;
        final float halfSpan;
        boolean swooping = false;
        int swoopAge = 0;
        int age = 0;

        PhoenixFlightWingsEffect(int casterId, int duration, int vfxId, float halfSpan) {
            this.casterId = casterId; this.maxAge = Math.max(30, duration);
            this.vfxId = vfxId; this.halfSpan = halfSpan;
        }

        void startSwoop() {
            this.swooping = true;
            this.swoopAge = 0;
        }

        @Override
        public boolean tick() {
            age++;
            if (swooping) {
                swoopAge++;
                return swoopAge < 12;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity ent = mc.level.getEntity(casterId);
                if (ent != null && ent.isAlive() && age % 2 == 0) {
                    Vec3 look = ent.getLookAngle().normalize();
                    Vec3 p = ent.position().add(0.0, 1.0, 0.0).subtract(look.scale(1.2));
                    spawnEmber(p.add((RNG.nextDouble() - 0.5) * 1.4, (RNG.nextDouble() - 0.5) * 0.8, (RNG.nextDouble() - 0.5) * 1.4),
                            look.scale(-0.08), 0.14f, 16, 1.00f, age % 4 == 0 ? 0.82f : 0.34f, 0.06f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity ent = mc.level.getEntity(casterId);
            if (ent == null || !ent.isAlive()) return;
            if (ent == mc.player && mc.options.getCameraType().isFirstPerson()) return;

            float cur = (float) age + partialTick;
            float open = Math.min(1.0f, cur / 8.0f);
            float fade = swooping
                    ? Math.max(0.0f, 1.0f - ((float) swoopAge + partialTick) / 12.0f)
                    : (cur > (float) maxAge - 14.0f ? Math.max(0.0f, ((float) maxAge - cur) / 14.0f) : 1.0f);
            float fold = swooping ? Math.min(0.85f, ((float) swoopAge + partialTick) * 0.35f) : 0.0f;

            Vec3 pPos = new Vec3(
                    ent.xo + (ent.getX() - ent.xo) * partialTick,
                    ent.yo + (ent.getY() - ent.yo) * partialTick + 1.25,
                    ent.zo + (ent.getZ() - ent.zo) * partialTick
            );
            Vec3 look = ent.getViewVector(partialTick).normalize();
            Vec3 upVec = new Vec3(0.0, 1.0, 0.0);

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawPhoenixWings3D(poseStack, pPos.subtract(look.scale(0.35)), look, upVec,
                    halfSpan, open, fold, timeSec * (swooping ? 12.0f : 6.2f), 1.00f, 0.36f, 0.05f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 8B. Свето-огненный ударный конус в момент старта «Рывка-Стрелы Феникса»!
    private static class PhoenixSwoopConeEffect implements VfxEffect {
        final Vec3 origin, dir;
        int age = 0;
        static final int MAX_AGE = 14;

        PhoenixSwoopConeEffect(Vec3 origin, Vec3 dir) {
            this.origin = origin;
            this.dir = dir.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : dir.normalize();
            for (int i = 0; i < 24; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.16 + RNG.nextDouble() * 0.32;
                spawnEmber(origin, this.dir.scale(0.25).add(Math.cos(a) * sp, (RNG.nextDouble() - 0.5) * sp, Math.sin(a) * sp),
                        0.15f, 14, 1.00f, i % 2 == 0 ? 0.84f : 0.32f, 0.06f);
            }
        }

        @Override public boolean tick() { return ++age < MAX_AGE; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = ((float) age + partialTick) / (float) MAX_AGE;
            float fade = Math.max(0.0f, 1.0f - t * t);
            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawVolumetricFlameSlash3D(poseStack, origin.add(dir.scale(t * 14.0)), dir,
                    2.2f + t * 1.4f, 2.5f, 1.85f * fade, 0.0f, 1.00f, 0.42f, 0.05f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, origin, dir, 1.2f + t * 3.8f, timeSec * 4.0f,
                    1.00f, 0.82f, 0.24f, 0.88f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 9. ПАРНЫЕ «ВРАТА ПЕКЛА» (v0.47.0: 7.5-м обсидианово-золотая арка Тории + живая стена пламени внутри!)
    private static class InfernoPortalGateEffect implements VfxEffect {
        final Vec3 base, facing; final int maxAge; final boolean isSecond; int age = 0;

        InfernoPortalGateEffect(Vec3 base, Vec3 facing, int duration, boolean isSecond) {
            this.base = base;
            Vec3 f = new Vec3(facing.x, 0.0, facing.z);
            this.facing = f.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
            this.maxAge = Math.max(60, duration);
            this.isSecond = isSecond;
            for (int i = 0; i < 28; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, r = 0.6 + RNG.nextDouble() * 2.6;
                spawnEmber(base.add(Math.cos(a) * r, 0.4 + RNG.nextDouble() * 5.0, Math.sin(a) * r),
                        new Vec3(0.0, 0.14 + RNG.nextDouble() * 0.18, 0.0), 0.15f, 22,
                        1.00f, isSecond ? 0.84f : 0.36f, isSecond ? 0.24f : 0.05f);
            }
        }

        @Override
        public boolean tick() {
            age++;
            if (age < maxAge - 14 && age % 3 == 0) {
                Vec3 right = facing.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
                double s = (RNG.nextDouble() - 0.5) * 4.2;
                double h = 0.4 + RNG.nextDouble() * 5.8;
                spawnEmber(base.add(right.scale(s)).add(0.0, h, 0.0),
                        facing.scale(0.06).add(0.0, 0.08, 0.0), 0.13f, 20,
                        1.00f, isSecond ? 0.82f : 0.38f, isSecond ? 0.22f : 0.05f);
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float open = Math.min(1.0f, cur / 12.0f);
            float ease = 1.0f - (1.0f - open) * (1.0f - open) * (1.0f - open);
            float fade = cur > (maxAge - 16.0f) ? Math.max(0.0f, (maxAge - cur) / 16.0f) : 1.0f;
            float env = ease * fade;

            // 1. Компактная раскалённая магмовая площадка под аркой
            VfxMeshBuilder.beginTranslucent(ModShaders.MOLTEN_CRUST);
            VfxMeshBuilder.drawMoltenDisc3D(poseStack, base.add(0.0, 0.06, 0.0), 3.4f * ease, timeSec * 0.1f, 1.0f, 1.0f, 1.0f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();

            // 2. Тёмный вулканический каркас арки Тории (7.5 м x 5.2 м!)
            VfxMeshBuilder.beginTranslucent(ModShaders.EARTH_STONE);
            VfxMeshBuilder.drawInfernoPortalFrame3D(poseStack, base, facing, 2.55f, 7.2f, env,
                    0.26f, 0.12f, 0.10f, 0.98f * fade);
            VfxMeshBuilder.endAdditive();

            // 3. Огненная кайма вокруг обсидиановой рамы + живая вертикальная завеса пламени ВНУТРИ арки!
            VfxMeshBuilder.beginTranslucent(ModShaders.FLAME_WALL);
            VfxMeshBuilder.drawInfernoPortalSheet3D(poseStack, base, facing, 2.55f, 7.2f, env,
                    1.00f, isSecond ? 0.88f : 0.56f, isSecond ? 0.36f : 0.14f, 0.94f * fade);
            VfxMeshBuilder.endAdditive();

            VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
            VfxMeshBuilder.drawInfernoPortalFrame3D(poseStack, base.add(0.0, -0.05, 0.0), facing, 2.62f, 7.3f, env,
                    1.00f, isSecond ? 0.68f : 0.34f, isSecond ? 0.16f : 0.04f, 0.42f * fade);
            VfxMeshBuilder.endAdditive();

            // 4. Вращающееся руническое кольцо-ориентир внутри портала
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, base.add(0.0, 3.2f * env, 0.0), facing,
                    1.75f * env, timeSec * (isSecond ? -1.4f : 1.4f),
                    1.00f, isSecond ? 0.88f : 0.46f, isSecond ? 0.32f : 0.08f, 0.72f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 9B. Кольцо-вспышка при пролёте игрока, врага или снаряда сквозь Врата Пекла!
    private static class InfernoPortalPulseEffect implements VfxEffect {
        final Vec3 center; final int maxAge; final float radius; int age = 0;

        InfernoPortalPulseEffect(Vec3 center, int duration, float radius) {
            this.center = center; this.maxAge = Math.max(10, duration); this.radius = radius;
            for (int i = 0; i < 16; i++) {
                double a = RNG.nextDouble() * Math.PI * 2.0, sp = 0.14 + RNG.nextDouble() * 0.28;
                spawnEmber(center, new Vec3(Math.cos(a) * sp, (RNG.nextDouble() - 0.3) * 0.22, Math.sin(a) * sp),
                        0.15f, 14, 1.00f, i % 2 == 0 ? 0.86f : 0.36f, i % 2 == 0 ? 0.28f : 0.05f);
            }
        }

        @Override public boolean tick() { return ++age < maxAge; }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float t = (age + partialTick) / (float) maxAge;
            float fade = Math.max(0.0f, 1.0f - t * t);
            VfxMeshBuilder.beginAdditive(ModShaders.MAGIC_RING);
            VfxMeshBuilder.drawMagicRing(poseStack, center, new Vec3(0.0, 1.0, 0.0),
                    0.8f + t * radius * 1.4f, timeSec * 4.0f, 1.00f, 0.78f, 0.20f, 0.90f * fade);
            VfxMeshBuilder.endAdditive();
        }
    }

    // 10. «ПИКИРОВАНИЕ ФЕНИКСА» (v0.47.0: 144-точечная C1-непрерывная траектория с креном в поворотах —
    //     НОЛЬ остановок, НОЛЬ Т-позы, ускоряющееся пикирование носом прямо в центр горящего круга!)
    private static class PhoenixDescentEffect implements VfxEffect {
        final Vec3 target;
        final float startAng, radius;
        final int maxAge;
        int age = 0;

        static final int SAMPLES = 144;
        static final float IMPACT_TICK = 72.0f;
        final Vec3[] pathPos = new Vec3[SAMPLES + 1];
        final Vec3[] pathFwd = new Vec3[SAMPLES + 1];
        final Vec3[] pathUp  = new Vec3[SAMPLES + 1];
        final float[] pathFold = new float[SAMPLES + 1];
        final List<Vec3> wakeCenter = new ArrayList<>(22);
        final List<Vec3> wakeL = new ArrayList<>(18);
        final List<Vec3> wakeR = new ArrayList<>(18);

        private static float smoothstep(float e0, float e1, float x) {
            float t = Math.max(0.0f, Math.min(1.0f, (x - e0) / (e1 - e0)));
            return t * t * (3.0f - 2.0f * t);
        }

        private static Vec3 rotateAroundAxis(Vec3 v, Vec3 axis, float rad) {
            double c = Math.cos(rad), s = Math.sin(rad);
            double dot = v.dot(axis);
            return v.scale(c).add(axis.cross(v).scale(s)).add(axis.scale(dot * (1.0 - c)));
        }

        PhoenixDescentEffect(Vec3 target, Vec3 flatDir, int duration, float radius) {
            this.target = target;
            Vec3 f = new Vec3(flatDir.x, 0.0, flatDir.z);
            f = f.lengthSqr() < 1e-6 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
            this.startAng = (float) Math.atan2(-f.z, -f.x);
            this.maxAge = Math.max(92, duration);
            this.radius = radius;

            // Предрасчитываем непрерывную гладкую траекторию скольжения БЕЗ единой остановки!
            double theta = this.startAng;
            for (int i = 0; i <= SAMPLES; i++) {
                float u = (float) i / (float) SAMPLES;
                double omega = 13.66 * (1.0 - 0.45 * smoothstep(0.44f, 0.98f, u));
                if (i > 0) theta += omega / (double) SAMPLES;

                double flare = Math.sin(smoothstep(0.40f, 0.70f, u) * Math.PI) * 2.2;
                double pullIn = Math.pow(Math.max(0.0f, (u - 0.62f) / 0.38f), 1.6);
                double rad = (radius + flare) * (1.0 - pullIn);

                double climb = smoothstep(0.38f, 0.74f, u);
                double diveT = Math.max(0.0, (u - 0.70) / 0.30);
                double dive = diveT * diveT * (0.45 + 0.55 * diveT);
                double yy = 3.4 + climb * 23.6 - dive * 25.8;

                pathPos[i] = target.add(Math.cos(theta) * rad, yy, Math.sin(theta) * rad);
                pathFold[i] = smoothstep(0.70f, 0.92f, u) * 0.74f;
            }

            // Параллельный перенос нормали + естественный крен внутрь поворота (ZERO gimbal flip!)
            Vec3 prevUp = new Vec3(0.0, 1.0, 0.0);
            for (int i = 0; i <= SAMPLES; i++) {
                int i0 = Math.max(0, i - 1);
                int i1 = Math.min(SAMPLES, i + 1);
                Vec3 tan = pathPos[i1].subtract(pathPos[i0]);
                tan = tan.lengthSqr() < 1e-6 ? new Vec3(0.0, -1.0, 0.0) : tan.normalize();
                pathFwd[i] = tan;

                // Проекция предыдущего up на плоскость, перпендикулярную новому fwd
                Vec3 projUp = prevUp.subtract(tan.scale(prevUp.dot(tan)));
                if (projUp.lengthSqr() < 1e-5) {
                    Vec3 radialIn = new Vec3(target.x - pathPos[i].x, 0.0, target.z - pathPos[i].z);
                    projUp = radialIn.lengthSqr() > 1e-4 ? radialIn.normalize() : new Vec3(0.0, 0.0, 1.0);
                } else {
                    projUp = projUp.normalize();
                }
                prevUp = projUp;

                // Плавный крен крылом внутрь круга (около -24° на вираже, распрямляется на пикировании!)
                float u = (float) i / (float) SAMPLES;
                float bank = -0.42f * (1.0f - smoothstep(0.68f, 0.94f, u));
                pathUp[i] = rotateAroundAxis(projUp, tan, bank).normalize();
            }
        }

        private Vec3 sampleVec(Vec3[] arr, float cur) {
            float idxF = Math.max(0.0f, Math.min((float) SAMPLES, (cur / IMPACT_TICK) * (float) SAMPLES));
            int i0 = (int) idxF;
            int i1 = Math.min(SAMPLES, i0 + 1);
            return arr[i0].lerp(arr[i1], idxF - (float) i0);
        }

        private float sampleFold(float cur) {
            float idxF = Math.max(0.0f, Math.min((float) SAMPLES, (cur / IMPACT_TICK) * (float) SAMPLES));
            int i0 = (int) idxF;
            int i1 = Math.min(SAMPLES, i0 + 1);
            return pathFold[i0] + (pathFold[i1] - pathFold[i0]) * (idxF - (float) i0);
        }

        @Override
        public boolean tick() {
            age++;
            if (age <= 72) {
                float cur = (float) age;
                Vec3 p = sampleVec(pathPos, cur);
                Vec3 fwd = sampleVec(pathFwd, cur).normalize();
                Vec3 up = sampleVec(pathUp, cur).normalize();
                Vec3 right = fwd.cross(up).normalize();

                wakeCenter.add(p.subtract(fwd.scale(2.8)));
                if (wakeCenter.size() > 22) wakeCenter.remove(0);
                wakeL.add(p.add(right.scale(-3.2)));
                if (wakeL.size() > 18) wakeL.remove(0);
                wakeR.add(p.add(right.scale(3.2)));
                if (wakeR.size() > 18) wakeR.remove(0);

                for (int i = 0; i < 4; i++) {
                    spawnEmber(p.add((RNG.nextDouble() - 0.5) * 2.4, (RNG.nextDouble() - 0.5) * 1.2, (RNG.nextDouble() - 0.5) * 2.4),
                            new Vec3(0.0, -0.06, 0.0), 0.16f, 20, 1.00f, i % 2 == 0 ? 0.80f : 0.28f, i % 2 == 0 ? 0.18f : 0.03f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float endFade = cur > (maxAge - 16.0f) ? Math.max(0.0f, (maxAge - cur) / 16.0f) : 1.0f;

            // 1. Огненная стена-кольцо (поджигается ровно следом за Фениксом за первые 33 тика!)
            float arcSpan = Math.min(1.0f, cur / 33.0f) * 6.28318f;
            float wallH = (cur < 33.0f ? 3.8f : (cur < IMPACT_TICK ? 4.8f : 4.8f * endFade));
            if (arcSpan > 0.05f && endFade > 0.02f) {
                VfxMeshBuilder.beginTranslucent(ModShaders.FLAME_WALL);
                VfxMeshBuilder.drawFlameWallCurtain3D(poseStack, target, radius, startAng, arcSpan,
                        wallH, 14.0f * (arcSpan / 6.28318f), 48, 0.96f * endFade);
                VfxMeshBuilder.endAdditive();
            }

            // 2. После удара (тик 72) — магмовый кратер и 36-метровый столб пламени!
            if (cur >= IMPACT_TICK) {
                float p = (cur - IMPACT_TICK) / Math.max(1.0f, (float) maxAge - IMPACT_TICK);
                VfxMeshBuilder.beginTranslucent(ModShaders.MOLTEN_CRUST);
                VfxMeshBuilder.drawMoltenDisc3D(poseStack, target.add(0.0, 0.08, 0.0), radius * 1.06f, startAng, 1.0f, 1.0f, 1.0f, 0.96f * endFade);
                VfxMeshBuilder.endAdditive();

                float pilFade = Math.max(0.0f, 1.0f - p * 1.35f);
                if (pilFade > 0.02f) {
                    VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
                    VfxMeshBuilder.drawPlasmaPillar(poseStack, target.add(0.0, -0.2, 0.0), 36.0f * pilFade, 5.2f * pilFade,
                            timeSec * 4.2f, 1.00f, 0.34f, 0.04f, 0.96f * pilFade);
                    VfxMeshBuilder.endAdditive();

                    VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                    VfxMeshBuilder.drawSunbeamCone(poseStack, target.add(0.0, 36.0, 0.0), target.add(0.0, -0.2, 0.0),
                            1.8f * pilFade, 3.8f * pilFade, timeSec * 3.0f, 1.00f, 0.84f, 0.24f, 0.85f * pilFade);
                    VfxMeshBuilder.endAdditive();
                }
            }

            // 3. Сам 18-блоковый СКУЛЬПТУРНЫЙ ФЕНИКС + живые огненные шлейфы за крыльями и хвостом!
            if (cur < IMPACT_TICK + 3.0f) {
                Vec3 p = sampleVec(pathPos, cur);
                Vec3 fwd = sampleVec(pathFwd, cur).normalize();
                Vec3 upVec = sampleVec(pathUp, cur).normalize();
                float open = Math.min(1.0f, cur / 6.0f);
                float fold = sampleFold(cur);
                float pFade = cur > IMPACT_TICK ? Math.max(0.0f, 1.0f - (cur - IMPACT_TICK) / 3.0f) : open;

                VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
                VfxMeshBuilder.drawSculptedPhoenix3D(poseStack, p, fwd, upVec,
                        2.15f, open, fold, timeSec * (cur <= 36.0f ? 6.8f : 10.5f), timeSec, 0.98f * pFade);
                if (wakeCenter.size() >= 2) {
                    VfxMeshBuilder.drawRibbon(poseStack, wakeCenter, camPos, 0.85f * pFade, 1.00f, 0.42f, 0.06f, 0.78f * pFade);
                }
                if (wakeL.size() >= 2) {
                    VfxMeshBuilder.drawRibbon(poseStack, wakeL, camPos, 0.34f * pFade, 1.00f, 0.76f, 0.18f, 0.68f * pFade);
                }
                if (wakeR.size() >= 2) {
                    VfxMeshBuilder.drawRibbon(poseStack, wakeR, camPos, 0.34f * pFade, 1.00f, 0.76f, 0.18f, 0.68f * pFade);
                }
                VfxMeshBuilder.endAdditive();
            }
        }
    }

    // 11. УЛЬТА «ПАДЕНИЕ СОЛНЦА» — 17-БЛОКОВОЕ СОЛНЦЕ (+28 БЛ.) -> МЕДЛЕННОЕ ПАДЕНИЕ -> 38-М СТОЛП И 10С МАГМЫ!
    private static class FallingSunUltEffect implements VfxEffect {
        final Vec3 target; final int maxAge; final float sunRadius; int age = 0;
        static final int DROP_START = 52;
        static final int IMPACT_TICK = 84;

        FallingSunUltEffect(Vec3 target, int duration, float sunRadius) {
            this.target = target; this.maxAge = Math.max(120, duration); this.sunRadius = Math.max(6.0f, sunRadius);
        }

        @Override
        public boolean tick() {
            age++;
            if (age < IMPACT_TICK && age % 2 == 0) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = 6.0 + RNG.nextDouble() * 14.0;
                    Vec3 sp = target.add(Math.cos(a) * r, 0.4 + RNG.nextDouble() * 4.0, Math.sin(a) * r);
                    spawnEmber(sp, new Vec3(-Math.cos(a) * 0.24, 0.55, -Math.sin(a) * 0.24),
                            0.18f, 24, 1.00f, i % 2 == 0 ? 0.82f : 0.34f, i % 2 == 0 ? 0.22f : 0.04f);
                }
            } else if (age > IMPACT_TICK && age < maxAge - 16 && age % 2 == 0) {
                for (int i = 0; i < 6; i++) {
                    double a = RNG.nextDouble() * Math.PI * 2.0, r = Math.sqrt(RNG.nextDouble()) * 20.0;
                    spawnEmber(target.add(Math.cos(a) * r, 0.35, Math.sin(a) * r),
                            new Vec3(0.0, 0.16 + RNG.nextDouble() * 0.20, 0.0), 0.16f, 28,
                            1.00f, i % 3 == 0 ? 0.84f : 0.32f, i % 3 == 0 ? 0.24f : 0.04f);
                }
            }
            return age < maxAge;
        }

        @Override
        public void render(PoseStack poseStack, Vec3 camPos, float partialTick, float timeSec) {
            float cur = age + partialTick;
            float fade = cur > (maxAge - 22.0f) ? Math.max(0.0f, (maxAge - cur) / 22.0f) : 1.0f;

            float crustOpen = Math.min(1.0f, cur / 40.0f);
            float crustR = (cur >= IMPACT_TICK ? 22.5f : 20.0f) * crustOpen;
            VfxMeshBuilder.beginTranslucent(ModShaders.MOLTEN_CRUST);
            VfxMeshBuilder.drawMoltenDisc3D(poseStack, target.add(0.0, 0.08, 0.0), crustR, timeSec * 0.04f, 1.0f, 1.0f, 1.0f, 0.96f * fade);
            VfxMeshBuilder.endAdditive();

            if (cur <= IMPACT_TICK + 6.0f) {
                float grow = Math.min(1.0f, cur / (float) DROP_START);
                float growEase = 1.0f - (1.0f - grow) * (1.0f - grow);
                float rSun = (1.8f + (sunRadius - 1.8f) * growEase) * (1.0f + 0.03f * (float) Math.sin(timeSec * 5.0f));
                double yPos;
                if (cur < DROP_START) {
                    yPos = 28.0 + Math.sin(timeSec * 1.8) * 0.45;
                } else {
                    float dp = Math.min(1.0f, (cur - DROP_START) / (float) (IMPACT_TICK - DROP_START));
                    float dropEase = dp * dp;
                    yPos = 28.0 * (1.0 - dropEase) + (rSun * 0.45) * dropEase;
                }
                float sFade = cur > IMPACT_TICK ? Math.max(0.0f, 1.0f - (cur - IMPACT_TICK) / 6.0f) : 1.0f;
                Vec3 sunC = target.add(0.0, yPos, 0.0);

                VfxMeshBuilder.beginTranslucent(ModShaders.FIRE_PLASMA);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 0.92f, 16, 24, timeSec * 1.8f,
                        1.00f, 0.48f, 0.08f, 0.98f * sFade);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 0.62f, 12, 18, -timeSec * 2.6f,
                        1.00f, 0.94f, 0.56f, 0.88f * sFade);
                VfxMeshBuilder.drawPlasmaSphere(poseStack, sunC, rSun * 1.24f, 14, 20, timeSec * 2.1f,
                        1.00f, 0.58f, 0.12f, 0.48f * sFade);
                VfxMeshBuilder.drawArmillarySphere(poseStack, sunC, rSun * 1.42f, timeSec * 0.75f,
                        1.00f, 0.82f, 0.24f, 0.65f * sFade);
                VfxMeshBuilder.endAdditive();
            }

            if (cur >= IMPACT_TICK && cur <= IMPACT_TICK + 42.0f) {
                float p = (cur - IMPACT_TICK) / 42.0f;
                float pf = Math.max(0.0f, 1.0f - p * p);
                VfxMeshBuilder.beginTranslucent(ModShaders.PHOENIX_FLAME);
                VfxMeshBuilder.drawPlasmaPillar(poseStack, target.add(0.0, -0.2, 0.0), 38.0f * pf, 7.2f * pf,
                        timeSec * 3.2f, 1.00f, 0.34f, 0.04f, 0.96f * pf);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginTranslucent(ModShaders.FLAME_WALL);
                VfxMeshBuilder.drawFlameWallCurtain3D(poseStack, target, 2.5f + p * 23.0f, 0.0f, 6.28318f,
                        8.5f * pf, 18.0f, 48, 0.94f * pf);
                VfxMeshBuilder.endAdditive();

                VfxMeshBuilder.beginAdditive(ModShaders.SUN_RAYS);
                VfxMeshBuilder.drawSunbeamCone(poseStack, target.add(0.0, 38.0, 0.0), target.add(0.0, -0.2, 0.0),
                        2.0f * pf, 4.8f * pf, -timeSec * 3.4f, 1.00f, 0.92f, 0.48f, 0.85f * pf);
                VfxMeshBuilder.endAdditive();
            }
        }
    }
}
