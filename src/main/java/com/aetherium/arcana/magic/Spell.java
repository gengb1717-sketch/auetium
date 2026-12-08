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
            1, 1, 24, 18,
            "Запускает раскалённое копьё плазмы со спиральным следом и взрывом по площади."
    ),
    PHOENIX_FAN(
            "phoenix_fan",
            MagicSchool.FIRE,
            "Веер Феникса",
            1, 1, 32, 22,
            "Выпускает веер из 5 пронзающих огненных дуг-клинков, поджигающих всех на пути."
    ),
    INFERNO_VORTEX(
            "inferno_vortex",
            MagicSchool.FIRE,
            "Вихрь Инферно",
            2, 3, 110, 38,
            "Призывает в точке взгляда огненный торнадо, затягивающий и испепеляющий врагов."
    ),
    SUPERNOVA_RING(
            "supernova_ring",
            MagicSchool.FIRE,
            "Кольцо Сверхновой",
            2, 3, 80, 34,
            "Ударная волна плазмы вокруг мага: отбрасывает врагов и даёт краткую огнестойкость."
    ),
    BLAZING_DASH(
            "blazing_dash",
            MagicSchool.FIRE,
            "Огненный Рывок",
            2, 3, 55, 28,
            "Мгновенный рывок кометой вперёд сквозь врагов со вспышкой плазмы в конце пути."
    ),
    PILLARS_OF_GEHENNA(
            "pillars_of_gehenna",
            MagicSchool.FIRE,
            "Столпы Геенны",
            3, 6, 120, 50,
            "Призывает гряду из 5 извергающихся огненных столпов, подбрасывающих врагов в воздух."
    ),
    METEOR_CATACLYSM(
            "meteor_cataclysm",
            MagicSchool.FIRE,
            "Метеоритный Катаклизм",
            4, 10, 170, 72,
            "Обрушивает с небес гигантский метеор плазмы с колоссальной ударной волной."
    ),
    SOLAR_CROWN(
            "solar_crown",
            MagicSchool.FIRE,
            "Корона Солнца",
            4, 10, 160, 68,
            "На 10 сек. создаёт 4 орбитальных солнца, сами бьющих врагов лучами плазмы."
    ),

    // =========================================================================
    // ШКОЛА ЛЬДА (8 заклинаний)
    // =========================================================================
    RICOCHET_SHARD(
            "ricochet_shard",
            MagicSchool.ICE,
            "Осколок Рикошета",
            1, 1, 28, 18,
            "Хрустальная призма, рикошетящая до 4 раз между врагами (и от стен), замораживая каждого на 2 сек."
    ),
    FROST_BEACON(
            "frost_beacon",
            MagicSchool.ICE,
            "Крио-Маяк",
            1, 1, 75, 26,
            "Ставит на 6 сек. парящий кристалл-турель, каждые 1.2 сек. бьющий импульсом заморозки по округе."
    ),
    GLACIAL_BASTION(
            "glacial_bastion",
            MagicSchool.ICE,
            "Ледяной Бастион",
            2, 3, 95, 34,
            "6 орбитальных ледяных щитов на 6 сек.: Поглощение II + контратака и заморозка любого напавшего врага."
    ),
    STALACTITE_HAIL(
            "stalactite_hail",
            MagicSchool.ICE,
            "Каскад Сталактитов",
            2, 3, 90, 38,
            "Открывает морозный портал в небе, обрушивая град из 16 острых сталактитов по площади 5 бл."
    ),
    CRYO_TETHER(
            "cryo_tether",
            MagicSchool.ICE,
            "Ледяные Цепи",
            2, 3, 75, 32,
            "Якорь приковывает цепями до 6 врагов в радиусе 7.5 бл., резко стягивает их в центр и замораживает на 3.5 сек."
    ),
    SHATTER_RESONANCE(
            "shatter_resonance",
            MagicSchool.ICE,
            "Резонанс Раскола",
            3, 6, 80, 46,
            "Комбо-детонатор: волна взрывает всех замороженных врагов на 22 урона с цепной заморозкой соседей!"
    ),
    GLACIAL_RIFT(
            "glacial_rift",
            MagicSchool.ICE,
            "Ледниковый Разлом",
            4, 10, 145, 68,
            "Рвёт 15-блоковую трещину по земле, захлопывая с боков гигантские ледяные челюсти к центру с заморозкой 4.5 сек."
    ),
    WINTERS_DOMAIN(
            "winters_domain",
            MagicSchool.ICE,
            "Царство Зимы",
            4, 10, 185, 76,
            "8-блоковый хрустальный купол на 5.5 сек.: сковывает врагов, пронзает копьями из стен и взрывает купол в финале."
    ),

    // =========================================================================
    // ШКОЛА СЛИЗИ (ЭПИЧЕСКАЯ — 8 УНИКАЛЬНЫХ МЕХАНИК: СКОЛЬЖЕНИЕ, ПРИКЛЕИВАНИЕ
    // К ЗЕМЛЕ И К СЕБЕ, ВЗРЫВ КОКОНА, ПАРАЗИТНАЯ СЛИЗЬ-ВАМПИР, БАТУТ, КАТАКЛИЗМ)
    // =========================================================================
    STICKY_GLOB(
            "sticky_glob",
            MagicSchool.SLIME,
            "Липкий Ком",
            1, 1, 30, 20,
            "Прыгучий сгусток слизи (до 2 отскоков): при попадании взрывается и намертво приклеивает врагов к земле на 3 сек."
    ),
    SLIME_GLIDE(
            "slime_glide",
            MagicSchool.SLIME,
            "Скольжение Слизи",
            1, 1, 55, 24,
            "4.5 сек. сверхбыстрого скольжения по склизкому следу: даёт ускорение без урона от падения и приклеивает преследователей к земле."
    ),
    PARASITE_OOZE(
            "parasite_ooze",
            MagicSchool.SLIME,
            "Паразитная Слизь",
            2, 3, 85, 32,
            "Призывает 3 живых слизней-паразитов: они прыгают на врагов, цепляются, разъедают их 5 сек. и потоками регенят мага!"
    ),
    ADHESIVE_MIRE(
            "adhesive_mire",
            MagicSchool.SLIME,
            "Клейкое Болото",
            2, 3, 95, 34,
            "На 5.5 сек. заливает зону 6 бл. пузырящейся слизью: намертво приклеивает всех врагов к земле и разъедает кислотным гелем."
    ),
    ELASTIC_TRAMPOLINE(
            "elastic_trampoline",
            MagicSchool.SLIME,
            "Упругий Батут",
            2, 3, 100, 36,
            "На 7 сек. создаёт упругий батут слизи: безопасно подбрасывает мага высоко в небо, а врагов швыряет рикошетом и приклеивает."
    ),
    VISCOUS_EMBRACE(
            "viscous_embrace",
            MagicSchool.SLIME,
            "Вязкое Объятие",
            3, 6, 125, 48,
            "Окутывает мага 3.5-бл. сферой слизи (Сопротивление II), приклеивает к себе всех врагов вокруг и взрывает кокон на 17 урона!"
    ),
    SWARM_OF_LEECHES(
            "swarm_of_leeches",
            MagicSchool.SLIME,
            "Рой Поглотителей",
            4, 10, 170, 68,
            "Выпускает 7 хищных слизней-паразитов в радиусе 16 бл.: цепляются, быстро разъедают цели, дают магу щит-реген и взрываются!"
    ),
    GELATINOUS_TITAN(
            "gelatinous_titan",
            MagicSchool.SLIME,
            "Вязкий Катаклизм",
            4, 10, 185, 76,
            "Гигантский купол живой слизи 7.5 бл.: поглощает врагов в невесомость, высасывает жизнь в мага и обрушивает взрывом в землю!"
    );

    private final String id;
    private final MagicSchool school;
    private final String displayName;
    private final int cost;
    private final int requiredWizardLevel;
    private final int cooldownTicks;
    private final int manaCost;
    private final String description;

    Spell(String id, MagicSchool school, String displayName, int cost, int requiredWizardLevel,
          int cooldownTicks, int manaCost, String description) {
        this.id = id;
        this.school = school;
        this.displayName = displayName;
        this.cost = cost;
        this.requiredWizardLevel = requiredWizardLevel;
        this.cooldownTicks = cooldownTicks;
        this.manaCost = manaCost;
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

    public int getManaCost() {
        return manaCost;
    }

    public String getTierRoman() {
        return switch (cost) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            default -> "IV";
        };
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
