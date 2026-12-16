package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.entity.ArcaneGolemEntity;
import com.aetherium.arcana.entity.ShadowReaperEntity;
import com.aetherium.arcana.entity.UndeadServantEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, AetheriumMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ArcaneGolemEntity>> ARCANE_GOLEM =
            ENTITY_TYPES.register("arcane_golem", () ->
                    EntityType.Builder.of(ArcaneGolemEntity::new, MobCategory.MISC)
                            .sized(1.25f, 2.55f)
                            .clientTrackingRange(10)
                            .build("arcane_golem"));

    public static final DeferredHolder<EntityType<?>, EntityType<ShadowReaperEntity>> SHADOW_REAPER =
            ENTITY_TYPES.register("shadow_reaper", () ->
                    EntityType.Builder.of(ShadowReaperEntity::new, MobCategory.MISC)
                            .sized(1.05f, 2.85f)
                            .clientTrackingRange(12)
                            .build("shadow_reaper"));

    public static final DeferredHolder<EntityType<?>, EntityType<UndeadServantEntity>> UNDEAD_SERVANT =
            ENTITY_TYPES.register("undead_servant", () ->
                    EntityType.Builder.of(UndeadServantEntity::new, MobCategory.MISC)
                            .sized(0.75f, 2.05f)
                            .clientTrackingRange(10)
                            .build("undead_servant"));

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
