package com.aetherium.arcana.magic;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Постоянное хранилище личных Астральных Планов игроков (переживает перезапуск мира и сервера!):
 * - Для каждого игрока закрепляется собственный карманный слот (шаг 512 блоков по X)
 * - Хранит точные координаты, поворот головы и измерение возврата игрока
 */
public class AstralSanctuaryData extends SavedData {

    private static final String DATA_NAME = "aetherium_astral_sanctuaries";

    public static final Factory<AstralSanctuaryData> FACTORY =
            new Factory<>(AstralSanctuaryData::new, AstralSanctuaryData::load, null);

    public static class PlayerSanctuary {
        public int slotIndex;
        public boolean generated;
        public String returnDim = "minecraft:overworld";
        public double returnX = 0.5;
        public double returnY = 80.0;
        public double returnZ = 0.5;
        public float returnYaw = 0.0f;
        public float returnPitch = 0.0f;

        public PlayerSanctuary(int slotIndex) {
            this.slotIndex = slotIndex;
        }

        public int centerX() {
            return slotIndex * 512;
        }

        public int centerZ() {
            return 0;
        }
    }

    private final Map<UUID, PlayerSanctuary> sanctuaries = new HashMap<>();
    private int nextSlot = 0;

    public static AstralSanctuaryData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public PlayerSanctuary getOrCreate(UUID playerId) {
        PlayerSanctuary existing = sanctuaries.get(playerId);
        if (existing != null) return existing;
        PlayerSanctuary created = new PlayerSanctuary(nextSlot++);
        sanctuaries.put(playerId, created);
        setDirty();
        return created;
    }

    public PlayerSanctuary getExisting(UUID playerId) {
        return sanctuaries.get(playerId);
    }

    public void markUpdated() {
        setDirty();
    }

    public static AstralSanctuaryData load(CompoundTag tag, HolderLookup.Provider registries) {
        AstralSanctuaryData data = new AstralSanctuaryData();
        data.nextSlot = tag.getInt("NextSlot");
        ListTag list = tag.getList("Sanctuaries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag ct = list.getCompound(i);
            if (!ct.hasUUID("Player")) continue;
            UUID id = ct.getUUID("Player");
            PlayerSanctuary ps = new PlayerSanctuary(ct.getInt("Slot"));
            ps.generated = ct.getBoolean("Generated");
            if (ct.contains("ReturnDim")) ps.returnDim = ct.getString("ReturnDim");
            ps.returnX = ct.getDouble("ReturnX");
            ps.returnY = ct.getDouble("ReturnY");
            ps.returnZ = ct.getDouble("ReturnZ");
            ps.returnYaw = ct.getFloat("ReturnYaw");
            ps.returnPitch = ct.getFloat("ReturnPitch");
            data.sanctuaries.put(id, ps);
            data.nextSlot = Math.max(data.nextSlot, ps.slotIndex + 1);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("NextSlot", nextSlot);
        ListTag list = new ListTag();
        for (Map.Entry<UUID, PlayerSanctuary> en : sanctuaries.entrySet()) {
            CompoundTag ct = new CompoundTag();
            PlayerSanctuary ps = en.getValue();
            ct.putUUID("Player", en.getKey());
            ct.putInt("Slot", ps.slotIndex);
            ct.putBoolean("Generated", ps.generated);
            ct.putString("ReturnDim", ps.returnDim);
            ct.putDouble("ReturnX", ps.returnX);
            ct.putDouble("ReturnY", ps.returnY);
            ct.putDouble("ReturnZ", ps.returnZ);
            ct.putFloat("ReturnYaw", ps.returnYaw);
            ct.putFloat("ReturnPitch", ps.returnPitch);
            list.add(ct);
        }
        tag.put("Sanctuaries", list);
        return tag;
    }
}
