package com.hp.caveexpansion;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraftforge.common.ForgeConfigSpec;

public final class HollowDepths {
    private static final ResourceLocation ID = new ResourceLocation(Caveexpansion.MOD_ID, "hollow_depths");
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ID);
    private static final ResourceKey<NoiseGeneratorSettings> SETTINGS = ResourceKey.create(Registries.NOISE_SETTINGS, ID);
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final ForgeConfigSpec.BooleanValue OVERWORLD = BUILDER
            .comment("在主世界新区块生成洞穴拓展群系。修改后重启游戏或服务器。",
                    "Generate Cave Expansion biomes in new Overworld chunks. Restart required.")
            .worldRestart().define("generateInOverworld", true);
    private static final ForgeConfigSpec.BooleanValue SEA = BUILDER
            .comment("开启主世界生成时，允许骸潮遗海及其遗迹生成。修改后重启。",
                    "Include the Ossuary Sea and its ruins when Overworld generation is enabled. Restart required.")
            .worldRestart().define("generateOssuarySea", true);
    private static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("启用幽渊地界、幽渊黑曜石配方和传送门。客户端与服务端需保持一致，修改后重启。",
                    "Enable the Hollow Depths, Hollow Obsidian recipe and portal. Match both sides and restart.")
            .worldRestart().define("enableHollowDepths", false);
    static final ForgeConfigSpec SPEC = BUILDER.build();

    private HollowDepths() {}

    // 此版 Forge 会热重载通用配置，已加载维度的开关必须与本次启动时保持一致。
    private static final class Startup {
        static final boolean DEPTHS = ENABLED.get();
        static final boolean FOREST = OVERWORLD.get();
        static final boolean SEA_ENABLED = SEA.get();
    }

    public static boolean enabled() {
        return SPEC.isLoaded() && Startup.DEPTHS;
    }

    public static boolean disabledDimension(String dimension) {
        return ID.toString().equals(dimension) && !enabled();
    }

    public static boolean overworldEnabled() {
        return !SPEC.isLoaded() || Startup.FOREST;
    }

    public static boolean seaEnabled() {
        return overworldEnabled() && (!SPEC.isLoaded() || Startup.SEA_ENABLED);
    }

    public static boolean usesCaverns(ChunkGenerator generator) {
        return generator instanceof NoiseBasedChunkGenerator noise && noise.stable(SETTINGS) && enabled();
    }

    static boolean allowsStructures(NoiseBasedChunkGenerator generator) {
        return usesCaverns(generator) || (overworldEnabled() && generator.stable(NoiseGeneratorSettings.OVERWORLD));
    }

    public static boolean supportsForest(Level level) {
        return level.dimension() == Level.OVERWORLD || (level.dimension() == LEVEL && enabled());
    }
}
