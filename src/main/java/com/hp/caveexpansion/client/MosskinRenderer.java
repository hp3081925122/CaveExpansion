package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Mosskin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinRenderer extends MobRenderer<Mosskin, MosskinModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin.png");
    private static final ResourceLocation WEAVER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_weaver.png");
    private static final ResourceLocation LAPIDARY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_lapidary.png");
    private static final ResourceLocation MINER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_miner.png");
    private static final ResourceLocation FISHER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_fisher.png");
    private static final ResourceLocation HERDER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_herder.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_glowmask.png");

    MosskinRenderer(EntityRendererProvider.Context context) {
        super(context, new MosskinModel(context.bakeLayer(ForestRenderers.MOSSKIN)), 0.36F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
        addLayer(new ForagedItemLayer<>(this, context, getModel().root().getChild("body"), "right_arm"));
    }

    @Override
    public ResourceLocation getTextureLocation(Mosskin mob) {
        return switch (mob.craft()) {
            case FORAGER -> BODY;
            case WEAVER -> WEAVER;
            case LAPIDARY -> LAPIDARY;
            case MINER -> MINER;
            case HERDER -> HERDER;
            case FISHER -> FISHER;
        };
    }
}
