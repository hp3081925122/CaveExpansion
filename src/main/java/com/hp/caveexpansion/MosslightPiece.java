package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.Mosskin;
import com.hp.caveexpansion.entity.RanchGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.neoforged.neoforge.event.EventHooks;

import static com.hp.caveexpansion.Caveexpansion.*;

final class MosslightPiece extends TemplateStructurePiece {
    private static final BlockPos[] OWL_PERCHES = {
            new BlockPos(10, 6, 10), new BlockPos(7, 6, 7), new BlockPos(11, 6, 14)
    };

    static Structure.GenerationStub grid(Structure.GenerationContext context, BlockPos center, BlockPos origin,
                                         Rotation rotation, String folder, String[] sections, StructurePieceType type) {
        return new Structure.GenerationStub(center, builder -> {
            // 每段始终占满自己的一个区块，旋转后仍只在本区块处理一次居民标记。
            for (int i = 0; i < sections.length; i++) {
                BlockPos offset = sections.length == 1 ? BlockPos.ZERO
                        : new BlockPos((i % 3 - 1) * 16, 0, (i / 3 - 1) * 16).rotate(rotation);
                BlockPos corner = StructureTemplate.getZeroPositionWithTransform(origin.offset(offset),
                        Mirror.NONE, rotation, 16, 16);
                Identifier id = Identifier.fromNamespaceAndPath(MOD_ID, folder + "/" + sections[i]);
                builder.addPiece(new MosslightPiece(type, context.structureTemplateManager(), id, corner, rotation));
            }
        });
    }

    MosslightPiece(StructurePieceType type, StructureTemplateManager manager, Identifier id, BlockPos pos, Rotation rotation) {
        super(type, 0, manager, id, id.toString(), settings(rotation, id.getPath()), pos);
    }

    MosslightPiece(StructurePieceType type, StructureTemplateManager manager, CompoundTag tag) {
        super(type, tag, manager, id -> settings(Rotation.valueOf(tag.getStringOr("Rot", "NONE")), id.getPath()));
    }

    private static StructurePlaceSettings settings(Rotation rotation, String path) {
        return GloamWoodProcessor.apply(new StructurePlaceSettings().setRotation(rotation).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING), path);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", getRotation().name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                                    RandomSource random, BoundingBox clip) {
        if (!clip.isInside(pos)) return;
        if (name.startsWith("grave_lamp_") || name.startsWith("grave_dust_")) {
            // 灯和棺底可能分属两个区块，按模板原点为每对墓选出同一座魂灯墓。
            int grave = name.charAt(name.length() - 1) - '0';
            if (grave < 0 || grave >= 8) return;
            long seed = level.getLevel().getSeed();
            long pattern = new ForestTerrain(seed).hash(templatePosition.getX(), templatePosition.getZ());
            boolean lit = ((pattern >>> (grave / 2)) & 1) == (grave & 1);
            if (name.startsWith("grave_lamp_")) {
                level.setBlock(pos, (lit ? Blocks.SOUL_LANTERN : Blocks.CANDLE).defaultBlockState(), Block.UPDATE_CLIENTS);
            } else {
                level.setBlock(pos, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(pos) instanceof BrushableBlockEntity dust) {
                    String table = lit ? "archaeology/grave_seal" : "archaeology/grave_offering";
                    dust.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                            Identifier.fromNamespaceAndPath(MOD_ID, table)), seed ^ pos.asLong());
                }
            }
            return;
        }
        if (name.startsWith("vein_")) {
            // 每个矿簇的标记共用一个种子，跨区块生成顺序不影响矿种。
            long seed = level.getLevel().getSeed() ^ templatePosition.asLong();
            Block ore = MosslightMine.ore(seed, name);
            level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
            return;
        }
        Mob resident;
        boolean ranch = name.startsWith("ranch_");
        if ("lake_loach".equals(name) || "parasol_crab".equals(name)) {
            resident = "lake_loach".equals(name)
                    ? ForestMobs.LANTERN_LOACH.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE)
                    : ForestMobs.PARASOL_CRAB.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (resident == null) return;
            resident.setPersistenceRequired();
        } else if ("rotwood_beetle".equals(name) || "lantern_treant".equals(name)
                || "starsilver_drake".equals(name) || "lantern_mimic".equals(name)) {
            level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (level.getDifficulty() == Difficulty.PEACEFUL) return;
            if ("rotwood_beetle".equals(name)) {
                var beetle = ForestMobs.ROTWOOD_BEETLE.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                if (beetle == null || !beetle.guardLumberyard(pos)) return;
                resident = beetle;
            } else if ("lantern_treant".equals(name)) {
                var tree = ForestMobs.LANTERN_TREANT.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                if (tree == null || !tree.guardCourtyard(pos)) return;
                resident = tree;
            } else if ("starsilver_drake".equals(name)) {
                var drake = ForestMobs.STARSILVER_DRAKE.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                if (drake == null || !drake.guardPalace(pos)) return;
                resident = drake;
            } else {
                resident = ForestMobs.LANTERN_MIMIC.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                if (resident == null) return;
                resident.setPersistenceRequired();
            }
        } else if (ranch) {
            resident = switch (name) {
                case "ranch_herder" -> ForestMobs.MOSSKIN.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_deer" -> ForestMobs.MOSS_ANTLER_DEER.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_crab" -> ForestMobs.PARASOL_CRAB.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_moth" -> ForestMobs.STAR_MOTH.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_monkey" -> ForestMobs.BOUGH_MONKEY.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_tuftail" -> ForestMobs.TUFTAIL.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                case "ranch_loach" -> ForestMobs.LANTERN_LOACH.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
                default -> null;
            };
            if (resident == null) return;
            // 井旁牧场可能跨区块。按模板原点旋转坐标，不在生成时读取相邻区块的货桶。
            boolean village = tradeSite() == MosskinTradeSite.VILLAGE;
            boolean pasture = tradeSite() == MosskinTradeSite.RANCH;
            BlockPos store = local(pasture ? new BlockPos(8, 1, 9) : village ? new BlockPos(5, 1, 5) : new BlockPos(3, 4, 3));
            if (resident instanceof Mosskin keeper) {
                keeper.settle(pos, Mosskin.Craft.HERDER, tradeSite());
                keeper.bindRanch(store, local(pasture ? new BlockPos(5, 3, 14) : village ? new BlockPos(3, 3, 8) : new BlockPos(2, 6, 7)));
            } else RanchGoal.attach(resident, store, pos);
        } else if ("warrior".equals(name)) {
            var warrior = ForestMobs.WARRIOR.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (warrior == null) return;
            warrior.setPost(pos);
            resident = warrior;
        } else if ("guard".equals(name)) {
            var guard = ForestMobs.STARSILVER_GUARD.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (guard == null) return;
            // 矿井分层、树冠分台驻守，避免守卫离开各自的岗点。
            if (getType() == ForestRuin.PIECE.get() || getType() == MosslightMine.PIECE.get() || getType() == CanopyHamlet.PIECE.get()) {
                guard.setHomeTo(pos.immutable(), 11);
            } else guard.setPost(getBoundingBox().getCenter().atY(pos.getY()));
            resident = guard;
        } else {
            var craft = Mosskin.Craft.byId(name);
            if (!craft.id.equals(name) || craft == Mosskin.Craft.HERDER) return;
            var mosskin = ForestMobs.MOSSKIN.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (mosskin == null) return;
            mosskin.settle(pos, craft, tradeSite());
            if (craft == Mosskin.Craft.FISHER) mosskin.bindPier(local(new BlockPos(9, 3, 0)));
            if (tradeSite() == MosskinTradeSite.CARAVAN) mosskin.chooseGoods(random);
            resident = mosskin;
        }
        Block space = "ranch_loach".equals(name) || "lake_loach".equals(name) ? Blocks.WATER : Blocks.CAVE_AIR;
        level.setBlock(pos, space.defaultBlockState(), Block.UPDATE_CLIENTS);
        resident.snapTo(pos, getRotation().rotate(Direction.SOUTH).toYRot(), 0);
        EventHooks.finalizeMobSpawn(resident, level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
        level.addFreshEntityWithPassengers(resident);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos origin) {
        super.postProcess(level, structures, generator, random, clip, chunk, origin);
        if (templateName.equals(MOD_ID + ":forest_ruin/starsilver_palace")) {
            // 灯位是模板外的空隙，墙与灯的朝向随整座古殿一起旋转。
            for (int x : new int[]{10, 34}) {
                placeSoulTorch(level, clip, x, 17, Direction.NORTH);
                placeSoulTorch(level, clip, x, 27, Direction.SOUTH);
            }
            return;
        }
        if (!templateName.equals(MOD_ID + ":canopy_sites/giant_bird_nest")) return;
        // 整座鸟巢共用同一个数量，跨区块时只放置本区块内的栖点。
        long pattern = new ForestTerrain(level.getLevel().getSeed()).hash(templatePosition.getX(), templatePosition.getZ());
        int count = 1 + Math.floorMod(pattern, OWL_PERCHES.length);
        for (int i = 0; i < count; i++) {
            BlockPos pos = local(OWL_PERCHES[i]);
            if (!clip.isInside(pos) || !level.getBlockState(pos.below()).is(Blocks.HAY_BLOCK)
                    || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) continue;
            var resident = ForestMobs.GLOAM_OWL.get().create(level.getLevel(), EntitySpawnReason.STRUCTURE);
            if (resident == null) continue;
            resident.setPersistenceRequired();
            resident.snapTo(pos, getRotation().rotate(Direction.SOUTH).toYRot(), 0);
            EventHooks.finalizeMobSpawn(resident, level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.STRUCTURE, null);
            level.addFreshEntityWithPassengers(resident);
        }
    }

    private void placeSoulTorch(WorldGenLevel level, BoundingBox clip, int x, int z, Direction facing) {
        BlockPos pos = local(new BlockPos(x, 9, z));
        if (!clip.isInside(pos) || !level.isEmptyBlock(pos)) return;
        var state = Blocks.SOUL_WALL_TORCH.defaultBlockState()
                .setValue(WallTorchBlock.FACING, getRotation().rotate(facing));
        if (state.canSurvive(level, pos)) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private BlockPos local(BlockPos offset) {
        return templatePosition.offset(offset.rotate(getRotation()));
    }

    private MosskinTradeSite tradeSite() {
        if (templateName.equals(MOD_ID + ":forest_ruin/mosskin_ranch")) return MosskinTradeSite.RANCH;
        if (templateName.equals(MOD_ID + ":forest_ruin/traveling_caravan")) return MosskinTradeSite.CARAVAN;
        if (getType() == MosslightMine.PIECE.get()) return MosskinTradeSite.MINE;
        // 集市与聚落共用同一种结构片段，按模板区分。
        if (templateName.equals(MOD_ID + ":canopy_sites/canopy_market")
                || templateName.equals(MOD_ID + ":canopy_hamlet/market_ranch")) return MosskinTradeSite.MARKET;
        if (getType() == CanopyHamlet.PIECE.get()) return MosskinTradeSite.HAMLET;
        return MosskinTradeSite.VILLAGE;
    }
}
