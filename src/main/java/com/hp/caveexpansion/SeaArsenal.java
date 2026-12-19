package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.TidalCast;
import com.hp.caveexpansion.entity.TidalCast.Technique;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class SeaArsenal {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<SwordItem> ANCHOR = ITEMS.register("boarding_anchor",
            () -> new Weapon(TideEquipment.BRINE, Technique.HOOK, 4, -2.65F, new Item.Properties().rarity(Rarity.UNCOMMON)));
    static final RegistryObject<SwordItem> MAUL = ITEMS.register("bell_maul",
            () -> new Weapon(TideEquipment.SONG, Technique.BELL, 5, -3.04F, new Item.Properties().rarity(Rarity.RARE).fireResistant()));
    static final RegistryObject<SwordItem> BLADE = ITEMS.register("last_tide",
            () -> new Weapon(TideEquipment.SONG, Technique.WHALE, 5, -2.72F, new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final RegistryObject<Item> CHARM = ITEMS.register("reef_charm",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)) {
        @Override public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable(getDescriptionId() + ".ward").withStyle(ChatFormatting.GRAY));
        }
    });
    public static final RegistryObject<Item> LAMP = ITEMS.register("fog_lamp", () -> new Lamp(new Item.Properties()));
    public static final RegistryObject<Item> SEXTANT = ITEMS.register("star_sextant", () -> new StarSextant(new Item.Properties()));

    private SeaArsenal() {}

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((FMLCommonSetupEvent setup) -> setup.enqueueWork(() -> CuriosApi.registerCurio(CHARM.get(), new ReefGuard())));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.COMBAT) {
                event.accept(ANCHOR.get());
                event.accept(MAUL.get());
                event.accept(BLADE.get());
                event.accept(CHARM.get());
            } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(LAMP.get());
                event.accept(SEXTANT.get());
            }
        });
    }

    static void addToTab(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static final class Weapon extends SwordItem {
        private final Technique technique;

        Weapon(Tier tier, Technique technique, int damage, float speed, Properties properties) {
            super(tier, damage, speed, properties);
            this.technique = technique;
        }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.getCooldowns().isOnCooldown(this)
                    || !player.isShiftKeyDown() && player.getOffhandItem().canPerformAction(ToolActions.SHIELD_BLOCK)) {
                return InteractionResultHolder.pass(stack);
            }
            if (player instanceof ServerPlayer server) {
                if (!TidalCast.launch(server, technique, stack)) return InteractionResultHolder.fail(stack);
                server.getCooldowns().addCooldown(this, technique.cooldown);
                server.resetAttackStrengthTicker();
                server.awardStat(Stats.ITEM_USED.get(this));
                stack.hurtAndBreak(2, server, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use", technique.range).withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("item.caveexpansion.tidal_cast.stats",
                    Math.round(technique.factor * 100), technique.cooldown / 20).withStyle(ChatFormatting.GRAY));
        }
    }

    private static final class Lamp extends Item {
        Lamp(Properties properties) { super(properties.durability(128).rarity(Rarity.UNCOMMON)); }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
            if (level instanceof ServerLevel server) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 700, 0, false, false, true));
                for (Mob mob : server.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(20),
                        m -> m instanceof Enemy && m.isAlive() && !player.isAlliedTo(m) && player.distanceToSqr(m) <= 400)) {
                    mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160), player);
                }
                server.sendParticles(ParticleTypes.GLOW, player.getX(), player.getEyeY(), player.getZ(), 24, 1.1, 0.8, 1.1, 0.06);
                server.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, player.getSoundSource(), 1, 1.4F);
                player.getCooldowns().addCooldown(this, 500);
                player.awardStat(Stats.ITEM_USED.get(this));
                stack.hurtAndBreak(1, player, e -> e.broadcastBreakEvent(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable(getDescriptionId() + ".light").withStyle(ChatFormatting.GRAY));
        }
    }

    private static final class ReefGuard implements ICurioItem {
        @Override public boolean canEquipFromUse(SlotContext slot, ItemStack stack) { return true; }
        @Override public boolean canEquip(SlotContext slot, ItemStack stack) {
            if (slot.cosmetic()) return true;
            var inventory = CuriosApi.getCuriosInventory(slot.entity()).orElse(null);
            if (inventory == null) return true;
            return inventory.findCurios(CHARM.get()).stream().noneMatch(found -> {
                var other = found.slotContext();
                return !other.cosmetic() && !(other.identifier().equals(slot.identifier()) && other.index() == slot.index());
            });
        }
    }

    static void ward(ServerPlayer player, DamageSource source) {
        if (!(source.getDirectEntity() instanceof Mob mob) || !mob.isAlive()
                || player.isAlliedTo(mob) || player.getCooldowns().isOnCooldown(CHARM.get())) return;
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return;
        for (var found : inventory.findCurios(CHARM.get())) {
            var slot = found.slotContext();
            var slots = inventory.getStacksHandler(slot.identifier()).orElse(null);
            if (slot.cosmetic() || slots == null || slot.index() < 0 || slot.index() >= slots.getSlots()
                    || !slots.getStacks().getStackInSlot(slot.index()).is(CHARM.get())) continue;
            player.getCooldowns().addCooldown(CHARM.get(), 320);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), player);
            player.level().playSound(null, player.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, player.getSoundSource(), 0.84F, 0.82F);
            return;
        }
    }
}
