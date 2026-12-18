package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class StarMothCocoonItem extends Item {
    private static final String KEY = "CaveExpansionStarMoth";

    public StarMothCocoonItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    private static boolean occupied(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(KEY);
    }

    private static CompoundTag storedMoth(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
                .getCompoundOrEmpty(KEY);
    }

    private static Component storedName(ItemStack stack) {
        Component fallback = ForestMobs.GIANT_STAR_MOTH.get().getDescription();
        CompoundTag saved = storedMoth(stack);
        return saved.read("CustomName", ComponentSerialization.CODEC).orElse(fallback);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        var line = occupied(stack)
                ? Component.translatable("item.caveexpansion.star_moth_cocoon.stored", storedName(stack))
                : Component.translatable("item.caveexpansion.star_moth_cocoon.capture");
        lines.accept(line.withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return occupied(stack) || super.isFoil(stack);
    }

    InteractionResult capture(ItemStack stack, Player player, GiantStarMoth moth) {
        if (stack.getCount() != 1 || occupied(stack) || !moth.isAlive() || !moth.isOwnedBy(player)
                || moth.isVehicle() || moth.isPassenger() || moth.isLeashed()) return InteractionResult.FAIL;
        if (moth.level().isClientSide()) return InteractionResult.SUCCESS;

        // 先保存完整实体，保留原主、个体属性、喂养进度和药效。
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, moth.registryAccess());
        moth.saveWithoutId(output);
        CompoundTag saved = output.buildResult();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(KEY, saved));
        moth.discard();
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!occupied(stack)) return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (player == null || stack.getCount() != 1) return InteractionResult.FAIL;
        if (!(context.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        var face = context.getClickedFace();
        var pos = context.getClickedPos().relative(face);
        if (!server.isInWorldBounds(pos) || !server.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, face, stack)) return InteractionResult.FAIL;

        CompoundTag saved = storedMoth(stack);
        if (saved == null || saved.isEmpty()) return InteractionResult.FAIL;
        var moth = new GiantStarMoth(ForestMobs.GIANT_STAR_MOTH.get(), server);
        moth.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), saved));
        if (!moth.isAlive() || !moth.isOwnedBy(player) || server.getEntity(moth.getUUID()) != null) {
            return InteractionResult.FAIL;
        }

        // 蛾身宽于一格，侧面放出时让整个碰撞箱避开所点的方块。
        double margin = Math.max(0, (moth.getBbWidth() - 1) / 2.0);
        double y = pos.getY() - (face == net.minecraft.core.Direction.DOWN ? moth.getBbHeight() - 1 : 0);
        moth.snapTo(pos.getX() + 0.5 + face.getStepX() * margin, y,
                pos.getZ() + 0.5 + face.getStepZ() * margin, player.getYRot(), 0);
        moth.setDeltaMovement(Vec3.ZERO);
        moth.resetFallDistance();
        if (!server.getWorldBorder().isWithinBounds(moth.getBoundingBox()) || !server.noCollision(moth)
                || !server.addFreshEntity(moth)) return InteractionResult.FAIL;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(KEY));
        return InteractionResult.SUCCESS;
    }
}
