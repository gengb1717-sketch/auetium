package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.item.ArchmageCloakItem;
import com.aetherium.arcana.item.AstralCompassItem;
import com.aetherium.arcana.item.AstralGreatswordItem;
import com.aetherium.arcana.item.ChronoCubeItem;
import com.aetherium.arcana.item.CrimsonMoonAmuletItem;
import com.aetherium.arcana.item.EternalElixirItem;
import com.aetherium.arcana.item.AetherEssenceItem;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.item.MagicalSetArmorItem;
import net.minecraft.world.item.ArmorItem;
import com.aetherium.arcana.item.PrismaticStaffItem;
import com.aetherium.arcana.item.RingOfAetherItem;
import com.aetherium.arcana.item.SealingDiamondItem;
import com.aetherium.arcana.item.SoulLanternItem;
import com.aetherium.arcana.item.FrostHeartRelicItem;
import com.aetherium.arcana.item.PhoenixFeatherRelicItem;
import com.aetherium.arcana.item.SingularityCoreRelicItem;
import com.aetherium.arcana.item.SunDeityAmuletItem;
import com.aetherium.arcana.item.WizardHatItem;
import com.aetherium.arcana.item.ZephyrBootsItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AetheriumMod.MODID);

    public static final DeferredItem<GrimoireItem> GRIMOIRE = ITEMS.register("grimoire",
            () -> new GrimoireItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<AetherEssenceItem> AETHER_ESSENCE = ITEMS.register("aether_essence",
            () -> new AetherEssenceItem(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<BlockItem> ARCANE_ALTAR = ITEMS.register("arcane_altar",
            () -> new BlockItem(ModBlocks.ARCANE_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<BlockItem> AWAKENING_ALTAR = ITEMS.register("awakening_altar",
            () -> new BlockItem(ModBlocks.AWAKENING_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<BlockItem> ARCANE_FORGE = ITEMS.register("arcane_forge",
            () -> new BlockItem(ModBlocks.ARCANE_FORGE.get(), new Item.Properties().rarity(Rarity.EPIC)));

    public static final DeferredItem<WizardHatItem> WIZARD_HAT = ITEMS.register("wizard_hat",
            () -> new WizardHatItem(new Item.Properties().durability(320).rarity(Rarity.RARE)));

    public static final DeferredItem<ArchmageCloakItem> ARCHMAGE_CLOAK = ITEMS.register("archmage_cloak",
            () -> new ArchmageCloakItem(new Item.Properties().durability(460).rarity(Rarity.EPIC)));

    public static final DeferredItem<SunDeityAmuletItem> SUN_DEITY_AMULET = ITEMS.register("sun_deity_amulet",
            () -> new SunDeityAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<FrostHeartRelicItem> FROST_HEART_RELIC = ITEMS.register("frost_heart_relic",
            () -> new FrostHeartRelicItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<PhoenixFeatherRelicItem> PHOENIX_FEATHER_RELIC = ITEMS.register("phoenix_feather_relic",
            () -> new PhoenixFeatherRelicItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<SingularityCoreRelicItem> SINGULARITY_CORE_RELIC = ITEMS.register("singularity_core_relic",
            () -> new SingularityCoreRelicItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    // ==================== 8 FORGEABLE 3D MAGICAL ARTIFACTS ====================
    public static final DeferredItem<AstralGreatswordItem> ASTRAL_GREATSWORD = ITEMS.register("astral_greatsword",
            () -> new AstralGreatswordItem(new Item.Properties().durability(1800).rarity(Rarity.EPIC)));

    public static final DeferredItem<ChronoCubeItem> CHRONO_CUBE = ITEMS.register("chrono_cube",
            () -> new ChronoCubeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<RingOfAetherItem> RING_OF_AETHER = ITEMS.register("ring_of_aether",
            () -> new RingOfAetherItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<CrimsonMoonAmuletItem> CRIMSON_MOON_AMULET = ITEMS.register("crimson_moon_amulet",
            () -> new CrimsonMoonAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<EternalElixirItem> ETERNAL_ELIXIR = ITEMS.register("eternal_elixir",
            () -> new EternalElixirItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<ZephyrBootsItem> ZEPHYR_BOOTS = ITEMS.register("zephyr_boots",
            () -> new ZephyrBootsItem(new Item.Properties().durability(420).rarity(Rarity.EPIC)));

    public static final DeferredItem<PrismaticStaffItem> PRISMATIC_STAFF = ITEMS.register("prismatic_staff",
            () -> new PrismaticStaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<SoulLanternItem> SOUL_LANTERN_RELIC = ITEMS.register("soul_lantern_relic",
            () -> new SoulLanternItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final DeferredItem<AstralCompassItem> ASTRAL_COMPASS = ITEMS.register("astral_compass",
            () -> new AstralCompassItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<SealingDiamondItem> SEALING_DIAMOND = ITEMS.register("sealing_diamond",
            () -> new SealingDiamondItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));


    // ==================== 4 DELUXE 2-PIECE 3D MAGICAL ROBE SETS (v0.29.0 — 8 ITEMS!) ====================
    // 1. Владыка Пепла (Готический Капюшон + Саван)
    public static final DeferredItem<MagicalSetArmorItem> ASHEN_CROWN = ITEMS.register("ashen_crown",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.ASHEN_LICH, ModArmorMaterials.ASHEN_LICH,
                    ArmorItem.Type.HELMET, new Item.Properties().durability(480).rarity(Rarity.EPIC)));
    public static final DeferredItem<MagicalSetArmorItem> ASHEN_SHROUD = ITEMS.register("ashen_shroud",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.ASHEN_LICH, ModArmorMaterials.ASHEN_LICH,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(620).rarity(Rarity.EPIC)));

    // 2. Солнечный Серафим (Венец с Нимбом + Крылатая Мантия)
    public static final DeferredItem<MagicalSetArmorItem> SERAPH_HALO = ITEMS.register("seraph_halo",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.SOLAR_SERAPH, ModArmorMaterials.SOLAR_SERAPH,
                    ArmorItem.Type.HELMET, new Item.Properties().durability(500).rarity(Rarity.EPIC)));
    public static final DeferredItem<MagicalSetArmorItem> SERAPH_CUIRASS = ITEMS.register("seraph_cuirass",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.SOLAR_SERAPH, ModArmorMaterials.SOLAR_SERAPH,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(650).rarity(Rarity.EPIC)));

    // 3. Звёздный Оракул (Звёздная Шляпа + Звёздное Кимоно)
    public static final DeferredItem<MagicalSetArmorItem> ASTRAL_DIADEM = ITEMS.register("astral_diadem",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.ASTRAL_ORACLE, ModArmorMaterials.ASTRAL_ORACLE,
                    ArmorItem.Type.HELMET, new Item.Properties().durability(460).rarity(Rarity.EPIC)));
    public static final DeferredItem<MagicalSetArmorItem> ASTRAL_MANTLE = ITEMS.register("astral_mantle",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.ASTRAL_ORACLE, ModArmorMaterials.ASTRAL_ORACLE,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(580).rarity(Rarity.EPIC)));

    // 4. Ледниковый Архимаг (Капюшон Вечной Зимы + Шуба-Мантия)
    public static final DeferredItem<MagicalSetArmorItem> GLACIAL_VISOR = ITEMS.register("glacial_visor",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.GLACIAL_KNIGHT, ModArmorMaterials.GLACIAL_KNIGHT,
                    ArmorItem.Type.HELMET, new Item.Properties().durability(540).rarity(Rarity.EPIC)));
    public static final DeferredItem<MagicalSetArmorItem> GLACIAL_PLATE = ITEMS.register("glacial_plate",
            () -> new MagicalSetArmorItem(MagicalSetArmorItem.ArmorSetKind.GLACIAL_KNIGHT, ModArmorMaterials.GLACIAL_KNIGHT,
                    ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(700).rarity(Rarity.EPIC)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
