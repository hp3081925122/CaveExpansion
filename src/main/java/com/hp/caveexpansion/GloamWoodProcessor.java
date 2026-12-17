package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

// 模板重新导出或被数据包覆盖时，仍沿用各类建筑的用材规则。
final class GloamWoodProcessor extends StructureProcessor {
    static final DeferredRegister<StructureProcessorType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_PROCESSOR, MOD_ID);
    private static final MapCodec<GloamWoodProcessor> CODEC = Codec.STRING.fieldOf("style")
            .xmap(GloamWoodProcessor::new, p -> p.style);
    private static final Supplier<StructureProcessorType<GloamWoodProcessor>> TYPE =
            TYPES.register("gloam_wood", () -> () -> CODEC);

    private final String style;

    private GloamWoodProcessor(String style) {
        this.style = style;
    }

    static StructurePlaceSettings apply(StructurePlaceSettings settings, String path) {
        String style;
        if (path.startsWith("lantern_waystation/") || path.startsWith("mosslight_village/")) {
            style = path.equals("lantern_waystation/bridge") ? "bridge" : "settlement";
        } else if (path.startsWith("canopy_hamlet/") || path.equals("canopy_sites/canopy_market")) {
            style = path.equals("canopy_sites/canopy_market") ? "market" : "canopy";
        } else if (path.startsWith("mosslight_mine/")) {
            style = "mine";
        } else if (path.startsWith("mosskin_ring/") || path.startsWith("starroot_skylight/")) {
            style = "boards";
        } else if (path.startsWith("giant_insect_nest/")) {
            style = switch (path) {
                case "giant_insect_nest/nursery" -> "nursery";
                case "giant_insect_nest/larder" -> "larder";
                default -> "nest";
            };
        } else {
            style = switch (path) {
                case "forest_ruin/gloam_battle_tower" -> "tower";
                case "forest_ruin/starsilver_palace" -> "palace";
                case "canopy_sites/starlight_altar" -> "altar";
                case "canopy_sites/abandoned_treehouse", "forest_ruin/broken_lift" -> "ruin";
                case "forest_ruin/rotwood_lumberyard", "forest_ruin/logging_camp" -> "yard";
                case "forest_ruin/buried_cemetery", "forest_ruin/forest_watchtower", "forest_ruin/glowlake_fishery",
                        "forest_ruin/glowlake_wreck", "forest_ruin/infested_cottage", "forest_ruin/mosskin_ranch",
                        "forest_ruin/mushroom_cottage", "forest_ruin/overturned_cart_1", "forest_ruin/traveling_caravan" -> "boards";
                default -> null;
            };
        }
        if (style != null) settings.addProcessor(new GloamWoodProcessor(style));
        return settings;
    }

    @Override
    public StructureBlockInfo process(LevelReader level, BlockPos origin, BlockPos pivot, StructureBlockInfo original,
                                      StructureBlockInfo placed, StructurePlaceSettings settings, StructureTemplate template) {
        // 仅替换有战利品表的储物桶，保留原有名称、战利品种子和朝向。牧场的物资桶不动。
        if (placed.nbt() != null) {
            if (style.equals("settlement") && placed.state().is(Blocks.BARREL) && placed.nbt().contains("LootTable")) {
                return new StructureBlockInfo(placed.pos(), GLOAM_BARREL.get().withPropertiesOf(placed.state()), placed.nbt());
            }
            return placed;
        }
        // 模板中的方向尚未旋转，集市沿南北跨越相邻铜梁，桥两侧只换梁下的竖索。
        BlockState state = placed.state();
        if (state.is(Blocks.IRON_CHAIN)) {
            var axis = state.getValue(BlockStateProperties.AXIS);
            var pos = original.pos();
            if (style.equals("market") && axis == Direction.Axis.Z) {
                var lights = STARFRUIT_GARLAND.get().withPropertiesOf(state)
                        .setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true);
                return new StructureBlockInfo(placed.pos(), lights, null);
            }
            if (style.equals("bridge") && axis == Direction.Axis.Y && (pos.getZ() == 0 || pos.getZ() == 4)
                    && switch (pos.getX()) {
                        case 1, 4, 8, 9, 13, 16 -> true;
                        default -> false;
                    }) {
                return new StructureBlockInfo(placed.pos(), SILK_ROPE.get().withPropertiesOf(state), null);
            }
        }
        Block result = replacement(state, original.pos());
        if (result == null) return placed;
        // 保留楼梯朝向、上下半砖、栅栏连接、原木轴向和含水状态，再由模板完成整体旋转。
        return new StructureBlockInfo(placed.pos(), result.withPropertiesOf(placed.state()), placed.nbt());
    }

    private Block replacement(BlockState state, BlockPos local) {
        Block block = state.getBlock();
        // 只动虫巢的装饰块，保留蛛网碰撞、巢心和战利品容器。
        if (style.equals("nest") || style.equals("nursery") || style.equals("larder")) {
            if (block == Blocks.CAVE_AIR && local.getY() == 1 && sacSite(local)) return BROOD_SAC.get();
            if (block == Blocks.BROWN_TERRACOTTA) return INSECT_NEST_WALL.get();
            if (block == Blocks.HONEYCOMB_BLOCK) return BROOD_CELLS.get();
            if (!style.equals("nest") && block == Blocks.CALCITE) return SILK_COCOON.get();
            return null;
        }
        if (style.equals("palace")) {
            if (block == Blocks.DARK_PRISMARINE) return STARSILVER_BRICKS.get();
            if (block == Blocks.DARK_PRISMARINE_STAIRS) return STARSILVER_BRICK_STAIRS.get();
            if (block == Blocks.DARK_PRISMARINE_SLAB || block == Blocks.DEEPSLATE_BRICK_SLAB) return STARSILVER_BRICK_SLAB.get();
            if (block == Blocks.DEEPSLATE_BRICK_WALL) return STARSILVER_BRICK_WALL.get();
            if (block == Blocks.CRACKED_DEEPSLATE_BRICKS) return CRACKED_STARSILVER_BRICKS.get();
            if (block == Blocks.CHISELED_DEEPSLATE) return CHISELED_STARSILVER_BRICKS.get();
            return null;
        }
        if (style.equals("altar")) {
            if (block == Blocks.TUFF_BRICKS) return STARSILVER_BRICKS.get();
            if (block == Blocks.CHISELED_TUFF_BRICKS || block == Blocks.CHISELED_TUFF) {
                return CHISELED_STARSILVER_BRICKS.get();
            }
            return null;
        }
        // 先统一木板、楼梯和台阶。废墟与伐木场的深色橡木板保留腐朽质感。
        if (block == Blocks.DARK_OAK_PLANKS) {
            return style.equals("ruin") || style.equals("yard") ? DECAYED_PLANKS.get() : GLOAM_PLANKS.get();
        }
        if (block == Blocks.SPRUCE_PLANKS || block == Blocks.WARPED_PLANKS) return GLOAM_PLANKS.get();
        if (block == Blocks.SPRUCE_STAIRS || block == Blocks.DARK_OAK_STAIRS || block == Blocks.WARPED_STAIRS) {
            return GLOAM_STAIRS.get();
        }
        if (block == Blocks.SPRUCE_SLAB || block == Blocks.DARK_OAK_SLAB || block == Blocks.WARPED_SLAB) {
            return GLOAM_SLAB.get();
        }
        if (style.equals("boards")) return null;

        // 只换吊灯，落地灯仍用暖色标出通道和入口。
        if (block == Blocks.LANTERN && state.getValue(BlockStateProperties.HANGING)
                && (style.equals("settlement") || style.equals("bridge") || style.equals("canopy")
                || style.equals("market") || style.equals("tower"))) {
            return STARFRUIT_LANTERN.get();
        }

        if (block == Blocks.SPRUCE_FENCE || block == Blocks.SPRUCE_FENCE_GATE) {
            return block == Blocks.SPRUCE_FENCE ? GLOAM_FENCE.get() : GLOAM_FENCE_GATE.get();
        }
        if (block == Blocks.SPRUCE_DOOR) return GLOAM_DOOR.get();
        if (block == Blocks.SPRUCE_TRAPDOOR) return GLOAM_TRAPDOOR.get();
        if (!style.equals("mine") && block == Blocks.STRIPPED_SPRUCE_LOG) return STRIPPED_GLOAM_LOG.get();
        if (style.equals("tower") && block == Blocks.DARK_OAK_FENCE) return GLOAM_FENCE.get();
        return null;
    }

    private boolean sacSite(BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        return switch (style) {
            case "nursery" -> (z == 3 && (x == 4 || x == 11)) || (z == 6 && x == 8) || (z == 5 && x == 5);
            case "larder" -> (z == 3 && (x == 6 || x == 7)) || (z == 5 && x == 9) || (z == 4 && x == 10);
            default -> false;
        };
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return TYPE.get();
    }
}
