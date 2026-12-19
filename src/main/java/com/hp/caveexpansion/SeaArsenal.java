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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class SeaArsenal {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredItem<SwordItem> ANCHOR = ITEMS.registerItem("boarding_anchor",
            p -> new Weapon(TideEquipment.BRINE, Technique.HOOK, 4, -2.65F, p.rarity(Rarity.UNCOMMON)));
    static final DeferredItem<SwordItem> MAUL = ITEMS.registerItem("bell_maul",
            p -> new Weapon(TideEquipment.SONG, Technique.BELL, 5, -3.04F, p.rarity(Rarity.RARE).fireResistant()));
    static final DeferredItem<SwordItem> BLADE = ITEMS.registerItem("last_tide",
            p -> new Weapon(TideEquipment.SONG, Technique.WHALE, 5, -2.72F, p.rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> CHARM = ITEMS.registerItem("reef_charm", p -> new Item(p.stacksTo(1).rarity(Rarity.RARE)) {
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable(getDescriptionId() + ".ward").withStyle(ChatFormatting.GRAY));
        }
    });
    public static final DeferredItem<Item> LAMP = ITEMS.registerItem("fog_lamp", Lamp::new);
    public static final DeferredItem<Item> SEXTANT = ITEMS.registerItem("star_sextant", StarSextant::new);

    private SeaArsenal() {}

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener((FMLCommonSetupEvent setup) -> setup.enqueueWork(() -> CuriosApi.registerCurio(CHARM.get(), new ReefGuard())));
        NeoForge.EVENT_BUS.addListener(SeaArsenal::ward);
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
            super(tier, properties.attributes(SwordItem.createAttributes(tier, damage, speed)));
            this.technique = technique;
        }

        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.getCooldowns().isOnCooldown(this)
                    || !player.isShiftKeyDown() && player.getOffhandItem().canPerformAction(ItemAbilities.SHIELD_BLOCK)) {
                return InteractionResultHolder.pass(stack);
            }
            if (player instanceof ServerPlayer server) {
                if (!TidalCast.launch(server, technique, stack)) return InteractionResultHolder.fail(stack);
                server.getCooldowns().addCooldown(this, technique.cooldown);
                server.resetAttackStrengthTicker();
                server.awardStat(Stats.ITEM_USED.get(this));
                stack.hurtAndBreak(2, server, EquipmentSlot.MAINHAND);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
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
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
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

    private static void ward(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0 || !player.isAlive()
                || !(event.getSource().getDirectEntity() instanceof Mob mob) || !mob.isAlive()
                || player.isAlliedTo(mob) || player.getCooldowns().isOnCooldown(CHARM.get())) return;
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return;
        for (var found : inventory.findCurios(CHARM.get())) {
            var slot = found.slotContext();
            if (slot.cosmetic() || !inventory.isSlotActive(slot.identifier(), slot.index())) continue;
            player.getCooldowns().addCooldown(CHARM.get(), 320);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), player);
            player.level().playSound(null, player.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, player.getSoundSource(), 0.84F, 0.82F);
            return;
        }
    }
}
