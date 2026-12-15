package com.aetherium.arcana.magic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Данные души, запечатанной внутри «Алмаза Заточения» (D&D Imprisonment):
 * хранит игрока (UUID + имя) или моба (тип сущности + полный NBT).
 */
public record SealedSoulData(
        boolean isPlayer,
        String targetUuid,
        String targetName,
        String casterName,
        String entityTypeId,
        CompoundTag entityTag
) {
    public static final SealedSoulData EMPTY = new SealedSoulData(false, "", "", "", "", new CompoundTag());

    public static final Codec<SealedSoulData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.BOOL.optionalFieldOf("is_player", false).forGetter(SealedSoulData::isPlayer),
            Codec.STRING.optionalFieldOf("target_uuid", "").forGetter(SealedSoulData::targetUuid),
            Codec.STRING.optionalFieldOf("target_name", "").forGetter(SealedSoulData::targetName),
            Codec.STRING.optionalFieldOf("caster_name", "").forGetter(SealedSoulData::casterName),
            Codec.STRING.optionalFieldOf("entity_type", "").forGetter(SealedSoulData::entityTypeId),
            CompoundTag.CODEC.optionalFieldOf("entity_tag", new CompoundTag()).forGetter(SealedSoulData::entityTag)
    ).apply(inst, SealedSoulData::new));

    public static final StreamCodec<ByteBuf, SealedSoulData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SealedSoulData::isPlayer,
            ByteBufCodecs.STRING_UTF8, SealedSoulData::targetUuid,
            ByteBufCodecs.STRING_UTF8, SealedSoulData::targetName,
            ByteBufCodecs.STRING_UTF8, SealedSoulData::casterName,
            ByteBufCodecs.STRING_UTF8, SealedSoulData::entityTypeId,
            ByteBufCodecs.COMPOUND_TAG, SealedSoulData::entityTag,
            SealedSoulData::new
    );

    public boolean hasPrisoner() {
        return targetName != null && !targetName.isEmpty();
    }
}
