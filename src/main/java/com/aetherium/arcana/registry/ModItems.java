package com.aetherium.arcana.registry;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.item.ArchmageCloakItem;
import com.aetherium.arcana.item.GrimoireItem;
import com.aetherium.arcana.item.SunDeityAmuletItem;
import com.aetherium.arcana.item.WizardHatItem;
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

    public static final DeferredItem<BlockItem> ARCANE_ALTAR = ITEMS.register("arcane_altar",
            () -> new BlockItem(ModBlocks.ARCANE_ALTAR.get(), new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<WizardHatItem> WIZARD_HAT = ITEMS.register("wizard_hat",
            () -> new WizardHatItem(new Item.Properties().durability(320).rarity(Rarity.RARE)));

    public static final DeferredItem<ArchmageCloakItem> ARCHMAGE_CLOAK = ITEMS.register("archmage_cloak",
            () -> new ArchmageCloakItem(new Item.Properties().durability(460).rarity(Rarity.EPIC)));

    public static final DeferredItem<SunDeityAmuletItem> SUN_DEITY_AMULET = ITEMS.register("sun_deity_amulet",
            () -> new SunDeityAmuletItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
