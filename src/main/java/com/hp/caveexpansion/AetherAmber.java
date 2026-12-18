package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class AetherAmber {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    static final TagKey<Item> REPAIR_TAG = ItemTags.create(Identifier.fromNamespaceAndPath("c", "ingots/aether_amber"));

    static final DeferredBlock<AmberOre> ORE = BLOCKS.registerBlock("aether_amber_ore", AmberOre::new,
            () -> Properties.ofFullCopy(Blocks.ANCIENT_DEBRIS).lightLevel(s -> 5));
    static final DeferredBlock<AmberCore> CORE = BLOCKS.registerBlock("aether_amber_core", AmberCore::new,
            () -> Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).strength(5, 12).lightLevel(s -> s.getValue(AmberCore.LIT) ? 14 : 4));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmberCore.Lift>> LIFT =
            ENTITIES.register("aether_amber_core", () -> new BlockEntityType<>(AmberCore.Lift::new, CORE.get()));

    static final DeferredItem<AmberOre.Raw> RAW = ITEMS.registerItem("raw_aether_amber", AmberOre.Raw::new);
    static final DeferredItem<AmberOre.Shard> SHARD = ITEMS.registerItem("aether_amber_shard", AmberOre.Shard::new);
    public static final DeferredItem<Item> INGOT = ITEMS.registerSimpleItem("aether_amber_ingot", p -> p.fireResistant());
    private static final DeferredItem<Item> TEMPLATE = ITEMS.registerSimpleItem("aether_amber_upgrade_smithing_template");
    public static final DeferredItem<AetherBow> BOW = ITEMS.registerItem("aether_bow", AetherBow::new);
    public static final DeferredItem<RotwoodMandibleItem> MANDIBLE = ITEMS.registerItem("aether_mandible", RotwoodMandibleItem::aether);
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(37,
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3),
            15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3.0F, 0.1F, REPAIR_TAG,
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(MOD_ID, "aether_amber")));
    public static final DeferredItem<Item> HELMET = armor(ArmorType.HELMET);
    public static final DeferredItem<Item> CHEST = armor(ArmorType.CHESTPLATE);
    static final DeferredItem<Item> LEGS = armor(ArmorType.LEGGINGS);
    static final DeferredItem<Item> BOOTS = armor(ArmorType.BOOTS);

    private AetherAmber() {}

    private static DeferredItem<Item> armor(ArmorType type) {
        return ITEMS.registerItem("aether_amber_" + type.getName(),
                p -> new AmberArmor(MATERIAL, type, p.fireResistant()));
    }

    static void register(IEventBus bus) {
        BLOCKS.getEntries().forEach(block -> {
            if (block == ORE) {
                // 26.1.2 移除 Block#appendHoverText，悬珀原矿的来源提示改为挂在对应的 BlockItem 上。
                ITEMS.registerItem(block.getId().getPath(), p -> new BlockItem(block.get(), p) {
                    @Override
                    @SuppressWarnings("deprecation")
                    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                                Consumer<Component> lines, TooltipFlag flag) {
                        AmberOre.appendSourceTooltip(lines);
                    }
                }, p -> p.useBlockDescriptionPrefix().fireResistant());
            } else {
                ITEMS.registerSimpleBlockItem(block, p -> p.fireResistant());
            }
        });
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(AetherAmber::tabs);
        NeoForge.EVENT_BUS.addListener(AetherBow::track);
        NeoForge.EVENT_BUS.addListener(AetherBow::hit);
        NeoForge.EVENT_BUS.addListener(AetherBow::expire);
        NeoForge.EVENT_BUS.addListener(AmberArmor::jump);
        NeoForge.EVENT_BUS.addListener(AmberArmor::fall);
        NeoForge.EVENT_BUS.addListener(AmberArmor::tick);
    }

    static boolean isMaterial(Item item) {
        return item == RAW.get() || item == SHARD.get() || item == INGOT.get() || item == TEMPLATE.get();
    }

    static void addToTab(CreativeModeTab.Output out) {
        out.accept(ORE.get());
        out.accept(CORE.get());
        ITEMS.getEntries().forEach(entry -> {
            if (!(entry.get() instanceof BlockItem)) out.accept(entry.get());
        });
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        var tab = event.getTabKey();
        if (tab == CreativeModeTabs.NATURAL_BLOCKS) event.accept(ORE.get());
        if (tab == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(CORE.get());
        if (tab == CreativeModeTabs.INGREDIENTS) {
            event.accept(RAW.get());
            event.accept(SHARD.get());
            event.accept(INGOT.get());
            event.accept(TEMPLATE.get());
        }
        if (tab == CreativeModeTabs.COMBAT) {
            for (var item : List.of(BOW, MANDIBLE, HELMET, CHEST, LEGS, BOOTS)) event.accept(item.get());
        }
    }
}
