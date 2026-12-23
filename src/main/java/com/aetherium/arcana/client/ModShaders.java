package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModShaders {

    public static ShaderInstance FIRE_PLASMA;
    public static ShaderInstance FROST_CRYSTAL;
    public static ShaderInstance ASH_SMOKE;
    public static ShaderInstance SLIME_GEL;
    public static ShaderInstance GRAVITY_WARP;
    public static ShaderInstance EVENT_HORIZON;
    public static ShaderInstance CLOUD_FLUFF;
    public static ShaderInstance STORM_BOLT;
    public static ShaderInstance SUN_RAYS;
    public static ShaderInstance EARTH_STONE;
    public static ShaderInstance SEISMIC_CRACK;
    public static ShaderInstance VOID_RIFT;
    public static ShaderInstance VOID_TEAR;
    public static ShaderInstance VOID_DIMENSION;
    public static ShaderInstance VOID_FLOOR;
    public static ShaderInstance STAR_LIGHT;
    public static ShaderInstance CONSTELLATION;
    public static ShaderInstance STAR_NEBULA;
    public static ShaderInstance RUNE_GLYPH;
    public static ShaderInstance GOLEM_FORGE;
    public static ShaderInstance LIGHTNING_ARC;
    public static ShaderInstance ILLUSION_PRISM;
    public static ShaderInstance MIND_EYE;
    public static ShaderInstance BLOOD_CRIMSON;
    public static ShaderInstance NECRO_SOUL;
    public static ShaderInstance STORM_CLOUD;
    public static ShaderInstance AURORA_ICE;
    public static ShaderInstance AURORA_SKY;
    public static ShaderInstance PHOENIX_FLAME;
    public static ShaderInstance MOLTEN_CRUST;
    public static ShaderInstance FLAME_WALL;
    public static ShaderInstance CHRONO_GLASS;
    public static ShaderInstance CHRONO_DIAL;
    public static ShaderInstance CHRONO_SAND;
    public static ShaderInstance COSMOS_SKY;
    public static ShaderInstance SINGULARITY_LENS;
    public static ShaderInstance GALAXY_IMPACT;
    public static ShaderInstance STELLAR_SURFACE;
    public static ShaderInstance METEOR_CRUST;
    public static ShaderInstance MAGIC_RING;
    public static ShaderInstance EMBER_GLOW;

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_fire_plasma"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> FIRE_PLASMA = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_frost_crystal"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> FROST_CRYSTAL = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_ash_smoke"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> ASH_SMOKE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_slime_gel"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> SLIME_GEL = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_gravity_warp"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> GRAVITY_WARP = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_event_horizon"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> EVENT_HORIZON = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_cloud_fluff"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> CLOUD_FLUFF = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_storm_bolt"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> STORM_BOLT = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_sun_rays"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> SUN_RAYS = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_earth_stone"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> EARTH_STONE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_seismic_crack"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> SEISMIC_CRACK = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_void_rift"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> VOID_RIFT = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_void_tear"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> VOID_TEAR = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_void_dimension"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> VOID_DIMENSION = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_void_floor"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> VOID_FLOOR = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_star_light"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> STAR_LIGHT = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_constellation"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> CONSTELLATION = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_star_nebula"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> STAR_NEBULA = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_rune_glyph"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> RUNE_GLYPH = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_golem_forge"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> GOLEM_FORGE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_lightning_arc"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> LIGHTNING_ARC = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_illusion_prism"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> ILLUSION_PRISM = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_mind_eye"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> MIND_EYE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_blood_crimson"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> BLOOD_CRIMSON = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_necro_soul"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> NECRO_SOUL = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_storm_cloud"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> STORM_CLOUD = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_aurora_ice"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> AURORA_ICE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_aurora_sky"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> AURORA_SKY = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_phoenix_flame"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> PHOENIX_FLAME = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_molten_crust"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> MOLTEN_CRUST = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_flame_wall"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> FLAME_WALL = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_chrono_glass"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> CHRONO_GLASS = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_chrono_dial"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> CHRONO_DIAL = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_chrono_sand"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> CHRONO_SAND = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_cosmos_sky"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> COSMOS_SKY = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_singularity_lens"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> SINGULARITY_LENS = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_galaxy_impact"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> GALAXY_IMPACT = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_stellar_surface"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> STELLAR_SURFACE = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_meteor_crust"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> METEOR_CRUST = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_magic_ring"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> MAGIC_RING = shader
        );
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), AetheriumMod.id("aether_ember_glow"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                shader -> EMBER_GLOW = shader
        );
    }
}
