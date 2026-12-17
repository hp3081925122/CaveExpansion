package com.hp.caveexpansion.mixin;

import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 1.20.1 暴露 StructurePlacement 频次筛选参数，确保结构防重叠逻辑与 1.21.1 完全一致。 */
@Mixin(StructurePlacement.class)
public interface StructurePlacementAccessor {
    @Accessor("frequencyReductionMethod")
    StructurePlacement.FrequencyReductionMethod caveexpansion$frequencyReductionMethod();

    @Accessor("frequency")
    float caveexpansion$frequency();

    @Accessor("salt")
    int caveexpansion$salt();
}
