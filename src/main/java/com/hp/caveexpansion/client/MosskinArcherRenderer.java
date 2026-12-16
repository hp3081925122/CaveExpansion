package com.hp.caveexpansion.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinArcherRenderer<T extends Mob> extends HumanoidMobRenderer<T, MosskinArcherModel<T>> {
    private static final ResourceLocation FREE = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/freed_mosskin_archer.png");
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_archer.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_archer_glowmask.png");

    private final ResourceLocation skin;

    MosskinArcherRenderer(EntityRendererProvider.Context context, boolean bound) {
        super(context, new MosskinArcherModel<>(context.bakeLayer(ForestRenderers.ARCHER), bound), 0.36F);
        skin = bound ? SKIN : FREE;
        if (bound) addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override public ResourceLocation getTextureLocation(T mob) { return skin; }
}
