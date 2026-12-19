package com.hp.caveexpansion.entity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

// 只记录正在使用的祭坛。卸载区块保留记录，击败、和平清除或关闭配置时释放。
public final class TideBattles extends SavedData {
    private final CompoundTag active;

    private TideBattles(CompoundTag active) { this.active = active; }

    public static TideBattles get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> new TideBattles(tag.getCompound("Fights")),
                () -> new TideBattles(new CompoundTag()), "caveexpansion_ossuary_fights");
    }

    public boolean occupied(BlockPos pos) { return active.hasUUID(Long.toString(pos.asLong())); }

    boolean claim(BlockPos pos, UUID owner) {
        String name = Long.toString(pos.asLong());
        if (active.hasUUID(name)) return owner.equals(active.getUUID(name));
        active.putUUID(name, owner);
        setDirty();
        return true;
    }

    void release(BlockPos pos, UUID owner) {
        String name = Long.toString(pos.asLong());
        if (active.hasUUID(name) && owner.equals(active.getUUID(name))) {
            active.remove(name);
            setDirty();
        }
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.put("Fights", active);
        return tag;
    }
}
