package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class AetherAmber {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);

    static final RegistryObject<AmberOre> ORE = BLOCKS.register("aether_amber_ore",
            () -> new AmberOre(Properties.copy(Blocks.ANCIENT_DEBRIS).lightLevel(s -> 5)));
    static final RegistryObject<AmberCore> CORE = BLOCKS.register("aether_amber_core",
            () -> new AmberCore(Properties.copy(Blocks.AMETHYST_BLOCK).strength(5, 12)
                    .lightLevel(s -> s.getValue(AmberCore.LIT) ? 14 : 4)));
    static final RegistryObject<BlockEntityType<AmberCore.Lift>> LIFT =
            ENTITIES.register("aether_amber_core", () -> BlockEntityType.Builder.of(AmberCore.Lift::new, CORE.get()).build(null));

    static final RegistryObject<AmberOre.Raw> RAW = ITEMS.register("raw_aether_amber", () -> new AmberOre.Raw(new Item.Properties()));
    static final RegistryObject<AmberOre.Shard> SHARD = ITEMS.register("aether_amber_shard", () -> new AmberOre.Shard(new Item.Properties()));
    public static final RegistryObject<Item> INGOT = ITEMS.register("aether_amber_ingot", () -> new Item(new Item.Properties().fireResistant()));
    private static final RegistryObject<Item> TEMPLATE = ITEMS.register("aether_amber_upgrade_smithing_template", () -> new Item(new Item.Properties()));
    public static final RegistryObject<AetherBow> BOW = ITEMS.register("aether_bow", () -> new AetherBow(new Item.Properties()));
    public static final RegistryObject<RotwoodMandibleItem> MANDIBLE = ITEMS.register("aether_mandible",
            () -> RotwoodMandibleItem.aether(new Item.Properties()));

    private static final Map<Type, Integer> BASE_DURABILITY = Map.of(
            Type.HELMET, 11, Type.CHESTPLATE, 16, Type.LEGGINGS, 15, Type.BOOTS, 13);
    private static final Map<Type, Integer> DEFENSE = Map.of(
            Type.HELMET, 3, Type.CHESTPLATE, 8, Type.LEGGINGS, 6, Type.BOOTS, 3);
    private static final ArmorMaterial MATERIAL = new ArmorMaterial() {
        @Override public int getDurabilityForType(Type type) { return BASE_DURABILITY.get(type) * 37; }
        @Override public int getDefenseForType(Type type) { return DEFENSE.get(type); }
        @Override public int getEnchantmentValue() { return 15; }
        @Override public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(INGOT.get()); }
        @Override public String getName() { return MOD_ID + ":aether_amber"; }
        @Override public float getToughness() { return 3.0F; }
        @Override public float getKnockbackResistance() { return 0.1F; }
    };

    public static final RegistryObject<ArmorItem> HELMET = armor(Type.HELMET);
    public static final RegistryObject<ArmorItem> CHEST = armor(Type.CHESTPLATE);
    static final RegistryObject<ArmorItem> LEGS = armor(Type.LEGGINGS);
    static final RegistryObject<ArmorItem> BOOTS = armor(Type.BOOTS);

    private AetherAmber() {}

    private static RegistryObject<ArmorItem> armor(Type type) {
        return ITEMS.register("aether_amber_" + type.getName(),
                () -> new AmberArmor(MATERIAL, type, new Item.Properties().fireResistant()));
    }

    static void register(IEventBus bus) {
        BLOCKS.getEntries().forEach(block -> ITEMS.register(block.getId().getPath(),
                () -> new BlockItem(block.get(), new Item.Properties().fireResistant())));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(AetherAmber::tabs);
        MinecraftForge.EVENT_BUS.addListener(AetherBow::onArrowJoin);
        MinecraftForge.EVENT_BUS.addListener(AetherBow::track);
        MinecraftForge.EVENT_BUS.addListener(AetherBow::hit);
        MinecraftForge.EVENT_BUS.addListener(AmberArmor::jump);
        MinecraftForge.EVENT_BUS.addListener(AmberArmor::fall);
        MinecraftForge.EVENT_BUS.addListener(AmberArmor::tick);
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
