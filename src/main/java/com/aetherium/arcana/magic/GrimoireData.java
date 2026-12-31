package com.aetherium.arcana.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

public record GrimoireData(
        String schoolId,
        int points,
        List<String> unlockedSpells,
        String selectedSpellId,
        int rerollCount,
        int totalPointsInfused
) {
    public static final int PURGE_XP_COST = 0;
    public static final int PURGE_DIAMOND_COST = 0;
    public static final int REROLL_DIAMOND_COST = 1;
    public static final int REROLL_ESSENCE_COST = 3;

    public static final GrimoireData EMPTY = new GrimoireData("none", 0, List.of(), "", 0, 0);

    public static final Codec<GrimoireData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("school").forGetter(GrimoireData::schoolId),
            Codec.INT.fieldOf("points").forGetter(GrimoireData::points),
            Codec.STRING.listOf().fieldOf("unlocked").forGetter(GrimoireData::unlockedSpells),
            Codec.STRING.fieldOf("selected").forGetter(GrimoireData::selectedSpellId),
            Codec.INT.optionalFieldOf("rerolls", 0).forGetter(GrimoireData::rerollCount),
            Codec.INT.optionalFieldOf("infused", 0).forGetter(GrimoireData::totalPointsInfused)
    ).apply(inst, GrimoireData::new));

    public static final StreamCodec<ByteBuf, GrimoireData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, GrimoireData::schoolId,
            ByteBufCodecs.VAR_INT, GrimoireData::points,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), GrimoireData::unlockedSpells,
            ByteBufCodecs.STRING_UTF8, GrimoireData::selectedSpellId,
            ByteBufCodecs.VAR_INT, GrimoireData::rerollCount,
            ByteBufCodecs.VAR_INT, GrimoireData::totalPointsInfused,
            GrimoireData::new
    );

    public MagicSchool getSchool() {
        return MagicSchool.byId(schoolId);
    }

    public boolean isAwakened() {
        return getSchool() != MagicSchool.NONE;
    }

    public boolean hasSpell(Spell spell) {
        return unlockedSpells.contains(spell.getId());
    }

    public Spell getSelectedSpell() {
        Spell s = Spell.byId(selectedSpellId);
        if (s != null && hasSpell(s)) {
            return s;
        }
        for (String id : unlockedSpells) {
            Spell fallback = Spell.byId(id);
            if (fallback != null) return fallback;
        }
        return null;
    }

    public int getRollXpCost() {
        return 0;
    }

    public int getRollDiamondCost() {
        return rerollCount <= 0 ? 0 : REROLL_DIAMOND_COST;
    }

    public int getRollEssenceCost() {
        return rerollCount <= 0 ? 0 : REROLL_ESSENCE_COST;
    }

    public int getNextRollXpCostAfterPurge() {
        return 0;
    }

    public int getNextRollDiamondCostAfterPurge() {
        return REROLL_DIAMOND_COST;
    }

    public GrimoireData awaken(MagicSchool school, int bonusPoints) {
        return new GrimoireData(school.getId(), this.points + bonusPoints,
                List.copyOf(this.unlockedSpells), this.selectedSpellId,
                this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData awakenToTranscendent(MagicSchool awakenedSchool, int bonusPoints, Spell starterSpell) {
        int refunded = 0;
        for (String id : this.unlockedSpells) {
            Spell s = Spell.byId(id);
            if (s != null) refunded += s.getCost();
        }
        List<String> nextUnlocked = starterSpell != null ? List.of(starterSpell.getId()) : List.of();
        String nextSel = starterSpell != null ? starterSpell.getId() : "";
        return new GrimoireData(awakenedSchool.getId(), this.points + refunded + bonusPoints,
                nextUnlocked, nextSel, this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData revertFromAwakened(MagicSchool baseSchool) {
        int refunded = 0;
        for (String id : this.unlockedSpells) {
            Spell s = Spell.byId(id);
            if (s != null) refunded += s.getCost();
        }
        return new GrimoireData(baseSchool.getId(), this.points + refunded, List.of(), "",
                this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData purgeSchool() {
        int refunded = 0;
        for (String id : this.unlockedSpells) {
            Spell s = Spell.byId(id);
            if (s != null) refunded += s.getCost();
        }
        return new GrimoireData("none", this.points + refunded, List.of(), "",
                this.rerollCount + 1, this.totalPointsInfused);
    }

    public GrimoireData addPoints(int amount, boolean countInfusion) {
        return new GrimoireData(this.schoolId, this.points + amount,
                List.copyOf(this.unlockedSpells), this.selectedSpellId,
                this.rerollCount, this.totalPointsInfused + (countInfusion ? amount : 0));
    }

    public GrimoireData unlockSpell(Spell spell) {
        if (hasSpell(spell) || this.points < spell.getCost()) {
            return this;
        }
        List<String> next = new ArrayList<>(this.unlockedSpells);
        next.add(spell.getId());
        String nextSelected = this.selectedSpellId.isEmpty() ? spell.getId() : this.selectedSpellId;
        return new GrimoireData(this.schoolId, this.points - spell.getCost(),
                List.copyOf(next), nextSelected, this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData selectSpell(String spellId) {
        if (!unlockedSpells.contains(spellId)) return this;
        return new GrimoireData(this.schoolId, this.points,
                List.copyOf(this.unlockedSpells), spellId, this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData cycleSpell(int delta) {
        if (unlockedSpells.isEmpty()) return this;
        int size = unlockedSpells.size();
        int idx = unlockedSpells.indexOf(selectedSpellId);
        if (idx < 0) idx = 0;
        int nextIdx = ((idx + delta) % size + size) % size;
        return new GrimoireData(this.schoolId, this.points,
                List.copyOf(this.unlockedSpells), unlockedSpells.get(nextIdx),
                this.rerollCount, this.totalPointsInfused);
    }

    public GrimoireData cycleSpell() {
        return cycleSpell(1);
    }
}
