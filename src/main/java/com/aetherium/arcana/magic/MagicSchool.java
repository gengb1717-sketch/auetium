package com.aetherium.arcana.magic;

import net.minecraft.util.RandomSource;

import java.util.List;

public enum MagicSchool {
    NONE("none", "Не пробуждена", 0x99A0B0, 0.65f, 0.70f, 0.85f),
    FIRE("fire", "Школа Пламени", 0xFF6A1A, 1.00f, 0.42f, 0.08f);

    // Пул школ для рандомной крутки в Алтаре (легко расширять новыми школами)
    private static final List<MagicSchool> ROLLABLE = List.of(FIRE);

    private final String id;
    private final String displayName;
    private final int colorHex;
    private final float r;
    private final float g;
    private final float b;

    MagicSchool(String id, String displayName, int colorHex, float r, float g, float b) {
        this.id = id;
        this.displayName = displayName;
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

    public static MagicSchool byId(String id) {
        for (MagicSchool school : values()) {
            if (school.id.equals(id)) {
                return school;
            }
        }
        return NONE;
    }

    public static MagicSchool rollRandom(RandomSource random) {
        return ROLLABLE.get(random.nextInt(ROLLABLE.size()));
    }
}
