package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.HarborGuard;
import com.hp.caveexpansion.entity.TideLife;
import com.hp.caveexpansion.entity.TideMerchant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.EventHooks;

final class SeaMarkers {
    private SeaMarkers() {}

    static void place(String marker, BlockPos pos, ServerLevelAccessor level, Rotation rotation) {
        if (marker.equals("extent")) return;
        if (marker.equals("anchor")) {
            // 只读取锚点正上方的列，吊链一直绷到实际穹顶。
            for (int y = pos.getY(); y <= ForestTerrain.MAX_ROOF; y++) {
                BlockPos link = pos.atY(y);
                if (!level.isEmptyBlock(link)) break;
                level.setBlock(link, Blocks.CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            return;
        }
        BlockState block = switch (marker) {
            case "clear" -> Blocks.CAVE_AIR.defaultBlockState();
            case "font" -> SeaRelics.FONT.get().defaultBlockState();
            case "pan" -> SeaRelics.PAN.get().defaultBlockState().setValue(SeaRelics.STAGE, 2);
            case "vault" -> SeaRelics.VAULT.get().defaultBlockState();
            case "chime_east" -> chime(rotation.rotate(Direction.EAST));
            case "chime_west" -> chime(rotation.rotate(Direction.WEST));
            case "chime_south" -> chime(rotation.rotate(Direction.SOUTH));
            case "key_0", "key_1", "key_2" -> {
                int index = marker.charAt(4) - '0';
                // 墙和台座可能跨区块，依据中心坐标和世界种子还原同一组音序。
                BlockPos center = pos.offset(new BlockPos(3 - 3 * index, -2, 8).rotate(rotation));
                yield SeaRelics.inlay(SeaRelics.note(level.getLevel().getSeed(), center, index)).defaultBlockState();
            }
            default -> null;
        };
        if (block != null) {
            level.setBlock(pos, block, Block.UPDATE_CLIENTS);
            return;
        }
        var server = level.getLevel();
        Mob resident = switch (marker) {
            case "fox", "kit" -> TideLife.FOX.get().create(server);
            case "snail" -> TideLife.SNAIL.get().create(server);
            case "saltback" -> TideLife.SALTBACK.get().create(server);
            case "jelly" -> TideLife.JELLY.get().create(server);
            case "eel" -> TideLife.EEL.get().create(server);
            case "hermit" -> ForestMobs.BONE_HERMIT.get().create(server);
            case "salter", "smith", "cook", "fisher", "pearler", "cartographer", "peddler" -> TideLife.SALTFARER.get().create(server);
            case "keeper" -> TideLife.KEEPER.get().create(server);
            case "diver" -> TideLife.DIVER.get().create(server);
            case "survivor", "captive" -> TideLife.SURVIVOR.get().create(server);
            case "guard" -> TideLife.GUARD.get().create(server);
            case "mariner" -> TideLife.MARINER.get().create(server);
            case "bolt" -> TideLife.ARBALIST.get().create(server);
            case "crust" -> TideLife.MIMIC.get().create(server);
            case "borer" -> TideLife.BORER.get().create(server);
            case "urchin" -> TideLife.URCHIN.get().create(server);
            default -> null;
        };
        if (resident == null || resident instanceof net.minecraft.world.entity.monster.Enemy
                && level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        resident.moveTo(pos, rotation.rotate(Direction.SOUTH).toYRot(), 0);
        resident.setPersistenceRequired();
        if (resident instanceof TideMerchant merchant) {
            BlockPos door = marker.equals("captive") ? pos.relative(rotation.rotate(Direction.SOUTH), 2).immutable() : null;
            merchant.station(marker, pos, door);
        } else if (resident instanceof HarborGuard guard) guard.station(pos);
        else resident.restrictTo(pos.immutable(), 6);
        EventHooks.finalizeMobSpawn(resident, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        if (marker.equals("kit") && resident instanceof com.hp.caveexpansion.entity.Sailfox kit) kit.setAge(-24000);
        level.addFreshEntityWithPassengers(resident);
    }

    private static BlockState chime(Direction direction) {
        return SeaRelics.CHIME.get().defaultBlockState().setValue(SeaRelics.FACING, direction);
    }
}
