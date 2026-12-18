package com.hp.caveexpansion;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class SeaChart extends Item {
    private static final String KEY = "Destination";
    private static final Map<ServerLevel, ArrayDeque<Survey>> WAITING = new WeakHashMap<>();
    private static final int LIMIT = 65 * 65;

    SeaChart(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack roll(String site) {
        ItemStack stack = new ItemStack(SeaHarvest.CHART.get());
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(KEY, site));
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.caveexpansion.rolled_chart.route",
                Component.translatable("structure.caveexpansion." + site)));
        return stack;
    }

    public static List<String> routes(Level level, boolean perilous) {
        var sites = new ArrayList<String>();
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var tag = TagKey.create(Registries.STRUCTURE,
                ResourceLocation.fromNamespaceAndPath(MOD_ID, perilous ? "on_storm_charts" : "on_tide_charts"));
        for (var holder : registry.getTagOrEmpty(tag)) {
            var id = registry.getKey(holder.value());
            if (holder.value() instanceof OssuarySite && id != null && id.getNamespace().equals(MOD_ID)) sites.add(id.getPath());
        }
        return sites;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            var data = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            String site = data.contains(KEY) ? data.copyTag().getString(KEY) : "saltwind_harbor";
            if (level.dimension() != Level.OVERWORLD || !HollowDepths.seaEnabled()) {
                tell(player, "away");
                return InteractionResultHolder.fail(held);
            }
            var id = ResourceLocation.tryBuild(MOD_ID, site);
            var entry = id == null ? null : server.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(id).orElse(null);
            if (entry == null || !(entry.value() instanceof OssuarySite target)) {
                tell(player, "lost");
                return InteractionResultHolder.fail(held);
            }
            var state = server.getChunkSource().getGeneratorState();
            for (var placement : state.getPlacementsForStructure(entry)) {
                if (!(placement instanceof RandomSpreadStructurePlacement grid)) continue;
                var queue = WAITING.computeIfAbsent(server, key -> new ArrayDeque<>());
                if (queue.stream().noneMatch(s -> s.owner.equals(player.getUUID()))) {
                    queue.addLast(new Survey(player, hand, site, target, grid));
                    tell(player, "survey");
                }
                return InteractionResultHolder.success(held);
            }
            tell(player, "lost");
            return InteractionResultHolder.fail(held);
        }
        return InteractionResultHolder.success(held);
    }

    private static void tell(Player player, String action) {
        player.displayClientMessage(Component.translatable("message.caveexpansion.chart." + action), true);
    }

    // 同一世界所有玩家共用预算，轮转处理。换手、下线、换维度都只会取消这次测绘。
    static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var queue = WAITING.get(level);
        if (queue == null || queue.isEmpty()) return;
        Survey job = queue.removeFirst();
        if (!(level.getEntity(job.owner) instanceof Player player) || !player.isAlive()
                || player.getItemInHand(job.hand) != job.scroll) return;
        if (!job.advance(level, player)) queue.addLast(job);
    }

    private static final class Survey {
        final UUID owner;
        final InteractionHand hand;
        final ItemStack scroll;
        final String site;
        final Structure target;
        final RandomSpreadStructurePlacement grid;
        final ChunkPos start;
        int examined, x, z, stepX, stepZ = -1, row, ticks;
        BlockPos found;
        MapItemSavedData paper;

        Survey(Player player, InteractionHand hand, String site, Structure target, RandomSpreadStructurePlacement grid) {
            owner = player.getUUID();
            this.hand = hand;
            this.scroll = player.getItemInHand(hand);
            this.site = site;
            this.target = target;
            this.grid = grid;
            start = player.chunkPosition();
        }

        boolean advance(ServerLevel level, Player player) {
            if (++ticks % 40 == 0) tell(player, found == null ? "survey" : "drawing");
            if (found == null) {
                search(level);
                if (found == null) {
                    if (examined < LIMIT) return false;
                    tell(player, "lost");
                    return true;
                }
                paper = MapItemSavedData.createFresh(found.getX(), found.getZ(), (byte) 2, true, true, level.dimension());
                return false;
            }
            draw(level);
            if (row < 128) return false;
            var id = level.getFreeMapId();
            level.setMapData(id, paper.locked());
            ItemStack map = new ItemStack(Items.FILLED_MAP);
            map.set(DataComponents.MAP_ID, id);
            map.set(DataComponents.ITEM_NAME, Component.translatable("item.caveexpansion.map." + site));
            MapItemSavedData.addTargetDecoration(map, found, MOD_ID + ":" + site, MapDecorationTypes.RED_X);
            player.setItemInHand(hand, map);
            tell(player, "done");
            return true;
        }

        // 由近及远走方形螺线。每次最多核验一个未确定的起始区块，绝不把周围整片地形生成出来。
        private void search(ServerLevel level) {
            var manager = level.structureManager();
            long seed = level.getChunkSource().getGeneratorState().getLevelSeed();
            long deadline = System.nanoTime() + 2_000_000L;
            for (int i = 0; i < 48 && examined < LIMIT; i++) {
                ChunkPos pos = grid.getPotentialStructureChunk(seed, start.x + x * grid.spacing(), start.z + z * grid.spacing());
                if (x == z || x < 0 && x == -z || x > 0 && x == 1 - z) {
                    int turn = stepX;
                    stepX = -stepZ;
                    stepZ = turn;
                }
                x += stepX;
                z += stepZ;
                examined++;
                if (!level.getWorldBorder().isWithinBounds(pos)) continue;
                if (level.getUncachedNoiseBiome(pos.x * 4 + 2, -3, pos.z * 4 + 2).is(OSSUARY_SEA)) {
                    var result = manager.checkStructurePresence(pos, target, grid, false);
                    if (result == StructureCheckResult.START_PRESENT) {
                        found = grid.getLocatePos(pos);
                        return;
                    }
                    if (result != StructureCheckResult.START_NOT_PRESENT) {
                        var chunk = level.getChunk(pos.x, pos.z, ChunkStatus.STRUCTURE_STARTS);
                        var actual = manager.getStartForStructure(SectionPos.bottomOf(chunk), target, chunk);
                        if (actual != null && actual.isValid()) found = grid.getLocatePos(pos);
                        return;
                    }
                }
                if (System.nanoTime() >= deadline) return;
            }
        }

        // 以遗海生成时的原始海床为底图。每两个像素取一次群系，细部按每像素四格描出深浅。
        private void draw(ServerLevel level) {
            var terrain = new ForestTerrain(level.getSeed());
            int end = Math.min(row + 8, 128);
            long deadline = System.nanoTime() + 2_000_000L;
            for (; row < end; row += 2) {
                int wz = paper.centerZ + (row - 64) * 4;
                for (int col = 0; col < 128; col += 2) {
                    int wx = paper.centerX + (col - 64) * 4;
                    boolean sea = level.getUncachedNoiseBiome((wx + 4) >> 2, -3, (wz + 4) >> 2).is(OSSUARY_SEA);
                    for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) {
                        int u = col + i, v = row + j;
                        byte color = sea ? contour(terrain.seabed(wx + i * 4, wz + j * 4, 1))
                                : MapColor.TERRACOTTA_WHITE.getPackedId((u % 16 == 0 || v % 16 == 0)
                                        ? Brightness.NORMAL : Brightness.HIGH);
                        paper.colors[u + v * 128] = color;
                    }
                }
                if (System.nanoTime() >= deadline) {
                    row += 2;
                    break;
                }
            }
        }

        private static byte contour(double depth) {
            if (depth < -46) return MapColor.TERRACOTTA_BLUE.getPackedId(Brightness.LOW);
            if (depth < -40) return MapColor.TERRACOTTA_BLUE.getPackedId(Brightness.HIGH);
            if (depth < -36) return MapColor.COLOR_CYAN.getPackedId(Brightness.LOW);
            if (depth < -32) return MapColor.COLOR_CYAN.getPackedId(Brightness.NORMAL);
            if (depth < -28) return MapColor.COLOR_CYAN.getPackedId(Brightness.HIGH);
            if (depth < -23) return MapColor.COLOR_LIGHT_BLUE.getPackedId(Brightness.HIGH);
            return MapColor.SAND.getPackedId(Brightness.NORMAL);
        }
    }
}
