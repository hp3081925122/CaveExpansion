package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Broodling extends Spider {
    private ForestBroodmother mother;
    private Player intruder;

    public Broodling(EntityType<? extends Broodling> type, Level level) {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Spider.createAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    void bind(ForestBroodmother owner, Vec3 at) {
        mother = owner;
        moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
    }

    public void hatch(Player attacker, Vec3 at) {
        intruder = attacker;
        moveTo(at.x, at.y, at.z, attacker.getYRot(), 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.12, true));
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        return !(source.getEntity() instanceof MosskinArcher) && super.hurt(source, damage);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public void tick() {
        if (!level().isClientSide) {
            // 卵囊幼蛛独立追击破囊者，不占用巢母的召唤名额。
            if (intruder != null) {
                if (!intruder.isAlive() || intruder.level() != level() || tickCount >= 400
                        || distanceToSqr(intruder) > 48 * 48) {
                    discard();
                    return;
                }
                var target = intruder.isCreative() || intruder.isSpectator() ? null : intruder;
                if (getTarget() != target) setTarget(target);
            } else {
                if (mother == null || !mother.isAlive() || mother.level() != level()
                        || tickCount >= 400 || distanceToSqr(mother) > 30 * 30) {
                    discard();
                    return;
                }
                var focus = mother.getTarget();
                if (!(focus instanceof Player player) || !mother.opponent(player)) focus = null;
                if (focus != getTarget()) setTarget(focus);
            }
        }
        super.tick();
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.36F;
    }
}
