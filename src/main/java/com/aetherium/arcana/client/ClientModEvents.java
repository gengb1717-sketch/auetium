package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.ArcaneRobesArmorModel;
import com.aetherium.arcana.client.model.ArcaneGolemModel;
import com.aetherium.arcana.client.model.ShadowReaperModel;
import com.aetherium.arcana.client.model.UndeadServantModel;
import com.aetherium.arcana.client.model.ZephyrBootsArmorModel;
import com.aetherium.arcana.registry.ModEntities;
import com.aetherium.arcana.registry.ModBlockEntities;
import com.aetherium.arcana.registry.ModItems;
import com.aetherium.arcana.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.ARCANE_ALTAR.get(), ArcaneAltarScreen::new);
        event.register(ModMenus.ARCANE_FORGE.get(), ArcaneForgeScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_ALTAR.get(), ArcaneAltarRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_FORGE.get(), ArcaneForgeRenderer::new);
        event.registerEntityRenderer(ModEntities.ARCANE_GOLEM.get(), ArcaneGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_REAPER.get(), ShadowReaperRenderer::new);
        event.registerEntityRenderer(ModEntities.UNDEAD_SERVANT.get(), UndeadServantRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ArcaneRobesArmorModel.LAYER_LOCATION, ArcaneRobesArmorModel::createBodyLayer);
        event.registerLayerDefinition(ZephyrBootsArmorModel.LAYER_LOCATION, ZephyrBootsArmorModel::createBodyLayer);
        event.registerLayerDefinition(ArcaneGolemModel.LAYER_LOCATION, ArcaneGolemModel::createBodyLayer);
        event.registerLayerDefinition(ShadowReaperModel.LAYER_LOCATION, ShadowReaperModel::createBodyLayer);
        event.registerLayerDefinition(UndeadServantModel.LAYER_LOCATION, UndeadServantModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions arcaneArmorExt = new IClientItemExtensions() {
            private ArcaneRobesArmorModel<?> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new ArcaneRobesArmorModel<>(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ArcaneRobesArmorModel.LAYER_LOCATION));
                }
                model.animateFor(livingEntity, equipmentSlot);
                return model;
            }
        };
        event.registerItem(arcaneArmorExt, ModItems.WIZARD_HAT.get(), ModItems.ARCHMAGE_CLOAK.get());

        IClientItemExtensions zephyrBootsExt = new IClientItemExtensions() {
            private ZephyrBootsArmorModel<?> model;

            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new ZephyrBootsArmorModel<>(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ZephyrBootsArmorModel.LAYER_LOCATION));
                }
                model.animateWings(livingEntity);
                return model;
            }
        };
        event.registerItem(zephyrBootsExt, ModItems.ZEPHYR_BOOTS.get());
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(AetheriumMod.id("spell_hud"), SpellHudOverlay::render);
    }
}
