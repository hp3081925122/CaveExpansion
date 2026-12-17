package com.hp.caveexpansion.client;

import com.hp.caveexpansion.FallingCrown;
import com.hp.caveexpansion.StarfruitBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

final class FallingCrownRenderer extends EntityRenderer<FallingCrown> {
    private static final Direction[] SIDES = Direction.values();
    private record Surface(BlockPos offset, BlockState state, int faces) {}
    private final Map<FallingCrown, List<Surface>> surfaces = new WeakHashMap<>();
    private final BlockRenderDispatcher dispatcher;

    FallingCrownRenderer(EntityRendererProvider.Context context) {
        super(context);
        dispatcher = context.getBlockRenderDispatcher();
    }

    // 树体在飞行中不会变形，只在收到树形时筛一次外露面。果串使用模型的无方向交叉面。
    private static List<Surface> build(FallingCrown tree) {
        var solid = new HashSet<BlockPos>();
        for (int value : tree.blocks()) {
            if (!StarfruitBlock.isFruit(FallingCrown.state(value))) solid.add(FallingCrown.offset(value));
        }
        var result = new ArrayList<Surface>();
        for (int value : tree.blocks()) {
            BlockPos pos = FallingCrown.offset(value);
            var state = FallingCrown.state(value);
            int faces = 0;
            for (int i = 0; i < SIDES.length; i++) {
                if (!solid.contains(pos.relative(SIDES[i]))) faces |= 1 << i;
            }
            if (faces != 0 || StarfruitBlock.isFruit(state)) result.add(new Surface(pos, state, faces));
        }
        return result;
    }

    @Override
    public void render(FallingCrown tree, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (tree.blocks().length == 0) return;
        var out = buffers.getBuffer(Sheets.cutoutBlockSheet());
        var random = RandomSource.create(42L);
        for (var part : surfaces.computeIfAbsent(tree, FallingCrownRenderer::build)) {
            BlockPos p = part.offset;
            var model = dispatcher.getBlockModel(part.state);
            int localLight = LevelRenderer.getLightColor(tree.level(), part.state, tree.blockPosition().offset(p));
            pose.pushPose();
            pose.translate(p.getX() - 0.5, p.getY(), p.getZ() - 0.5);
            for (int i = 0; i <= SIDES.length; i++) {
                if (i < SIDES.length && (part.faces & (1 << i)) == 0) continue;
                Direction face = i == SIDES.length ? null : SIDES[i];
                for (var quad : model.getQuads(part.state, face, random, ModelData.EMPTY, null)) {
                    out.putBulkData(pose.last(), quad, 1, 1, 1, 1, localLight, OverlayTexture.NO_OVERLAY);
                }
            }
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FallingCrown entity) { return TextureAtlas.LOCATION_BLOCKS; }
}
