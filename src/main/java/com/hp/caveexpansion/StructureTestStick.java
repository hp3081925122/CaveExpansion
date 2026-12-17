package com.hp.caveexpansion;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

final class StructureTestStick extends Item {
    private static final long SEED = 30819L;
    private static final String NEXT = "caveexpansion:next_stop";

    private record Stop(String structure, int x, int y, int z, int yaw) {
        Component name() {
            return Component.translatable("structure.caveexpansion." + structure);
        }
    }

    // 使用实地检查过的落脚点和观察方向，树冠建筑直接落在平台上。
    private static final List<Stop> ROUTE = List.of(
            new Stop("starsilver_palace", -168, -42, 372, 180),
            new Stop("mosskin_ring", -174, -37, 296, -90),
            new Stop("mushroom_cottage", -142, -45, 360, -90),
            new Stop("overturned_cart", -168, -40, 322, 0),
            new Stop("starlight_altar", -221, 8, 337, -90),
            new Stop("abandoned_treehouse", -246, 12, 233, -90),
            new Stop("canopy_market", -304, 1, 406, 180),
            new Stop("lantern_waystation", -440, -44, 496, 180),
            new Stop("mosslight_village", -552, -41, 718, 0),
            new Stop("giant_bird_nest", -622, 16, 810, -104),
            new Stop("broken_arch", -670, -43, 776, -90),
            new Stop("canopy_hamlet", -688, 11, 927, 143),
            new Stop("traveling_caravan", -616, -29, 942, 180),
            new Stop("ancient_tree_courtyard", -911, -38, 856, -90),
            new Stop("broken_lift", -637, -40, 1384, -90),
            new Stop("logging_camp", -2344, -41, 1362, 0),
            new Stop("forest_watchtower", 596, -44, 759, -76),
            new Stop("starroot_skylight", 602, 69, 879, 164),
            new Stop("mosslight_mine", 637, -33, 924, 129),
            new Stop("infested_cottage", 984, -45, 786, 0),
            new Stop("rotwood_lumberyard", 1137, -39, 696, -90),
            new Stop("abandoned_camp", 1416, -39, 483, 0),
            new Stop("glowlake_fishery", 1304, -46, 1037, 180),
            new Stop("buried_cemetery", 705, -32, 2344, -90),
            new Stop("mosskin_ranch", 1713, -42, 2935, -82),
            new Stop("sunken_temple", 1712, -42, 3000, 90),
            new Stop("glowlake_wreck", 2364, -46, -1657, 76),
            new Stop("giant_insect_nest", 1972, -35, -1336, 90),
            new Stop("gloam_battle_tower", -514, -37, -5944, -90));

    StructureTestStick(Properties properties) {
        super(properties.stacksTo(1));
    }

    private static int next(ItemStack stack) {
        int index = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(NEXT, 0);
        return Math.floorMod(index, ROUTE.size());
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        int index = next(stack);
        lines.accept(Component.translatable("item.caveexpansion.structure_test_stick.hint", SEED).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.caveexpansion.structure_test_stick.next",
                index + 1, ROUTE.size(), ROUTE.get(index).name()).withStyle(ChatFormatting.AQUA));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        return player == null ? InteractionResult.PASS : use(context.getLevel(), player, context.getHand());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server && player instanceof ServerPlayer tester) {
            if (server.dimension() != Level.OVERWORLD || server.getSeed() != SEED) {
                tester.sendOverlayMessage(Component.translatable("message.caveexpansion.structure_test_stick.world", SEED));
                return InteractionResult.FAIL;
            }
            int index = next(stack);
            Stop stop = ROUTE.get(index);
            BlockPos pos = landing(server, stop);
            if (pos == null || !tester.teleportTo(server, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                    Set.of(), stop.yaw(), 0, false)) {
                tester.sendOverlayMessage(Component.translatable("message.caveexpansion.structure_test_stick.blocked", stop.name()));
                return InteractionResult.FAIL;
            }
            tester.setDeltaMovement(Vec3.ZERO);
            tester.resetFallDistance();
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(NEXT, (index + 1) % ROUTE.size()));
            tester.getCooldowns().addCooldown(stack, 10);
            tester.sendOverlayMessage(Component.translatable("message.caveexpansion.structure_test_stick.arrive",
                    index + 1, ROUTE.size(), stop.name(), pos.getX(), pos.getY(), pos.getZ()));
        }
        return InteractionResult.SUCCESS;
    }

    // 落点可能已被玩家改建，优先用原位，受阻时只搜索附近三格。
    private static BlockPos landing(ServerLevel level, Stop stop) {
        BlockPos origin = new BlockPos(stop.x(), stop.y(), stop.z());
        for (BlockPos pos : BlockPos.withinManhattan(origin, 3, 2, 3)) {
            if (!level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) continue;
            BlockPos floor = pos.below();
            var state = level.getBlockState(floor);
            if (!state.isFaceSturdy(level, floor, Direction.UP) || !state.getFluidState().isEmpty()
                    || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CAMPFIRE)
                    || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.CACTUS)) continue;
            return pos.immutable();
        }
        return null;
    }
}
