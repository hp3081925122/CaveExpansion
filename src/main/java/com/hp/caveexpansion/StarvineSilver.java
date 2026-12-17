package com.hp.caveexpansion;

import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class StarvineSilver {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    private static final String FURNACE_ID = "starvine_silver_furnace";
    private static final int FALL_REDUCTION = 50;

    static final RegistryObject<Block> ORE = BLOCKS.register("starvine_silver_ore",
            () -> new Block(Properties.copy(Blocks.DEEPSLATE_IRON_ORE).lightLevel(state -> 6)));
    private static final RegistryObject<StarsilverMotherRock> MOTHER_ROCK = BLOCKS.register("starsilver_mother_rock",
            () -> new StarsilverMotherRock(Properties.copy(Blocks.BUDDING_AMETHYST)
                    .mapColor(MapColor.DEEPSLATE).pushReaction(PushReaction.BLOCK).lightLevel(state -> 6)));
    static final RegistryObject<AmethystClusterBlock> SMALL_BUD = crystal("small_starsilver_bud", Blocks.SMALL_AMETHYST_BUD, 3, 4);
    static final RegistryObject<AmethystClusterBlock> MEDIUM_BUD = crystal("medium_starsilver_bud", Blocks.MEDIUM_AMETHYST_BUD, 4, 3);
    static final RegistryObject<AmethystClusterBlock> LARGE_BUD = crystal("large_starsilver_bud", Blocks.LARGE_AMETHYST_BUD, 5, 3);
    static final RegistryObject<AmethystClusterBlock> CLUSTER = crystal("starsilver_cluster", Blocks.AMETHYST_CLUSTER, 7, 3);
    private static final RegistryObject<Block> RAW_BLOCK = BLOCKS.register("raw_starvine_silver_block",
            () -> new Block(Properties.copy(Blocks.RAW_IRON_BLOCK)));
    private static final RegistryObject<Block> BLOCK = BLOCKS.register("starvine_silver_block",
            () -> new Block(Properties.copy(Blocks.IRON_BLOCK)));
    static final RegistryObject<TwinFurnaceBlock> FURNACE = BLOCKS.register(FURNACE_ID,
            () -> new TwinFurnaceBlock(Properties.copy(Blocks.FURNACE)
                    .lightLevel(state -> state.getValue(TwinFurnaceBlock.LIT) ? 14 : 0)));
    static final RegistryObject<BlockEntityType<TwinFurnaceEntity>> FURNACE_ENTITY =
            ENTITIES.register(FURNACE_ID, () -> BlockEntityType.Builder.of(TwinFurnaceEntity::new, FURNACE.get()).build(null));
    public static final RegistryObject<MenuType<TwinFurnaceMenu>> FURNACE_MENU =
            MENUS.register(FURNACE_ID, () -> new MenuType<>(TwinFurnaceMenu::new, FeatureFlags.VANILLA_SET));

    public static final RegistryObject<Item> RAW = ITEMS.register("raw_starvine_silver", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT = ITEMS.register("starvine_silver_ingot", () -> new Item(new Item.Properties()));
    private static final Tier TIER = new ForgeTier(3, 1080, 8.5F, 2.5F,
            16, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(INGOT.get()));

    private static final Map<Type, Integer> BASE_DURABILITY = Map.of(
            Type.HELMET, 11, Type.CHESTPLATE, 16, Type.LEGGINGS, 15, Type.BOOTS, 13);
    private static final Map<Type, Integer> DEFENSE = Map.of(
            Type.HELMET, 3, Type.CHESTPLATE, 7, Type.LEGGINGS, 6, Type.BOOTS, 2);
    private static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(Type type) { return BASE_DURABILITY.get(type) * 27; }
        @Override public int getDefenseForType(Type type) { return DEFENSE.get(type); }
        @Override public int getEnchantmentValue() { return 16; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_IRON; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(INGOT.get()); }
        @Override public String getName() { return MOD_ID + ":starvine_silver"; }
        @Override public float getToughness() { return 1.5F; }
        @Override public float getKnockbackResistance() { return 0.0F; }
    };

    private static final RegistryObject<ArmorItem> HELMET = armor(Type.HELMET);
    private static final RegistryObject<ArmorItem> CHESTPLATE = armor(Type.CHESTPLATE);
    private static final RegistryObject<ArmorItem> LEGGINGS = armor(Type.LEGGINGS);
    private static final RegistryObject<ArmorItem> BOOTS = armor(Type.BOOTS);
    private static final RegistryObject<SwordItem> SWORD = ITEMS.register("starvine_silver_sword",
            () -> new SwordItem(TIER, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<PickaxeItem> PICKAXE = ITEMS.register("starvine_silver_pickaxe",
            () -> new PickaxeItem(TIER, 1, -2.8F, new Item.Properties()));
    private static final RegistryObject<AxeItem> AXE = ITEMS.register("starvine_silver_axe",
            () -> new AxeItem(TIER, 5.0F, -3.0F, new Item.Properties()));
    private static final RegistryObject<ShovelItem> SHOVEL = ITEMS.register("starvine_silver_shovel",
            () -> new ShovelItem(TIER, 1.5F, -3.0F, new Item.Properties()));
    private static final RegistryObject<HoeItem> HOE = ITEMS.register("starvine_silver_hoe",
            () -> new HoeItem(TIER, -2, 0.0F, new Item.Properties()));

    private StarvineSilver() {}

    private static RegistryObject<AmethystClusterBlock> crystal(String id, Block template, int height, int inset) {
        return BLOCKS.register(id, () -> new AmethystClusterBlock(height, inset,
                Properties.copy(template).mapColor(MapColor.COLOR_LIGHT_BLUE)));
    }

    private static RegistryObject<ArmorItem> armor(Type type) {
        return ITEMS.register("starvine_silver_" + type.getName(),
                () -> new ArmorItem(MATERIAL, type, new Item.Properties()) {
                    @Override
                    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
                        super.appendHoverText(stack, level, lines, flag);
                        lines.add(Component.translatable("item.caveexpansion.starvine_silver.set", FALL_REDUCTION)
                                .withStyle(ChatFormatting.AQUA));
                    }
                });
    }

    static void register(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            var properties = new Item.Properties();
            if (block.getId().equals(MOTHER_ROCK.getId())) properties.rarity(Rarity.RARE);
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), properties));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(StarvineSilver::creativeTab);
        MinecraftForge.EVENT_BUS.addListener(StarvineSilver::onDamage);
    }

    private static void onDamage(LivingHurtEvent event) {
        // 仅受到摔落伤害时检查实际穿戴，换装后无需清理常驻效果。
        if (!event.getSource().is(DamageTypeTags.IS_FALL)) return;
        var wearer = event.getEntity();
        if (wearer.getItemBySlot(EquipmentSlot.HEAD).is(HELMET.get())
                && wearer.getItemBySlot(EquipmentSlot.CHEST).is(CHESTPLATE.get())
                && wearer.getItemBySlot(EquipmentSlot.LEGS).is(LEGGINGS.get())
                && wearer.getItemBySlot(EquipmentSlot.FEET).is(BOOTS.get())) {
            event.setAmount(event.getAmount() * (100 - FALL_REDUCTION) / 100.0F);
        }
    }

    static void addToTab(CreativeModeTab.Output output) {
        BLOCKS.getEntries().forEach(block -> output.accept(block.get()));
        for (var item : List.of(RAW, INGOT, HELMET, CHESTPLATE, LEGGINGS, BOOTS, SWORD, PICKAXE, AXE, SHOVEL, HOE)) {
            output.accept(item.get());
        }
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        var tab = event.getTabKey();
        if (tab == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ORE.get());
            event.accept(RAW_BLOCK.get());
            event.accept(MOTHER_ROCK.get());
            event.accept(SMALL_BUD.get());
            event.accept(MEDIUM_BUD.get());
            event.accept(LARGE_BUD.get());
            event.accept(CLUSTER.get());
        } else if (tab == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(BLOCK.get());
        } else if (tab == CreativeModeTabs.INGREDIENTS) {
            event.accept(RAW.get());
            event.accept(INGOT.get());
        } else if (tab == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(FURNACE.get());
        } else if (tab == CreativeModeTabs.COMBAT) {
            for (var item : List.of(SWORD, AXE, HELMET, CHESTPLATE, LEGGINGS, BOOTS)) event.accept(item.get());
        } else if (tab == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (var item : List.of(PICKAXE, AXE, SHOVEL, HOE)) event.accept(item.get());
        }
    }
}
