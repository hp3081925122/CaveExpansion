package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.ForestBiomeGuard;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 注入原版地下群系构建流程，使原版主世界及复用原版地下群系的第三方区域（如 TerraBlender）均能自然生成倒悬森林。
@Mixin(OverworldBiomeBuilder.class)
abstract class ForestBiomeMixin {
    @Inject(method = "addUndergroundBiomes", at = @At("TAIL"))
    private void caveexpansion$forest(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer, CallbackInfo ci) {
        ForestBiomeGuard.addInvertedForest(consumer);
    }
}
