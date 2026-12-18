package com.hp.caveexpansion.client;

import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.StarvineSilver;
import com.hp.caveexpansion.entity.EchoPulse;
import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.RotwoodBulwarkItem;
import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import org.hp.hpslib.creative.HpsCreativeTabFilters;
import org.jspecify.annotations.Nullable;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class ForestRenderers {
    static final ModelLayerLocation STAR_MOTH = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "star_moth"), "main");
    static final ModelLayerLocation BOUGH_MONKEY = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "bough_monkey"), "main");
    static final ModelLayerLocation GLOAM_OWL = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "gloam_owl"), "main");
    static final ModelLayerLocation GIANT_STAR_MOTH = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "giant_star_moth"), "main");
    static final ModelLayerLocation MOSS_ANTLER_DEER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "moss_antler_deer"), "main");
    static final ModelLayerLocation TUFTAIL = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "tuftail"), "main");
    static final ModelLayerLocation PARASOL_CRAB = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "parasol_crab"), "main");
    static final ModelLayerLocation LANTERN_LOACH = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "lantern_loach"), "main");
    static final ModelLayerLocation VENOM_WEAVER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "venom_weaver"), "main");
    static final ModelLayerLocation ANGLER_SPIDER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "angler_spider"), "main");
    static final ModelLayerLocation GLOAM_CLIMBER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "gloam_climber"), "main");
    static final ModelLayerLocation ROTWOOD_BEETLE = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "rotwood_beetle"), "main");
    static final ModelLayerLocation BROODMOTHER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "forest_broodmother"), "main");
    static final ModelLayerLocation LANTERN_MIMIC = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "lantern_mimic"), "main");
    static final ModelLayerLocation ECHO_BAT = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "echo_bat"), "main");
    static final ModelLayerLocation LANTERN_TREANT = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "lantern_treant"), "main");
    static final ModelLayerLocation WAYSTATION_KEEPER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "waystation_keeper"), "main");
    static final ModelLayerLocation MOSSKIN = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "mosskin"), "main");
    static final ModelLayerLocation ARCHER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "mosskin_archer"), "main");
    static final ModelLayerLocation WARRIOR = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "mosskin_warrior"), "main");
    static final ModelLayerLocation STARSILVER_GUARD = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "starsilver_guard"), "main");
    static final ModelLayerLocation STARSILVER_DRAKE = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(MOD_ID, "starsilver_drake"), "main");

    private record ResinChargeProperty() implements RangeSelectItemModelProperty {
        private static final MapCodec<ResinChargeProperty> MAP_CODEC = MapCodec.unit(new ResinChargeProperty());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return RotwoodBulwarkItem.charge(stack) / 3.0F;
        }

        @Override
        public MapCodec<ResinChargeProperty> type() {
            return MAP_CODEC;
        }
    }

    private record PrimedMandibleProperty() implements ConditionalItemModelProperty {
        private static final MapCodec<PrimedMandibleProperty> MAP_CODEC = MapCodec.unit(new PrimedMandibleProperty());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity user,
                           int seed, ItemDisplayContext displayContext) {
            // 投掷飞行的悬珀重斧采用 NONE 展示上下文，蓄满或飞行中均切换至激活态模型。
            return displayContext == ItemDisplayContext.NONE
                    || user != null && user.isUsingItem() && user.getUseItem() == stack
                    && user.getTicksUsingItem() >= RotwoodMandibleItem.WINDUP;
        }

        @Override
        public MapCodec<PrimedMandibleProperty> type() {
            return MAP_CODEC;
        }
    }

    @SubscribeEvent
    public static void creativeFilters(FMLClientSetupEvent event) {
        event.enqueueWork(() -> top.theillusivec4.curios.api.client.ICurioRenderer.register(
                ForestMobs.GLOAM_MANTLE.get(), GloamMantleRenderer::new));
        event.enqueueWork(() -> HpsCreativeTabFilters.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"),
                HpsCreativeTabFilters.spawnEggs(ForestMobs.STAR_MOTH_EGG.get()),
                HpsCreativeTabFilters.tools(StarvineSilver.PICKAXE.get(), ForestMobs.SILK_GRAPPLE.get(),
                        ForestMobs.LIVING_GRAPPLE.get(), ForestMobs.STAR_MOTH_COCOON.get(),
                        ForestMobs.VENOM_SPEAR.get(), ForestMobs.STARSILVER_SPEAR.get(),
                        ForestMobs.ECHO_DETECTOR.get(), ForestMobs.CLIMBING_GLOVES.get(),
                        ForestMobs.BROODMOTHER_SILK_GLOVES.get(), ForestMobs.QUIVER.get(), ForestMobs.GLOAM_MANTLE.get(),
                        ForestMobs.GLOAM_BOOTS.get(), ForestMobs.UNCEASING_ANKLET.get(),
                        ForestMobs.TREANT_HEART.get(), ForestMobs.ROTWOOD_BULWARK.get(),
                        ForestMobs.AETHERWEAVE_KNOT.get(), ForestMobs.AETHER_ANCHOR.get()),
                new HpsCreativeTabFilters.Filter(Component.translatable("itemGroup.ingredients"),
                        StarvineSilver.INGOT.get(), Caveexpansion::isMaterial)));
    }

    @SubscribeEvent
    public static void rangeProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(MOD_ID, "resin"), ResinChargeProperty.MAP_CODEC);
    }

    @SubscribeEvent
    public static void conditionalProperties(RegisterConditionalItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath(MOD_ID, "primed"), PrimedMandibleProperty.MAP_CODEC);
    }

    @SubscribeEvent
    public static void clientPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(EchoPulse.TYPE, EchoPulse::receive);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(STAR_MOTH, StarMothModel::layer);
        event.registerLayerDefinition(BOUGH_MONKEY, BoughMonkeyModel::layer);
        event.registerLayerDefinition(GLOAM_OWL, GloamOwlModel::layer);
        event.registerLayerDefinition(GIANT_STAR_MOTH, GiantStarMothModel::layer);
        event.registerLayerDefinition(MOSS_ANTLER_DEER, MossAntlerDeerModel::layer);
        event.registerLayerDefinition(TUFTAIL, TuftailModel::layer);
        event.registerLayerDefinition(PARASOL_CRAB, ParasolCrabModel::layer);
        event.registerLayerDefinition(LANTERN_LOACH, LanternLoachModel::layer);
        event.registerLayerDefinition(ANGLER_SPIDER, AnglerSpiderModel::layer);
        event.registerLayerDefinition(VENOM_WEAVER, VenomWeaverModel::layer);
        event.registerLayerDefinition(GLOAM_CLIMBER, GloamClimberModel::layer);
        event.registerLayerDefinition(ROTWOOD_BEETLE, RotwoodBeetleModel::layer);
        event.registerLayerDefinition(BROODMOTHER, ForestBroodmotherModel::layer);
        event.registerLayerDefinition(LANTERN_MIMIC, LanternMimicModel::layer);
        event.registerLayerDefinition(ECHO_BAT, EchoBatModel::layer);
        event.registerLayerDefinition(LANTERN_TREANT, LanternTreantModel::layer);
        event.registerLayerDefinition(WAYSTATION_KEEPER, WaystationKeeperModel::layer);
        event.registerLayerDefinition(MOSSKIN, MosskinModel::layer);
        event.registerLayerDefinition(ARCHER, MosskinArcherModel::layer);
        event.registerLayerDefinition(STARSILVER_GUARD, StarsilverGuardModel::layer);
        event.registerLayerDefinition(STARSILVER_DRAKE, StarsilverDrakeModel::layer);
        event.registerLayerDefinition(WARRIOR, MosskinWarriorModel::layer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ForestMobs.FALLING_CROWN.get(), FallingCrownRenderer::new);
        event.registerEntityRenderer(ForestMobs.STAR_MOTH.get(), StarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.BOUGH_MONKEY.get(), BoughMonkeyRenderer::new);
        event.registerEntityRenderer(ForestMobs.GLOAM_OWL.get(), GloamOwlRenderer::new);
        event.registerEntityRenderer(ForestMobs.GIANT_STAR_MOTH.get(), GiantStarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.MOSS_ANTLER_DEER.get(), MossAntlerDeerRenderer::new);
        event.registerEntityRenderer(ForestMobs.TUFTAIL.get(), TuftailRenderer::new);
        event.registerEntityRenderer(ForestMobs.PARASOL_CRAB.get(), ParasolCrabRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_LOACH.get(), LanternLoachRenderer::new);
        event.registerEntityRenderer(ForestMobs.ANGLER_SPIDER.get(), AnglerSpiderRenderer::new);
        event.registerEntityRenderer(ForestMobs.VENOM_WEAVER.get(), VenomWeaverRenderer::new);
        event.registerEntityRenderer(ForestMobs.WEAVER_SPIT.get(), VenomWeaverRenderer.Spit::new);
        event.registerEntityRenderer(ForestMobs.SILK_HOOK.get(), SilkHookRenderer::new);
        event.registerEntityRenderer(ForestMobs.GLOAM_CLIMBER.get(), GloamClimberRenderer::new);
        event.registerEntityRenderer(ForestMobs.ROTWOOD_BEETLE.get(), RotwoodBeetleRenderer::new);
        event.registerEntityRenderer(ForestMobs.ROTWOOD_PULSE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ForestMobs.AETHER_AXE.get(), AetherAxeRenderer::new);
        event.registerEntityRenderer(ForestMobs.BROODMOTHER.get(), ForestBroodmotherRenderer::new);
        event.registerEntityRenderer(ForestMobs.BROODLING.get(), ForestBroodmotherRenderer.Young::new);
        event.registerEntityRenderer(ForestMobs.BROOD_WEB.get(), BroodWebRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_MIMIC.get(), LanternMimicRenderer::new);
        event.registerEntityRenderer(ForestMobs.ECHO_BAT.get(), EchoBatRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_TREANT.get(), LanternTreantRenderer::new);
        event.registerEntityRenderer(ForestMobs.WAYSTATION_KEEPER.get(), WaystationKeeperRenderer::new);
        event.registerEntityRenderer(ForestMobs.MOSSKIN.get(), MosskinRenderer::new);
        event.registerEntityRenderer(ForestMobs.ARCHER.get(), context -> new MosskinArcherRenderer<>(context, true));
        event.registerEntityRenderer(ForestMobs.FREED_ARCHER.get(), context -> new MosskinArcherRenderer<>(context, false));
        event.registerEntityRenderer(ForestMobs.STARSILVER_GUARD.get(), StarsilverGuardRenderer::new);
        event.registerEntityRenderer(ForestMobs.STARSILVER_DRAKE.get(), StarsilverDrakeRenderer::new);
        event.registerEntityRenderer(ForestMobs.WARRIOR.get(), MosskinWarriorRenderer::new);
        event.registerEntityRenderer(ForestMobs.WARRIOR_SPEAR.get(), MosskinWarriorRenderer.Flying::new);
    }
}
