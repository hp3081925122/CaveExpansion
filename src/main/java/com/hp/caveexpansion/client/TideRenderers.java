package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.TideLife;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TideRenderers {
    private static final List<Appearance<?>> APPEARANCES = List.of(
            new Appearance<>(TideLife.SALTBACK, SaltbackModel::layer, SaltbackModel::new, 1F, 0.54F, 0),
            new Appearance<>(TideLife.FOX, SailfoxModel::layer, SailfoxModel::new, 0.83F, 0.34F, 0),
            new Appearance<>(TideLife.SNAIL, PearlSnailModel::layer, PearlSnailModel::new, 0.84F, 0.35F, 4),
            new Appearance<>(TideLife.EEL, DuneEelModel::layer, DuneEelModel::new, 0.9F, 0.23F, 0),
            new Appearance<>(TideLife.JELLY, DriftJellyModel::layer, DriftJellyModel::new, 1.05F, 0, 13),
            new Appearance<>(TideLife.WHALE, HymnWhaleModel::layer, HymnWhaleModel::new, 2.55F, 0, 11),
            new Appearance<>(TideLife.SALTFARER, SaltfarerModel::layer, SaltfarerModel::new, 0.95F, 0.35F, 0),
            new Appearance<>(TideLife.SURVIVOR, SaltfarerModel::layer, SaltfarerModel::new, 0.94F, 0.35F, 0),
            new Appearance<>(TideLife.KEEPER, BeaconKeeperModel::layer, BeaconKeeperModel::new, 0.96F, 0.36F, 6),
            new Appearance<>(TideLife.DIVER, BoneDiverModel::layer, BoneDiverModel::new, 1, 0.43F, 1),
            new Appearance<>(TideLife.GUARD, HarborGuardModel::layer, HarborGuardModel::new, 0.94F, 0.52F, 0),
            new Appearance<>(TideLife.MARINER, RustMarinerModel::layer, RustMarinerModel::new, 1, 0.44F, 2),
            new Appearance<>(TideLife.ARBALIST, MastArbalistModel::layer, MastArbalistModel::new, 1, 0.39F, 2),
            new Appearance<>(TideLife.MIMIC, SaltMimicModel::layer, SaltMimicModel::new, 0.99F, 0.52F, 0),
            new Appearance<>(TideLife.URCHIN, ShatterUrchinModel::layer, ShatterUrchinModel::new, 1, 0.41F, 6),
            new Appearance<>(TideLife.BORER, BoneBorerModel::layer, BoneBorerModel::new, 1, 0.42F, 0),
            new Appearance<>(TideLife.SHARK, RiptideSharkModel::layer, RiptideSharkModel::new, 1.43F, 0, 6),
            new Appearance<>(TideLife.ANGLER, LureAnglerModel::layer, LureAnglerModel::new, 1.02F, 0, 9),
            new Appearance<>(TideLife.CAPTAIN, CorsairCaptainModel::layer, CorsairCaptainModel::new, 1.08F, 0.56F, 4),
            new Appearance<>(TideLife.WARDEN, BellWardenModel::layer, BellWardenModel::new, 1.25F, 0.88F, 5),
            new Appearance<>(TideLife.CROWN, ReefCrownModel::layer, ReefCrownModel::new, 1.37F, 1.28F, 5),
            new Appearance<>(TideLife.NAVIGATOR, LostNavigatorModel::layer, LostNavigatorModel::new, 1.27F, 0.85F, 11),
            new Appearance<>(TideLife.LEVIATHAN, DirgeLeviathanModel::layer, DirgeLeviathanModel::new, 1.78F, 1.62F, 9));

    private TideRenderers() {}

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SkyHookRenderer.LAYER, SkyHookRenderer::layer);
        for (var view : APPEARANCES) event.registerLayerDefinition(view.layer(), view.definition());
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TideLife.HOOK.get(), SkyHookRenderer::new);
        event.registerEntityRenderer(TideLife.CAST.get(), TidalCastRenderer::new);
        APPEARANCES.forEach(view -> view.register(event));
    }

    private record Appearance<T extends Mob>(RegistryObject<EntityType<T>> type,
            Supplier<LayerDefinition> definition, Function<ModelPart, EntityModel<T>> create,
            float size, float shadow, int light) {
        ModelLayerLocation layer() {
            return new ModelLayerLocation(type.getId(), "main");
        }

        void register(EntityRenderersEvent.RegisterRenderers event) {
            ResourceLocation skin = type.getId().withPath(path -> "textures/entity/" + path + ".png");
            event.registerEntityRenderer(type.get(), context ->
                    new MobRenderer<T, EntityModel<T>>(context, create.apply(context.bakeLayer(layer())), shadow) {
                @Override public ResourceLocation getTextureLocation(T mob) { return skin; }
                @Override protected int getBlockLightLevel(T mob, BlockPos pos) {
                    return Math.max(light, super.getBlockLightLevel(mob, pos));
                }
                @Override protected void scale(T mob, PoseStack pose, float partial) {
                    float factor = size * mob.getScale();
                    pose.scale(factor, factor, factor);
                }
            });
        }
    }
}
