package com.hp.caveexpansion;

import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class StarvineSilver {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    private static final String FURNACE_ID = "starvine_silver_furnace";
    private static final int FALL_REDUCTION = 50;

    static final DeferredBlock<Block> ORE = BLOCKS.registerSimpleBlock("starvine_silver_ore",
            Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE).lightLevel(state -> 6));
    private static final DeferredBlock<StarsilverMotherRock> MOTHER_ROCK = BLOCKS.registerBlock("starsilver_mother_rock",
            StarsilverMotherRock::new, Properties.ofFullCopy(Blocks.BUDDING_AMETHYST)
                    .mapColor(MapColor.DEEPSLATE).pushReaction(PushReaction.BLOCK).lightLevel(state -> 6));
    static final DeferredBlock<AmethystClusterBlock> SMALL_BUD = crystal("small_starsilver_bud", Blocks.SMALL_AMETHYST_BUD, 3, 4);
    static final DeferredBlock<AmethystClusterBlock> MEDIUM_BUD = crystal("medium_starsilver_bud", Blocks.MEDIUM_AMETHYST_BUD, 4, 3);
    static final DeferredBlock<AmethystClusterBlock> LARGE_BUD = crystal("large_starsilver_bud", Blocks.LARGE_AMETHYST_BUD, 5, 3);
    static final DeferredBlock<AmethystClusterBlock> CLUSTER = crystal("starsilver_cluster", Blocks.AMETHYST_CLUSTER, 7, 3);
    private static final DeferredBlock<Block> RAW_BLOCK = BLOCKS.registerSimpleBlock("raw_starvine_silver_block",
            Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));
    private static final DeferredBlock<Block> BLOCK = BLOCKS.registerSimpleBlock("starvine_silver_block",
            Properties.ofFullCopy(Blocks.IRON_BLOCK));
    static final DeferredBlock<TwinFurnaceBlock> FURNACE = BLOCKS.registerBlock(FURNACE_ID,
            TwinFurnaceBlock::new, Properties.ofFullCopy(Blocks.FURNACE)
                    .lightLevel(state -> state.getValue(TwinFurnaceBlock.LIT) ? 14 : 0));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TwinFurnaceEntity>> FURNACE_ENTITY =
            ENTITIES.register(FURNACE_ID, () -> BlockEntityType.Builder.of(TwinFurnaceEntity::new, FURNACE.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<TwinFurnaceMenu>> FURNACE_MENU =
            MENUS.register(FURNACE_ID, () -> new MenuType<>(TwinFurnaceMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<Item> RAW = ITEMS.registerSimpleItem("raw_starvine_silver");
    public static final DeferredItem<Item> INGOT = ITEMS.registerSimpleItem("starvine_silver_ingot");
    private static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1080, 8.5F, 2.5F,
            16, () -> Ingredient.of(INGOT.get()));
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> MATERIAL = MATERIALS.register("starvine_silver",
            id -> new ArmorMaterial(Map.of(Type.HELMET, 3, Type.CHESTPLATE, 7, Type.LEGGINGS, 6, Type.BOOTS, 2),
                    16, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(INGOT.get()),
                    List.of(new ArmorMaterial.Layer(id)), 1.5F, 0));
    private static final DeferredItem<ArmorItem> HELMET = armor(Type.HELMET);
    private static final DeferredItem<ArmorItem> CHESTPLATE = armor(Type.CHESTPLATE);
    private static final DeferredItem<ArmorItem> LEGGINGS = armor(Type.LEGGINGS);
    private static final DeferredItem<ArmorItem> BOOTS = armor(Type.BOOTS);
    private static final DeferredItem<SwordItem> SWORD = ITEMS.registerItem("starvine_silver_sword",
            p -> new SwordItem(TIER, p.attributes(SwordItem.createAttributes(TIER, 3, -2.4F))));
    public static final DeferredItem<PickaxeItem> PICKAXE = ITEMS.registerItem("starvine_silver_pickaxe",
            p -> new PickaxeItem(TIER, p.attributes(PickaxeItem.createAttributes(TIER, 1, -2.8F))));
    private static final DeferredItem<AxeItem> AXE = ITEMS.registerItem("starvine_silver_axe",
            p -> new AxeItem(TIER, p.attributes(AxeItem.createAttributes(TIER, 5, -3.0F))));
    private static final DeferredItem<ShovelItem> SHOVEL = ITEMS.registerItem("starvine_silver_shovel",
            p -> new ShovelItem(TIER, p.attributes(ShovelItem.createAttributes(TIER, 1.5F, -3.0F))));
    private static final DeferredItem<HoeItem> HOE = ITEMS.registerItem("starvine_silver_hoe",
            p -> new HoeItem(TIER, p.attributes(HoeItem.createAttributes(TIER, -2.5F, 0))));

    private StarvineSilver() {}

    private static DeferredBlock<AmethystClusterBlock> crystal(String id, Block template, int height, int inset) {
        return BLOCKS.registerBlock(id, props -> new AmethystClusterBlock(height, inset, props),
                Properties.ofFullCopy(template).mapColor(MapColor.COLOR_LIGHT_BLUE));
    }

    private static DeferredItem<ArmorItem> armor(Type type) {
        return ITEMS.registerItem("starvine_silver_" + type.getName(),
                p -> new ArmorItem(MATERIAL, type, p.durability(type.getDurability(27))) {
                    @Override
                    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
                        super.appendHoverText(stack, context, lines, flag);
                        lines.add(Component.translatable("item.caveexpansion.starvine_silver.set", FALL_REDUCTION)
                                .withStyle(ChatFormatting.AQUA));
                    }
                });
    }

    static void register(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            var properties = new Item.Properties();
            if (block == MOTHER_ROCK) properties.rarity(Rarity.RARE);
            ITEMS.registerSimpleBlockItem(block, properties);
        }
        BLOCKS.register(bus);
        MATERIALS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(StarvineSilver::creativeTab);
        bus.addListener(StarvineSilver::capabilities);
        NeoForge.EVENT_BUS.addListener(StarvineSilver::onDamage);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FURNACE_ENTITY.get(), SidedInvWrapper::new);
    }

    private static void onDamage(LivingIncomingDamageEvent event) {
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
