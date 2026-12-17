package com.hp.caveexpansion;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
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
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class StarvineSilver {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    private static final String FURNACE_ID = "starvine_silver_furnace";
    private static final int FALL_REDUCTION = 50;
    private static final TagKey<Item> REPAIR_TAG = ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/starvine_silver"));

    static final DeferredBlock<Block> ORE = BLOCKS.registerSimpleBlock("starvine_silver_ore",
            () -> Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE).lightLevel(state -> 6));
    private static final DeferredBlock<StarsilverMotherRock> MOTHER_ROCK = BLOCKS.registerBlock("starsilver_mother_rock",
            StarsilverMotherRock::new, () -> Properties.ofFullCopy(Blocks.BUDDING_AMETHYST)
                    .mapColor(MapColor.DEEPSLATE).pushReaction(PushReaction.BLOCK).lightLevel(state -> 6));
    // 26.1.2 的 AmethystClusterBlock 第二个参数改为碰撞箱宽度（16 - 2 * 内缩）。
    static final DeferredBlock<AmethystClusterBlock> SMALL_BUD = crystal("small_starsilver_bud", Blocks.SMALL_AMETHYST_BUD, 3, 8);
    static final DeferredBlock<AmethystClusterBlock> MEDIUM_BUD = crystal("medium_starsilver_bud", Blocks.MEDIUM_AMETHYST_BUD, 4, 10);
    static final DeferredBlock<AmethystClusterBlock> LARGE_BUD = crystal("large_starsilver_bud", Blocks.LARGE_AMETHYST_BUD, 5, 10);
    static final DeferredBlock<AmethystClusterBlock> CLUSTER = crystal("starsilver_cluster", Blocks.AMETHYST_CLUSTER, 7, 10);
    private static final DeferredBlock<Block> RAW_BLOCK = BLOCKS.registerSimpleBlock("raw_starvine_silver_block",
            () -> Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));
    private static final DeferredBlock<Block> BLOCK = BLOCKS.registerSimpleBlock("starvine_silver_block",
            () -> Properties.ofFullCopy(Blocks.IRON_BLOCK));
    static final DeferredBlock<TwinFurnaceBlock> FURNACE = BLOCKS.registerBlock(FURNACE_ID,
            TwinFurnaceBlock::new, () -> Properties.ofFullCopy(Blocks.FURNACE)
                    .lightLevel(state -> state.getValue(TwinFurnaceBlock.LIT) ? 14 : 0));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TwinFurnaceEntity>> FURNACE_ENTITY =
            ENTITIES.register(FURNACE_ID, () -> new BlockEntityType<>(TwinFurnaceEntity::new, FURNACE.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<TwinFurnaceMenu>> FURNACE_MENU =
            MENUS.register(FURNACE_ID, () -> new MenuType<>(TwinFurnaceMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<Item> RAW = ITEMS.registerSimpleItem("raw_starvine_silver");
    public static final DeferredItem<Item> INGOT = ITEMS.registerSimpleItem("starvine_silver_ingot");
    private static final ToolMaterial TOOL_MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1080, 8.5F, 2.5F,
            16, REPAIR_TAG);
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(27,
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 7, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 2),
            16, SoundEvents.ARMOR_EQUIP_IRON, 1.5F, 0.0F, REPAIR_TAG,
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(MOD_ID, "starvine_silver")));
    private static final DeferredItem<Item> HELMET = armor(ArmorType.HELMET);
    private static final DeferredItem<Item> CHESTPLATE = armor(ArmorType.CHESTPLATE);
    private static final DeferredItem<Item> LEGGINGS = armor(ArmorType.LEGGINGS);
    private static final DeferredItem<Item> BOOTS = armor(ArmorType.BOOTS);
    private static final DeferredItem<Item> SWORD = ITEMS.registerItem("starvine_silver_sword",
            Item::new, p -> p.sword(TOOL_MATERIAL, 3.0F, -2.4F));
    public static final DeferredItem<Item> PICKAXE = ITEMS.registerItem("starvine_silver_pickaxe",
            Item::new, p -> p.pickaxe(TOOL_MATERIAL, 1.0F, -2.8F));
    private static final DeferredItem<AxeItem> AXE = ITEMS.registerItem("starvine_silver_axe",
            p -> new AxeItem(TOOL_MATERIAL, 5.0F, -3.0F, p));
    private static final DeferredItem<ShovelItem> SHOVEL = ITEMS.registerItem("starvine_silver_shovel",
            p -> new ShovelItem(TOOL_MATERIAL, 1.5F, -3.0F, p));
    private static final DeferredItem<HoeItem> HOE = ITEMS.registerItem("starvine_silver_hoe",
            p -> new HoeItem(TOOL_MATERIAL, -2.5F, 0.0F, p));

    private StarvineSilver() {}

    private static DeferredBlock<AmethystClusterBlock> crystal(String id, Block template, int height, int width) {
        return BLOCKS.registerBlock(id, props -> new AmethystClusterBlock(height, width, props),
                () -> Properties.ofFullCopy(template).mapColor(MapColor.COLOR_LIGHT_BLUE));
    }

    private static DeferredItem<Item> armor(ArmorType type) {
        return ITEMS.registerItem("starvine_silver_" + type.getName(),
                p -> new Item(p.humanoidArmor(MATERIAL, type)) {
                    @Override
                    @SuppressWarnings("deprecation")
                    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                                Consumer<Component> lines, TooltipFlag flag) {
                        lines.accept(Component.translatable("item.caveexpansion.starvine_silver.set", FALL_REDUCTION)
                                .withStyle(ChatFormatting.AQUA));
                    }
                });
    }

    static void register(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            if (block == MOTHER_ROCK) ITEMS.registerSimpleBlockItem(block, p -> p.rarity(Rarity.RARE));
            else ITEMS.registerSimpleBlockItem(block);
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(StarvineSilver::creativeTab);
        bus.addListener(StarvineSilver::capabilities);
        NeoForge.EVENT_BUS.addListener(StarvineSilver::onDamage);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, FURNACE_ENTITY.get(), WorldlyContainerWrapper::new);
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
