package com.hp.caveexpansion.client;

import com.hp.caveexpansion.FallingCrown;
import com.hp.caveexpansion.StarfruitBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class FallingCrownRenderer extends EntityRenderer<FallingCrown, FallingCrownRenderer.State> {
    private static final Direction[] SIDES = Direction.values();

    private record Surface(BlockPos offset, BlockState state, int faces) {}

    private record Piece(BlockPos offset, int faces, int lightCoords, List<BlockStateModelPart> parts) {}

    static final class State extends EntityRenderState {
        final List<Piece> pieces = new ArrayList<>();
    }

    private final Map<FallingCrown, List<Surface>> surfaces = new WeakHashMap<>();

    FallingCrownRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(FallingCrown tree) {
        return tree.getBoundingBoxForCulling();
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
    public void extractRenderState(FallingCrown tree, State state, float partial) {
        super.extractRenderState(tree, state, partial);
        state.pieces.clear();
        if (tree.blocks().length == 0) return;
        BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        RandomSource random = RandomSource.create(42L);
        BlockPos origin = tree.blockPosition();
        for (var part : surfaces.computeIfAbsent(tree, FallingCrownRenderer::build)) {
            BlockPos p = part.offset;
            BlockStateModel model = models.get(part.state);
            int localLight = LevelRenderer.getLightCoords(
                    LevelRenderer.BrightnessGetter.DEFAULT, tree.level(), part.state, origin.offset(p));
            List<BlockStateModelPart> collected = new ArrayList<>();
            model.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, part.state, random, collected);
            state.pieces.add(new Piece(p, part.faces, localLight, collected));
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.pieces.isEmpty()) {
            super.submit(state, pose, collector, camera);
            return;
        }
        List<Piece> snapshot = List.copyOf(state.pieces);
        collector.submitCustomGeometry(pose, Sheets.cutoutBlockSheet(), (rootPose, out) -> {
            PoseStack local = new PoseStack();
            local.last().set(rootPose);
            QuadInstance quadInstance = new QuadInstance();
            quadInstance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
            for (Piece piece : snapshot) {
                BlockPos p = piece.offset;
                quadInstance.setLightCoords(piece.lightCoords);
                local.pushPose();
                local.translate(p.getX() - 0.5, p.getY(), p.getZ() - 0.5);
                PoseStack.Pose blockPose = local.last();
                for (BlockStateModelPart modelPart : piece.parts) {
                    for (int i = 0; i <= SIDES.length; i++) {
                        if (i < SIDES.length && (piece.faces & (1 << i)) == 0) continue;
                        Direction face = i == SIDES.length ? null : SIDES[i];
                        for (BakedQuad quad : modelPart.getQuads(face)) {
                            out.putBakedQuad(blockPose, quad, quadInstance);
                        }
                    }
                }
                local.popPose();
            }
        });
        super.submit(state, pose, collector, camera);
    }
}
