package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

abstract class CavePiece extends TemplateStructurePiece {
    final ResourceLocation templateId;

    CavePiece(StructurePieceType type, StructureTemplateManager manager, ResourceLocation id, BlockPos pos, Rotation rotation) {
        super(type, 0, manager, id, id.toString(), settings(rotation, id.getPath()), pos);
        templateId = id;
    }

    CavePiece(StructurePieceType type, StructureTemplateManager manager, CompoundTag tag) {
        super(type, tag, manager, id -> settings(Rotation.valueOf(tag.getString("Rot")), id.getPath()));
        templateId = makeTemplateLocation();
    }

    private static StructurePlaceSettings settings(Rotation rotation, String path) {
        return GloamWoodProcessor.apply(new StructurePlaceSettings().setRotation(rotation)
                .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING), path);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Rot", getRotation().name());
    }

    // 藏点按模板原料配置。核对现场时沿用木板、石砖和虫巢的换材规则。
    Block placedMaterial(Block original, BlockPos local) {
        for (var processor : placeSettings.getProcessors()) {
            if (processor instanceof GloamWoodProcessor wood) {
                Block result = wood.replacement(original.defaultBlockState(), local);
                if (result != null) return result;
            }
        }
        return original;
    }
}
