package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Broodling;
import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ForestBroodmotherRenderer extends MobRenderer<ForestBroodmother, ForestBroodmotherModel.State, ForestBroodmotherModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/forest_broodmother.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/forest_broodmother_glowmask.png");

    ForestBroodmotherRenderer(EntityRendererProvider.Context context) {
        super(context, new ForestBroodmotherModel(context.bakeLayer(ForestRenderers.BROODMOTHER)), 1.36F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ForestBroodmotherModel.State createRenderState() {
        return new ForestBroodmotherModel.State();
    }

    @Override
    public void extractRenderState(ForestBroodmother boss, ForestBroodmotherModel.State state, float partial) {
        super.extractRenderState(boss, state, partial);
        state.action = boss.action();
        state.elapsed = boss.elapsed(partial);
        state.phase = boss.phase();
    }

    @Override
    public Identifier getTextureLocation(ForestBroodmotherModel.State state) {
        return BODY;
    }

    static final class Young extends SpiderRenderer<Broodling> {
        private static final Identifier SKIN = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/broodling.png");

        Young(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.4F;
        }

        @Override
        public Identifier getTextureLocation(LivingEntityRenderState state) {
            return SKIN;
        }

        @Override
        protected void scale(LivingEntityRenderState state, PoseStack pose) {
            pose.scale(0.55F, 0.55F, 0.55F);
        }
    }
}
