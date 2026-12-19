package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.SkyFishingRod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class SeaHarvest {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<SeaChart> CHART = ITEMS.register("rolled_chart", () -> new SeaChart(new Item.Properties()));
    public static final RegistryObject<SkyFishingRod> ROD = ITEMS.register("skyline_rod", () -> new SkyFishingRod(new Item.Properties()));
    public static final RegistryObject<Item> SCUTE = ITEMS.register("salt_scute", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BARB = ITEMS.register("dune_barb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> LINK = ITEMS.register("anchor_link", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PENNANT = ITEMS.register("privateer_pennant", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> HEART = ITEMS.register("salt_heart", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SPINE = ITEMS.register("urchin_spine", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> JAW = ITEMS.register("borer_jaw", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TOOTH = ITEMS.register("riptide_tooth", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> LURE = ITEMS.register("lure_bulb", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SEAL = rare("corsair_seal");
    public static final RegistryObject<Item> CLAPPER = rare("sunken_clapper");
    public static final RegistryObject<Item> CORAL = rare("royal_coral");
    public static final RegistryObject<Item> STAR = rare("navigator_star");
    public static final RegistryObject<Item> KEY = rare("requiem_seal");
    public static final RegistryObject<Item> SOUL = rare("leviathan_soul");
    public static final RegistryObject<Item> TEAR = ITEMS.register("whale_tear", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> FILLET = ITEMS.register("dune_eel_fillet",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationMod(0.2F).build())));
    public static final RegistryObject<Item> GRILLED = ITEMS.register("grilled_eel",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationMod(0.8F).build())));
    public static final RegistryObject<Item> SKEWER = ITEMS.register("tide_skewer",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationMod(0.8F)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 0), 1).build())));
    public static final RegistryObject<Item> DEW = ITEMS.register("jelly_dew",
            () -> new Item(new Item.Properties().stacksTo(16)
            .craftRemainder(Items.GLASS_BOTTLE).food(new FoodProperties.Builder().nutrition(1).saturationMod(0.3F)
                    .alwaysEat().fast()
                    .effect(() -> new MobEffectInstance(MobEffects.LEVITATION, 70, 2), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 320, 0), 1).build())) {
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            ItemStack rest = super.finishUsingItem(stack, level, user);
            if (user instanceof Player player && !player.isCreative()) {
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (rest.isEmpty()) return bottle;
                if (!player.getInventory().add(bottle)) player.drop(bottle, false);
            }
            return rest;
        }

        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

        @Override
        public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(Component.translatable("item.caveexpansion.jelly_dew.use").withStyle(ChatFormatting.AQUA));
        }
    });
    public static final RegistryObject<Item> HERRING = catchFish("cloud_herring", 2, 0.3F);
    public static final RegistryObject<Item> BREAM = catchFish("sunset_bream", 3, 0.3F);
    public static final RegistryObject<Item> SAILFISH = ITEMS.register("star_sailfish",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)
            .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.4F).build())) {
        @Override public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
        }
    });
    public static final RegistryObject<Item> COOKED = catchFish("roasted_herring", 6, 0.78F);
    public static final RegistryObject<Item> ROLL = ITEMS.register("sunset_roll",
            () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(7).saturationMod(0.8F)
                    .effect(() -> new MobEffectInstance(MobEffects.LUCK, 2400, 0), 1).build())));
    private static final List<RegistryObject<Item>> MATERIALS = List.of(SCUTE, BARB, TEAR, LINK, PENNANT, HEART,
            SPINE, JAW, TOOTH, LURE, SEAL, CLAPPER, CORAL, STAR, KEY, SOUL);
    private static final List<RegistryObject<Item>> FOOD = List.of(FILLET, GRILLED, SKEWER, DEW, HERRING, BREAM, SAILFISH, COOKED, ROLL);

    private SeaHarvest() {}

    private static RegistryObject<Item> catchFish(String name, int nutrition, float saturation) {
        return ITEMS.register(name,
            () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build())));
    }

    private static RegistryObject<Item> rare(String name) {
        return ITEMS.register(name,
            () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(SeaChart::tick);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(CHART.get());
                event.accept(ROD.get());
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
