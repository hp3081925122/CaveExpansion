package com.hp.caveexpansion.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

// 没有记录代表尚未触发，战斗中保留实体编号，击败后只留下完成标记。
final class BroodNests extends SavedData {
    private static final Codec<BroodNests> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CompoundTag.CODEC.optionalFieldOf("Nests", new CompoundTag()).forGetter(data -> data.nests)
    ).apply(instance, tag -> new BroodNests(tag.copy())));
    private static final SavedDataType<BroodNests> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(MOD_ID, "brood_nests"), BroodNests::new, CODEC);
    private final CompoundTag nests;

    private BroodNests() {
        this(new CompoundTag());
    }

    private BroodNests(CompoundTag nests) {
        this.nests = nests;
    }

    static BroodNests get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    boolean occupied(BlockPos anchor) {
        return nests.contains(Long.toString(anchor.asLong()));
    }

    boolean claim(BlockPos anchor, UUID id) {
        String key = Long.toString(anchor.asLong());
        if (nests.contains(key)) {
            return nests.read(key, UUIDUtil.CODEC).map(id::equals).orElse(false);
        }
        nests.store(key, UUIDUtil.CODEC, id);
        setDirty();
        return true;
    }

    void finish(BlockPos anchor, UUID id, boolean killed) {
        String key = Long.toString(anchor.asLong());
        if (!nests.read(key, UUIDUtil.CODEC).map(id::equals).orElse(false)) return;
        if (killed) nests.putBoolean(key, true);
        else nests.remove(key);
        setDirty();
    }
}
