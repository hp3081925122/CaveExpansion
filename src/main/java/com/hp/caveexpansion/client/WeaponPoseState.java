package com.hp.caveexpansion.client;

import com.google.common.reflect.TypeToken;
import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import com.hp.caveexpansion.entity.VenomSpearItem;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class WeaponPoseState {
    public static final ContextKey<PoseData> KEY = new ContextKey<>(Identifier.fromNamespaceAndPath(MOD_ID, "weapon_pose"));

    public record PoseData(
            boolean mandibleCharging,
            float mandibleUseTime,
            boolean offhandEmpty,
            boolean holdingSpear,
            boolean spearUsing,
            float spearUseTime,
            float spearJab
    ) {}

    private WeaponPoseState() {}

    @SubscribeEvent
    public static void register(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(
                new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
                WeaponPoseState::extract
        );
    }

    // 仅在实体蓄力重斧或主手持毒矛时提取第三人称姿态数据，普通实体零额外分配。
    private static void extract(LivingEntity user, LivingEntityRenderState state) {
        if (!(state instanceof ArmedEntityRenderState)) return;
        boolean mandibleCharging = user.isUsingItem() && user.getUsedItemHand() == InteractionHand.MAIN_HAND
                && user.getUseItem().getItem() instanceof RotwoodMandibleItem;
        boolean holdingSpear = user.getMainHandItem().getItem() instanceof VenomSpearItem;
        if (!mandibleCharging && !holdingSpear) return;
        float partial = state.partialTick;
        float mandibleUseTime = mandibleCharging ? user.getTicksUsingItem() + partial : 0.0F;
        boolean offhandEmpty = mandibleCharging && user.getOffhandItem().isEmpty();
        boolean spearUsing = holdingSpear && user.isUsingItem() && user.getUsedItemHand() == InteractionHand.MAIN_HAND;
        float spearUseTime = spearUsing ? user.getTicksUsingItem() + partial : 0.0F;
        float spearJab = holdingSpear && user.swingingArm == InteractionHand.MAIN_HAND
                ? Mth.sin(user.getAttackAnim(partial) * Mth.PI) : 0.0F;
        state.setRenderData(KEY, new PoseData(
                mandibleCharging, mandibleUseTime, offhandEmpty,
                holdingSpear, spearUsing, spearUseTime, spearJab
        ));
    }
}
