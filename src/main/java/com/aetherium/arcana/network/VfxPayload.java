package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientVfxHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VfxPayload(
        int vfxType,
        double x, double y, double z,
        double dx, double dy, double dz,
        float scale
) implements CustomPacketPayload {

    // Fire & General VFX
    public static final int TYPE_CAST_SIGIL = 0;
    public static final int TYPE_SOLAR_LANCE = 1;
    public static final int TYPE_SOLAR_IMPACT = 2;
    public static final int TYPE_INFERNO_VORTEX = 3;
    public static final int TYPE_ALTAR_RITUAL = 4;
    public static final int TYPE_PHOENIX_FAN = 5;
    public static final int TYPE_SUPERNOVA_RING = 6;
    public static final int TYPE_BLAZING_DASH = 7;
    public static final int TYPE_FIRE_PILLAR = 8;
    public static final int TYPE_METEOR_CALL = 9;
    public static final int TYPE_METEOR_IMPACT = 10;
    public static final int TYPE_SOLAR_CROWN_AURA = 11;
    public static final int TYPE_SOLAR_BEAM = 12;

    // Ice School VFX
    public static final int TYPE_CAST_SIGIL_ICE = 13;
    public static final int TYPE_ALTAR_RITUAL_ICE = 14;
    public static final int TYPE_FROST_SHATTER = 15;
    public static final int TYPE_ICE_BEAM_TETHER = 16;
    public static final int TYPE_FROST_BEACON = 17;
    public static final int TYPE_GLACIAL_BASTION = 18;
    public static final int TYPE_STALACTITE_PORTAL = 19;
    public static final int TYPE_STALACTITE_DROP = 20;
    public static final int TYPE_CRYO_ANCHOR = 21;
    public static final int TYPE_SHATTER_WAVE = 22;
    public static final int TYPE_GLACIAL_RIFT = 23;
    public static final int TYPE_WINTERS_DOMAIN = 24;
    public static final int TYPE_ICE_SPEAR_DART = 25;

    // Slime School VFX (Epic)
    public static final int TYPE_CAST_SIGIL_SLIME = 26;
    public static final int TYPE_ALTAR_RITUAL_SLIME = 27;
    public static final int TYPE_SLIME_SPLASH = 28;
    public static final int TYPE_SLIME_GLOB_STEP = 29;
    public static final int TYPE_SLIME_GLIDE_TRAIL = 30;
    public static final int TYPE_SLIME_SIPHON_BEAM = 31;
    public static final int TYPE_SLIME_MIRE = 32;
    public static final int TYPE_SLIME_TRAMPOLINE = 33;
    public static final int TYPE_VISCOUS_EMBRACE = 34;
    public static final int TYPE_GELATINOUS_TITAN = 35;

    // Gravity School VFX (Mythic)
    public static final int TYPE_CAST_SIGIL_GRAVITY = 36;
    public static final int TYPE_ALTAR_RITUAL_GRAVITY = 37;
    public static final int TYPE_GRAV_SHOCKWAVE = 38;     // Космическая ударная волна-кратер
    public static final int TYPE_GRAV_PULSE_WAVE = 39;    // Летящая волна искажения пространства
    public static final int TYPE_ZERO_G_DRIFT_TRAIL = 40; // Орбитальный шлейф невесомого полёта
    public static final int TYPE_GRAV_TETHER_BEAM = 41;   // Гравитационная нить захвата (A->B)
    public static final int TYPE_ZERO_G_SANCTUARY = 42;   // Космический купол абсолютной невесомости
    public static final int TYPE_GRAVITY_CRUSH = 43;      // Падающая сверху печать-пресс
    public static final int TYPE_SATURN_RINGS = 44;       // Наклонные планетные кольца Сатурна с лунами
    public static final int TYPE_BLACK_HOLE = 45;         // ЧЁРНАЯ ДЫРА (горизонт событий + аккреция + джеты!)
        public static final int TYPE_SKY_INVERSION = 46;

    // Ash School VFX (Uncommon)
    public static final int TYPE_CAST_SIGIL_ASH = 47;
    public static final int TYPE_ALTAR_RITUAL_ASH = 48;
    public static final int TYPE_ASH_BURST = 49;          // Взрыв пепла и углей
    public static final int TYPE_CINDER_STREAM = 50;      // Струя пепла Угольной Метки (A->B)
    public static final int TYPE_ASH_CLOUD = 51;          // Облако дыма (Пепельная Завеса / Удушающий Туман)
    public static final int TYPE_SMOLDER_BLINK = 52;      // Теневой рывок пеплом (A->B)
    public static final int TYPE_ASH_DECOY = 53;          // Пепельный фантом-приманка
    public static final int TYPE_PYROCLASTIC_FALL = 54;   // Грозовая вулканическая туча пеплопада
    public static final int TYPE_CINDER_PILLAR = 55;      // Столб детонации Угольной Метки

    // Cloud School VFX (Rare)
    public static final int TYPE_CAST_SIGIL_CLOUD = 56;
    public static final int TYPE_ALTAR_RITUAL_CLOUD = 57;
    public static final int TYPE_CUMULUS_STRIKE = 58;
    public static final int TYPE_CLOUD_IMPACT = 59;
    public static final int TYPE_LULLABY_CLOUD = 60;
    public static final int TYPE_NIMBUS_RIDE = 61;
    public static final int TYPE_THUNDERHEAD = 62;
    public static final int TYPE_THUNDERHEAD_MOVE = 63;
    public static final int TYPE_LIGHTNING_STRIKE = 64;
    public static final int TYPE_SUNBREAK_BLESSING = 65;
    public static final int TYPE_CLOUD_ANVIL = 66;
    public static final int TYPE_STARRY_SLUMBER = 67;
    public static final int TYPE_SUPERCELL_TEMPEST = 68;
    public static final int TYPE_CLOUD_FIST_SLAM = 69;

    // Earth School VFX (Common)
    public static final int TYPE_CAST_SIGIL_EARTH = 70;
    public static final int TYPE_ALTAR_RITUAL_EARTH = 71;
    public static final int TYPE_EARTH_SEISMIC_BURST = 72;
    public static final int TYPE_EARTH_BOULDER = 73;
    public static final int TYPE_EARTH_SPIKE = 74;
    public static final int TYPE_EARTH_RAMPART = 75;
    public static final int TYPE_EARTH_BURROW = 76;
    public static final int TYPE_GAIA_HAMMER = 77;
    public static final int TYPE_EARTHQUAKE_FAULT = 78;
    public static final int TYPE_MONOLITH_CATACLYSM = 79;
    public static final int TYPE_MONOLITH_SLAM = 80;

    // Mythic Void School VFX
    public static final int TYPE_CAST_SIGIL_VOID = 81;
    public static final int TYPE_ALTAR_RITUAL_VOID = 82;
    public static final int TYPE_VOID_BURST = 83;
    public static final int TYPE_RIFT_SLASH = 84;
    public static final int TYPE_VOID_BLINK_PORTALS = 85;
    public static final int TYPE_VOID_BEAM = 86;
    public static final int TYPE_RIFT_TURRET = 87;
    public static final int TYPE_ANNIHILATION_RAY = 88;
    public static final int TYPE_RIFT_STORM = 89;
    public static final int TYPE_REALITY_COLLAPSE = 90;
    public static final int TYPE_VOID_PORTAL_GATE = 91;
    public static final int TYPE_VOID_ERUPTION = 92;
    public static final int TYPE_VOID_TENTACLE_GRAB = 93;
    public static final int TYPE_VOID_EJECT_PORTAL = 94;

    // Epic Star School VFX
    public static final int TYPE_CAST_SIGIL_STARS = 95;
    public static final int TYPE_ALTAR_RITUAL_STARS = 96;
    public static final int TYPE_STAR_BURST = 97;
    public static final int TYPE_STAR_DART = 98;
    public static final int TYPE_STAR_LINK_PULSE = 99;
    public static final int TYPE_CONSTELLATION_BIND = 100;
    public static final int TYPE_POLARIS_BEACON = 101;
    public static final int TYPE_ASTRAL_SHIFT = 102;
    public static final int TYPE_ZODIAC_PILLAR = 103;
    public static final int TYPE_CELESTIAL_ORRERY = 104;
    public static final int TYPE_STAR_LANCE_DROP = 105;
    public static final int TYPE_STAR_SUPERNOVA = 106;
    public static final int TYPE_CELESTIAL_BOW = 107;
    public static final int TYPE_STAR_NEBULA = 108;
    public static final int TYPE_ASTRAL_SWAP = 109;
    public static final int TYPE_CONSTELLATION_CAGE = 110;
    public static final int TYPE_BINARY_STAR_UPDATE = 111;
    public static final int TYPE_STARFALL_CURSOR = 112;
    public static final int TYPE_STAR_PULSAR = 113;
    public static final int TYPE_QUASAR_BEAM = 114;

    // Arcane Forge & 8 3D Artifacts VFX
    public static final int TYPE_FORGE_CRAFT = 115;
    public static final int TYPE_ASTRAL_SLASH = 116;
    public static final int TYPE_CHRONO_DOME = 117;
    public static final int TYPE_CRIMSON_SIPHON = 118;
    public static final int TYPE_ZEPHYR_JUMP = 119;
    public static final int TYPE_PRISMATIC_ARC = 120;
    public static final int TYPE_SOUL_WISP_FLIGHT = 121;
    public static final int TYPE_ELIXIR_HEAL = 122;

    // Secret Rune School VFX
    public static final int TYPE_CAST_SIGIL_RUNES = 123;
    public static final int TYPE_ALTAR_RITUAL_RUNES = 124;
    public static final int TYPE_RUNE_BURST = 125;
    public static final int TYPE_RUNE_MINE = 126;
    public static final int TYPE_RUNE_WARD = 127;
    public static final int TYPE_RUNE_SILENCE = 128;
    public static final int TYPE_RUNE_WAYPOINT = 129;
    public static final int TYPE_RUNE_OVERCHARGE = 130;
    public static final int TYPE_RUNE_BEAM = 131;
    public static final int TYPE_RUNE_SANCTUM = 132;
    public static final int TYPE_RUNE_WORD_OF_POWER = 133;

    // Secret Golemancy School VFX
    public static final int TYPE_CAST_SIGIL_GOLEM = 134;
    public static final int TYPE_ALTAR_RITUAL_GOLEM = 135;
    public static final int TYPE_GOLEM_BURST = 136;
    public static final int TYPE_GOLEM_CONSTRUCT_SYNC = 137;
    public static final int TYPE_GOLEM_BOLT = 138;
    public static final int TYPE_GOLEM_TITAN_PUNCH = 139;
    public static final int TYPE_GOLEM_FACTORY = 140;
    public static final int TYPE_GOLEM_STOMP = 141;
    public static final int TYPE_RUNE_SPEAR = 142;
    public static final int TYPE_RUNE_CHAINS = 143;
    public static final int TYPE_RUNE_DEATH_STRIKE = 144;
    public static final int TYPE_RUNE_MIRROR_FOLLOW = 145;

    // Ice School v0.17.0 Overhaul VFX
    public static final int TYPE_ICE_BREATH = 146;
    public static final int TYPE_ICE_BOWLING_START = 147;
    public static final int TYPE_ICE_BOWLING_UPDATE = 148;
    public static final int TYPE_ICE_DOMINO_VEIN = 149;
    public static final int TYPE_ICE_BRIDGE = 150;
    public static final int TYPE_ICE_HALBERD_SWEEP = 151;
    public static final int TYPE_ICE_BARRAGE_PORTALS = 152;

    // Lightning School VFX (v0.19.0)
    public static final int TYPE_CAST_SIGIL_LIGHTNING = 153;
    public static final int TYPE_ALTAR_RITUAL_LIGHTNING = 154;
    public static final int TYPE_LIGHTNING_BURST = 155;
    public static final int TYPE_LIGHTNING_ARC_BEAM = 156;
    public static final int TYPE_THUNDER_JAVELIN = 157;
    public static final int TYPE_VOLT_STEP_TRAIL = 158;
    public static final int TYPE_TESLA_PYLON = 159;
    public static final int TYPE_RAILGUN_SURGE = 160;
    public static final int TYPE_MAGNETIC_POLARITY = 161;
    public static final int TYPE_BALL_LIGHTNING = 162;
    public static final int TYPE_JUDGMENT_SPEARS = 163;
    public static final int TYPE_THUNDER_DRAGON = 164;

    // Rune School v0.21.0 Overhaul VFX
    public static final int TYPE_RUNE_AXE = 165;
    public static final int TYPE_RUNE_GIANT_STOMP = 166;
    public static final int TYPE_RUNE_SEAL_RITUAL = 167;

    // Epic Illusion School VFX (v0.22.0)
    public static final int TYPE_CAST_SIGIL_ILLUSION = 168;
    public static final int TYPE_ALTAR_RITUAL_ILLUSION = 169;
    public static final int TYPE_ILLUSION_BURST = 170;
    public static final int TYPE_PSYCHIC_LANCE = 171;
    public static final int TYPE_PHANTOM_CLONE_SPAWN = 172;
    public static final int TYPE_PHANTOM_CLONE_UPDATE = 173;
    public static final int TYPE_MIND_FOG = 174;
    public static final int TYPE_HYPNOTIC_EYE = 175;
    public static final int TYPE_PSYCHIC_BEAM = 176;
    public static final int TYPE_MIND_SHATTER_MIRROR = 177;
    public static final int TYPE_MIRROR_LABYRINTH = 178;
    public static final int TYPE_ILLUSION_STEALTH_PUFF = 179;
    public static final int TYPE_PHANTOM_BLITZ = 180;
    public static final int TYPE_TESSERACT_PARADOX = 181;

    // Mythic Death School VFX (v0.23.0)
    public static final int TYPE_CAST_SIGIL_DEATH = 182;
    public static final int TYPE_ALTAR_RITUAL_DEATH = 183;
    public static final int TYPE_DEATH_BURST = 184;
    public static final int TYPE_BLOOD_SCYTHE_SWEEP = 185;
    public static final int TYPE_GRAVE_SUMMON = 186;
    public static final int TYPE_CURSE_ZONE = 187;
    public static final int TYPE_CRIMSON_SPEAR = 188;
    public static final int TYPE_BLOOD_TENDRIL = 189;
    public static final int TYPE_BONE_CATACOMB = 190;
    public static final int TYPE_HEMORRHAGE_NOVA = 191;
    public static final int TYPE_NECROPOLIS_OVERLORD = 192;
    public static final int TYPE_CORPSE_SOUL_WISP = 193;
    public static final int TYPE_BLOOD_WHIP = 194;
    public static final int TYPE_VOODOO_TOTEM = 195;
    public static final int TYPE_BLOOD_BOIL = 196;
    public static final int TYPE_HEART_RUPTURE = 197;
    public static final int TYPE_BLOOD_ECLIPSE = 198;

    // Mythic Death School v0.25.0 Ground-Up Visual Overhaul VFX
    public static final int TYPE_DEVOUR_SKULL = 199;
    public static final int TYPE_TOMBSTONE_RISE = 200;
    public static final int TYPE_DEAD_HANDS_GRASP = 201;
    public static final int TYPE_BLOOD_PACT_CRESCENTS = 202;
    public static final int TYPE_GRIM_REAPER_EXEC = 203;
    public static final int TYPE_CORPSE_PILLAR = 204;
    public static final int TYPE_DEATH_GATE_MARCH = 205;

    // Mythic Death School v0.26.0 Black + Cold Spectral-Ash Overhaul VFX
    public static final int TYPE_DEATH_CRESCENT = 206;
    public static final int TYPE_ARISE_WAVE = 207;
    public static final int TYPE_SOUL_TETHER_LINK = 208;
    public static final int TYPE_SHADOW_EXCHANGE_LINE = 209;
    public static final int TYPE_SOUL_SIPHON_BEAM = 210;
    public static final int TYPE_ASH_PILLAR_BLAST = 211;
    public static final int TYPE_ASHEN_SOVEREIGN_AURA = 212;
    public static final int TYPE_REAPER_SUMMON_RIFT = 213;

    // Mythic Death School v0.27.0 ZERO-VORTEX Necromancer VFX
    public static final int TYPE_BONE_SPEAR_PROJ = 214;
    public static final int TYPE_BONE_DART_SHOT = 215;
    public static final int TYPE_BONE_SPIKE_ERUPT = 216;
    public static final int TYPE_CURSE_CROSS_MARK = 217;
    public static final int TYPE_BONE_SHATTER_BURST = 218;
    public static final int TYPE_SHADOW_BLINK_WISPS = 219;
    public static final int TYPE_SOUL_HARVEST_BOLT = 220;

    // Awakened Cloud School & Awakening Altar VFX (v0.34.0)
    public static final int TYPE_CAST_SIGIL_CLOUD_AWAKENED = 221;
    public static final int TYPE_ALTAR_RITUAL_CLOUD_AWAKENED = 222;
    public static final int TYPE_AWAKENING_RITUAL = 223;
    public static final int TYPE_AWAKENED_CLOUD_FIST = 224;
    public static final int TYPE_WALKABLE_CLOUD_ISLAND = 225;
    public static final int TYPE_THUNDERHEAD_STORM = 226;
    public static final int TYPE_MEGA_LIGHTNING_STRIKE = 227;
    public static final int TYPE_LULLABY_MIST_BANK = 228;
    public static final int TYPE_SOLAR_DEITY_BEAM = 229;
    public static final int TYPE_CLOUD_GATE_FIST = 230;
    public static final int TYPE_SOLAR_APOCALYPSE = 231;
    public static final int TYPE_DESCENDING_SKY_BOLT = 232;
    public static final int TYPE_TITANIC_LIGHTNING = 233;
    public static final int TYPE_THROWN_GIANT_LIGHTNING = 234;
    public static final int TYPE_SOLAR_DEITY_BEAM_UPDATE = 235;
    public static final int TYPE_SOLAR_APOCALYPSE_UPDATE = 236;
    public static final int TYPE_CLOUD_FISH_PROJ = 237;

    // Awakened Ice School VFX (v0.37.0 — Eternal Frost!)
    public static final int TYPE_CAST_SIGIL_ICE_AWAKENED = 238;
    public static final int TYPE_ALTAR_RITUAL_ICE_AWAKENED = 239;
    public static final int TYPE_ICE_AWAKENING_RITUAL = 240;
    public static final int TYPE_FROST_SEAL_SPEAR = 241;
    public static final int TYPE_FROST_SEAL_TREE = 242;
    public static final int TYPE_ICE_TREE_SHATTER = 243;
    public static final int TYPE_GLACIAL_LEVIATHAN = 244;
    public static final int TYPE_CRYO_PRISM_TRIANGLE = 245;
    public static final int TYPE_GLACIER_WAVE_DASH = 246;
    public static final int TYPE_ICEBERG_DROP = 247;
    public static final int TYPE_FROST_GUILLOTINE = 248;
    public static final int TYPE_ETERNAL_FROST_GARDEN = 249;
    public static final int TYPE_AGE_OF_WINTER_ULT = 250;
    public static final int TYPE_ICE_CHUNKS_UPDATE = 251;
    public static final int TYPE_FROST_FOOT_LOCK = 252;
    public static final int TYPE_AURORA_SKY_BEAM = 253;
    public static final int TYPE_FROST_LOTUS = 254;
    public static final int TYPE_FROST_LOTUS_SNAP = 255;

    // Awakened Fire School VFX (v0.45.0 — Primordial Flame!)
    public static final int TYPE_CAST_SIGIL_FIRE_AWAKENED = 256;
    public static final int TYPE_ALTAR_RITUAL_FIRE_AWAKENED = 257;
    public static final int TYPE_FIRE_AWAKENING_RITUAL = 258;
    public static final int TYPE_PHOENIX_WINGS_SLASH = 259;
    public static final int TYPE_PHOENIX_FEATHER_HOMING = 260;
    public static final int TYPE_FOX_NINE_TAILS = 261;
    public static final int TYPE_FOXFIRE_ORB = 262;
    public static final int TYPE_EARTH_ERUPTION = 263;
    public static final int TYPE_FIRE_FOX_DASH_CHAIN = 264;
    public static final int TYPE_PHOENIX_REBIRTH = 265;
    public static final int TYPE_SOLAR_FLARES = 266;
    public static final int TYPE_PHOENIX_DESCENT = 267;
    public static final int TYPE_FALLING_SUN_ULT = 268;
    public static final int TYPE_KITSUNE_LINK_FLASH = 269;
    public static final int TYPE_KITSUNE_MARK = 270;
    public static final int TYPE_INFERNO_PORTAL_PULSE = 271;
    public static final int TYPE_MOLTEN_BOULDER = 272;
    public static final int TYPE_MOLTEN_BOULDER_STATE = 273;
    public static final int TYPE_BOUNCING_MAGMA_ROCK = 274;
    public static final int TYPE_KITSUNE_DART = 275;
    public static final int TYPE_PHOENIX_SWOOP = 276;

    // Secret Time School VFX (v0.49.0 — Bronze, Chrono Glass, Deja Vu & River of Time!)
    public static final int TYPE_CAST_SIGIL_TIME = 277;
    public static final int TYPE_ALTAR_RITUAL_TIME = 278;
    public static final int TYPE_TIME_BURST = 279;
    public static final int TYPE_DEJA_VU_RIFT = 280;
    public static final int TYPE_TIME_PENDULUM = 281;
    public static final int TYPE_TIME_PENDULUM_UPDATE = 282;
    public static final int TYPE_TIME_DASH_AFTERIMAGE = 283;
    public static final int TYPE_TIME_LOOP_ANCHOR = 284;
    public static final int TYPE_TIME_LOOP_REWIND = 285;
    public static final int TYPE_TIME_MOMENT_DOME = 286;
    public static final int TYPE_TIME_MOMENT_SHATTER = 287;
    public static final int TYPE_TIME_CHRONOS_SHEARS = 288;
    public static final int TYPE_TIME_FATE_GEARS = 289;
    public static final int TYPE_TIME_FATE_GEARS_UPDATE = 290;
    public static final int TYPE_TIME_FATE_GEARS_CLASH = 291;
    public static final int TYPE_TIME_RIVER = 292;
    public static final int TYPE_TIME_RIVER_REVERSE = 293;
    public static final int TYPE_TIME_ZERO_SECOND = 294;
    public static final int TYPE_TIME_ZERO_SECOND_END = 295;

    // Awakened Gravity School VFX (v0.50.0 — Primordial Cosmos!)
    public static final int TYPE_CAST_SIGIL_COSMOS = 296;
    public static final int TYPE_ALTAR_RITUAL_COSMOS = 297;
    public static final int TYPE_COSMOS_AWAKENING_RITUAL = 298;
    public static final int TYPE_COSMOS_BURST = 299;
    public static final int TYPE_WHITE_DWARF_PROJ = 300;
    public static final int TYPE_MICRO_SINGULARITY = 301;
    public static final int TYPE_MICRO_SINGULARITY_END = 302;
    public static final int TYPE_VACUUM_WINGS = 303;
    public static final int TYPE_VACUUM_SLAM = 304;
    public static final int TYPE_FEROCIOUS_TIGER = 305;
    public static final int TYPE_FEROCIOUS_TIGER_INVERT = 306;
    public static final int TYPE_THREE_STARS_ORBIT = 307;
    public static final int TYPE_THREE_STARS_LAUNCH = 308;
    public static final int TYPE_STELLAR_PROJ = 309;
    public static final int TYPE_NEUTRON_BEACON = 310;
    public static final int TYPE_METEOR_RIFT_PORTAL = 311;
    public static final int TYPE_METEOR_PLANETOID = 312;
    public static final int TYPE_METEOR_RIFT_SPLIT = 313;
    public static final int TYPE_VACUUM_DOME = 314;
    public static final int TYPE_VACUUM_DOME_COLLAPSE = 315;
    public static final int TYPE_GALAXY_IMPACT_CHARGE = 316;
    public static final int TYPE_GALAXY_IMPACT_STRIKE = 317;
    public static final int TYPE_GARGANTUA_ULT = 318;
    public static final int TYPE_GARGANTUA_UPDATE = 319;
    public static final int TYPE_GARGANTUA_BIG_BANG = 320;

    public static final Type<VfxPayload> TYPE = new Type<>(AetheriumMod.id("vfx_spawn"));

    public static final StreamCodec<ByteBuf, VfxPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VfxPayload decode(ByteBuf buf) {
            int type = ByteBufCodecs.VAR_INT.decode(buf);
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            double dx = buf.readDouble();
            double dy = buf.readDouble();
            double dz = buf.readDouble();
            float scale = buf.readFloat();
            return new VfxPayload(type, x, y, z, dx, dy, dz, scale);
        }

        @Override
        public void encode(ByteBuf buf, VfxPayload val) {
            ByteBufCodecs.VAR_INT.encode(buf, val.vfxType);
            buf.writeDouble(val.x);
            buf.writeDouble(val.y);
            buf.writeDouble(val.z);
            buf.writeDouble(val.dx);
            buf.writeDouble(val.dy);
            buf.writeDouble(val.dz);
            buf.writeFloat(val.scale);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientVfxHooks.handlePacket(payload));
    }
}
