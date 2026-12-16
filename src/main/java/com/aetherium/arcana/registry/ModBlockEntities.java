package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.block.ArcaneAltarBlockEntity;
import com.aetherium.arcana.block.ArcaneForgeBlockEntity;
import com.aetherium.arcana.block.AwakeningAltarBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, AetheriumMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneAltarBlockEntity>> ARCANE_ALTAR =
            BLOCK_ENTITIES.register("arcane_altar", () ->
                    BlockEntityType.Builder.of(ArcaneAltarBlockEntity::new, ModBlocks.ARCANE_ALTAR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcaneForgeBlockEntity>> ARCANE_FORGE =
            BLOCK_ENTITIES.register("arcane_forge", () ->
                    BlockEntityType.Builder.of(ArcaneForgeBlockEntity::new, ModBlocks.ARCANE_FORGE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AwakeningAltarBlockEntity>> AWAKENING_ALTAR =
            BLOCK_ENTITIES.register("awakening_altar", () ->
                    BlockEntityType.Builder.of(AwakeningAltarBlockEntity::new, ModBlocks.AWAKENING_ALTAR.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
