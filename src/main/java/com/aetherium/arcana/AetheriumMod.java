package com.aetherium.arcana;

import com.aetherium.arcana.network.ModNetwork;
import com.aetherium.arcana.registry.ModArmorMaterials;
import com.aetherium.arcana.registry.ModAttachments;
import com.aetherium.arcana.registry.ModBlockEntities;
import com.aetherium.arcana.registry.ModBlocks;
import com.aetherium.arcana.registry.ModCreativeTabs;
import com.aetherium.arcana.registry.ModDataComponents;
import com.aetherium.arcana.registry.ModAwakenedEntities;
import com.aetherium.arcana.registry.ModEntities;
import com.aetherium.arcana.registry.ModItems;
import com.aetherium.arcana.registry.ModMenus;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AetheriumMod.MODID)
public class AetheriumMod {
    public static final String MODID = "aetherium";
    public static final Logger LOGGER = LoggerFactory.getLogger(MODID);

    public AetheriumMod(IEventBus modEventBus, ModContainer modContainer) {
        ModAttachments.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModArmorMaterials.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModAwakenedEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(ModNetwork::register);
        LOGGER.info("Aetherium Arcana v0.50.2 initialized.");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
