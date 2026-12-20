package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.FrostDragonEntity;
import com.aetherium.arcana.entity.IceHourglassEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModAwakenedEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, AetheriumMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FrostDragonEntity>> FROST_DRAGON =
            ENTITIES.register("frost_dragon", () -> EntityType.Builder
                    .of(FrostDragonEntity::new, MobCategory.CREATURE)
                    .sized(3.2f, 2.6f)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .build("frost_dragon"));

    public static final DeferredHolder<EntityType<?>, EntityType<IceHourglassEntity>> ICE_HOURGLASS =
            ENTITIES.register("ice_hourglass", () -> EntityType.Builder
                    .of(IceHourglassEntity::new, MobCategory.MISC)
                    .sized(2.6f, 4.4f)
                    .clientTrackingRange(14)
                    .updateInterval(2)
                    .build("ice_hourglass"));

    public static void register(IEventBus modEventBus) {
        ENTITIES.register(modEventBus);
    }

    @SubscribeEvent
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(FROST_DRAGON.get(), FrostDragonEntity.createAttributes().build());
        event.put(ICE_HOURGLASS.get(), IceHourglassEntity.createAttributes().build());
    }
}
