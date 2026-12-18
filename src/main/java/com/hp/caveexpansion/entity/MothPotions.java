package com.hp.caveexpansion.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class MothPotions {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST = BUILDER
            .comment("树人之心不能永久保留的药效 ID。正常喂药仍然生效。",
                    "Effect IDs that a Treant Heart cannot make permanent. Feeding potions still works.")
            .defineListAllowEmpty("permanentEffectBlacklist", List.of("minecraft:instant_health"),
                    () -> "minecraft:instant_health", value -> value instanceof String id && id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"));
    public static final ModConfigSpec SPEC = BUILDER.build();

    // 记录直接喂下的药效实例、等级和到期刻，排除信标、指令及被其他来源覆盖的效果。
    private record Dose(MobEffectInstance effect, int amplifier, int expires) {
        boolean active(GiantStarMoth moth) {
            return moth.getEffect(effect.getEffect()) == effect && effect.getAmplifier() == amplifier
                    && !effect.isInfiniteDuration() && effect.getDuration() > 0
                    && moth.tickCount + effect.getDuration() <= expires + 1;
        }
    }

    private final Map<String, Dose> doses = new HashMap<>();

    static boolean isPotion(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
    }

    private static String id(MobEffectInstance effect) {
        return BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value()).toString();
    }

    private void remember(GiantStarMoth moth, MobEffectInstance effect) {
        doses.put(id(effect), new Dose(effect, effect.getAmplifier(), moth.tickCount + effect.getDuration()));
    }

    boolean drink(GiantStarMoth moth, Player player, ItemStack stack) {
        List<MobEffectInstance> effects = new ArrayList<>();
        stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).forEachEffect(effects::add,
                stack.getOrDefault(DataComponents.POTION_DURATION_SCALE, 1.0F));
        boolean applied = false;
        for (var effect : effects) {
            var type = effect.getEffect().value();
            if (type.isInstantenous()) {
                if (effect.getEffect() == MobEffects.INSTANT_HEALTH && moth.getHealth() >= moth.getMaxHealth()) continue;
                type.applyInstantenousEffect((ServerLevel) moth.level(), player, player, moth, effect.getAmplifier(), 1.0);
                applied = true;
            } else if (moth.addEffect(new MobEffectInstance(effect), player)) {
                applied = true;
                var active = moth.getEffect(effect.getEffect());
                if (type.isBeneficial() && active != null && !active.isInfiniteDuration()
                        && active.getAmplifier() == effect.getAmplifier() && active.getDuration() == effect.getDuration()) {
                    remember(moth, active);
                }
            }
        }
        return applied;
    }

    boolean preserve(GiantStarMoth moth, Player player) {
        boolean preserved = false;
        doses.values().removeIf(dose -> !dose.active(moth));
        for (var entry : doses.entrySet()) {
            if (BLACKLIST.get().contains(entry.getKey())) continue;
            var effect = entry.getValue().effect();
            if (moth.addEffect(new MobEffectInstance(effect.getEffect(), MobEffectInstance.INFINITE_DURATION,
                    effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()), player)) {
                preserved = true;
            }
        }
        return preserved;
    }

    void save(GiantStarMoth moth, ValueOutput tag) {
        doses.forEach((key, dose) -> {
            if (dose.active(moth)) tag.putBoolean("MothPotion." + key, true);
        });
    }

    void load(GiantStarMoth moth, ValueInput tag) {
        doses.clear();
        for (var effect : moth.getActiveEffects()) {
            var type = effect.getEffect().value();
            if (tag.getBooleanOr("MothPotion." + id(effect), false) && type.isBeneficial()
                    && !type.isInstantenous() && !effect.isInfiniteDuration()) remember(moth, effect);
        }
    }
}
