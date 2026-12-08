package com.aetherium.arcana.magic;

import java.util.Arrays;
import java.util.List;

public enum Spell {
    // =========================================================================
    // ШКОЛА ПЛАМЕНИ (8 заклинаний)
    // =========================================================================
    SOLAR_LANCE(
            "solar_lance",
            MagicSchool.FIRE,
            "Солнечное Копьё",
            1, 1, 24, 12,
            "Запускает раскалённое копьё плазмы со спиральным следом и взрывом по площади."
    ),
    PHOENIX_FAN(
            "phoenix_fan",
            MagicSchool.FIRE,
            "Веер Феникса",
            1, 1, 32, 14,
            "Выпускает веер из 5 пронзающих огненных дуг-клинков, поджигающих всех на пути."
    ),
    INFERNO_VORTEX(
            "inferno_vortex",
            MagicSchool.FIRE,
            "Вихрь Инферно",
            2, 3, 110, 24,
            "Призывает в точке взгляда огненный торнадо, затягивающий и испепеляющий врагов."
    ),
    SUPERNOVA_RING(
            "supernova_ring",
            MagicSchool.FIRE,
            "Кольцо Сверхновой",
            2, 3, 80, 20,
            "Ударная волна плазмы вокруг мага: отбрасывает врагов и даёт краткую огнестойкость."
    ),
    BLAZING_DASH(
            "blazing_dash",
            MagicSchool.FIRE,
            "Огненный Рывок",
            2, 3, 55, 18,
            "Мгновенный рывок кометой вперёд сквозь врагов со вспышкой плазмы в конце пути."
    ),
    PILLARS_OF_GEHENNA(
            "pillars_of_gehenna",
            MagicSchool.FIRE,
            "Столпы Геенны",
            3, 6, 120, 28,
            "Призывает гряду из 5 извергающихся огненных столпов, подбрасывающих врагов в воздух."
    ),
    METEOR_CATACLYSM(
            "meteor_cataclysm",
            MagicSchool.FIRE,
            "Метеоритный Катаклизм",
            4, 10, 170, 38,
            "Обрушивает с небес гигантский метеор плазмы с колоссальной ударной волной."
    ),
    SOLAR_CROWN(
            "solar_crown",
            MagicSchool.FIRE,
            "Корона Солнца",
            4, 10, 160, 34,
            "На 10 сек. создаёт 4 орбитальных солнца, сами бьющих врагов лучами плазмы."
    ),

    // =========================================================================
    // ШКОЛА ЛЬДА (8 заклинаний с полной статуйной заморозкой)
    // =========================================================================
    FROST_SPEAR(
            "frost_spear",
            MagicSchool.ICE,
            "Ледяное Копьё",
            1, 1, 24, 12,
            "Стремительное кристаллическое копьё: пробивает цель и намертво сковывает льдом на 2.5 сек."
    ),
    ICICLE_BARRAGE(
            "icicle_barrage",
            MagicSchool.ICE,
            "Веер Сосулек",
            1, 1, 32, 14,
            "Залп из 5 острых ледяных шипов веером: замедляет и замораживает цели на 2 сек."
    ),
    CRYO_NOVA(
            "cryo_nova",
            MagicSchool.ICE,
            "Крио-Нова",
            2, 3, 85, 22,
            "Ледяная ударная волна вокруг мага: намертво сковывает всех врагов в радиусе 7 бл. на 3.5 сек."
    ),
    GLACIAL_DASH(
            "glacial_dash",
            MagicSchool.ICE,
            "Ледяной Рывок",
            2, 3, 52, 18,
            "Стремительный рывок морозной кометой: замораживает врагов на пути и даёт ускорение."
    ),
    FROST_PRISON(
            "frost_prison",
            MagicSchool.ICE,
            "Хрустальная Тюрьма",
            2, 3, 95, 24,
            "Вызывает кольцо ледяных монолитов в точке взгляда, намертво заточая врагов в лёд на 5 сек."
    ),
    PERMAFROST_SPIRES(
            "permafrost_spires",
            MagicSchool.ICE,
            "Шпили Мерзлоты",
            3, 6, 120, 28,
            "Гряда из 5 огромных хрустальных обелисков, подбрасывающих и замораживающих врагов на 3.5 сек."
    ),
    ABSOLUTE_ZERO(
            "absolute_zero",
            MagicSchool.ICE,
            "Абсолютный Ноль",
            4, 10, 175, 40,
            "4.5-сек. буран вечной мерзлоты: замораживает врагов в глыбы и взрывает их в финале расколом."
    ),
    BOREAL_COMET(
            "boreal_comet",
            MagicSchool.ICE,
            "Бореальная Комета",
            4, 10, 170, 38,
            "Обрушивает с небес колоссальную ледяную комету: сокрушительный удар и полная заморозка на 5 сек."
    );

    private final String id;
    private final MagicSchool school;
    private final String displayName;
    private final int cost;
    private final int requiredWizardLevel;
    private final int cooldownTicks;
    private final int castWizardXp;
    private final String description;

    Spell(String id, MagicSchool school, String displayName, int cost, int requiredWizardLevel,
          int cooldownTicks, int castWizardXp, String description) {
        this.id = id;
        this.school = school;
        this.displayName = displayName;
        this.cost = cost;
        this.requiredWizardLevel = requiredWizardLevel;
        this.cooldownTicks = cooldownTicks;
        this.castWizardXp = castWizardXp;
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

    public int getRequiredWizardLevel() {
        return requiredWizardLevel;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public int getCastWizardXp() {
        return castWizardXp;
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
