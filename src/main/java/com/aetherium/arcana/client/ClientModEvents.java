package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.model.ArcaneRobesArmorModel;
import com.aetherium.arcana.client.model.ArcaneGolemModel;
import com.aetherium.arcana.client.model.ShadowReaperModel;
import com.aetherium.arcana.client.model.FrostDragonModel;
import com.aetherium.arcana.client.model.UndeadServantModel;
import com.aetherium.arcana.client.model.AshenLichArmorModel;
import com.aetherium.arcana.client.model.AstralOracleArmorModel;
import com.aetherium.arcana.client.model.GlacialKnightArmorModel;
import com.aetherium.arcana.client.model.SolarSeraphArmorModel;
import com.aetherium.arcana.client.model.ZephyrBootsArmorModel;
import com.aetherium.arcana.registry.ModAwakenedEntities;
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
        event.register(ModMenus.AWAKENING_ALTAR.get(), AwakeningAltarScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_ALTAR.get(), ArcaneAltarRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARCANE_FORGE.get(), ArcaneForgeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.AWAKENING_ALTAR.get(), AwakeningAltarRenderer::new);
        event.registerEntityRenderer(ModEntities.ARCANE_GOLEM.get(), ArcaneGolemRenderer::new);
        event.registerEntityRenderer(ModEntities.SHADOW_REAPER.get(), ShadowReaperRenderer::new);
        event.registerEntityRenderer(ModEntities.UNDEAD_SERVANT.get(), UndeadServantRenderer::new);
        event.registerEntityRenderer(ModAwakenedEntities.FROST_DRAGON.get(), FrostDragonRenderer::new);
        event.registerEntityRenderer(ModAwakenedEntities.ICE_HOURGLASS.get(), IceHourglassRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ArcaneRobesArmorModel.LAYER_LOCATION, ArcaneRobesArmorModel::createBodyLayer);
        event.registerLayerDefinition(ZephyrBootsArmorModel.LAYER_LOCATION, ZephyrBootsArmorModel::createBodyLayer);
        event.registerLayerDefinition(ArcaneGolemModel.LAYER_LOCATION, ArcaneGolemModel::createBodyLayer);
        event.registerLayerDefinition(ShadowReaperModel.LAYER_LOCATION, ShadowReaperModel::createBodyLayer);
        event.registerLayerDefinition(UndeadServantModel.LAYER_LOCATION, UndeadServantModel::createBodyLayer);
        event.registerLayerDefinition(FrostDragonModel.LAYER_LOCATION, FrostDragonModel::createBodyLayer);
        event.registerLayerDefinition(AshenLichArmorModel.LAYER_LOCATION, AshenLichArmorModel::createBodyLayer);
        event.registerLayerDefinition(SolarSeraphArmorModel.LAYER_LOCATION, SolarSeraphArmorModel::createBodyLayer);
        event.registerLayerDefinition(AstralOracleArmorModel.LAYER_LOCATION, AstralOracleArmorModel::createBodyLayer);
        event.registerLayerDefinition(GlacialKnightArmorModel.LAYER_LOCATION, GlacialKnightArmorModel::createBodyLayer);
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

        event.registerItem(new IClientItemExtensions() {
            private AshenLichArmorModel<?> model;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new AshenLichArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(AshenLichArmorModel.LAYER_LOCATION));
                }
                model.animateFor(livingEntity, equipmentSlot);
                return model;
            }
        }, ModItems.ASHEN_CROWN.get(), ModItems.ASHEN_SHROUD.get());

        event.registerItem(new IClientItemExtensions() {
            private SolarSeraphArmorModel<?> model;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new SolarSeraphArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(SolarSeraphArmorModel.LAYER_LOCATION));
                }
                model.animateFor(livingEntity, equipmentSlot);
                return model;
            }
        }, ModItems.SERAPH_HALO.get(), ModItems.SERAPH_CUIRASS.get());

        event.registerItem(new IClientItemExtensions() {
            private AstralOracleArmorModel<?> model;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new AstralOracleArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(AstralOracleArmorModel.LAYER_LOCATION));
                }
                model.animateFor(livingEntity, equipmentSlot);
                return model;
            }
        }, ModItems.ASTRAL_DIADEM.get(), ModItems.ASTRAL_MANTLE.get());

        event.registerItem(new IClientItemExtensions() {
            private GlacialKnightArmorModel<?> model;
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity livingEntity, ItemStack itemStack,
                                                          EquipmentSlot equipmentSlot, HumanoidModel<?> original) {
                if (model == null) {
                    model = new GlacialKnightArmorModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(GlacialKnightArmorModel.LAYER_LOCATION));
                }
                model.animateFor(livingEntity, equipmentSlot);
                return model;
            }
        }, ModItems.GLACIAL_VISOR.get(), ModItems.GLACIAL_PLATE.get());
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(AetheriumMod.id("spell_hud"), SpellHudOverlay::render);
    }
}
