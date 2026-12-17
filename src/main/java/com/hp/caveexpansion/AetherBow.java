package com.hp.caveexpansion;

import com.hp.caveexpansion.mixin.AetherArrowAccess;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

public final class AetherBow extends BowItem {
    private static final int LIFT_TICKS = 40;
    private static final String ARROW_TAG = "CaveAetherArrow";
    private static final String BOOSTED_TAG = "CaveAetherBoosted";

    AetherBow(Properties properties) {
        super(properties.durability(2031).fireResistant());
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.getPersistentData().putBoolean(ARROW_TAG, true);
        arrow.setNoGravity(true);
        // 悬珀弓箭矢默认穿透沿途目标，直到命中方块或飞行超时。
        ((AetherArrowAccess) arrow).caveexpansion$setPierceLevel(Byte.MAX_VALUE);
        return arrow;
    }

    static void onArrowJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof AbstractArrow arrow)
                || !firedByBow(arrow) || arrow.getPersistentData().getBoolean(BOOSTED_TAG)) return;
        arrow.getPersistentData().putBoolean(BOOSTED_TAG, true);
        arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.5));
    }

    @Override
    public boolean isValidRepairItem(ItemStack bow, ItemStack ingredient) {
        return ingredient.is(AetherAmber.INGOT.get()) || super.isValidRepairItem(bow, ingredient);
    }

    public static boolean firedByBow(AbstractArrow arrow) {
        return arrow.getPersistentData().getBoolean(ARROW_TAG);
    }

    /** 由 AetherArrowAccess/Mixin 在 AbstractArrow.tick 末尾调用，清理超时悬空箭。 */
    public static void tickArrow(AbstractArrow arrow) {
        if (!arrow.level().isClientSide && arrow.isNoGravity() && arrow.tickCount >= 200
                && firedByBow(arrow) && !((AetherArrowAccess) arrow).caveexpansion$grounded()) {
            arrow.discard();
        }
    }

    static void hit(LivingDamageEvent event) {
        var target = event.getEntity();
        if (event.getAmount() <= 0 || !target.isAlive() || target.level().isClientSide
                || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || !firedByBow(arrow)) return;
        var owner = arrow.getOwner();
        if (owner == target || owner != null && (target.isAlliedTo(owner) || owner.isAlliedTo(target))) return;
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, 1), owner);
    }

    static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof AbstractArrow arrow && firedByBow(arrow)
                && event.getEntity() instanceof ServerPlayer player && !((AetherArrowAccess) arrow).caveexpansion$grounded()) {
            // 原版出生包把各轴速度限制在每刻 3.9 格，补发真实速度，后来进入视距的玩家也能看到尾迹。
            CaveNetwork.sendToPlayer(player, new AmberMotion(arrow));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.caveexpansion.aether_bow.flight").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.aether_bow.lift", LIFT_TICKS / 20).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
