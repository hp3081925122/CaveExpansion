package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.SkyFishingRod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class SeaHarvest {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredItem<SeaChart> CHART = ITEMS.registerItem("rolled_chart", SeaChart::new);
    public static final DeferredItem<SkyFishingRod> ROD = ITEMS.registerItem("skyline_rod", SkyFishingRod::new);
    public static final DeferredItem<Item> RECORD = ITEMS.registerSimpleItem("music_disc_after_the_ebb",
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(
                    Registries.JUKEBOX_SONG, ResourceLocation.fromNamespaceAndPath(MOD_ID, "after_the_ebb"))));
    public static final DeferredItem<Item> SCUTE = ITEMS.registerSimpleItem("salt_scute");
    public static final DeferredItem<Item> BARB = ITEMS.registerSimpleItem("dune_barb");
    public static final DeferredItem<Item> LINK = ITEMS.registerSimpleItem("anchor_link");
    public static final DeferredItem<Item> PENNANT = ITEMS.registerSimpleItem("privateer_pennant");
    public static final DeferredItem<Item> HEART = ITEMS.registerSimpleItem("salt_heart");
    public static final DeferredItem<Item> SPINE = ITEMS.registerSimpleItem("urchin_spine");
    public static final DeferredItem<Item> JAW = ITEMS.registerSimpleItem("borer_jaw");
    public static final DeferredItem<Item> TOOTH = ITEMS.registerSimpleItem("riptide_tooth");
    public static final DeferredItem<Item> LURE = ITEMS.registerSimpleItem("lure_bulb");
    public static final DeferredItem<Item> SEAL = rare("corsair_seal");
    public static final DeferredItem<Item> CLAPPER = rare("sunken_clapper");
    public static final DeferredItem<Item> CORAL = rare("royal_coral");
    public static final DeferredItem<Item> STAR = rare("navigator_star");
    public static final DeferredItem<Item> KEY = rare("requiem_seal");
    public static final DeferredItem<Item> SOUL = rare("leviathan_soul");
    public static final DeferredItem<Item> TEAR = ITEMS.registerSimpleItem("whale_tear", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> FILLET = ITEMS.registerSimpleItem("dune_eel_fillet",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).build()));
    public static final DeferredItem<Item> GRILLED = ITEMS.registerSimpleItem("grilled_eel",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    public static final DeferredItem<Item> SKEWER = ITEMS.registerSimpleItem("tide_skewer",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 0), 1).build()));
    public static final DeferredItem<Item> DEW = ITEMS.registerItem("jelly_dew", p -> new Item(p.stacksTo(16)
            .craftRemainder(Items.GLASS_BOTTLE).food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.3F)
                    .alwaysEdible().fast().usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.LEVITATION, 70, 2), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 320, 0), 1).build())) {
        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(Component.translatable("item.caveexpansion.jelly_dew.use").withStyle(ChatFormatting.AQUA));
        }
    });
    public static final DeferredItem<Item> HERRING = catchFish("cloud_herring", 2, 0.3F);
    public static final DeferredItem<Item> BREAM = catchFish("sunset_bream", 3, 0.3F);
    public static final DeferredItem<Item> SAILFISH = ITEMS.registerItem("star_sailfish", p -> new Item(p.rarity(Rarity.RARE)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4F).build())) {
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
        }
    });
    public static final DeferredItem<Item> COOKED = catchFish("roasted_herring", 6, 0.78F);
    public static final DeferredItem<Item> ROLL = ITEMS.registerSimpleItem("sunset_roll", new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F)
                    .effect(() -> new MobEffectInstance(MobEffects.LUCK, 2400, 0), 1).build()));
    private static final List<DeferredItem<Item>> MATERIALS = List.of(SCUTE, BARB, TEAR, LINK, PENNANT, HEART,
            SPINE, JAW, TOOTH, LURE, SEAL, CLAPPER, CORAL, STAR, KEY, SOUL);
    private static final List<DeferredItem<Item>> FOOD = List.of(FILLET, GRILLED, SKEWER, DEW, HERRING, BREAM, SAILFISH, COOKED, ROLL);

    private SeaHarvest() {}

    private static DeferredItem<Item> catchFish(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    private static DeferredItem<Item> rare(String name) {
        return ITEMS.registerSimpleItem(name, new Item.Properties().rarity(Rarity.RARE).fireResistant());
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        NeoForge.EVENT_BUS.addListener(SeaChart::tick);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(CHART.get());
                event.accept(ROD.get());
                event.accept(RECORD.get());
            }
            if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) MATERIALS.forEach(i -> event.accept(i.get()));
            if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) FOOD.forEach(i -> event.accept(i.get()));
        });
    }

    static void addToTab(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(i -> output.accept(i.get()));
    }

    static boolean isMaterial(Item item) {
        for (var entry : MATERIALS) if (entry.get() == item) return true;
        return false;
    }
}
