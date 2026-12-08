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
    PHOENIX_FAN(
            "phoenix_fan",
            MagicSchool.FIRE,
            "Веер Феникса",
            1,
            32,
            "Выпускает веер из 5 пронзающих огненных дуг-клинков, поджигающих всех на пути."
    ),
    INFERNO_VORTEX(
            "inferno_vortex",
            MagicSchool.FIRE,
            "Вихрь Инферно",
            2,
            110,
            "Призывает в точке взгляда огненный торнадо, затягивающий и испепеляющий врагов."
    ),
    SUPERNOVA_RING(
            "supernova_ring",
            MagicSchool.FIRE,
            "Кольцо Сверхновой",
            2,
            80,
            "Ударная волна плазмы вокруг мага: отбрасывает врагов и даёт краткую огнестойкость."
    ),
    BLAZING_DASH(
            "blazing_dash",
            MagicSchool.FIRE,
            "Огненный Рывок",
            2,
            55,
            "Мгновенный рывок кометой вперёд сквозь врагов со вспышкой плазмы в конце пути."
    ),
    PILLARS_OF_GEHENNA(
            "pillars_of_gehenna",
            MagicSchool.FIRE,
            "Столпы Геенны",
            3,
            120,
            "Призывает гряду из 5 извергающихся огненных столпов, подбрасывающих врагов в воздух."
    ),
    METEOR_CATACLYSM(
            "meteor_cataclysm",
            MagicSchool.FIRE,
            "Метеоритный Катаклизм",
            4,
            170,
            "Обрушивает с небес гигантский метеор плазмы с колоссальной ударной волной."
    ),
    SOLAR_CROWN(
            "solar_crown",
            MagicSchool.FIRE,
            "Корона Солнца",
            4,
            160,
            "На 10 сек. создаёт 4 орбитальных солнца, сами бьющих врагов лучами плазмы."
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
