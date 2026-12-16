package com.aetherium.arcana.magic;

import com.aetherium.arcana.registry.ModItems;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.function.Supplier;

/**
 * Реестр всех 8 уникальных магических артефактов, выковываемых в Арканной Кузне.
 */
public final class ArcaneForgeRecipes {

    public record IngredientReq(Item item, int count) {}

    public record ForgeRecipe(
            String id,
            String displayName,
            String category,
            int accentHex,
            int xpLevelCost,
            Supplier<? extends Item> resultItem,
            List<IngredientReq> ingredients,
            String shortSummary
    ) {
        public ItemStack createResult() {
            return new ItemStack(resultItem.get());
        }
    }

    private static final List<ForgeRecipe> RECIPES = List.of(
            new ForgeRecipe(
                    "astral_greatsword",
                    "Клинок Звёздного Рассвета",
                    "Оружие",
                    0x70D6FF,
                    6,
                    ModItems.ASTRAL_GREATSWORD,
                    List.of(
                            new IngredientReq(Items.DIAMOND_SWORD, 1),
                            new IngredientReq(Items.AMETHYST_SHARD, 6),
                            new IngredientReq(Items.GOLD_INGOT, 4),
                            new IngredientReq(Items.ENDER_PEARL, 2)
                    ),
                    "Удар +8 Маны • ПКМ: 3D-дуга звёздной плазмы на 10 бл."
            ),
            new ForgeRecipe(
                    "chrono_cube",
                    "Хроно-Куб Эфира",
                    "Магический Куб",
                    0x6EF5FF,
                    12,
                    ModItems.CHRONO_CUBE,
                    List.of(
                            new IngredientReq(Items.CLOCK, 1),
                            new IngredientReq(Items.DIAMOND, 4),
                            new IngredientReq(Items.GOLD_BLOCK, 1),
                            new IngredientReq(Items.AMETHYST_SHARD, 8)
                    ),
                    "Пасс.: -20% КД • ПКМ: Сброс всех КД + купол Замедления Времени!"
            ),
            new ForgeRecipe(
                    "ring_of_aether",
                    "Кольцо Бесконечного Потока",
                    "Кольцо",
                    0x4AB8FF,
                    6,
                    ModItems.RING_OF_AETHER,
                    List.of(
                            new IngredientReq(Items.GOLD_INGOT, 6),
                            new IngredientReq(Items.DIAMOND, 2),
                            new IngredientReq(Items.LAPIS_LAZULI, 8)
                    ),
                    "Пасс.: +40 Маны, +25% реген, -10% расход • ПКМ: Прилив Эфира (+65% MP)"
            ),
            new ForgeRecipe(
                    "crimson_moon_amulet",
                    "Амулет Кровавой Луны",
                    "Амулет",
                    0xFF426E,
                    8,
                    ModItems.CRIMSON_MOON_AMULET,
                    List.of(
                            new IngredientReq(Items.GOLD_INGOT, 4),
                            new IngredientReq(Items.REDSTONE_BLOCK, 2),
                            new IngredientReq(Items.GHAST_TEAR, 1),
                            new IngredientReq(Items.AMETHYST_SHARD, 4)
                    ),
                    "Пасс.: 10% вампиризм магии • ПКМ: Жатва Луны (высасывает ХП)"
            ),
            new ForgeRecipe(
                    "eternal_elixir",
                    "Вечный Эликсир Арканы",
                    "Зелье",
                    0xC87BFF,
                    5,
                    ModItems.ETERNAL_ELIXIR,
                    List.of(
                            new IngredientReq(Items.GLASS_BOTTLE, 3),
                            new IngredientReq(Items.GOLDEN_APPLE, 1),
                            new IngredientReq(Items.AMETHYST_SHARD, 6),
                            new IngredientReq(Items.BLAZE_POWDER, 4)
                    ),
                    "3 бесконечных заряда (реген 14с): +8 ХП, +50 Маны и снятие дебаффов!"
            ),
            new ForgeRecipe(
                    "zephyr_boots",
                    "Сапоги Небесного Зефира",
                    "3D Броня",
                    0xFFD866,
                    8,
                    ModItems.ZEPHYR_BOOTS,
                    List.of(
                            new IngredientReq(Items.DIAMOND_BOOTS, 1),
                            new IngredientReq(Items.FEATHER, 8),
                            new IngredientReq(Items.GOLD_INGOT, 4),
                            new IngredientReq(Items.PHANTOM_MEMBRANE, 2)
                    ),
                    "3D-крылья на ногах: +25% скорость, 0 урона от падения и Двойной Прыжок!"
            ),
            new ForgeRecipe(
                    "prismatic_staff",
                    "Посох Призматического Грома",
                    "Посох",
                    0xB87AFF,
                    10,
                    ModItems.PRISMATIC_STAFF,
                    List.of(
                            new IngredientReq(Items.BLAZE_ROD, 2),
                            new IngredientReq(Items.DIAMOND, 3),
                            new IngredientReq(Items.AMETHYST_SHARD, 8),
                            new IngredientReq(Items.LIGHTNING_ROD, 1)
                    ),
                    "Пасс. (в любой руке): +18% урон магии • ПКМ: цепной разряд на 5 целей!"
            ),
            new ForgeRecipe(
                    "soul_lantern_relic",
                    "Фонарь Блуждающих Душ",
                    "Реликвия",
                    0x42F5E8,
                    9,
                    ModItems.SOUL_LANTERN_RELIC,
                    List.of(
                            new IngredientReq(Items.SOUL_LANTERN, 1),
                            new IngredientReq(Items.GOLD_INGOT, 4),
                            new IngredientReq(Items.ENDER_PEARL, 3),
                            new IngredientReq(Items.DIAMOND, 2)
                    ),
                    "Пасс.: 2 3D-огонька-хранителя • ПКМ: рой 5 самонаводящихся душ с хилом!"
            ),
            new ForgeRecipe(
                    "astral_compass",
                    "Астральный Компас",
                    "Карманный План",
                    0xB882FF,
                    10,
                    ModItems.ASTRAL_COMPASS,
                    List.of(
                            new IngredientReq(Items.COMPASS, 1),
                            new IngredientReq(Items.ENDER_EYE, 4),
                            new IngredientReq(Items.AMETHYST_SHARD, 8),
                            new IngredientReq(Items.GOLD_INGOT, 4)
                    ),
                    "Пасс.: +20 Маны • ПКМ: переносит в личный Астральный План (21×21 для стройки) и обратно!"
            )
    );

    private ArcaneForgeRecipes() {}

    public static List<ForgeRecipe> getAll() {
        return RECIPES;
    }

    public static ForgeRecipe byId(String id) {
        for (ForgeRecipe r : RECIPES) {
            if (r.id().equals(id)) return r;
        }
        return null;
    }

    public static int countItem(Inventory inv, Item target) {
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.is(target)) {
                total += st.getCount();
            }
        }
        return total;
    }

    public static boolean hasAllIngredients(Inventory inv, ForgeRecipe recipe) {
        for (IngredientReq req : recipe.ingredients()) {
            if (countItem(inv, req.item()) < req.count()) return false;
        }
        return true;
    }

    public static void consumeIngredients(Inventory inv, ForgeRecipe recipe) {
        for (IngredientReq req : recipe.ingredients()) {
            int toTake = req.count();
            for (int i = 0; i < inv.getContainerSize() && toTake > 0; i++) {
                ItemStack st = inv.getItem(i);
                if (!st.isEmpty() && st.is(req.item())) {
                    int take = Math.min(toTake, st.getCount());
                    st.shrink(take);
                    toTake -= take;
                }
            }
        }
        inv.setChanged();
    }
}
