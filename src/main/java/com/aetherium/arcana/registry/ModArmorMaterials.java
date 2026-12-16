package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;

public class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, AetheriumMod.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ARCANE_ROBES =
            ARMOR_MATERIALS.register("arcane_robes", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 5);
                        map.put(ArmorItem.Type.CHESTPLATE, 6);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 5);
                    }),
                    22, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.AMETHYST_SHARD),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("arcane_robes"))), 1.5f, 0.0f
            ));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ZEPHYR_BOOTS =
            ARMOR_MATERIALS.register("zephyr_boots", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 3);
                        map.put(ArmorItem.Type.LEGGINGS, 5);
                        map.put(ArmorItem.Type.CHESTPLATE, 6);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 5);
                    }),
                    24, SoundEvents.ARMOR_EQUIP_GOLD, () -> Ingredient.of(Items.FEATHER),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("zephyr_boots"))), 2.0f, 0.0f
            ));

    // 1. Владыка Пепла (Некромант / Смерть)
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ASHEN_LICH =
            ARMOR_MATERIALS.register("ashen_lich", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 3);
                        map.put(ArmorItem.Type.LEGGINGS, 6);
                        map.put(ArmorItem.Type.CHESTPLATE, 7);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 6);
                    }),
                    22, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Items.BONE),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("ashen_lich"))), 2.0f, 0.05f
            ));

    // 2. Солнечный Серафим (Боевой Маг Света — прочные латы + крылья)
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SOLAR_SERAPH =
            ARMOR_MATERIALS.register("solar_seraph", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 3);
                        map.put(ArmorItem.Type.LEGGINGS, 6);
                        map.put(ArmorItem.Type.CHESTPLATE, 8);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 7);
                    }),
                    25, SoundEvents.ARMOR_EQUIP_GOLD, () -> Ingredient.of(Items.GOLD_INGOT),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("solar_seraph"))), 2.5f, 0.05f
            ));

    // 3. Астральный Звездочёт (Чистый Кастер — макс. зачарование и мана)
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ASTRAL_ORACLE =
            ARMOR_MATERIALS.register("astral_oracle", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 2);
                        map.put(ArmorItem.Type.LEGGINGS, 5);
                        map.put(ArmorItem.Type.CHESTPLATE, 6);
                        map.put(ArmorItem.Type.HELMET, 3);
                        map.put(ArmorItem.Type.BODY, 5);
                    }),
                    28, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.of(Items.AMETHYST_SHARD),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("astral_oracle"))), 1.5f, 0.0f
            ));

    // 4. Ледниковый Рыцарь (Тяжёлый Крио-Танк — макс. броня, твёрдость и анти-отбрасывание!)
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> GLACIAL_KNIGHT =
            ARMOR_MATERIALS.register("glacial_knight", () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
                        map.put(ArmorItem.Type.BOOTS, 3);
                        map.put(ArmorItem.Type.LEGGINGS, 6);
                        map.put(ArmorItem.Type.CHESTPLATE, 8);
                        map.put(ArmorItem.Type.HELMET, 4);
                        map.put(ArmorItem.Type.BODY, 8);
                    }),
                    20, SoundEvents.ARMOR_EQUIP_DIAMOND, () -> Ingredient.of(Items.BLUE_ICE),
                    List.of(new ArmorMaterial.Layer(AetheriumMod.id("glacial_knight"))), 3.0f, 0.10f
            ));

    public static void register(IEventBus eventBus) {
        ARMOR_MATERIALS.register(eventBus);
    }
}
