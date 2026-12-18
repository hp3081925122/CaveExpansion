package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GiantStarMoth;
import com.mojang.logging.LogUtils;
import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.slf4j.Logger;

final class GiantStarMothModel extends EntityModel<GiantStarMothModel.State> {
    private static final Logger LOGGER = LogUtils.getLogger();

    static final class State extends LivingEntityRenderState {
        int entityId;
        float flight, glide, climb, bank, speed, flapPhase, stamina, feedAnimAge, glowBoost;
        byte feedAnim;
        boolean ridden;
    }

    private static final float DEG = Mth.DEG_TO_RAD;

    // 与 giant_star_moth.bbmodel 校验一致的关键帧轨道：{秒, x, y, z}。
    private static final float[][] FAN_BODY_POS = {{0, 0, 0, 0}, {0.75F, 0, 0.4F, 0}, {1.25F, 0, -0.2F, 0}, {1.75F, 0, 0.3F, 0}, {2.6F, 0, 0, 0}};
    private static final float[][] FAN_BODY_ROT = {{0, 0, 0, 0}, {0.75F, 3.5F, 0, 0}, {1.25F, 1, 0, 0}, {1.75F, 3, 0, 0}, {2.6F, 0, 0, 0}};
    private static final float[][] FAN_HEAD_ROT = {{0, 0, 0, 0}, {0.75F, 6, -7, 8}, {1.45F, 4, 8, -9}, {1.85F, 5, 0, 0}, {2.6F, 0, 0, 0}};
    private static final float[][] FAN_FEEL_ROT = {{0, -3, 0, 0}, {0.75F, -11, 0, 0}, {1.05F, 4, 0, 3}, {1.4F, -10, 0, -3}, {1.75F, 3, 0, 0}, {2.6F, -3, 0, 0}};
    private static final float[][] FAN_LANT_ROT = {{0, 5, 0, 0}, {0.8F, -4, 0, 0}, {1.3F, 2, 0, 0}, {1.8F, -3, 0, 0}, {2.6F, 5, 0, 0}};
    private static final float[][] FAN_WING_ROT = {{0, 0, 0, -40}, {0.75F, 3, -3, 3}, {1.25F, -2, 0, -11}, {1.75F, 3, -3, 5}, {2.6F, 0, 0, -40}};
    private static final float[][] FAN_HIND_ROT = {{0, 0, 0, -40}, {0.8F, 0, 0, 0}, {1.3F, 0, 0, -14}, {1.8F, 0, 0, 2}, {2.6F, 0, 0, -40}};

    private static final float[][] NIB_BODY_POS = {{0, 0, 0, 0}, {0.22F, 0, -0.6F, -0.5F}, {0.38F, 0, -0.2F, -0.2F}, {0.54F, 0, -0.7F, -0.6F}, {0.82F, 0, 0.3F, 0}, {1.1F, 0, 0, 0}};
    private static final float[][] NIB_BODY_ROT = {{0, 0, 0, 0}, {0.22F, -5, 0, 0}, {0.38F, -2, 0, 0}, {0.54F, -6, 0, 0}, {0.82F, 3, 0, 0}, {1.1F, 0, 0, 0}};
    private static final float[][] NIB_HEAD_ROT = {{0, 0, 0, 0}, {0.22F, -18, 0, 3}, {0.38F, -5, 0, -2}, {0.54F, -20, 0, -3}, {0.82F, 8, 0, 0}, {1.1F, 0, 0, 0}};
    private static final float[][] NIB_FEEL_ROT = {{0, -3, 0, 0}, {0.22F, -11, 0, 0}, {0.38F, -4, 0, 3}, {0.54F, -11, 0, -3}, {0.82F, 6, 0, 0}, {1.1F, -3, 0, 0}};
    private static final float[][] NIB_FORE_ROT = {{0, 0, 0, 0}, {0.22F, 18, 0, 0}, {0.38F, 10, 0, 0}, {0.54F, 20, 0, 0}, {1.1F, 0, 0, 0}};
    private static final float[][] NIB_LANT_ROT = {{0, 5, 0, 0}, {0.3F, -2, 0, 0}, {0.6F, -4, 0, 0}, {0.85F, 6, 0, 0}, {1.1F, 5, 0, 0}};
    private static final float[][] NIB_LANT_SCL = {{0, 1, 1, 1}, {0.3F, 1.05F, 1.05F, 1.02F}, {0.6F, 1.08F, 1.08F, 1.03F}, {1.1F, 1, 1, 1}};
    private static final float[][] NIB_WING_ROT = {{0, 0, 0, -40}, {0.22F, 0, 0, -24}, {0.38F, 0, 0, -38}, {0.54F, 0, 0, -20}, {0.85F, 0, 0, -44}, {1.1F, 0, 0, -40}};
    private static final float[][] NIB_HIND_ROT = {{0, 0, 0, -40}, {0.25F, 0, 0, -26}, {0.42F, 0, 0, -38}, {0.58F, 0, 0, -22}, {1.1F, 0, 0, -40}};

    private static final float[][] SIL_BODY_POS = {{0, 0, 0, 0}, {0.25F, 0, -0.8F, -0.4F}, {0.55F, 0, 0.6F, 0.2F}, {0.85F, 0, 0.2F, 0}, {1.1F, 0, 0.4F, 0}, {1.5F, 0, 0, 0}};
    private static final float[][] SIL_BODY_ROT = {{0, 0, 0, 0}, {0.25F, -7, 0, 0}, {0.55F, 9, 0, 0}, {0.85F, -3, 0, 0}, {1.1F, -4, 0, 0}, {1.5F, 0, 0, 0}};
    private static final float[][] SIL_HEAD_ROT = {{0, 0, 0, 0}, {0.25F, -18, 0, 0}, {0.55F, 20, 0, 0}, {0.85F, 4, 0, 0}, {1.5F, 0, 0, 0}};
    private static final float[][] SIL_FEEL_ROT = {{0, -3, 0, 0}, {0.25F, -11, 0, 0}, {0.55F, 14, 0, 0}, {0.95F, -8, 0, 0}, {1.5F, -3, 0, 0}};
    private static final float[][] SIL_FORE_ROT = {{0, 0, 0, 0}, {0.55F, 14, 0, 0}, {1.5F, 0, 0, 0}};
    private static final float[][] SIL_LANT_ROT = {{0, 5, 0, 0}, {0.45F, 10, 0, 0}, {0.75F, -12, 0, 0}, {0.93F, -5, 0, 0}, {1.12F, -14, 0, 0}, {1.5F, 5, 0, 0}};
    private static final float[][] SIL_LANT_SCL = {{0, 1, 1, 1}, {0.45F, 0.95F, 0.95F, 0.97F}, {0.75F, 1.20F, 1.20F, 1.10F}, {0.93F, 1.06F, 1.06F, 1.03F}, {1.12F, 1.24F, 1.24F, 1.14F}, {1.5F, 1, 1, 1}};
    private static final float[][] SIL_WING_ROT = {{0, 0, 0, -40}, {0.5F, 0, 0, -51}, {0.76F, 4, 0, -9}, {0.94F, 2, 0, -20}, {1.12F, 5, 0, -6}, {1.5F, 0, 0, -40}};
    private static final float[][] SIL_HIND_ROT = {{0, 0, 0, -40}, {0.5F, 0, 0, -50}, {0.78F, 0, 0, -12}, {0.95F, 0, 0, -22}, {1.12F, 0, 0, -8}, {1.5F, 0, 0, -40}};

    private static final float[][] FRU_BODY_POS = {{0, 0, 0, 0}, {0.2F, 0, -0.5F, -0.3F}, {0.42F, 0, -0.8F, -0.4F}, {0.85F, 0, 1.1F, 0}, {1.18F, 0, 0.7F, 0}, {1.6F, 0, 0, 0}};
    private static final float[][] FRU_BODY_ROT = {{0, 0, 0, 0}, {0.2F, -5, 0, 0}, {0.42F, -6, 0, 0}, {0.85F, 6.5F, 0, 0}, {1.18F, 4, 0, 0}, {1.6F, 0, 0, 0}};
    private static final float[][] FRU_HEAD_ROT = {{0, 0, 0, 0}, {0.2F, -16, 0, 2}, {0.42F, -18, 0, -2}, {0.85F, 10, 0, 0}, {1.18F, 5, 0, 0}, {1.6F, 0, 0, 0}};
    private static final float[][] FRU_FEEL_ROT = {{0, -3, 0, 0}, {0.2F, -11, 0, 2}, {0.42F, -11, 0, -2}, {0.85F, 10, 0, 0}, {1.2F, -6, 0, 0}, {1.6F, -3, 0, 0}};
    private static final float[][] FRU_FORE_ROT = {{0, 0, 0, 0}, {0.25F, 15, 0, 0}, {0.85F, 8, 0, 0}, {1.6F, 0, 0, 0}};
    private static final float[][] FRU_LANT_ROT = {{0, 5, 0, 0}, {0.4F, 8, 0, 0}, {0.88F, -8, 0, 0}, {1.2F, -3, 0, 0}, {1.6F, 5, 0, 0}};
    private static final float[][] FRU_LANT_SCL = {{0, 1, 1, 1}, {0.4F, 1.02F, 1.02F, 1}, {0.88F, 1.12F, 1.12F, 1.06F}, {1.2F, 1.07F, 1.07F, 1.03F}, {1.6F, 1, 1, 1}};
    private static final float[][] FRU_WING_ROT = {{0, 0, 0, -40}, {0.4F, 0, 0, -30}, {0.82F, 4, -4, 9}, {1.05F, 0, 0, -6}, {1.22F, 4, -4, 8}, {1.6F, 0, 0, -40}};
    private static final float[][] FRU_HIND_ROT = {{0, 0, 0, -40}, {0.4F, 0, 0, -32}, {0.85F, 2, 0, 4}, {1.08F, 0, 0, -10}, {1.25F, 2, 0, 3}, {1.6F, 0, 0, -40}};

    private static final float[][] ESS_BODY_POS = {{0, 0, 0, 0}, {0.26F, 0, -1.2F, -0.5F}, {0.44F, 0, 3.4F, -0.8F}, {0.56F, 0, 2.5F, -0.5F}, {0.68F, 0, 3.8F, -0.9F}, {0.80F, 0, 2.6F, -0.5F}, {0.92F, 0, 3.6F, -0.8F}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_BODY_ROT = {{0, 0, 0, 0}, {0.26F, -8, 0, 0}, {0.44F, -6, 0, 0}, {0.56F, -4, 0, 0}, {0.68F, -6, 0, 0}, {0.80F, -4, 0, 0}, {0.92F, -5, 0, 0}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_HEAD_ROT = {{0, 0, 0, 0}, {0.22F, -14, 0, 0}, {0.44F, 6, 0, 0}, {0.96F, 5, 0, 0}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_FEEL_ROT = {{0, -3, 0, 0}, {0.22F, -11, 0, 0}, {0.44F, 26, 0, 0}, {0.96F, 22, 0, 0}, {1.4F, -3, 0, 0}};
    private static final float[][] ESS_FORE_ROT = {{0, 0, 0, 0}, {0.25F, -6, 0, 0}, {0.44F, 32, 0, 0}, {0.96F, 32, 0, 0}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_MID_ROT = {{0, 0, 0, 0}, {0.25F, 5, 0, 0}, {0.44F, -36, 0, 0}, {0.96F, -36, 0, 0}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_HINDL_ROT = {{0, 0, 0, 0}, {0.25F, 6, 0, 0}, {0.44F, -45, 0, 0}, {0.96F, -45, 0, 0}, {1.4F, 0, 0, 0}};
    private static final float[][] ESS_LANT_ROT = {{0, 5, 0, 0}, {0.26F, 10, 0, 0}, {0.46F, -8, 0, 0}, {0.58F, 6, 0, 0}, {0.70F, -9, 0, 0}, {0.82F, 5, 0, 0}, {0.94F, -8, 0, 0}, {1.4F, 5, 0, 0}};
    private static final float[][] ESS_WING_ROT = {{0, 0, 0, -40}, {0.26F, 6, 4, -46}, {0.42F, -10, -4, 31}, {0.54F, 7, 4, -40}, {0.66F, -10, -4, 33}, {0.78F, 7, 4, -40}, {0.90F, -10, -4, 31}, {1.4F, 0, 0, -40}};
    private static final float[][] ESS_HIND_ROT = {{0, 0, 0, -40}, {0.28F, 4, 0, -48}, {0.44F, -6, 0, 22}, {0.56F, 5, 0, -38}, {0.68F, -6, 0, 24}, {0.80F, 5, 0, -38}, {0.92F, -6, 0, 22}, {1.4F, 0, 0, -40}};

    private static final float[][] AMB_BODY_POS = {{0, 0, 0, 0}, {0.28F, 0, -0.6F, -0.3F}, {0.76F, 0, 4.5F, 0}, {1.28F, 0, 4.7F, 0}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_BODY_ROT = {{0, 0, 0, 0}, {0.28F, -6, 0, 0}, {0.76F, 2, 0, 3.5F}, {1.28F, 1, 0, -3}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_HEAD_ROT = {{0, 0, 0, 0}, {0.28F, -16, 0, 0}, {0.76F, 3, 0, -3}, {1.28F, 3, 0, 3}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_FEEL_ROT = {{0, -3, 0, 0}, {0.28F, -11, 0, 0}, {0.76F, 5, 0, -3}, {1.28F, 7, 0, 3}, {1.8F, -3, 0, 0}};
    private static final float[][] AMB_FORE_ROT = {{0, 0, 0, 0}, {0.76F, 16, 0, 0}, {1.28F, 18, 0, 0}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_MID_ROT = {{0, 0, 0, 0}, {0.76F, -15, 0, 0}, {1.28F, -17, 0, 0}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_HINDL_ROT = {{0, 0, 0, 0}, {0.76F, -18, 0, 0}, {1.28F, -20, 0, 0}, {1.8F, 0, 0, 0}};
    private static final float[][] AMB_LANT_ROT = {{0, 5, 0, 0}, {0.76F, -3, 0, 0}, {1.28F, -4, 0, 0}, {1.8F, 5, 0, 0}};
    private static final float[][] AMB_LANT_SCL = {{0, 1, 1, 1}, {0.76F, 1.08F, 1.08F, 1.04F}, {1.28F, 1.10F, 1.10F, 1.05F}, {1.8F, 1, 1, 1}};
    private static final float[][] AMB_WING_ROT = {{0, 0, 0, -40}, {0.3F, 0, 0, -32}, {0.72F, 2, 0, 7}, {1.3F, 2, 0, 7}, {1.8F, 0, 0, -40}};
    private static final float[][] AMB_HIND_ROT = {{0, 0, 0, -40}, {0.3F, 0, 0, -34}, {0.74F, 1, 0, 2}, {1.3F, 1, 0, 2}, {1.8F, 0, 0, -40}};

    private static final float[][] HRT_BODY_POS = {{0, 0, 0, 0}, {0.42F, 0, -0.8F, 0}, {0.56F, 0, -0.3F, 0}, {0.70F, 0, -0.9F, 0}, {0.84F, 0, -0.2F, 0}, {1.15F, 0, 1.2F, 0}, {1.7F, 0, 0, 0}};
    private static final float[][] HRT_BODY_ROT = {{0, 0, 0, 0}, {0.42F, -6, 0, 0}, {0.56F, -4, 0, 0}, {0.70F, -7, 0, 0}, {0.84F, -3, 0, 0}, {1.15F, 8, 0, 0}, {1.7F, 0, 0, 0}};
    private static final float[][] HRT_HEAD_ROT = {{0, 0, 0, 0}, {0.42F, -15, 0, 0}, {0.56F, -10, 0, 0}, {0.70F, -16, 0, 0}, {1.15F, 14, 0, 0}, {1.7F, 0, 0, 0}};
    private static final float[][] HRT_FEEL_ROT = {{0, -3, 0, 0}, {0.42F, -11, 0, 0}, {0.56F, -9, 0, 0}, {0.70F, -11, 0, 0}, {1.15F, 12, 0, 0}, {1.7F, -3, 0, 0}};
    private static final float[][] HRT_FORE_ROT = {{0, 0, 0, 0}, {0.42F, 10, 0, 0}, {1.15F, 16, 0, 0}, {1.7F, 0, 0, 0}};
    private static final float[][] HRT_LANT_ROT = {{0, 5, 0, 0}, {0.42F, 9, 0, 0}, {0.56F, -6, 0, 0}, {0.70F, 4, 0, 0}, {0.84F, -10, 0, 0}, {1.15F, -12, 0, 0}, {1.7F, 5, 0, 0}};
    private static final float[][] HRT_LANT_SCL = {{0, 1, 1, 1}, {0.42F, 0.96F, 0.96F, 0.98F}, {0.56F, 1.16F, 1.16F, 1.08F}, {0.70F, 1.02F, 1.02F, 1}, {0.84F, 1.22F, 1.22F, 1.10F}, {1.15F, 1.14F, 1.14F, 1.06F}, {1.7F, 1, 1, 1}};
    private static final float[][] HRT_WING_ROT = {{0, 0, 0, -40}, {0.45F, 0, 6, -50}, {0.84F, 0, 6, -50}, {1.15F, 5, -4, 2}, {1.7F, 0, 0, -40}};
    private static final float[][] HRT_HIND_ROT = {{0, 0, 0, -40}, {0.45F, 0, 3.6F, -50}, {0.84F, 0, 3.6F, -50}, {1.15F, 3, 0, 0}, {1.7F, 0, 0, -40}};

    private static final float[][] REJ_BODY_POS = {{0, 0, 0, 0}, {0.20F, 0, 0.3F, 0.5F}, {0.44F, 0, 0.3F, 0.6F}, {0.66F, 0, 0.15F, 0.3F}, {0.9F, 0, 0, 0}};
    private static final float[][] REJ_BODY_ROT = {{0, 0, 0, 0}, {0.20F, 4, 5, 0}, {0.44F, 4, -5, 0}, {0.66F, 2, 2, 0}, {0.9F, 0, 0, 0}};
    private static final float[][] REJ_HEAD_ROT = {{0, 0, 0, 0}, {0.20F, 6, 22, -5}, {0.44F, 6, -20, 5}, {0.66F, 3, 9, -2}, {0.9F, 0, 0, 0}};
    private static final float[][] REJ_FEEL_ROT = {{0, -3, 0, 0}, {0.20F, 12, 0, 4}, {0.44F, 12, 0, -4}, {0.9F, -3, 0, 0}};
    private static final float[][] REJ_FORE_ROT = {{0, 0, 0, 0}, {0.24F, 28, 0, 0}, {0.44F, 12, 0, 0}, {0.60F, 22, 0, 0}, {0.9F, 0, 0, 0}};
    private static final float[][] REJ_WING_ROT = {{0, 0, 0, -40}, {0.24F, 0, 0, -46}, {0.50F, 0, 0, -37}, {0.9F, 0, 0, -40}};
    private static final float[][] REJ_HIND_ROT = {{0, 0, 0, -40}, {0.24F, 0, 0, -44}, {0.50F, 0, 0, -38}, {0.9F, 0, 0, -40}};

    private final ModelPart body, head, feelers, lantern;
    private final ModelPart leftWing, rightWing, leftHind, rightHind;
    private final ModelPart forelegs, midlegs, hindlegs;
    private final float[] scratch = new float[3];

    GiantStarMothModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        feelers = head.getChild("feelers");
        lantern = body.getChild("lantern");
        leftWing = body.getChild("left_wing");
        rightWing = body.getChild("right_wing");
        leftHind = body.getChild("left_hind");
        rightHind = body.getChild("right_hind");
        forelegs = body.getChild("forelegs");
        midlegs = body.getChild("midlegs");
        hindlegs = body.getChild("hindlegs");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -3.5F, -4.5F, 8, 7, 9)
                .texOffs(34, 20).addBox(-5, -4, -5, 10, 8, 3), PartPose.offset(0, 13, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(35, 0)
                .addBox(-4.5F, -3.5F, -5, 9, 7, 5), PartPose.offset(0, 0, -4));
        head.addOrReplaceChild("feelers", CubeListBuilder.create().texOffs(35, 12)
                .addBox(-8, -7, 0, 16, 7, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, -2.5F, -2));
        body.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(0, 17)
                .addBox(-3, -2.5F, 0, 6, 5, 10), PartPose.offset(0, 0, 3.5F));

        // 前后翅根部错层，薄膜只保留一个面，反面由双面材质绘制。
        body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 33)
                .addBox(0, 0, -6, 17, 0, 14, EnumSet.of(Direction.DOWN)), PartPose.offset(3.5F, -1.5F, -2));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(17, 33)
                .addBox(-17, 0, -6, 17, 0, 14, EnumSet.of(Direction.DOWN)), PartPose.offset(-3.5F, -1.5F, -2));
        body.addOrReplaceChild("left_hind", CubeListBuilder.create().texOffs(0, 48)
                .addBox(0, 0, -1.5F, 12, 0, 15, EnumSet.of(Direction.DOWN)), PartPose.offset(3.5F, -1, 2));
        body.addOrReplaceChild("right_hind", CubeListBuilder.create().texOffs(12, 48)
                .addBox(-12, 0, -1.5F, 12, 0, 15, EnumSet.of(Direction.DOWN)), PartPose.offset(-3.5F, -1, 2));
        body.addOrReplaceChild("forelegs", legs(), PartPose.offset(0, 2.925F, -3));
        body.addOrReplaceChild("midlegs", legs(), PartPose.offset(0, 2.925F, 0));
        body.addOrReplaceChild("hindlegs", legs(), PartPose.offset(0, 2.925F, 3));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static CubeListBuilder legs() {
        return CubeListBuilder.create().texOffs(51, 13)
                .addBox(-6, 0, 0, 12, 3, 0, EnumSet.of(Direction.NORTH));
    }

    private static float smooth(float t) {
        float u = Mth.clamp(t, 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    // 非对称拍翼曲线：下拍占 38% 周期迅捷有力，上抬占 62% 周期柔韧回舒，上下止点导数为零。
    private static float asymmetricBeat(float phase) {
        float u = (phase % Mth.TWO_PI) / Mth.TWO_PI;
        if (u < 0.0F) u += 1.0F;
        return u < 0.38F ? Mth.cos((u / 0.38F) * Mth.PI) : -Mth.cos(((u - 0.38F) / 0.62F) * Mth.PI);
    }

    private float[] sample(float t, float[][] keys) {
        int n = keys.length;
        if (t <= keys[0][0]) {
            scratch[0] = keys[0][1];
            scratch[1] = keys[0][2];
            scratch[2] = keys[0][3];
            return scratch;
        }
        if (t >= keys[n - 1][0]) {
            scratch[0] = keys[n - 1][1];
            scratch[1] = keys[n - 1][2];
            scratch[2] = keys[n - 1][3];
            return scratch;
        }
        int i = 0;
        while (i < n - 2 && t > keys[i + 1][0]) i++;
        float span = Math.max(0.0001F, keys[i + 1][0] - keys[i][0]);
        float u = (t - keys[i][0]) / span;
        float[] p0 = keys[Math.max(0, i - 1)], p1 = keys[i], p2 = keys[i + 1], p3 = keys[Math.min(n - 1, i + 2)];
        float u2 = u * u, u3 = u2 * u;
        for (int c = 0; c < 3; c++) {
            float v0 = p0[c + 1], v1 = p1[c + 1], v2 = p2[c + 1], v3 = p3[c + 1];
            scratch[c] = 0.5F * ((2.0F * v1) + (-v0 + v2) * u
                    + (2.0F * v0 - 5.0F * v1 + 4.0F * v2 - v3) * u2
                    + (-v0 + 3.0F * v1 - 3.0F * v2 + v3) * u3);
        }
        return scratch;
    }

    private void blendTrack(float weight, float t,
                            float[][] bodyPos, float[][] bodyRot, float[][] headRot, float[][] feelRot,
                            float[][] foreRot, float[][] midRot, float[][] hindLegRot,
                            float[][] lantRot, float[][] lantScl, float[][] wingRot, float[][] hindWingRot) {
        if (weight <= 0.001F) return;
        float[] v = sample(t, bodyPos);
        body.x = Mth.lerp(weight, body.x, -v[0]);
        body.y = Mth.lerp(weight, body.y, 13.0F - v[1]);
        body.z = Mth.lerp(weight, body.z, v[2]);

        v = sample(t, bodyRot);
        body.xRot = Mth.lerp(weight, body.xRot, -v[0] * DEG);
        body.yRot = Mth.lerp(weight, body.yRot, -v[1] * DEG);
        body.zRot = Mth.lerp(weight, body.zRot, v[2] * DEG);

        v = sample(t, headRot);
        head.xRot = Mth.lerp(weight, head.xRot, -v[0] * DEG);
        head.yRot = Mth.lerp(weight, head.yRot, -v[1] * DEG);
        head.zRot = Mth.lerp(weight, head.zRot, v[2] * DEG);

        v = sample(t, feelRot);
        feelers.xRot = Mth.lerp(weight, feelers.xRot, -(v[0] - 20.0F) * DEG);
        feelers.yRot = Mth.lerp(weight, feelers.yRot, -v[1] * DEG);
        feelers.zRot = Mth.lerp(weight, feelers.zRot, v[2] * DEG);

        if (foreRot != null) {
            v = sample(t, foreRot);
            forelegs.xRot = Mth.lerp(weight, forelegs.xRot, -(31.0F + v[0]) * DEG);
        }
        if (midRot != null) {
            v = sample(t, midRot);
            midlegs.xRot = Mth.lerp(weight, midlegs.xRot, -(-31.0F + v[0]) * DEG);
        }
        if (hindLegRot != null) {
            v = sample(t, hindLegRot);
            hindlegs.xRot = Mth.lerp(weight, hindlegs.xRot, -(-31.0F + v[0]) * DEG);
        }

        v = sample(t, lantRot);
        lantern.xRot = Mth.lerp(weight, lantern.xRot, -(4.0F + v[0]) * DEG);
        lantern.yRot = Mth.lerp(weight, lantern.yRot, -v[1] * DEG);
        lantern.zRot = Mth.lerp(weight, lantern.zRot, v[2] * DEG);

        if (lantScl != null) {
            v = sample(t, lantScl);
            lantern.xScale = Mth.lerp(weight, lantern.xScale, v[0]);
            lantern.yScale = Mth.lerp(weight, lantern.yScale, v[1]);
            lantern.zScale = Mth.lerp(weight, lantern.zScale, v[2]);
        }

        v = sample(t, wingRot);
        float wx = -v[0] * DEG, wy = -v[1] * DEG, wz = -(17.0F - v[2]) * DEG;
        leftWing.xRot = Mth.lerp(weight, leftWing.xRot, wx);
        leftWing.yRot = Mth.lerp(weight, leftWing.yRot, wy);
        leftWing.zRot = Mth.lerp(weight, leftWing.zRot, wz);
        rightWing.xRot = leftWing.xRot;
        rightWing.yRot = -leftWing.yRot;
        rightWing.zRot = -leftWing.zRot;

        v = sample(t, hindWingRot);
        float hx = -v[0] * DEG, hy = -v[1] * DEG, hz = -(6.0F - v[2]) * DEG;
        leftHind.xRot = Mth.lerp(weight, leftHind.xRot, hx);
        leftHind.yRot = Mth.lerp(weight, leftHind.yRot, hy);
        leftHind.zRot = Mth.lerp(weight, leftHind.zRot, hz);
        rightHind.xRot = leftHind.xRot;
        rightHind.yRot = -leftHind.yRot;
        rightHind.zRot = -leftHind.zRot;
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        // 半分辨率图集按双倍尺寸绘制，保留骑座高度和翼展。
        body.xScale = body.yScale = body.zScale = 2.0F;

        int id = state.entityId;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float flight = state.flight;
        float glide = state.glide;
        float climb = state.climb;
        float bank = state.bank;
        float speed = state.speed;
        float phase = state.flapPhase;
        boolean ridden = state.ridden;

        float idleClock = age + Math.abs(id) * 11.3F;
        float breath = Mth.sin(idleClock * Mth.PI / 30.0F);
        float breathLag = Mth.sin(idleClock * Mth.PI / 30.0F - 0.72F);
        float sniff = Mth.sin(idleClock * 0.42F) * 0.5F + 0.5F;

        // 待机栖息层：温翅慢呼吸、尾灯脉动、触角微颤，三对足反向补偿俯仰锚定叶面。
        float perchFrontUp = (56.5F + 6.5F * breath) * DEG;
        float perchHindUp = (46.0F + 5.5F * breathLag) * DEG;
        float perchBodyPitch = 1.8F * breath * DEG;

        // 动力飞行与滑翔层：非对称爆发下拍 + 三轴攻角扭转 + 转向侧倾协调。
        float beat = asymmetricBeat(phase);
        float rearPhase = phase - Mth.lerp(glide, 0.48F, 0.30F);
        float trailing = asymmetricBeat(rearPhase);
        float pitchWave = Mth.cos(phase);
        float frontUp = (19.0F + 35.0F * beat + 7.5F * climb * (1.0F + beat)) * DEG;
        float rearUp = (12.0F + 30.0F * trailing + 6.5F * climb * (1.0F + trailing)) * DEG;
        // 下降时抬翅蓄力、快速下压，后翅稍后跟随。垂直缓降比前向俯飞多张开几度。
        float forward = Math.min(1.0F, speed);
        float glideFrontUp = (20.0F + (31.0F - 4.0F * forward) * beat) * DEG;
        float glideRearUp = (8.0F + (25.0F - 3.0F * forward) * trailing) * DEG;

        float stroke = flight * (1.0F - 0.25F * glide);
        float sway = ridden ? 0.22F : 1.0F;

        leftWing.zRot = -Mth.lerp(flight, perchFrontUp, Mth.lerp(glide, frontUp, glideFrontUp));
        leftWing.xRot = Mth.lerp(flight, -1.5F * breath * DEG, Mth.lerp(glide, -8.0F * pitchWave * DEG,
                (-2.5F + 6.0F * Mth.sin(phase)) * DEG));
        leftWing.yRot = stroke * 3.5F * beat * DEG;
        rightWing.zRot = -leftWing.zRot;
        rightWing.xRot = leftWing.xRot;
        rightWing.yRot = -leftWing.yRot;

        leftHind.zRot = -Mth.lerp(flight, perchHindUp, Mth.lerp(glide, rearUp, glideRearUp));
        leftHind.xRot = Mth.lerp(flight, 0.0F, Mth.lerp(glide, -5.5F * Mth.cos(rearPhase) * DEG,
                (-1.5F + 4.0F * Mth.sin(rearPhase)) * DEG));
        rightHind.zRot = -leftHind.zRot;
        rightHind.xRot = leftHind.xRot;

        body.y = 13.0F + 0.35F * (1.0F - flight) * breath - 0.85F * sway * stroke * beat;
        float airPitch = (5.5F * glide * forward + 5.0F * Math.min(1.2F, speed) * (1.0F - 0.5F * glide) - 6.5F * climb) * DEG;
        body.xRot = Mth.lerp(flight, perchBodyPitch, airPitch * sway + 2.5F * sway * stroke * pitchWave * DEG);
        if (Math.abs(body.xRot) > 0.75F && ((int) age) % 20 == 0) {
            LOGGER.debug("GiantStarMoth {} abnormal body pitch: xRot={} rad, flight={}, glide={}, climb={}, speed={}",
                    id, body.xRot, flight, glide, climb, speed);
        }
        body.zRot = -13.0F * bank * sway * flight * DEG;
        body.yRot = 4.5F * bank * sway * flight * DEG;

        // 待机偶发小歪头好奇打量。
        float groundIdle = (1.0F - flight) * (ridden ? 0.0F : 1.0F);
        float cycle = idleClock % 220.0F;
        float curious = (cycle > 125.0F && cycle < 157.0F) ? Mth.sin(((cycle - 125.0F) / 32.0F) * Mth.PI) : 0.0F;
        float tiltSide = ((Math.abs(id) & 1) == 0 ? 1.0F : -1.0F);

        head.yRot = Mth.clamp(yaw, -28.0F, 28.0F) * DEG - 0.45F * body.yRot + 6.0F * tiltSide * curious * groundIdle * DEG;
        head.xRot = Mth.clamp(pitch, -20.0F, 22.0F) * DEG - 0.85F * body.xRot + (2.2F * breath - 3.5F * curious) * groundIdle * DEG;
        head.zRot = -0.55F * body.zRot + (2.0F * breathLag + 10.5F * tiltSide * curious) * groundIdle * DEG;

        float perchFeeler = (23.0F + 4.5F * breath + (2.0F + 5.0F * curious) * Mth.sin(idleClock * 0.65F) * sniff) * DEG;
        float flyFeeler = (6.0F - 4.0F * Math.min(1.2F, speed) + 5.0F * stroke * trailing) * DEG;
        feelers.xRot = Mth.lerp(flight, perchFeeler, flyFeeler);
        feelers.zRot = 1.8F * Mth.sin(idleClock * 0.18F) * groundIdle * DEG;

        float perchLantern = (-9.0F + 3.5F * breathLag) * DEG;
        float flyLantern = (-3.0F + 6.0F * glide + 3.5F * climb) * DEG + 6.5F * stroke * Mth.sin(phase - 0.95F) * DEG;
        lantern.xRot = Mth.lerp(flight, perchLantern, flyLantern);
        lantern.zRot = -4.0F * bank * flight * DEG;
        float pulse = 1.0F + 0.032F * breathLag;
        lantern.xScale = lantern.yScale = pulse;

        forelegs.xRot = -Mth.lerp(flight, 31.0F * DEG - perchBodyPitch, (58.0F + 4.5F * beat) * DEG);
        midlegs.xRot = Mth.lerp(flight, 31.0F * DEG + perchBodyPitch, (64.0F + 4.0F * trailing) * DEG);
        hindlegs.xRot = Mth.lerp(flight, 31.0F * DEG + perchBodyPitch, (73.0F + 4.5F * Mth.sin(phase - 0.75F)) * DEG);

        // 待机偶发展翅晾鳞（每 11 秒前 2.6 秒，未骑乘且无喂食动作时触发）。
        byte feedAnim = state.feedAnim;
        if (feedAnim == GiantStarMoth.ANIM_NONE && groundIdle > 0.01F && cycle < 52.0F) {
            float tSec = cycle / 20.0F;
            float fanWeight = groundIdle * smooth(tSec / 0.25F) * (1.0F - smooth((tSec - 2.30F) / 0.30F));
            blendTrack(fanWeight, tSec, FAN_BODY_POS, FAN_BODY_ROT, FAN_HEAD_ROT, FAN_FEEL_ROT,
                    null, null, null, FAN_LANT_ROT, null, FAN_WING_ROT, FAN_HIND_ROT);
        }

        // 分类型喂食与拒食专属关键帧动画层。
        if (feedAnim != GiantStarMoth.ANIM_NONE) {
            float durSec = GiantStarMoth.animDuration(feedAnim) / 20.0F;
            float tSec = Mth.clamp(state.feedAnimAge / 20.0F, 0.0F, durSec);
            float w = smooth(tSec / 0.14F) * (1.0F - smooth((tSec - (durSec - 0.20F)) / 0.20F));
            switch (feedAnim) {
                case GiantStarMoth.ANIM_NIBBLE -> blendTrack(w, tSec, NIB_BODY_POS, NIB_BODY_ROT, NIB_HEAD_ROT, NIB_FEEL_ROT,
                        NIB_FORE_ROT, null, null, NIB_LANT_ROT, NIB_LANT_SCL, NIB_WING_ROT, NIB_HIND_ROT);
                case GiantStarMoth.ANIM_SILVER -> blendTrack(w, tSec, SIL_BODY_POS, SIL_BODY_ROT, SIL_HEAD_ROT, SIL_FEEL_ROT,
                        SIL_FORE_ROT, null, null, SIL_LANT_ROT, SIL_LANT_SCL, SIL_WING_ROT, SIL_HIND_ROT);
                case GiantStarMoth.ANIM_ENCHANTED_FRUIT -> blendTrack(w, tSec, FRU_BODY_POS, FRU_BODY_ROT, FRU_HEAD_ROT, FRU_FEEL_ROT,
                        FRU_FORE_ROT, null, null, FRU_LANT_ROT, FRU_LANT_SCL, FRU_WING_ROT, FRU_HIND_ROT);
                case GiantStarMoth.ANIM_ESSENCE -> blendTrack(w, tSec, ESS_BODY_POS, ESS_BODY_ROT, ESS_HEAD_ROT, ESS_FEEL_ROT,
                        ESS_FORE_ROT, ESS_MID_ROT, ESS_HINDL_ROT, ESS_LANT_ROT, null, ESS_WING_ROT, ESS_HIND_ROT);
                case GiantStarMoth.ANIM_AMBER -> blendTrack(w, tSec, AMB_BODY_POS, AMB_BODY_ROT, AMB_HEAD_ROT, AMB_FEEL_ROT,
                        AMB_FORE_ROT, AMB_MID_ROT, AMB_HINDL_ROT, AMB_LANT_ROT, AMB_LANT_SCL, AMB_WING_ROT, AMB_HIND_ROT);
                case GiantStarMoth.ANIM_HEART -> blendTrack(w, tSec, HRT_BODY_POS, HRT_BODY_ROT, HRT_HEAD_ROT, HRT_FEEL_ROT,
                        HRT_FORE_ROT, null, null, HRT_LANT_ROT, HRT_LANT_SCL, HRT_WING_ROT, HRT_HIND_ROT);
                case GiantStarMoth.ANIM_REJECT -> blendTrack(w, tSec, REJ_BODY_POS, REJ_BODY_ROT, REJ_HEAD_ROT, REJ_FEEL_ROT,
                        REJ_FORE_ROT, null, null, FAN_LANT_ROT, null, REJ_WING_ROT, REJ_HIND_ROT);
            }
        }
    }
}
