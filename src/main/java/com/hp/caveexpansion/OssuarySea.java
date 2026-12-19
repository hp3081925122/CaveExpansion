package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.TideLife;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class OssuarySea {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    static final DeferredBlock<Block> SHALE = BLOCKS.registerSimpleBlock("abyssal_shale", Properties.ofFullCopy(Blocks.DEEPSLATE));
    static final DeferredBlock<Block> AMMONITE = BLOCKS.registerSimpleBlock("ammonite_shale", Properties.ofFullCopy(Blocks.DEEPSLATE));
    static final DeferredBlock<Block> CHALK = BLOCKS.registerSimpleBlock("tidal_chalk", Properties.ofFullCopy(Blocks.CALCITE));
    static final DeferredBlock<Block> SALT = BLOCKS.registerSimpleBlock("salt_crust", Properties.ofFullCopy(Blocks.CALCITE));
    static final DeferredBlock<Block> SILT = BLOCKS.registerSimpleBlock("cracked_silt", Properties.ofFullCopy(Blocks.PACKED_MUD));
    static final DeferredBlock<Block> BONE = BLOCKS.registerSimpleBlock("whalebone",
            Properties.ofFullCopy(Blocks.BONE_BLOCK).lightLevel(s -> 5));
    static final DeferredBlock<Block> REEF = BLOCKS.registerSimpleBlock("sunset_reef",
            Properties.ofFullCopy(Blocks.RED_SANDSTONE));
    static final DeferredBlock<Block> GLASS = BLOCKS.registerSimpleBlock("tideglass",
            Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(s -> 15));
    static final DeferredBlock<SeaFan> FAN = BLOCKS.registerBlock("sunset_fan", SeaFan::new,
            Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.SPORE_BLOSSOM)
                    .pushReaction(PushReaction.DESTROY).lightLevel(s -> 9));
    static final DeferredBlock<TideClam> CLAM = BLOCKS.registerBlock("tide_clam", TideClam::new,
            Properties.of().noOcclusion().strength(0.8F).sound(SoundType.CALCITE).pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> s.getValue(TideClam.OPEN) ? 12 : 2));
    public static final DeferredItem<Item> PEARL = ITEMS.registerSimpleItem("tide_pearl");
    public static final DeferredItem<Item> HORN = ITEMS.registerItem("tide_horn", TideHorn::new);
    static final int PERIOD = 6000;
    private static final int FLOOD = 1500;

    private OssuarySea() {}

    static void register(IEventBus bus) {
        BLOCKS.getEntries().forEach(block -> ITEMS.registerSimpleBlockItem(block, new Item.Properties()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(OssuarySea::creativeTab);
        NeoForge.EVENT_BUS.addListener(OssuarySea::tide);
    }

    static void addToTab(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    /** 用各模块实际加入创造栏的物品建立索引，避免根据物品名称猜测归属。 */
    public static Set<Item> creativeItems() {
        Set<Item> items = new HashSet<>();
        CreativeModeTab.Output collect = (stack, visibility) -> items.add(stack.getItem());
        addToTab(collect);
        Saltworks.addToTab(collect);
        TideEquipment.addToTab(collect);
        SeaArsenal.addToTab(collect);
        SeaHarvest.addToTab(collect);
        SeaRelics.addToTab(collect);
        TideLife.addToTab(collect);
        // 最早加入的两种遗海生物沿用原先的刷怪蛋注册表。
        ForestMobs.addToTab((stack, visibility) -> {
            if (stack.getItem() instanceof SpawnEggItem egg) {
                var type = egg.getType(stack);
                if (type == ForestMobs.SKY_RAY.get() || type == ForestMobs.BONE_HERMIT.get()) items.add(egg);
            }
        });
        return Set.copyOf(items);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            BLOCKS.getEntries().forEach(block -> event.accept(block.get()));
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PEARL.get());
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(HORN.get());
        }
    }

    public static boolean highTide(Level level) {
        return Math.floorMod(level.getDayTime(), PERIOD) < FLOOD;
    }

    public static int secondsToTurn(Level level) {
        int phase = Math.floorMod(level.getDayTime(), PERIOD);
        return ((phase < FLOOD ? FLOOD : PERIOD) - phase + 19) / 20;
    }

    public static boolean isSeabed(BlockState state) {
        return state.is(SALT.get()) || state.is(SILT.get()) || state.is(CHALK.get())
                || state.is(SHALE.get()) || state.is(AMMONITE.get());
    }

    private static void tide(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || player.isSpectator()
                || !player.isAlive() || !highTide(player.level())
                || !player.level().getBiome(player.blockPosition()).is(OSSUARY_SEA)) return;
        player.addEffect(new MobEffectInstance(MobEffects.JUMP, 50, 2, true, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 70, 0, true, false, false));
    }

    public static class SeaFan extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 13, 14);

        SeaFan(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                         BlockPos pos, BlockPos neighborPos) {
            if (side == Direction.DOWN && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
            return super.updateShape(state, side, neighbor, level, pos, neighborPos);
        }
    }

    static final class TideHorn extends Item {
        TideHorn(Properties properties) {
            super(properties.durability(128).rarity(Rarity.RARE));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isPassenger() || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
                return InteractionResultHolder.fail(stack);
            }
            if (!level.isClientSide) {
                var look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.05, 0.85 + Math.max(0, look.y) * 0.55, look.z * 1.05);
                player.resetFallDistance();
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, false));
                player.getCooldowns().addCooldown(this, 180);
                level.playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, player.getSoundSource(), 0.8F, 1.35F);
                player.awardStat(Stats.ITEM_USED.get(this));
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.caveexpansion.tide_horn.use").withStyle(ChatFormatting.AQUA));
        }
    }
}
