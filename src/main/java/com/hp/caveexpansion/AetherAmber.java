package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;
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
    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    static final DeferredBlock<AmberOre> ORE = BLOCKS.registerBlock("aether_amber_ore", AmberOre::new,
            Properties.ofFullCopy(Blocks.ANCIENT_DEBRIS).lightLevel(s -> 5));
    static final DeferredBlock<AmberCore> CORE = BLOCKS.registerBlock("aether_amber_core", AmberCore::new,
            Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).strength(5, 12).lightLevel(s -> s.getValue(AmberCore.LIT) ? 14 : 4));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AmberCore.Lift>> LIFT =
            ENTITIES.register("aether_amber_core", () -> BlockEntityType.Builder.of(AmberCore.Lift::new, CORE.get()).build(null));

    static final DeferredItem<AmberOre.Raw> RAW = ITEMS.registerItem("raw_aether_amber", AmberOre.Raw::new);
    static final DeferredItem<AmberOre.Shard> SHARD = ITEMS.registerItem("aether_amber_shard", AmberOre.Shard::new);
    public static final DeferredItem<Item> INGOT = ITEMS.registerSimpleItem("aether_amber_ingot", new Item.Properties().fireResistant());
    private static final DeferredItem<Item> TEMPLATE = ITEMS.registerSimpleItem("aether_amber_upgrade_smithing_template");
    public static final DeferredItem<AetherBow> BOW = ITEMS.registerItem("aether_bow", AetherBow::new);
    public static final DeferredItem<RotwoodMandibleItem> MANDIBLE = ITEMS.registerItem("aether_mandible", RotwoodMandibleItem::aether);
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> MATERIAL = MATERIALS.register("aether_amber",
            id -> new ArmorMaterial(Map.of(Type.HELMET, 3, Type.CHESTPLATE, 8, Type.LEGGINGS, 6, Type.BOOTS, 3),
                    15, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(INGOT.get()),
                    List.of(new ArmorMaterial.Layer(id)), 3, 0.1F));
    public static final DeferredItem<ArmorItem> HELMET = armor(Type.HELMET);
    public static final DeferredItem<ArmorItem> CHEST = armor(Type.CHESTPLATE);
    static final DeferredItem<ArmorItem> LEGS = armor(Type.LEGGINGS);
    static final DeferredItem<ArmorItem> BOOTS = armor(Type.BOOTS);

    private AetherAmber() {}

    private static DeferredItem<ArmorItem> armor(Type type) {
        return ITEMS.registerItem("aether_amber_" + type.getName(), p -> new AmberArmor(MATERIAL, type,
                p.durability(type.getDurability(37)).fireResistant()));
    }

    static void register(IEventBus bus) {
        BLOCKS.getEntries().forEach(block -> ITEMS.registerSimpleBlockItem(block, new Item.Properties().fireResistant()));
        BLOCKS.register(bus);
        MATERIALS.register(bus);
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
