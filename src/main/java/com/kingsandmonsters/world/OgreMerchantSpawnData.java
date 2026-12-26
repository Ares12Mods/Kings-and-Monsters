package com.kingsandmonsters.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;

final class OgreMerchantSpawnData extends SavedData {
    static final String FILE_ID = "kingsandmonsters_ogre_merchant_spawns";
    private long nextAttemptGameTime;
    private final java.util.Map<java.util.UUID, Integer> kills = new java.util.HashMap<>();

    static OgreMerchantSpawnData load(CompoundTag tag, HolderLookup.Provider registries) {
        OgreMerchantSpawnData data = new OgreMerchantSpawnData();
        data.nextAttemptGameTime = tag.getLong("NextAttemptGameTime");
        net.minecraft.nbt.ListTag killers = tag.getList("Killers", 10);
        for (int i = 0; i < killers.size(); i++) {
            CompoundTag entry = killers.getCompound(i);
            data.kills.put(entry.getUUID("Player"), entry.getInt("Kills"));
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("NextAttemptGameTime", nextAttemptGameTime);
        net.minecraft.nbt.ListTag killers = new net.minecraft.nbt.ListTag();
        kills.forEach((id, count) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", id);
            entry.putInt("Kills", count);
            killers.add(entry);
        });
        tag.put("Killers", killers);
        return tag;
    }

    int killsBy(java.util.UUID player) { return kills.getOrDefault(player, 0); }
    void addKill(java.util.UUID player) { kills.merge(player, 1, Integer::sum); setDirty(); }
    long nextAttemptGameTime() { return nextAttemptGameTime; }
    void schedule(long gameTime) { nextAttemptGameTime = gameTime; setDirty(); }
}
