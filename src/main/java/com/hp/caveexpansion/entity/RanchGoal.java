package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarfruitBlock;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.event.EventHooks;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.entity.ForestMobs.*;

public final class RanchGoal extends Goal {
    private static final String HOME = "CaveRanchHome", ANCHOR = "CaveRanchAnchor";
    private enum Job { SHEAR, BOTTLE, TRADE, GUIDE, COLLECT, FEED, GROW, PICK, STORE, REST }

    private final Mosskin keeper;
    private int nextCheck, deadline, action, waitUntil, cursor;
    private Job job;
    private Mob animal;
    private BlockPos destination;
    private ItemStack tool;

    RanchGoal(Mosskin keeper) {
        this.keeper = keeper;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static void attach(Mob animal, BlockPos store, BlockPos spawn) {
        animal.getPersistentData().putLong(HOME, store.asLong());
        animal.getPersistentData().putLong(ANCHOR, spawn.asLong());
        animal.setPersistenceRequired();
        restoreYard(animal);
    }

    static void restoreYard(Mob mob) {
        if (livestock(mob) && (mob instanceof Tuftail || mob instanceof MossAntlerDeer)) {
            mob.setHomeTo(anchor(mob), 5);
        }
    }

    static void release(Tuftail tuft) {
        if (!livestock(tuft)) return;
        tuft.getPersistentData().remove(HOME);
        tuft.getPersistentData().remove(ANCHOR);
        tuft.clearHome();
    }

    static boolean livestock(Mob mob) {
        return mob.getPersistentData().contains(HOME);
    }

    static BlockPos anchor(Mob mob) {
        return BlockPos.of(mob.getPersistentData().getLongOr(ANCHOR, 0L));
    }

    static boolean outsideYard(Mob mob, BlockPos pos) {
        return livestock(mob) && !mob.hasCustomName() && !mob.isLeashed()
                && !anchor(mob).closerToCenterThan(pos.getCenter(), 5.5);
    }

    static boolean belongs(Mosskin keeper, Mob mob) {
        return (mob instanceof Tuftail || mob instanceof MossAntlerDeer || mob instanceof ParasolCrab
                || mob instanceof BoughMonkey || mob instanceof StarMoth || mob instanceof LanternLoach)
                && keeper.isAlive() && keeper.ranch() != null && livestock(mob)
                && keeper.ranch().pos.asLong() == mob.getPersistentData().getLongOr(HOME, 0L)
                && keeper.level() == mob.level() && mob.isAlive() && !mob.isNoAi()
                && !mob.hasCustomName() && !mob.isLeashed() && !mob.isPassenger() && !mob.isVehicle()
                && !(mob instanceof OwnableEntity owned && owned.getOwnerReference() != null)
                && keeper.ranch().pos.closerToCenterThan(mob.position(), 15);
    }

    private static void carry(Mosskin keeper, ItemStack cargo) {
        keeper.setItemSlot(EquipmentSlot.MAINHAND, cargo);
        keeper.setGuaranteedDrop(EquipmentSlot.MAINHAND);
    }

    static boolean receiveGift(Mosskin keeper, BoughMonkey monkey, ItemStack gift) {
        if (!belongs(keeper, monkey) || !keeper.getMainHandItem().isEmpty() || keeper.distanceToSqr(monkey) > 64
                || !keeper.hasLineOfSight(monkey)
                || !(keeper.level() instanceof ServerLevel server) || !EventHooks.canEntityGrief(server, keeper)) return false;
        carry(keeper, gift);
        return true;
    }

    @Override
    public boolean canUse() {
        RanchStock ranch = keeper.ranch();
        if (ranch == null || keeper.trading() || keeper.tickCount < nextCheck) return false;
        nextCheck = keeper.tickCount + 50 + keeper.getRandom().nextInt(31);
        if (!(keeper.level() instanceof ServerLevel level)) return false;
        var barrel = ranch.barrel();
        if (barrel == null || !level.isAreaLoaded(ranch.pos, 15)) return false;
        long time = level.getOverworldClockTime() % 24000;
        if (time >= 12000 && keeper.getMainHandItem().isEmpty()) {
            return select(Job.REST, null, ranch.pos, null);
        }
        if (!EventHooks.canEntityGrief(level, keeper)) return false;
        if (!keeper.getMainHandItem().isEmpty()) return select(Job.STORE, null, ranch.pos, null);
        if (!RanchStock.room(barrel)) return false;

        // 仅检查本户有标记的动物，轮换起点以免某个暂时不可达的目标堵住整天的工作。
        var herd = level.getEntitiesOfClass(Mob.class, new AABB(ranch.pos).inflate(14, 6, 14), m -> belongs(keeper, m));
        for (int i = 0; i < herd.size(); i++) {
            Mob target = herd.get(Math.floorMod(cursor++, herd.size()));
            if (target instanceof Tuftail tuft && tuft.hasParcel()) return select(Job.COLLECT, target, null, null);
            if (time < 4000 && (target instanceof MossAntlerDeer || target instanceof ParasolCrab)) {
                var product = target instanceof MossAntlerDeer ? ANTLER_MOSS.get() : AMBER_FUNGUS.get();
                if (ready(target, Job.SHEAR, ranch.quota) && stock(barrel, product) < 2 * ranch.quota
                        && ((IShearable)target).isShearable(null, new ItemStack(Items.SHEARS), level, target.blockPosition())) {
                    return select(Job.SHEAR, target, null, Items.SHEARS);
                }
            } else if (time >= 4000 && time < 8000 && target instanceof StarMoth moth && moth.hasPollen()
                    && ready(target, Job.BOTTLE, ranch.quota + 1) && stock(barrel, MOTH_DUST.get()) < 2 * ranch.quota
                    && stock(barrel, Items.GLASS_BOTTLE) > 0) {
                return select(Job.BOTTLE, target, null, Items.GLASS_BOTTLE);
            } else if (time >= 8000) {
                if (target instanceof BoughMonkey monkey && ready(target, Job.TRADE, ranch.quota)
                        && monkey.acceptsFeed() && (barrel.getPersistentData().getIntOr("CaveRanchFeed", 0) > 0
                        || stock(barrel, Items.APPLE) > 0)) return select(Job.TRADE, target, null, Items.APPLE);
                if (target instanceof Tuftail tuft && tuft.readyToSift() && ready(target, Job.GUIDE, 3 * ranch.quota))
                    return select(Job.GUIDE, target, null, LITTER.get());
                if (target instanceof LanternLoach fish && fish.isInWater() && ready(target, Job.FEED, 1)
                        && stock(barrel, Items.WHEAT_SEEDS) > 0) return select(Job.FEED, target, null, Items.WHEAT_SEEDS);
            }
        }
        if (time < 4000 || time >= 8000) return false;
        BlockPos rack = keeper.fruitRack();
        if (!level.isLoaded(rack) || !StarfruitBlock.isFruit(level.getBlockState(rack))) return false;
        BlockPos end = rack;
        while (end.getY() > ranch.pos.getY() && StarfruitBlock.isFruit(level.getBlockState(end.below()))) end = end.below();
        if (!end.equals(rack) && ready(keeper, Job.PICK, ranch.quota + 1)
                && stock(barrel, level.getBlockState(end).getBlock()) < 2 * ranch.quota)
            return select(Job.PICK, null, end, Items.SHEARS);
        if (end.equals(rack) && stock(barrel, MOTH_DUST.get()) > ranch.quota && ready(keeper, Job.GROW, 1)
                && rack.below().equals(StarfruitBlock.growthTip(level, rack)))
            return select(Job.GROW, null, rack, MOTH_DUST.get());
        return false;
    }

    private static int stock(BarrelBlockEntity barrel, ItemLike item) {
        return RanchStock.count(barrel, new ItemStack(item));
    }

    // 产量和销货分别记账。取空桶、切换目标或重新加载区块均不会重置当日照料次数。
    private boolean ready(Mob mob, Job task, int limit) {
        var data = mob.getPersistentData();
        String key = "CaveRanch" + task.name();
        return data.getLongOr(key + "Day", 0L) != keeper.level().getOverworldClockTime() / 24000 || data.getIntOr(key, 0) < limit;
    }

    private void recordWork() {
        var data = (animal == null ? keeper : animal).getPersistentData();
        String key = "CaveRanch" + job.name();
        long day = keeper.level().getOverworldClockTime() / 24000;
        data.putInt(key, data.getLongOr(key + "Day", -1L) == day ? data.getIntOr(key, 0) + 1 : 1);
        data.putLong(key + "Day", day);
    }

    private boolean select(Job job, Mob animal, BlockPos destination, ItemLike item) {
        this.job = job;
        this.animal = animal;
        this.destination = destination;
        tool = item == null ? ItemStack.EMPTY : new ItemStack(item);
        action = waitUntil = 0;
        deadline = keeper.tickCount + 200;
        return true;
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public boolean canContinueToUse() {
        return job != null && keeper.tickCount < deadline && !keeper.trading()
                && (animal == null || belongs(keeper, animal)) && keeper.ranch().barrel() != null
                && (job == Job.STORE || keeper.getMainHandItem().isEmpty());
    }

    @Override
    public void tick() {
        // 目标选择器隔刻才重查继续条件，另一刻也要防止重复执行已结束的工作。
        if (!canContinueToUse()) return;
        var point = animal == null ? destination.getCenter() : animal.getEyePosition();
        keeper.getLookControl().setLookAt(point);
        if (waitUntil > 0) {
            if (keeper.tickCount >= waitUntil) job = null;
            return;
        }
        if (keeper.getEyePosition().distanceToSqr(point) > 8.5 || !canReachTarget()) {
            if (action > 0) keeper.workWith(ItemStack.EMPTY);
            action = 0;
            if ((deadline - keeper.tickCount) % 16 == 0) {
                BlockPos goal = animal == null ? destination : animal.blockPosition();
                if (!keeper.level().isAreaLoaded(goal, 2)) { job = null; return; }
                keeper.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 1, 1.0);
            }
            return;
        }
        keeper.getNavigation().stop();
        if (job == Job.REST) return;
        if (++action == 1) keeper.workWith(tool);
        if (action < 14) return;
        keeper.workWith(ItemStack.EMPTY);
        var barrel = keeper.ranch().barrel();
        if (barrel != null && keeper.level() instanceof ServerLevel server && EventHooks.canEntityGrief(server, keeper)
                && (job == Job.STORE || RanchStock.room(barrel)) && perform(barrel)) recordWork();
        if (waitUntil == 0) job = null;
    }

    private boolean canReachTarget() {
        if (animal != null) return keeper.hasLineOfSight(animal);
        if (job == Job.REST) return true;
        var hit = keeper.level().clip(new ClipContext(keeper.getEyePosition(), destination.getCenter(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, keeper));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(destination);
    }

    private boolean perform(BarrelBlockEntity barrel) {
        var level = keeper.level();
        switch (job) {
            case STORE -> {
                var cargo = keeper.getMainHandItem().copy();
                RanchStock.store(barrel, cargo);
                keeper.setItemSlot(EquipmentSlot.MAINHAND, cargo);
                return false;
            }
            case SHEAR -> {
                var drops = ((IShearable)animal).onSheared(null, tool, level, animal.blockPosition());
                if (drops.isEmpty()) return false;
                carry(keeper, drops.getFirst());
            }
            case BOTTLE -> {
                var moth = (StarMoth)animal;
                if (!moth.hasPollen() || !RanchStock.takeOne(barrel, tool)) return false;
                moth.spendPollen();
                keeper.playSound(SoundEvents.BOTTLE_FILL, 0.7F, 1.25F);
                carry(keeper, new ItemStack(MOTH_DUST.get()));
            }
            case TRADE -> {
                var monkey = (BoughMonkey)animal;
                if (!monkey.acceptsFeed()) return false;
                var data = barrel.getPersistentData();
                int apples = data.getIntOr("CaveRanchFeed", 0);
                if (apples > 0) {
                    data.putInt("CaveRanchFeed", apples - 1);
                    barrel.setChanged();
                } else if (!RanchStock.takeOne(barrel, tool)) return false;
                monkey.feedAtRanch(keeper);
                waitUntil = keeper.tickCount + 105;
                deadline = waitUntil + 1;
            }
            case GUIDE -> {
                var tuft = (Tuftail)animal;
                if (!tuft.readyToSift()) return false;
                tuft.guideToLitter(keeper);
            }
            case COLLECT -> {
                if (!((Tuftail)animal).hasParcel()) return false;
                carry(keeper, animal.getMainHandItem());
                animal.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                return false;
            }
            case FEED -> {
                if (!animal.isInWater() || !RanchStock.takeOne(barrel, tool)) return false;
                ((LanternLoach)animal).feedAtRanch();
            }
            case GROW -> {
                BlockPos tip = destination.below();
                if (stock(barrel, MOTH_DUST.get()) <= keeper.ranch().quota
                        || !tip.equals(StarfruitBlock.growthTip(level, destination)) || !StarfruitBlock.grow(level, tip)) return false;
                RanchStock.takeOne(barrel, tool);
            }
            case PICK -> {
                var state = level.getBlockState(destination);
                if (!StarfruitBlock.isFruit(state) || StarfruitBlock.isFruit(level.getBlockState(destination.below()))) return false;
                for (BlockPos p = destination.above(); p.getY() <= keeper.fruitRack().getY(); p = p.above()) {
                    if (!StarfruitBlock.isFruit(level.getBlockState(p))) return false;
                }
                if (!level.setBlock(destination, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)) return false;
                carry(keeper, new ItemStack(state.getBlock()));
            }
            default -> { return false; }
        }
        return true;
    }

    @Override
    public void stop() {
        keeper.getNavigation().stop();
        keeper.workWith(ItemStack.EMPTY);
        nextCheck = keeper.tickCount + (keeper.getMainHandItem().isEmpty() || job == Job.STORE ? 40 : 10);
        animal = null;
        job = null;
    }
}
