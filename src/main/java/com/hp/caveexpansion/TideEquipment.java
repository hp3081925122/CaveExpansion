package com.hp.caveexpansion;

import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class TideEquipment {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<ArmorMaterial> METALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD_ID);
    private static final String RECOVERY = MOD_ID + ".whalesong_recovery";
    private static final Tier BRINE = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 960, 8.0F, 2.5F,
            15, () -> Ingredient.of(Saltworks.STEEL.get()));
    private static final Tier SONG = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1960, 9.0F, 4.0F,
            20, () -> Ingredient.of(Saltworks.SONG.get()));
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> STEEL_ARMOR = METALS.register("brine_steel",
            id -> new ArmorMaterial(Map.of(Type.HELMET, 2, Type.CHESTPLATE, 7, Type.LEGGINGS, 6, Type.BOOTS, 3),
                    15, SoundEvents.ARMOR_EQUIP_IRON, () -> Ingredient.of(Saltworks.STEEL.get()),
                    List.of(new ArmorMaterial.Layer(id)), 1, 0.025F));
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> SONG_ARMOR = METALS.register("whalesong",
            id -> new ArmorMaterial(Map.of(Type.HELMET, 3, Type.CHESTPLATE, 8, Type.LEGGINGS, 6, Type.BOOTS, 3),
                    20, SoundEvents.ARMOR_EQUIP_DIAMOND, () -> Ingredient.of(Saltworks.SONG.get()),
                    List.of(new ArmorMaterial.Layer(id)), 3, 0.075F));

    public static final DeferredItem<SwordItem> CUTLASS = ITEMS.registerItem("brine_steel_cutlass",
            p -> new SwordItem(BRINE, p.attributes(SwordItem.createAttributes(BRINE, 3, -2.3F))));
    public static final DeferredItem<PickaxeItem> PICKAXE = ITEMS.registerItem("brine_steel_pickaxe",
            p -> new PickaxeItem(BRINE, p.attributes(PickaxeItem.createAttributes(BRINE, 1, -2.8F))));
    public static final DeferredItem<AxeItem> AXE = ITEMS.registerItem("brine_steel_axe",
            p -> new AxeItem(BRINE, p.attributes(AxeItem.createAttributes(BRINE, 5.5F, -3F))));
    public static final DeferredItem<ShovelItem> SHOVEL = ITEMS.registerItem("brine_steel_shovel",
            p -> new ShovelItem(BRINE, p.attributes(ShovelItem.createAttributes(BRINE, 1.5F, -3F))));
    public static final DeferredItem<HoeItem> HOE = ITEMS.registerItem("brine_steel_hoe",
            p -> new HoeItem(BRINE, p.attributes(HoeItem.createAttributes(BRINE, -2.5F, 0))));
    public static final List<DeferredItem<ArmorItem>> STEEL = suit(false);
    public static final List<DeferredItem<ArmorItem>> WHALESONG = suit(true);
    public static final DeferredItem<SwordItem> RIPOSTE = ITEMS.registerItem("whalesong_cutlass", Riposte::new);
    public static final DeferredItem<SmithingTemplateItem> TEMPLATE = ITEMS.register("whalesong_upgrade_smithing_template",
            () -> new SmithingTemplateItem(
                    Component.translatable("item.caveexpansion.whalesong.applies").withStyle(ChatFormatting.BLUE),
                    Component.translatable("item.caveexpansion.whalesong_ingot").withStyle(ChatFormatting.BLUE),
                    Component.translatable("item.caveexpansion.whalesong_upgrade_smithing_template").withStyle(ChatFormatting.GRAY),
                    Component.translatable("item.caveexpansion.whalesong.base"),
                    Component.translatable("item.caveexpansion.whalesong.addition"),
                    List.of(ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
                            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
                            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
                            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots"),
                            ResourceLocation.withDefaultNamespace("item/empty_slot_sword")),
                    List.of(ResourceLocation.withDefaultNamespace("item/empty_slot_ingot"))));

    private TideEquipment() {}

    private static List<DeferredItem<ArmorItem>> suit(boolean song) {
        return List.of(piece(Type.HELMET, song), piece(Type.CHESTPLATE, song), piece(Type.LEGGINGS, song), piece(Type.BOOTS, song));
    }

    private static DeferredItem<ArmorItem> piece(Type type, boolean song) {
        return ITEMS.registerItem((song ? "whalesong_" : "brine_steel_") + type.getName(),
                p -> new ArmorItem(song ? SONG_ARMOR : STEEL_ARMOR, type,
                        (song ? p.fireResistant().rarity(Rarity.RARE) : p).durability(type.getDurability(song ? 38 : 25))) {
                    @Override
                    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
                        super.appendHoverText(stack, context, lines, flag);
                        lines.add(Component.translatable("item.caveexpansion.brine_steel.set").withStyle(ChatFormatting.AQUA));
                        if (song) lines.add(Component.translatable("item.caveexpansion.whalesong.set").withStyle(ChatFormatting.GOLD));
                    }
                });
    }

    static void register(IEventBus bus) {
        METALS.register(bus);
        ITEMS.register(bus);
        bus.addListener(TideEquipment::tabs);
        NeoForge.EVENT_BUS.addListener(TideEquipment::defend);
        NeoForge.EVENT_BUS.addListener(TideEquipment::recover);
        NeoForge.EVENT_BUS.addListener(TideEquipment::breathe);
    }

    static void addToTab(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(CUTLASS.get());
            event.accept(AXE.get());
            STEEL.forEach(item -> event.accept(item.get()));
            event.accept(RIPOSTE.get());
            WHALESONG.forEach(item -> event.accept(item.get()));
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PICKAXE.get());
            event.accept(AXE.get());
            event.accept(SHOVEL.get());
            event.accept(HOE.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(TEMPLATE.get());
    }

    // 逐件锻造时保留盐钢的整套效果。
    private static boolean full(LivingEntity entity, boolean song) {
        return wearing(entity, EquipmentSlot.HEAD, 0, song) && wearing(entity, EquipmentSlot.CHEST, 1, song)
                && wearing(entity, EquipmentSlot.LEGS, 2, song) && wearing(entity, EquipmentSlot.FEET, 3, song);
    }

    private static boolean wearing(LivingEntity entity, EquipmentSlot slot, int index, boolean song) {
        var worn = entity.getItemBySlot(slot);
        return worn.is(WHALESONG.get(index).get()) || !song && worn.is(STEEL.get(index).get());
    }

    private static void breathe(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 40 == 0 && player.isUnderWater()
                && !player.isSpectator() && full(player, false)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false, false));
        }
    }

    private static void defend(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (player.getUseItem().is(RIPOSTE.get()) && !source.is(DamageTypeTags.BYPASSES_SHIELD)) {
            var origin = source.getSourcePosition();
            if (origin != null && origin.subtract(player.position()).normalize().dot(player.getLookAngle()) > 0.15) {
                event.setCanceled(true);
                var blade = player.getUseItem();
                player.stopUsingItem();
                blade.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0));
                player.level().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, player.getSoundSource(), 1, 1.35F);
                return;
            }
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.BYPASSES_ARMOR) && full(player, false)) {
            event.setAmount(event.getAmount() * 0.7F);
        }
    }

    private static void recover(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0 || !player.isAlive()
                || player.getHealth() > player.getMaxHealth() * 0.35F || !full(player, true)) return;
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (data.getLong(RECOVERY) > now) return;
        data.putLong(RECOVERY, now + 900);
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
        player.level().playSound(null, player.blockPosition(), SoundEvents.CONDUIT_ACTIVATE, player.getSoundSource(), 1, 0.75F);
    }

    private static final class Riposte extends SwordItem {
        Riposte(Properties properties) {
            super(SONG, properties.fireResistant().rarity(Rarity.RARE).attributes(SwordItem.createAttributes(SONG, 3, -2.3F)));
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
                return InteractionResultHolder.fail(stack);
            }
            player.startUsingItem(hand);
            if (!level.isClientSide) player.getCooldowns().addCooldown(this, 30);
            return InteractionResultHolder.consume(stack);
        }

        @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 8; }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BLOCK; }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(Component.translatable("item.caveexpansion.whalesong_cutlass.use").withStyle(ChatFormatting.AQUA));
        }
    }
}
