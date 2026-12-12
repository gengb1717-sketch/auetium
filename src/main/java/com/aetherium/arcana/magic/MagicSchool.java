package com.aetherium.arcana.magic;

import net.minecraft.util.RandomSource;

import java.util.Arrays;
import java.util.List;

/**
 * Школы магии с собственной редкостью и весом выпадения при крутке в Алтаре Арканы.
 * Сумма весов = 100 (23 + 21 + 14 + 11 + 9 + 7 + 7 + 4 + 4).
 */
public enum MagicSchool {
    NONE("none", "Не пробуждена", RarityTier.COMMON, 0, false,
            0x99A0B0, 0.65f, 0.70f, 0.85f),

    FIRE("fire", "Школа Пламени", RarityTier.COMMON, 23, true,
            0xFF6A1A, 1.00f, 0.42f, 0.08f),

    EARTH("earth", "Школа Земли", RarityTier.COMMON, 21, true,
            0xD49A42, 0.83f, 0.60f, 0.26f),

    ICE("ice", "Школа Льда", RarityTier.UNCOMMON, 14, true,
            0x5CE1FF, 0.35f, 0.86f, 1.00f),

    ASH("ash", "Школа Пепла", RarityTier.UNCOMMON, 11, true,
            0xE07A48, 0.88f, 0.46f, 0.26f),

    CLOUD("cloud", "Школа Облаков", RarityTier.RARE, 9, true,
            0xBCE4FF, 0.74f, 0.90f, 1.00f),

    SLIME("slime", "Школа Слизи", RarityTier.EPIC, 7, true,
            0x39E66B, 0.22f, 0.94f, 0.42f),

    STARS("stars", "Школа Звёзд", RarityTier.EPIC, 7, true,
            0xFFD866, 1.00f, 0.85f, 0.40f),

    GRAVITY("gravity", "Школа Гравитации", RarityTier.MYTHIC, 4, true,
            0xB466FF, 0.70f, 0.40f, 1.00f),

    VOID("void", "Школа Пустоты", RarityTier.MYTHIC, 4, true,
            0xFF2E88, 1.00f, 0.18f, 0.53f);

    public enum RarityTier {
        COMMON("Обычная", 0xD8D8E6),
        UNCOMMON("Необычная", 0x62E6FF),
        RARE("Редкая", 0x9CD4FF),
        EPIC("Эпическая", 0xFF6BE8),
        MYTHIC("Мифическая", 0xFFD954);

        private final String label;
        private final int colorHex;

        RarityTier(String label, int colorHex) {
            this.label = label;
            this.colorHex = colorHex;
        }

        public String getLabel() {
            return label;
        }

        public int getColorHex() {
            return colorHex;
        }
    }

    private final String id;
    private final String displayName;
    private final RarityTier rarity;
    private final int dropWeight;
    private final boolean rollable;
    private final int colorHex;
    private final float r;
    private final float g;
    private final float b;

    MagicSchool(String id, String displayName, RarityTier rarity, int dropWeight, boolean rollable,
                int colorHex, float r, float g, float b) {
        this.id = id;
        this.displayName = displayName;
        this.rarity = rarity;
        this.dropWeight = dropWeight;
        this.rollable = rollable;
        this.colorHex = colorHex;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public RarityTier getRarity() {
        return rarity;
    }

    public int getDropWeight() {
        return dropWeight;
    }

    public boolean isRollable() {
        return rollable && dropWeight > 0;
    }

    public int getColorHex() {
        return colorHex;
    }

    public float getR() {
        return r;
    }

    public float getG() {
        return g;
    }

    public float getB() {
        return b;
    }

    public static List<MagicSchool> getRollableSchools() {
        return Arrays.stream(values()).filter(MagicSchool::isRollable).toList();
    }

    public static int getTotalRollWeight() {
        return getRollableSchools().stream().mapToInt(MagicSchool::getDropWeight).sum();
    }

    public double getDropChancePercent() {
        int total = getTotalRollWeight();
        if (!isRollable() || total <= 0) return 0.0;
        return (dropWeight * 100.0) / total;
    }

    public static MagicSchool byId(String id) {
        for (MagicSchool school : values()) {
            if (school.id.equals(id)) {
                return school;
            }
        }
        return NONE;
    }

    public static MagicSchool rollRandom(RandomSource random) {
        List<MagicSchool> pool = getRollableSchools();
        int total = getTotalRollWeight();
        if (pool.isEmpty() || total <= 0) return FIRE;

        int roll = random.nextInt(total);
        int cumulative = 0;
        for (MagicSchool school : pool) {
            cumulative += school.dropWeight;
            if (roll < cumulative) {
                return school;
            }
        }
        return pool.get(pool.size() - 1);
    }
}
