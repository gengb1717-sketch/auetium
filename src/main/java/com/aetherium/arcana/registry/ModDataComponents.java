package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.magic.GrimoireData;
import com.aetherium.arcana.magic.SealedSoulData;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AetheriumMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GrimoireData>> GRIMOIRE_DATA =
            DATA_COMPONENTS.registerComponentType("grimoire_data", builder ->
                    builder.persistent(GrimoireData.CODEC).networkSynchronized(GrimoireData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ELIXIR_CHARGES =
            DATA_COMPONENTS.registerComponentType("elixir_charges", builder ->
                    builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ELIXIR_RECHARGE =
            DATA_COMPONENTS.registerComponentType("elixir_recharge", builder ->
                    builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SealedSoulData>> SEALED_SOUL_DATA =
            DATA_COMPONENTS.registerComponentType("sealed_soul_data", builder ->
                    builder.persistent(SealedSoulData.CODEC).networkSynchronized(SealedSoulData.STREAM_CODEC));

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
