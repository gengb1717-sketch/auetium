package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ArcaneGolemEntity;
import com.aetherium.arcana.entity.ShadowReaperEntity;
import com.aetherium.arcana.entity.UndeadServantEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModEntityEvents {

    @SubscribeEvent
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.ARCANE_GOLEM.get(), ArcaneGolemEntity.createAttributes().build());
        event.put(ModEntities.SHADOW_REAPER.get(), ShadowReaperEntity.createAttributes().build());
        event.put(ModEntities.UNDEAD_SERVANT.get(), UndeadServantEntity.createAttributes().build());
    }
}
