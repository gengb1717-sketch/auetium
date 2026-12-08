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
        String selectedSpellId
) {
    public static final GrimoireData EMPTY = new GrimoireData("none", 0, List.of(), "");

    public static final Codec<GrimoireData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.fieldOf("school").forGetter(GrimoireData::schoolId),
            Codec.INT.fieldOf("points").forGetter(GrimoireData::points),
            Codec.STRING.listOf().fieldOf("unlocked").forGetter(GrimoireData::unlockedSpells),
            Codec.STRING.fieldOf("selected").forGetter(GrimoireData::selectedSpellId)
    ).apply(inst, GrimoireData::new));

    public static final StreamCodec<ByteBuf, GrimoireData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, GrimoireData::schoolId,
            ByteBufCodecs.VAR_INT, GrimoireData::points,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), GrimoireData::unlockedSpells,
            ByteBufCodecs.STRING_UTF8, GrimoireData::selectedSpellId,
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

    public GrimoireData awaken(MagicSchool school, int bonusPoints) {
        return new GrimoireData(school.getId(), this.points + bonusPoints, List.copyOf(this.unlockedSpells), this.selectedSpellId);
    }

    public GrimoireData addPoints(int amount) {
        return new GrimoireData(this.schoolId, this.points + amount, List.copyOf(this.unlockedSpells), this.selectedSpellId);
    }

    public GrimoireData unlockSpell(Spell spell) {
        if (hasSpell(spell) || this.points < spell.getCost()) {
            return this;
        }
        List<String> next = new ArrayList<>(this.unlockedSpells);
        next.add(spell.getId());
        String nextSelected = this.selectedSpellId.isEmpty() ? spell.getId() : this.selectedSpellId;
        return new GrimoireData(this.schoolId, this.points - spell.getCost(), List.copyOf(next), nextSelected);
    }

    public GrimoireData cycleSpell() {
        if (unlockedSpells.isEmpty()) return this;
        int idx = unlockedSpells.indexOf(selectedSpellId);
        int nextIdx = (idx + 1) % unlockedSpells.size();
        return new GrimoireData(this.schoolId, this.points, List.copyOf(this.unlockedSpells), unlockedSpells.get(nextIdx));
    }
}
