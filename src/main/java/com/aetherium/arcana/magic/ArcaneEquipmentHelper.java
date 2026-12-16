package com.aetherium.arcana.magic;

import com.aetherium.arcana.item.MagicalSetArmorItem;
import com.aetherium.arcana.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Центральный расчёт бонусов всей экипировки и 3D-комплектов брони Aetherium Arcana (v0.28.0):
 * - Шляпа Волшебника & Плащ Архимага (базовый сет мага)
 * - 4 уникальных 3D-комплекта по 4 предмета (Владыка Пепла, Солнечный Серафим, Астральный Звездочёт, Ледниковый Рыцарь)
 * - 8 артефактов Арканной Кузни
 */
public final class ArcaneEquipmentHelper {

    public static final float HAT_BONUS_MANA = 30.0f;
    public static final float HAT_REGEN_BONUS = 0.20f;
    public static final float HAT_CDR_BONUS = 0.10f;

    public static final float CLOAK_BONUS_MANA = 55.0f;
    public static final float CLOAK_REGEN_BONUS = 0.30f;
    public static final float CLOAK_DAMAGE_BONUS = 0.15f;
    public static final float CLOAK_MANA_COST_REDUCTION = 0.12f;

    public static final float SET_EXTRA_CDR = 0.10f;
    public static final float SET_EXTRA_DAMAGE = 0.08f;

    private ArcaneEquipmentHelper() {}

    public static boolean hasWizardHat(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WIZARD_HAT.get());
    }

    public static boolean hasArchmageCloak(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ARCHMAGE_CLOAK.get());
    }

    public static boolean hasZephyrBoots(Player player) {
        return player != null && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ZEPHYR_BOOTS.get());
    }

    public static boolean hasFullArchmageSet(Player player) {
        return hasWizardHat(player) && hasArchmageCloak(player);
    }

    public static int countSetPieces(Player player, MagicalSetArmorItem.ArmorSetKind kind) {
        if (player == null) return 0;
        int cnt = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack st = player.getItemBySlot(slot);
            if (st.getItem() instanceof MagicalSetArmorItem msa && msa.getSetKind() == kind) {
                cnt++;
            }
        }
        return cnt;
    }

    public static boolean hasFullAshenLichSet(Player player) {
        return countSetPieces(player, MagicalSetArmorItem.ArmorSetKind.ASHEN_LICH) >= 4;
    }

    public static boolean hasFullSolarSeraphSet(Player player) {
        return countSetPieces(player, MagicalSetArmorItem.ArmorSetKind.SOLAR_SERAPH) >= 4;
    }

    public static boolean hasFullAstralOracleSet(Player player) {
        return countSetPieces(player, MagicalSetArmorItem.ArmorSetKind.ASTRAL_ORACLE) >= 4;
    }

    public static boolean hasFullGlacialKnightSet(Player player) {
        return countSetPieces(player, MagicalSetArmorItem.ArmorSetKind.GLACIAL_KNIGHT) >= 4;
    }

    public static boolean hasInHands(Player player, Item item) {
        if (player == null) return false;
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }

    public static boolean hasInHotbarOrOffhand(Player player, Item item) {
        if (player == null) return false;
        if (player.getOffhandItem().is(item)) return true;
        var inv = player.getInventory();
        for (int i = 0; i < 9; i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.is(item)) return true;
        }
        return false;
    }

    public static boolean hasRingOfAether(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.RING_OF_AETHER.get());
    }

    public static boolean hasChronoCube(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.CHRONO_CUBE.get());
    }

    public static boolean hasCrimsonAmulet(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.CRIMSON_MOON_AMULET.get());
    }

    public static boolean hasPrismaticStaff(Player player) {
        return hasInHands(player, ModItems.PRISMATIC_STAFF.get());
    }

    public static boolean hasSoulLantern(Player player) {
        return hasInHotbarOrOffhand(player, ModItems.SOUL_LANTERN_RELIC.get());
    }

    public static float getGlacialDamageReduction(Player player) {
        if (player == null) return 0.0f;
        float red = 0.0f;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.GLACIAL_PLATE.get())) red += 0.06f;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.GLACIAL_CUISSES.get())) red += 0.05f;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GLACIAL_GREAVES.get())) red += 0.04f;
        return red;
    }

    public static float getBonusMaxMana(Player player) {
        if (player == null) return 0.0f;
        float bonus = 0.0f;
        if (hasWizardHat(player)) bonus += HAT_BONUS_MANA;
        if (hasArchmageCloak(player)) bonus += CLOAK_BONUS_MANA;
        if (hasZephyrBoots(player)) bonus += 15.0f;
        if (hasRingOfAether(player)) bonus += 40.0f;

        // 1. Владыка Пепла (всего +105)
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASHEN_CROWN.get())) bonus += 30.0f;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASHEN_SHROUD.get())) bonus += 40.0f;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASHEN_TASSETS.get())) bonus += 20.0f;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASHEN_GREAVES.get())) bonus += 15.0f;

        // 2. Солнечный Серафим (всего +90)
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SERAPH_HALO.get())) bonus += 25.0f;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SERAPH_CUIRASS.get())) bonus += 35.0f;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SERAPH_FAULDS.get())) bonus += 20.0f;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SERAPH_SABATONS.get())) bonus += 10.0f;

        // 3. Астральный Звездочёт (всего +145)
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASTRAL_DIADEM.get())) bonus += 40.0f;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASTRAL_MANTLE.get())) bonus += 50.0f;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASTRAL_HAKAMA.get())) bonus += 35.0f;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASTRAL_SLIPPERS.get())) bonus += 20.0f;

        // 4. Ледниковый Рыцарь (всего +80)
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GLACIAL_VISOR.get())) bonus += 20.0f;
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.GLACIAL_PLATE.get())) bonus += 30.0f;
        if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.GLACIAL_CUISSES.get())) bonus += 15.0f;
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.GLACIAL_GREAVES.get())) bonus += 15.0f;

        return bonus;
    }

    public static float getEffectiveMaxMana(Player player, WizardData wd) {
        return wd.getMaxMana() + getBonusMaxMana(player);
    }

    public static float getEffectiveManaRegen(Player player, WizardData wd) {
        float mult = 1.0f;
        if (player != null) {
            if (hasWizardHat(player)) mult += HAT_REGEN_BONUS;
            if (hasArchmageCloak(player)) mult += CLOAK_REGEN_BONUS;
            if (hasRingOfAether(player)) mult += 0.25f;
            if (hasPrismaticStaff(player)) mult += 0.15f;

            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASHEN_SHROUD.get())) mult += 0.15f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASHEN_TASSETS.get())) mult += 0.10f;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SERAPH_HALO.get())) mult += 0.15f;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SERAPH_CUIRASS.get())) mult += 0.15f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SERAPH_FAULDS.get())) mult += 0.10f;
            if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SERAPH_SABATONS.get())) mult += 0.05f;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASTRAL_DIADEM.get())) mult += 0.15f;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASTRAL_MANTLE.get())) mult += 0.20f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASTRAL_HAKAMA.get())) mult += 0.12f;
            if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASTRAL_SLIPPERS.get())) mult += 0.08f;

            if (RuneManager.isOvercharged(player.getUUID())) mult *= 2.2f;
        }
        return wd.getManaRegenPerSecond() * mult;
    }

    public static float getEffectiveDamageMultiplier(Player player, WizardData wd) {
        float mult = wd.getDamageMultiplier();
        if (player != null) {
            if (hasArchmageCloak(player)) mult += CLOAK_DAMAGE_BONUS;
            if (hasFullArchmageSet(player)) mult += SET_EXTRA_DAMAGE;
            if (hasPrismaticStaff(player)) mult += 0.18f;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASHEN_CROWN.get())) mult += 0.05f;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASHEN_SHROUD.get())) mult += 0.08f;
            if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASHEN_GREAVES.get())) mult += 0.04f;
            if (hasFullAshenLichSet(player)) mult += 0.05f;

            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SERAPH_CUIRASS.get())) mult += 0.10f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SERAPH_FAULDS.get())) mult += 0.05f;
            if (hasFullSolarSeraphSet(player)) mult += 0.05f;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.GLACIAL_VISOR.get())) mult += 0.04f;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.GLACIAL_PLATE.get())) mult += 0.08f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.GLACIAL_CUISSES.get())) mult += 0.03f;

            if (ArtifactManager.hasAetherSurgeBuff(player.getUUID())) mult += 0.20f;
            if (RuneManager.isOvercharged(player.getUUID())) mult += 0.35f;
        }
        return mult;
    }

    public static int getEffectiveManaCost(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = 1.0f;
        if (player != null) {
            if (hasArchmageCloak(player)) mult -= CLOAK_MANA_COST_REDUCTION;
            if (hasRingOfAether(player)) mult -= 0.10f;
            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASTRAL_DIADEM.get())) mult -= 0.06f;
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASTRAL_MANTLE.get())) mult -= 0.08f;
            if (hasFullAstralOracleSet(player)) mult -= 0.08f;
        }
        return Math.max(1, Math.round(spell.getManaCost() * Math.max(0.50f, mult)));
    }

    public static int getEffectiveCooldownTicks(Player player, Spell spell) {
        if (spell == null) return 0;
        float mult = 1.0f;
        if (player != null) {
            if (hasWizardHat(player)) mult -= HAT_CDR_BONUS;
            if (hasFullArchmageSet(player)) mult -= SET_EXTRA_CDR;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.ASHEN_CROWN.get())) mult -= 0.06f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASHEN_TASSETS.get())) mult -= 0.05f;
            if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASHEN_GREAVES.get())) mult -= 0.04f;

            if (player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SERAPH_HALO.get())) mult -= 0.05f;

            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ASTRAL_MANTLE.get())) mult -= 0.08f;
            if (player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.ASTRAL_HAKAMA.get())) mult -= 0.05f;
            if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.ASTRAL_SLIPPERS.get())) mult -= 0.05f;
        }
        return Math.max(6, Math.round(spell.getCooldownTicks() * Math.max(0.45f, mult)));
    }
}
