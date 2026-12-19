package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootTable;

record HiddenCache(float chance, ResourceKey<LootTable> lootTable, Map<ResourceLocation, List<Spot>> spots) {
    record Spot(BlockPos pos, Block block) {
        static final Codec<Spot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Spot::pos),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Spot::block)
        ).apply(instance, Spot::new));
    }

    static final Codec<HiddenCache> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(HiddenCache::chance),
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("loot_table").forGetter(HiddenCache::lootTable),
            Codec.unboundedMap(ResourceLocation.CODEC, Spot.CODEC.listOf()).fieldOf("spots").forGetter(HiddenCache::spots)
    ).apply(instance, HiddenCache::new));

    void place(WorldGenLevel level, BoundingBox clip, PiecesContainer pieces) {
        // 各区块共用首段的原点和世界种子，不消耗原结构的生成随机数。
        if (pieces.isEmpty() || !(pieces.pieces().getFirst() instanceof CavePiece first)) return;
        BlockPos anchor = first.templatePosition();
        long salt = first.templateId.hashCode() * 0x9E3779B97F4A7C15L ^ anchor.getY();
        long seed = new ForestTerrain(level.getSeed() ^ salt).hash(anchor.getX(), anchor.getZ());
        RandomSource random = RandomSource.create(seed);
        if (random.nextFloat() >= chance) return;

        // 只统计实际拼出的部件，按候选数做蓄水池抽样。先选点再裁剪，跨区块也只生成一桶。
        CavePiece selected = null;
        Spot spot = null;
        int total = 0;
        for (var part : pieces.pieces()) {
            if (!(part instanceof CavePiece piece)) continue;
            List<Spot> options = spots.get(piece.templateId);
            if (options == null || options.isEmpty()) continue;
            total += options.size();
            int index = random.nextInt(total);
            if (index < options.size()) {
                selected = piece;
                spot = options.get(index);
            }
        }
        if (selected == null || spot == null) return;

        BlockPos pos = StructureTemplate.calculateRelativePosition(selected.placeSettings(), spot.pos)
                .offset(selected.templatePosition());
        if (!clip.isInside(pos) || !selected.getBoundingBox().isInside(pos)) return;
        var state = level.getBlockState(pos);
        if (!state.is(selected.placedMaterial(spot.block, spot.pos)) || state.hasBlockEntity()
                || !state.isCollisionShapeFullBlock(level, pos) || state.getDestroySpeed(level, pos) < 0) return;

        Block barrel = selected.templateId.getPath().startsWith("ossuary_sea/") ? Blocks.BARREL : Caveexpansion.GLOAM_BARREL.get();
        var closed = barrel.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP);
        if (!level.setBlock(pos, closed, Block.UPDATE_CLIENTS)) return;
        if (level.getBlockEntity(pos) instanceof RandomizableContainer container) {
            container.setLootTable(lootTable, random.nextLong());
        } else {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }
}
