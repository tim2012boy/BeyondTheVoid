package com.tim2012boy.beyondthevoid.data;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Persistent index of personal islands. Island blocks are saved by normal chunk storage. */
public final class PocketIslandData extends SavedData {
    private static final String DATA_NAME = "beyondthevoid_islands";
    private final Map<UUID, IslandRecord> islands = new HashMap<>();

    public static PocketIslandData get(ServerLevel pocketLevel) {
        return pocketLevel.getDataStorage().computeIfAbsent(
            PocketIslandData::load, PocketIslandData::new, DATA_NAME
        );
    }

    public BlockPos getOrCreate(UUID owner, BlockPos legacyOrigin) {
        IslandRecord record = islands.get(owner);
        if (record != null) return new BlockPos(record.x(), 100, record.z());

        int x;
        int z;
        if (legacyOrigin != null) {
            x = legacyOrigin.getX();
            z = legacyOrigin.getZ();
        } else {
            long most = owner.getMostSignificantBits();
            long least = owner.getLeastSignificantBits();
            int gridX = (int) Math.floorMod(most ^ (least >>> 1), 40000L) - 20000;
            int gridZ = (int) Math.floorMod(least ^ (most >>> 1), 40000L) - 20000;
            x = gridX * 256;
            z = gridZ * 256;
        }
        while (isOccupied(x, z, owner)) {
            z += 256;
            if (z > 5_000_000) z = -5_000_000;
        }
        islands.put(owner, new IslandRecord(x, z, false));
        setDirty();
        return new BlockPos(x, 100, z);
    }

    public boolean isGenerated(UUID owner) {
        IslandRecord record = islands.get(owner);
        return record != null && record.generated();
    }

    public void markGenerated(UUID owner) {
        IslandRecord record = islands.get(owner);
        if (record != null && !record.generated()) {
            islands.put(owner, new IslandRecord(record.x(), record.z(), true));
            setDirty();
        }
    }

    private boolean isOccupied(int x, int z, UUID exceptOwner) {
        for (Map.Entry<UUID, IslandRecord> entry : islands.entrySet()) {
            if (!entry.getKey().equals(exceptOwner)
                && entry.getValue().x() == x && entry.getValue().z() == z) return true;
        }
        return false;
    }

    private static PocketIslandData load(CompoundTag tag) {
        PocketIslandData data = new PocketIslandData();
        ListTag list = tag.getList("Islands", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            try {
                UUID owner = UUID.fromString(entry.getString("Owner"));
                data.islands.put(owner, new IslandRecord(
                    entry.getInt("X"), entry.getInt("Z"), entry.getBoolean("Generated")
                ));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed entries so a bad record cannot block world loading.
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, IslandRecord> entry : islands.entrySet()) {
            CompoundTag island = new CompoundTag();
            island.putString("Owner", entry.getKey().toString());
            island.putInt("X", entry.getValue().x());
            island.putInt("Z", entry.getValue().z());
            island.putBoolean("Generated", entry.getValue().generated());
            list.add(island);
        }
        tag.put("Islands", list);
        return tag;
    }

    private record IslandRecord(int x, int z, boolean generated) {}
}
