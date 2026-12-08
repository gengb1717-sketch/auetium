package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.magic.GrimoireData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AetheriumMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GrimoireData>> GRIMOIRE_DATA =
            DATA_COMPONENTS.registerComponentType("grimoire_data", builder ->
                    builder.persistent(GrimoireData.CODEC).networkSynchronized(GrimoireData.STREAM_CODEC));

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
