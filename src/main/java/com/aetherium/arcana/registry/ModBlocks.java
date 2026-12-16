package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.ArcaneAltarBlock;
import com.aetherium.arcana.block.ArcaneForgeBlock;
import com.aetherium.arcana.block.AwakeningAltarBlock;
import com.aetherium.arcana.block.SolidCloudBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AetheriumMod.MODID);

    public static final DeferredBlock<ArcaneAltarBlock> ARCANE_ALTAR = BLOCKS.register("arcane_altar",
            () -> new ArcaneAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(5.0f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.STONE)
                    .lightLevel(state -> 8)
                    .noOcclusion()));

    public static final DeferredBlock<ArcaneForgeBlock> ARCANE_FORGE = BLOCKS.register("arcane_forge",
            () -> new ArcaneForgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(6.0f, 1200.0f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.ANVIL)
                    .lightLevel(state -> 11)
                    .noOcclusion()));

    public static final DeferredBlock<AwakeningAltarBlock> AWAKENING_ALTAR = BLOCKS.register("awakening_altar",
            () -> new AwakeningAltarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD).strength(6.0f, 1200.0f).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE).lightLevel(state -> 13).noOcclusion()));

    public static final DeferredBlock<SolidCloudBlock> SOLID_CLOUD = BLOCKS.register("solid_cloud",
            () -> new SolidCloudBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW).strength(-1.0f, 3600000.0f).noLootTable()
                    .sound(SoundType.WOOL).lightLevel(state -> 10).noOcclusion()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
