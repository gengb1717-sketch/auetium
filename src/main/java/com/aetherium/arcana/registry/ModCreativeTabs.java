package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AetheriumMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AETHERIUM_TAB =
            TABS.register("aetherium_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.aetherium"))
                    .icon(() -> ModItems.GRIMOIRE.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ModItems.ARCANE_ALTAR.get());
                        output.accept(ModItems.GRIMOIRE.get());
                        output.accept(ModItems.WIZARD_HAT.get());
                        output.accept(ModItems.ARCHMAGE_CLOAK.get());
                        output.accept(ModItems.SUN_DEITY_AMULET.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }
}
