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
                        output.accept(ModItems.ARCANE_FORGE.get());
                        output.accept(ModItems.GRIMOIRE.get());
                        output.accept(ModItems.WIZARD_HAT.get());
                        output.accept(ModItems.ARCHMAGE_CLOAK.get());
                        output.accept(ModItems.ZEPHYR_BOOTS.get());
                        output.accept(ModItems.SUN_DEITY_AMULET.get());
                        output.accept(ModItems.ASTRAL_GREATSWORD.get());
                        output.accept(ModItems.CHRONO_CUBE.get());
                        output.accept(ModItems.RING_OF_AETHER.get());
                        output.accept(ModItems.CRIMSON_MOON_AMULET.get());
                        output.accept(ModItems.ETERNAL_ELIXIR.get());
                        output.accept(ModItems.PRISMATIC_STAFF.get());
                        output.accept(ModItems.SOUL_LANTERN_RELIC.get());
                        output.accept(ModItems.SEALING_DIAMOND.get());
                        output.accept(ModItems.ASHEN_CROWN.get());
                        output.accept(ModItems.ASHEN_SHROUD.get());
                        output.accept(ModItems.ASHEN_TASSETS.get());
                        output.accept(ModItems.ASHEN_GREAVES.get());
                        output.accept(ModItems.SERAPH_HALO.get());
                        output.accept(ModItems.SERAPH_CUIRASS.get());
                        output.accept(ModItems.SERAPH_FAULDS.get());
                        output.accept(ModItems.SERAPH_SABATONS.get());
                        output.accept(ModItems.ASTRAL_DIADEM.get());
                        output.accept(ModItems.ASTRAL_MANTLE.get());
                        output.accept(ModItems.ASTRAL_HAKAMA.get());
                        output.accept(ModItems.ASTRAL_SLIPPERS.get());
                        output.accept(ModItems.GLACIAL_VISOR.get());
                        output.accept(ModItems.GLACIAL_PLATE.get());
                        output.accept(ModItems.GLACIAL_CUISSES.get());
                        output.accept(ModItems.GLACIAL_GREAVES.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }
}
