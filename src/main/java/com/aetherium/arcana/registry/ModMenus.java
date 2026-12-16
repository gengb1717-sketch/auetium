package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.menu.ArcaneAltarMenu;
import com.aetherium.arcana.menu.ArcaneForgeMenu;
import com.aetherium.arcana.menu.AwakeningAltarMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, AetheriumMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneAltarMenu>> ARCANE_ALTAR =
            MENUS.register("arcane_altar", () -> IMenuTypeExtension.create(ArcaneAltarMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ArcaneForgeMenu>> ARCANE_FORGE =
            MENUS.register("arcane_forge", () -> IMenuTypeExtension.create(ArcaneForgeMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<AwakeningAltarMenu>> AWAKENING_ALTAR =
            MENUS.register("awakening_altar", () -> IMenuTypeExtension.create(AwakeningAltarMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
