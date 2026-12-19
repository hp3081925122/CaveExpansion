package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class SkyFishingRod extends FishingRodItem {
    public SkyFishingRod(Properties properties) {
        super(properties.durability(192).rarity(Rarity.UNCOMMON));
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // 水面垂钓和收线交给原版，收线时原版会调用当前鱼钩的 retrieve。
        if (player.fishing != null || player.isShiftKeyDown() || !OssuarySea.highTide(level)
                || !level.getBiome(player.blockPosition()).is(OSSUARY_SEA)) return super.use(level, player, hand);
        ItemStack rod = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            Vec3 eye = player.getEyePosition();
            Vec3 aim = Vec3.directionFromRotation(Math.min(-5, player.getXRot()), player.getYRot());
            Vec3 end = eye.add(aim.scale(9));
            if (!level.isLoaded(BlockPos.containing(end))) return InteractionResultHolder.fail(rod);
            Vec3 point = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                    .getLocation().subtract(aim.scale(0.8));
            var pos = BlockPos.containing(point);
            if (point.distanceToSqr(eye) < 9 || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.isEmptyBlock(pos) || !level.getBiome(pos).is(OSSUARY_SEA)) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.sky_hook.room"), true);
                return InteractionResultHolder.fail(rod);
            }
            var hook = new SkyHook(server, player, hand, rod, point);
            if (!server.addFreshEntity(hook)) {
                hook.discard();
                return InteractionResultHolder.fail(rod);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, player.getSoundSource(), 0.8F, 0.85F);
            player.awardStat(Stats.ITEM_USED.get(this));
            player.gameEvent(GameEvent.ITEM_INTERACT_START);
        }
        return InteractionResultHolder.sidedSuccess(rod, level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(getDescriptionId() + ".cast").withStyle(ChatFormatting.GRAY));
    }
}
