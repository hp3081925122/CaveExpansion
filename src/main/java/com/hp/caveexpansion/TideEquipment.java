package com.hp.caveexpansion;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class TideEquipment {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final String RECOVERY = MOD_ID + ".whalesong_recovery";
    static final Tier BRINE = new ForgeTier(3, 960, 8.0F, 2.5F, 15,
            BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(Saltworks.STEEL.get()));
    static final Tier SONG = new ForgeTier(4, 1960, 9.0F, 4.0F, 20,
            BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(Saltworks.SONG.get()));

    private record Metal(String id, Tier tier, int durability, Map<Type, Integer> defense,
                         SoundEvent equip, float toughness, float knockback) implements ArmorMaterial {
        @Override public int getDurabilityForType(Type type) {
            return durability * switch (type) {
                case HELMET -> 11;
                case CHESTPLATE -> 16;
                case LEGGINGS -> 15;
                case BOOTS -> 13;
            };
        }
        @Override public int getDefenseForType(Type type) { return defense.get(type); }
        @Override public int getEnchantmentValue() { return tier.getEnchantmentValue(); }
        @Override public SoundEvent getEquipSound() { return equip; }
        @Override public Ingredient getRepairIngredient() { return tier.getRepairIngredient(); }
        @Override public String getName() { return MOD_ID + ":" + id; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return knockback; }
    }

    private static final ArmorMaterial STEEL_ARMOR = new Metal("brine_steel", BRINE, 25,
            Map.of(Type.HELMET, 2, Type.CHESTPLATE, 7, Type.LEGGINGS, 6, Type.BOOTS, 3),
            SoundEvents.ARMOR_EQUIP_IRON, 1, 0.025F);
    private static final ArmorMaterial SONG_ARMOR = new Metal("whalesong", SONG, 38,
            Map.of(Type.HELMET, 3, Type.CHESTPLATE, 8, Type.LEGGINGS, 6, Type.BOOTS, 3),
            SoundEvents.ARMOR_EQUIP_DIAMOND, 3, 0.075F);

    public static final RegistryObject<SwordItem> CUTLASS = ITEMS.register("brine_steel_cutlass",
            () -> new SwordItem(BRINE, 3, -2.3F, new Item.Properties()));
    public static final RegistryObject<PickaxeItem> PICKAXE = ITEMS.register("brine_steel_pickaxe",
            () -> new PickaxeItem(BRINE, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<AxeItem> AXE = ITEMS.register("brine_steel_axe",
            () -> new AxeItem(BRINE, 5.5F, -3F, new Item.Properties()));
    public static final RegistryObject<ShovelItem> SHOVEL = ITEMS.register("brine_steel_shovel",
            () -> new ShovelItem(BRINE, 1.5F, -3F, new Item.Properties()));
    // 此版本锄头构造器只收整数，显式保留原有的 -2.5 攻击修正。
    public static final RegistryObject<HoeItem> HOE = ITEMS.register("brine_steel_hoe",
            () -> new HoeItem(BRINE, -2, 0, new Item.Properties()) {
                private final Multimap<Attribute, AttributeModifier> modifiers = ImmutableMultimap.of(
                        Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier",
                                getAttackDamage(), AttributeModifier.Operation.ADDITION),
                        Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier",
                                0, AttributeModifier.Operation.ADDITION));
                @Override public float getAttackDamage() { return BRINE.getAttackDamageBonus() - 2.5F; }
                @Override public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
                    return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
                }
            });
    public static final List<RegistryObject<ArmorItem>> STEEL = suit(false);
    public static final List<RegistryObject<ArmorItem>> WHALESONG = suit(true);
    public static final RegistryObject<SwordItem> RIPOSTE = ITEMS.register("whalesong_cutlass", () -> new Riposte(new Item.Properties()));
    public static final RegistryObject<SmithingTemplateItem> TEMPLATE = ITEMS.register("whalesong_upgrade_smithing_template",
            () -> new SmithingTemplateItem(
                    Component.translatable("item.caveexpansion.whalesong.applies").withStyle(ChatFormatting.BLUE),
                    Component.translatable("item.caveexpansion.whalesong_ingot").withStyle(ChatFormatting.BLUE),
                    Component.translatable("item.caveexpansion.whalesong_upgrade_smithing_template").withStyle(ChatFormatting.GRAY),
                    Component.translatable("item.caveexpansion.whalesong.base"),
                    Component.translatable("item.caveexpansion.whalesong.addition"),
                    List.of(new ResourceLocation("item/empty_armor_slot_helmet"),
                            new ResourceLocation("item/empty_armor_slot_chestplate"),
                            new ResourceLocation("item/empty_armor_slot_leggings"),
                            new ResourceLocation("item/empty_armor_slot_boots"),
                            new ResourceLocation("item/empty_slot_sword")),
                    List.of(new ResourceLocation("item/empty_slot_ingot"))));

    private TideEquipment() {}

    private static List<RegistryObject<ArmorItem>> suit(boolean song) {
        return List.of(piece(Type.HELMET, song), piece(Type.CHESTPLATE, song), piece(Type.LEGGINGS, song), piece(Type.BOOTS, song));
    }

    private static RegistryObject<ArmorItem> piece(Type type, boolean song) {
        return ITEMS.register((song ? "whalesong_" : "brine_steel_") + type.getName(),
            () -> new ArmorItem(song ? SONG_ARMOR : STEEL_ARMOR, type,
                        song ? new Item.Properties().fireResistant().rarity(Rarity.RARE) : new Item.Properties()) {
                    @Override
                    public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
                        super.appendHoverText(stack, context, lines, flag);
                        lines.add(Component.translatable("item.caveexpansion.brine_steel.set").withStyle(ChatFormatting.AQUA));
                        if (song) lines.add(Component.translatable("item.caveexpansion.whalesong.set").withStyle(ChatFormatting.GOLD));
                    }
                });
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(TideEquipment::tabs);
        MinecraftForge.EVENT_BUS.addListener(TideEquipment::defend);
        MinecraftForge.EVENT_BUS.addListener(TideEquipment::parry);
        MinecraftForge.EVENT_BUS.addListener(TideEquipment::breathe);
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

    private static void breathe(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.player instanceof ServerPlayer player && player.tickCount % 40 == 0 && player.isUnderWater()
                && !player.isSpectator() && full(player, false)) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 80, 0, true, false, false));
        }
    }

    private static void parry(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (player.isInvulnerableTo(source) || !player.isAlive() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (player.getUseItem().is(RIPOSTE.get()) && !source.is(DamageTypeTags.BYPASSES_SHIELD)) {
            var origin = source.getSourcePosition();
            if (origin != null && origin.subtract(player.position()).normalize().dot(player.getLookAngle()) > 0.15) {
                event.setCanceled(true);
                var blade = player.getUseItem();
                player.stopUsingItem();
                blade.hurtAndBreak(1, player, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 0));
                player.level().playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, player.getSoundSource(), 1, 1.35F);
                return;
            }
        }
    }

    private static void defend(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.BYPASSES_ARMOR) && full(player, false)) {
            event.setAmount(event.getAmount() * 0.7F);
        }
    }

    public static void afterDamage(ServerPlayer player, DamageSource source) {
        if (!player.isAlive()) return;
        SeaArsenal.ward(player, source);
        if (player.getHealth() > player.getMaxHealth() * 0.35F || !full(player, true)) return;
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
            super(SONG, 3, -2.3F, properties.fireResistant().rarity(Rarity.RARE));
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

        @Override public int getUseDuration(ItemStack stack) { return 8; }
        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BLOCK; }

        @Override
        public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(Component.translatable("item.caveexpansion.whalesong_cutlass.use").withStyle(ChatFormatting.AQUA));
        }
    }
}
