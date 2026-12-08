package com.aetherium.arcana.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Персональный прогресс волшебника (хранится на игроке отдельно от очков заклинаний Гримуара).
 * Повышается за применение заклинаний, попадания и убийства магией.
 * Открывает доступ к более сильным тирам заклинаний в Алтаре и даёт бонус к силе магии.
 */
public record WizardData(int level, int xp, int totalCasts) {

    public static final int MAX_LEVEL = 20;
    public static final WizardData INITIAL = new WizardData(1, 0, 0);

    public static final Codec<WizardData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.INT.fieldOf("level").forGetter(WizardData::level),
            Codec.INT.fieldOf("xp").forGetter(WizardData::xp),
            Codec.INT.fieldOf("total_casts").forGetter(WizardData::totalCasts)
    ).apply(inst, WizardData::new));

    public static final StreamCodec<ByteBuf, WizardData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WizardData::level,
            ByteBufCodecs.VAR_INT, WizardData::xp,
            ByteBufCodecs.VAR_INT, WizardData::totalCasts,
            WizardData::new
    );

    public static int xpForNextLevel(int currentLevel) {
        if (currentLevel >= MAX_LEVEL) return 0;
        // Плавная кривая: Ур.1->2: 100, Ур.2->3: 155, Ур.3->4: 220 ... Ур.9->10: 820
        return 100 + (currentLevel - 1) * 45 + (currentLevel - 1) * (currentLevel - 1) * 10;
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

    /**
     * Пассивный бонус к урону заклинаний: +2.5% за каждый уровень выше 1-го (до +47.5% на 20 ур.).
     */
    public float getDamageMultiplier() {
        return 1.0f + Math.max(0, this.level - 1) * 0.025f;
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
            return new WizardData(MAX_LEVEL, 0, nextCasts);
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
        return new WizardData(curLvl, curXp, nextCasts);
    }
}
