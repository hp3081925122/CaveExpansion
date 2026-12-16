package com.hp.caveexpansion.entity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

// 没有记录代表尚未触发，战斗中保留实体编号，击败后只留下完成标记。
final class BroodNests extends SavedData {
    private static final Factory<BroodNests> FACTORY = new Factory<>(BroodNests::new,
            (tag, provider) -> new BroodNests(tag.getCompound("Nests")));
    private final CompoundTag nests;

    private BroodNests() {
        this(new CompoundTag());
    }

    private BroodNests(CompoundTag nests) {
        this.nests = nests;
    }

    static BroodNests get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "caveexpansion_brood_nests");
    }

    boolean occupied(BlockPos anchor) {
        return nests.contains(Long.toString(anchor.asLong()));
    }

    boolean claim(BlockPos anchor, UUID id) {
        String key = Long.toString(anchor.asLong());
        if (nests.contains(key)) return nests.hasUUID(key) && id.equals(nests.getUUID(key));
        nests.putUUID(key, id);
        setDirty();
        return true;
    }

    void finish(BlockPos anchor, UUID id, boolean killed) {
        String key = Long.toString(anchor.asLong());
        if (!nests.hasUUID(key) || !id.equals(nests.getUUID(key))) return;
        if (killed) nests.putBoolean(key, true);
        else nests.remove(key);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.put("Nests", nests);
        return tag;
    }
}
