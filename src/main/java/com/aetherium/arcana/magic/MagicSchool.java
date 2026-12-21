package com.aetherium.arcana.magic;

import net.minecraft.util.RandomSource;

import java.util.Arrays;
import java.util.List;

/**
 * Школы магии (9 базовых + 2 Тайные: Школа Рун и Школа Големостроения).
 * Тайные школы появляются в пуле Алтаря Арканы ТОЛЬКО после убийства определённых боссов/мобов!
 */
public enum MagicSchool {
    NONE("none", "Не пробуждена", RarityTier.COMMON, 0, false, false, "",
            0x99A0B0, 0.65f, 0.70f, 0.85f),

    FIRE("fire", "Школа Пламени", RarityTier.COMMON, 23, true, false, "",
            0xFF6A1A, 1.00f, 0.42f, 0.08f),

    EARTH("earth", "Школа Земли", RarityTier.COMMON, 21, true, false, "",
            0xD49A42, 0.83f, 0.60f, 0.26f),

    ICE("ice", "Школа Льда", RarityTier.UNCOMMON, 14, true, false, "",
            0x5CE1FF, 0.35f, 0.86f, 1.00f),

    ASH("ash", "Школа Пепла", RarityTier.UNCOMMON, 11, true, false, "",
            0xE07A48, 0.88f, 0.46f, 0.26f),

    CLOUD("cloud", "Школа Облаков", RarityTier.RARE, 9, true, false, "",
            0xBCE4FF, 0.74f, 0.90f, 1.00f),

    LIGHTNING("lightning", "Школа Молний", RarityTier.RARE, 9, true, false, "",
            0x38D4FF, 0.22f, 0.83f, 1.00f),

    SLIME("slime", "Школа Слизи", RarityTier.EPIC, 7, true, false, "",
            0x39E66B, 0.22f, 0.94f, 0.42f),

    STARS("stars", "Школа Звёзд", RarityTier.EPIC, 7, true, false, "",
            0xFFD866, 1.00f, 0.85f, 0.40f),

    ILLUSION("illusion", "Школа Иллюзий", RarityTier.EPIC, 7, true, false, "",
            0xEA6BFF, 0.92f, 0.42f, 1.00f),

    GRAVITY("gravity", "Школа Гравитации", RarityTier.MYTHIC, 4, true, false, "",
            0xB466FF, 0.70f, 0.40f, 1.00f),

    VOID("void", "Школа Пустоты", RarityTier.MYTHIC, 4, true, false, "",
            0xFF2E88, 1.00f, 0.18f, 0.53f),

    DEATH("death", "Школа Смерти", RarityTier.MYTHIC, 5, true, false, "",
            0xC8D8EC, 0.78f, 0.85f, 0.93f),

    // ==================== ТАЙНЫЕ ШКОЛЫ (ОТКРЫВАЮТСЯ ЗА УБИЙСТВО МОБОВ/БОССОВ) ====================
    GOLEM("golem", "Школа Големостроения", RarityTier.SECRET, 8, true, true,
            "Убейте Железного Голема",
            0xE89B4C, 0.91f, 0.61f, 0.30f),

    RUNES("runes", "Школа Рун", RarityTier.SECRET, 6, true, true,
            "Убейте Визера или Вардена",
            0x38F5B0, 0.22f, 0.96f, 0.69f),

    TIME("time", "Школа Времени", RarityTier.SECRET, 5, true, true,
            "Убейте Древнего Стража или Дракона Края",
            0xE8C872, 0.91f, 0.78f, 0.45f),

    // ==================== ПРОБУЖДЁННЫЕ ШКОЛЫ (ПРОБУЖДАЮЩИЙ АЛТАРЬ + РЕЛИКВИЯ!) ====================
    CLOUD_AWAKENED("cloud_awakened", "Небесные Облака [Пробужд.]", RarityTier.AWAKENED, 0, false, false,
            "Пробудите Школу Облаков на Пробуждающем Алтаре с Амулетом Божества Солнца",
            0xFFE680, 1.00f, 0.90f, 0.50f),

    ICE_AWAKENED("ice_awakened", "Вечная Мерзлота [Пробужд.]", RarityTier.AWAKENED, 0, false, false,
            "Пробудите Школу Льда на Пробуждающем Алтаре с Сердцем Вечной Зимы",
            0xC2FAFF, 0.76f, 0.98f, 1.00f),

    FIRE_AWAKENED("fire_awakened", "Первородное Пламя [Пробужд.]", RarityTier.AWAKENED, 0, false, false,
            "Пробудите Школу Пламени на Пробуждающем Алтаре с Пером Первородного Феникса",
            0xFF5E1A, 1.00f, 0.38f, 0.10f),

    GRAVITY_AWAKENED("gravity_awakened", "Первозданный Космос [Пробужд.]", RarityTier.AWAKENED, 0, false, false,
            "Пробудите Школу Гравитации на Пробуждающем Алтаре с Сердцем Сингулярности",
            0xC084FC, 0.75f, 0.52f, 0.99f);

    public enum RarityTier {
        COMMON("Обычная", 0xD8D8E6),
        UNCOMMON("Необычная", 0x62E6FF),
        RARE("Редкая", 0x9CD4FF),
        EPIC("Эпическая", 0xFF6BE8),
        MYTHIC("Мифическая", 0xFFD954),
        SECRET("Тайная", 0x42FFC6),
        AWAKENED("Пробуждённая", 0xFFE870);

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
    private final boolean secret;
    private final String unlockHint;
    private final int colorHex;
    private final float r;
    private final float g;
    private final float b;

    MagicSchool(String id, String displayName, RarityTier rarity, int dropWeight, boolean rollable,
                boolean secret, String unlockHint, int colorHex, float r, float g, float b) {
        this.id = id;
        this.displayName = displayName;
        this.rarity = rarity;
        this.dropWeight = dropWeight;
        this.rollable = rollable;
        this.secret = secret;
        this.unlockHint = unlockHint;
        this.colorHex = colorHex;
        this.r = r;
        this.g = g;
        this.b = b;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public RarityTier getRarity() { return rarity; }
    public int getDropWeight() { return dropWeight; }
    public boolean isRollable() { return rollable && dropWeight > 0; }
    public boolean isSecret() { return secret; }
    public String getUnlockHint() { return unlockHint; }
    public int getColorHex() { return colorHex; }
    public float getR() { return r; }
    public float getG() { return g; }
    public float getB() { return b; }

    public boolean isAwakenedForm() { return this.rarity == RarityTier.AWAKENED; }
    public MagicSchool getAwakenedForm() { return this == CLOUD ? CLOUD_AWAKENED : (this == ICE ? ICE_AWAKENED : (this == FIRE ? FIRE_AWAKENED : (this == GRAVITY ? GRAVITY_AWAKENED : null))); }
    public MagicSchool getBaseSchool() { return this == CLOUD_AWAKENED ? CLOUD : (this == ICE_AWAKENED ? ICE : (this == FIRE_AWAKENED ? FIRE : (this == GRAVITY_AWAKENED ? GRAVITY : this))); }
    public boolean canBeAwakened() { return getAwakenedForm() != null; }

    public boolean isUnlockedFor(WizardData wizardData) {
        if (!secret) return true;
        return wizardData != null && wizardData.hasUnlockedSecret(this);
    }

    public static List<MagicSchool> getAllDefinedSchools() {
        return Arrays.stream(values()).filter(MagicSchool::isRollable).toList();
    }

    public static List<MagicSchool> getRollableSchools() {
        return getRollableSchools(WizardData.INITIAL);
    }

    public static List<MagicSchool> getRollableSchools(WizardData wizardData) {
        return Arrays.stream(values())
                .filter(s -> s.isRollable() && s.isUnlockedFor(wizardData))
                .toList();
    }

    public static int getTotalRollWeight(WizardData wizardData) {
        return getRollableSchools(wizardData).stream().mapToInt(MagicSchool::getDropWeight).sum();
    }

    public double getDropChancePercent() {
        return getDropChancePercent(WizardData.INITIAL);
    }

    public double getDropChancePercent(WizardData wizardData) {
        int total = getTotalRollWeight(wizardData);
        if (!isRollable() || !isUnlockedFor(wizardData) || total <= 0) return 0.0;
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

    public static MagicSchool rollRandom(RandomSource random, WizardData wizardData) {
        List<MagicSchool> pool = getRollableSchools(wizardData);
        int total = getTotalRollWeight(wizardData);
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

    public static MagicSchool rollRandom(RandomSource random) {
        return rollRandom(random, WizardData.INITIAL);
    }
}
