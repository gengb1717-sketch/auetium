package com.aetherium.arcana.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Персональный прогресс волшебника (хранится на игроке отдельно от очков Алтаря).
 * Качается ТОЛЬКО в реальном бою (попадания, комбо, убийства магией).
 * Также хранит закреплённую (врождённую) школу магии игрока (boundSchoolId),
 * чтобы крафт новых Гримуаров выдавал ту же школу без абуза бесплатных рероллов!
 */
public record WizardData(int level, int xp, int totalCasts, String boundSchoolId) {

    public static final int MAX_LEVEL = 20;
    public static final WizardData INITIAL = new WizardData(1, 0, 0, "none");

    public static final Codec<WizardData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("level").forGetter(WizardData::level),
            Codec.INT.fieldOf("xp").forGetter(WizardData::xp),
            Codec.INT.fieldOf("total_casts").forGetter(WizardData::totalCasts),
            Codec.STRING.optionalFieldOf("bound_school", "none").forGetter(WizardData::boundSchoolId)
    ).apply(inst, WizardData::new));

    public static final StreamCodec<ByteBuf, WizardData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WizardData::level,
            ByteBufCodecs.VAR_INT, WizardData::xp,
            ByteBufCodecs.VAR_INT, WizardData::totalCasts,
            ByteBufCodecs.STRING_UTF8, WizardData::boundSchoolId,
            WizardData::new
    );

    public MagicSchool getBoundSchool() {
        return MagicSchool.byId(boundSchoolId != null ? boundSchoolId : "none");
    }

    public boolean hasBoundSchool() {
        return getBoundSchool() != MagicSchool.NONE;
    }

    public WizardData withBoundSchool(MagicSchool school) {
        String id = (school == null) ? "none" : school.getId();
        return new WizardData(this.level, this.xp, this.totalCasts, id);
    }

    /**
     * Сбалансированная RPG-кривая опыта:
     * Ур.1->2: 200 | Ур.2->3: 340 | Ур.3->4: 520 | Ур.5->6: 1000 | Ур.9->10: 2440
     */
    public static int xpForNextLevel(int currentLevel) {
        if (currentLevel >= MAX_LEVEL) return 0;
        int d = currentLevel - 1;
        return 200 + d * 120 + d * d * 20;
    }

    public int getXpToNextLevel() {
        return xpForNextLevel(this.level);
    }

    public float getLevelProgress() {
        if (this.level >= MAX_LEVEL) return 1.0f;
        int req = getXpToNextLevel();
        if (req <= 0) return 1.0f;
        return Math.max(0.0f, Math.min(1.0f, (float) this.xp / (float) req));
    }

    public float getDamageMultiplier() {
        return 1.0f + Math.max(0, this.level - 1) * 0.025f;
    }

    /**
     * Базовый запас маны растёт с уровнем Волшебника: 100 на 1 ур. -> 235 на 10 ур. -> 385 на 20 ур.
     */
    public float getMaxMana() {
        return 100.0f + Math.max(0, this.level - 1) * 15.0f;
    }

    /**
     * Базовое восстановление маны в секунду: 6.5/с на 1 ур. -> 11.45/с на 10 ур. -> 16.95/с на 20 ур.
     */
    public float getManaRegenPerSecond() {
        return 6.5f + Math.max(0, this.level - 1) * 0.55f;
    }

    public String getRankTitle() {
        if (level >= 16) return "Архимаг";
        if (level >= 10) return "Магистр";
        if (level >= 6)  return "Чародей";
        if (level >= 3)  return "Адепт";
        return "Ученик";
    }

    public int getRankColorHex() {
        if (level >= 16) return 0xFF66FF;
        if (level >= 10) return 0xFFD95E;
        if (level >= 6)  return 0x70D6FF;
        if (level >= 3)  return 0x7AE582;
        return 0xC4B8DB;
    }

    public WizardData addExperience(int gainedXp, boolean incrementCast) {
        int nextCasts = this.totalCasts + (incrementCast ? 1 : 0);
        if (this.level >= MAX_LEVEL) {
            return new WizardData(MAX_LEVEL, 0, nextCasts, this.boundSchoolId);
        }
        int curLvl = this.level;
        int curXp = this.xp + Math.max(0, gainedXp);
        while (curLvl < MAX_LEVEL) {
            int req = xpForNextLevel(curLvl);
            if (curXp >= req) {
                curXp -= req;
                curLvl++;
            } else {
                break;
            }
        }
        if (curLvl >= MAX_LEVEL) {
            curLvl = MAX_LEVEL;
            curXp = 0;
        }
        return new WizardData(curLvl, curXp, nextCasts, this.boundSchoolId);
    }
}
