package com.aetherium.arcana.magic;

import java.util.Arrays;
import java.util.List;

public enum Spell {
    SOLAR_LANCE(
            "solar_lance",
            MagicSchool.FIRE,
            "Солнечное Копьё",
            1,
            24,
            "Запускает раскалённое копьё плазмы со спиральным следом и взрывом по площади."
    ),
    INFERNO_VORTEX(
            "inferno_vortex",
            MagicSchool.FIRE,
            "Вихрь Инферно",
            2,
            110,
            "Призывает в точке взгляда огненный торнадо, затягивающий и испепеляющий врагов."
    );

    private final String id;
    private final MagicSchool school;
    private final String displayName;
    private final int cost;
    private final int cooldownTicks;
    private final String description;

    Spell(String id, MagicSchool school, String displayName, int cost, int cooldownTicks, String description) {
        this.id = id;
        this.school = school;
        this.displayName = displayName;
        this.cost = cost;
        this.cooldownTicks = cooldownTicks;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public MagicSchool getSchool() {
        return school;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getCost() {
        return cost;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public String getDescription() {
        return description;
    }

    public static Spell byId(String id) {
        for (Spell s : values()) {
            if (s.id.equals(id)) {
                return s;
            }
        }
        return null;
    }

    public static List<Spell> bySchool(MagicSchool school) {
        return Arrays.stream(values()).filter(s -> s.school == school).toList();
    }
}
