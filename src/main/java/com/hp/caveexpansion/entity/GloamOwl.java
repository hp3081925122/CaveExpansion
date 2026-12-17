package com.hp.caveexpansion.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.world.level.GameRules;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class GloamOwl extends TamableAnimal {
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(GloamOwl.class, EntityDataSerializers.BYTE);
    public static final byte REST = 0, LISTEN = 1, SHAKE = 2, GUIDE = 3, CALL = 4, DIVE = 5, ESCAPE = 6, PREEN = 7;
    private static final int GUIDE_RANGE = 48;
    private int featherTicks = 12000 + random.nextInt(6001);
    private int cooldown, trust, timer, nextHunt, nextFlight, nextPath, attackDelay, hurtStamp, huntUntil;
    private BlockPos ore, destination;
    private Vec3 retreat;
    private float spread, oldSpread;
    private float diveAmount, oldDive;
    private float brakeAmount, oldBrake;
    private float groundedAmount = 1.0F, oldGrounded = 1.0F;
    private float glideAmount, oldGlide;
    private float bankAmount, oldBank;
    private float flapPhase, oldFlapPhase;
    private byte clientAction = REST, prevClientAction = REST;
    private int actionTicks, sincePrevAction = 999, preenStartTick;

    public GloamOwl(EntityType<? extends GloamOwl> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 24, false);
        nextFlight = 180 + random.nextInt(220);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FLYING_SPEED, 0.39).add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 40);
    }

    public static boolean canSpawn(EntityType<GloamOwl> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(FOREST) && level.getBlockState(pos.below()).is(LEAVES.get())
                && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        var navigation = new FlyingPathNavigation(this, level);
        navigation.setCanFloat(true);
        navigation.setCanOpenDoors(false);
        return navigation;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData group, CompoundTag tag) {
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group, tag);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) { return null; }

    @Override
    public boolean isFood(ItemStack stack) { return false; }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }

    @Override public int getMaxSpawnClusterSize() { return 2; }
    @Override public boolean removeWhenFarAway(double distance) {
        return !isTame() && distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }
    @Override protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}
    @Override protected SoundEvent getHurtSound(DamageSource source) { return ForestSounds.OWL_ALARM.get(); }
    @Override protected SoundEvent getDeathSound() { return ForestSounds.OWL_HOOT.get(); }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACTION, REST);
    }

    public byte action() { return entityData.get(ACTION); }
    public float spread(float partial) { return Mth.lerp(partial, oldSpread, spread); }
    public float dive(float partial) { return Mth.lerp(partial, oldDive, diveAmount); }
    public float brake(float partial) { return Mth.lerp(partial, oldBrake, brakeAmount); }
    public float grounded(float partial) { return Mth.lerp(partial, oldGrounded, groundedAmount); }
    public float glide(float partial) { return Mth.lerp(partial, oldGlide, glideAmount); }
    public float bank(float partial) { return Mth.lerp(partial, oldBank, bankAmount); }
    public float flapPhase(float partial) { return Mth.lerp(partial, oldFlapPhase, flapPhase); }
    public float actionAge(float partial) { return actionTicks + partial; }
    public float preenSide() { return ((getId() + preenStartTick / 40) & 1) == 0 ? 1.0F : -1.0F; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            byte cur = action();
            if (cur != clientAction) {
                prevClientAction = clientAction;
                sincePrevAction = 0;
                clientAction = cur;
                actionTicks = 0;
                if (cur == PREEN) preenStartTick = tickCount;
            } else {
                actionTicks++;
                if (sincePrevAction < 1000) sincePrevAction++;
            }

            oldSpread = spread;
            float target = onGround() ? 0 : cur == DIVE ? 0.36F : 1;
            spread = Mth.approach(spread, target, 0.16F);

            oldDive = diveAmount;
            diveAmount = Mth.approach(diveAmount, cur == DIVE ? 1.0F : 0.0F, cur == DIVE ? 0.38F : 0.22F);

            // 落枝时先伸爪抓稳叶面再收拢双翼，起飞时迅速脱离支撑态。
            oldGrounded = groundedAmount;
            groundedAmount = Mth.approach(groundedAmount, onGround() ? 1.0F : 0.0F, onGround() ? 0.36F : 0.45F);

            // 俯冲命中拉起、抵达矿点悬停或落枝减速时展开尾羽与仰身制动。
            oldBrake = brakeAmount;
            Vec3 motion = getDeltaMovement();
            double horizSpeed = motion.horizontalDistance();
            boolean pullUp = prevClientAction == DIVE && cur == REST && !onGround() && sincePrevAction < 14;
            boolean hoverEntry = cur == CALL && actionTicks < 10;
            boolean landingFlare = !onGround() && motion.y < -0.02 && horizSpeed < 0.16 && cur != DIVE;
            float brakeTarget = pullUp ? 1.0F : hoverEntry ? 0.75F : landingFlare ? 0.65F : 0.0F;
            brakeAmount = Mth.approach(brakeAmount, brakeTarget, brakeTarget > brakeAmount ? 0.30F : 0.14F);

            // 巡航途中间歇切入滑翔；逃生急拍、悬停鸣叫、起飞冲刺与爬升期保持连续拍翼。
            oldGlide = glideAmount;
            boolean powerFlap = (cur == ESCAPE && actionTicks < 38)
                    || cur == CALL
                    || (cur == GUIDE && actionTicks < 18)
                    || motion.y > 0.07
                    || spread < 0.75F;
            boolean cruiseGlide = !onGround() && !powerFlap && (cur == DIVE || ((tickCount + Math.abs(getId()) * 19) % 46) >= 28);
            glideAmount = Mth.approach(glideAmount, cruiseGlide ? 1.0F : 0.0F, 0.14F);

            oldBank = bankAmount;
            float yawDelta = Mth.wrapDegrees(yBodyRot - yBodyRotO);
            float bankTarget = onGround() ? 0.0F : Mth.clamp(yawDelta * 0.085F, -1.0F, 1.0F);
            bankAmount = Mth.approach(bankAmount, bankTarget, 0.20F);

            oldFlapPhase = flapPhase;
            float flapSpeed = (cur == ESCAPE && actionTicks < 38) ? 0.92F
                    : cur == CALL ? 0.76F
                    : (cur == GUIDE && actionTicks < 18) ? 0.84F : 0.68F;
            if (!onGround() || spread > 0.02F) {
                flapPhase += flapSpeed;
            }
        }
    }

    private void begin(byte action, int ticks) {
        entityData.set(ACTION, action);
        timer = ticks;
        destination = null;
        nextPath = 0;
        getNavigation().stop();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isTame() && !isOwnedBy(player)) return super.mobInteract(player, hand);
        if (stack.is(ForestMobs.MOTH_DUST.get())) {
            if (!level().isClientSide) {
                if (cooldown > 0) {
                    player.displayClientMessage(Component.translatable("message.caveexpansion.gloam_owl.cooldown",
                            (cooldown + 19) / 20), true);
                } else if (onGround() && getTarget() == null && (action() == REST || action() == PREEN)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    setOrderedToSit(false);
                    begin(LISTEN, 36);
                } else player.displayClientMessage(Component.translatable("message.caveexpansion.gloam_owl.wait"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if ((stack.is(Items.CHICKEN) || stack.is(Items.RABBIT)) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                heal(5);
                if (!isTame()) {
                    if (++trust >= 3 && !ForgeEventFactory.onAnimalTame(this, player)) {
                        tame(player);
                        setTarget(null);
                        level().broadcastEntityEvent(this, (byte) 7);
                    } else level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.isEmpty() && isOwnedBy(player) && action() != ESCAPE) {
            if (!level().isClientSide) {
                setOrderedToSit(!isOrderedToSit());
                setTarget(null);
                begin(REST, 0);
                player.displayClientMessage(Component.translatable(isOrderedToSit()
                        ? "message.caveexpansion.gloam_owl.stay" : "message.caveexpansion.gloam_owl.follow"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    // 每次听完只查询一次已加载区块的方块实体，无需逐格扫描洞顶。
    private BlockPos findOre(ServerLevel server) {
        BlockPos best = null;
        double distance = GUIDE_RANGE * GUIDE_RANGE;
        int cx = blockPosition().getX() >> 4, cz = blockPosition().getZ() >> 4;
        for (int x = cx - 3; x <= cx + 3; x++) for (int z = cz - 3; z <= cz + 3; z++) {
            var chunk = server.getChunkSource().getChunkNow(x, z);
            if (chunk == null) continue;
            for (BlockPos p : chunk.getBlockEntitiesPos()) {
                double d = distanceToSqr(Vec3.atCenterOf(p));
                if (d <= distance && chunk.getBlockState(p).getBlock() instanceof com.hp.caveexpansion.LifeEssenceOre) {
                    distance = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    private boolean clear(BlockPos p) {
        return level().isLoaded(p) && level().isEmptyBlock(p) && level().isEmptyBlock(p.above());
    }

    private BlockPos vantage() {
        // 保持在根部外侧，矿石即使被深板岩包住也不让鸮钻进方块。
        double best = Double.MAX_VALUE;
        BlockPos result = null;
        for (int y = 2; y <= 9; y++) for (int r = 2; r <= 6; r += 2) {
            for (var dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos p = ore.below(y).relative(dir, r);
                if (!clear(p) || !level().isEmptyBlock(p.below())) continue;
                double score = y * y + r * r + distanceToSqr(Vec3.atCenterOf(p)) * 0.035;
                if (score < best) {
                    best = score;
                    result = p;
                }
            }
        }
        return result;
    }

    private void flyTo(Vec3 point, double speed) {
        if (tickCount >= nextPath) {
            nextPath = tickCount + 15;
            getNavigation().moveTo(point.x, point.y, point.z, speed);
        }
        if (getNavigation().isDone() || distanceToSqr(point) < 4) {
            getMoveControl().setWantedPosition(point.x, point.y, point.z, speed);
        }
    }

    private void miss() {
        begin(SHAKE, 30);
        playSound(ForestSounds.OWL_HOOT.get(), 0.8F, 0.72F);
    }

    private void guide(ServerLevel server) {
        if (action() == LISTEN) {
            if (timer > 0) return;
            ore = findOre(server);
            if (ore == null) { miss(); return; }
            begin(GUIDE, 360);
            destination = vantage();
            if (destination == null) { miss(); return; }
            playSound(ForestSounds.OWL_CALL.get(), 1, 1.12F);
        }
        if (timer == 0 || !server.isLoaded(ore)
                || !(server.getBlockState(ore).getBlock() instanceof com.hp.caveexpansion.LifeEssenceOre)) {
            if (action() == CALL) begin(REST, 0);
            else miss();
            return;
        }
        Vec3 point = Vec3.atBottomCenterOf(destination);
        if (action() == GUIDE && distanceToSqr(point) < 2.25) {
            begin(CALL, 100);
            destination = BlockPos.containing(point);
            cooldown = 1200;
        }
        if (action() == CALL) {
            Vec3 target = Vec3.atCenterOf(ore);
            float yaw = (float) Math.toDegrees(Mth.atan2(target.z - getZ(), target.x - getX())) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 24));
            setYBodyRot(getYRot());
            getLookControl().setLookAt(target.x, target.y, target.z, 55, 80);
            if (timer % 30 == 10) playSound(ForestSounds.OWL_CALL.get(), 1.3F, 1);
            setDeltaMovement(point.subtract(position()).scale(0.18).add(0, 0.08, 0));
        } else flyTo(point, 1.08);
    }

    public void warnOfCollapse(BlockPos trunk) {
        Vec3 away = position().subtract(Vec3.atCenterOf(trunk)).multiply(1, 0, 1);
        if (away.lengthSqr() < 0.01) away = Vec3.directionFromRotation(0, getYRot());
        retreat = position().add(away.normalize().scale(16)).add(0, 5, 0);
        setOrderedToSit(false);
        setTarget(null);
        begin(ESCAPE, 58);
        playSound(ForestSounds.OWL_ALARM.get(), 2.4F, 1);
        setDeltaMovement(0, 0.42, 0);
    }

    private void hunt(ServerLevel server, LivingEntity prey) {
        if (tickCount > huntUntil || !prey.isAlive() || prey.level() != server
                || distanceToSqr(prey) > 900 || !canAttack(prey) || isOwnedBy(prey)) {
            setTarget(null);
            begin(REST, 0);
            return;
        }
        getLookControl().setLookAt(prey, 55, 65);
        Vec3 aim = prey.position().add(0, prey.getBbHeight() * 0.5, 0);
        Vec3 delta = aim.subtract(position().add(0, 0.45, 0));
        if (attackDelay > 0) {
            flyTo(aim.add(0, 3, 0), 1.05);
            return;
        }
        boolean visible = hasLineOfSight(prey);
        if (visible && delta.lengthSqr() < 2.56) {
            float amount = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * (action() == DIVE ? 1.5F : 1);
            prey.hurt(damageSources().mobAttack(this), amount);
            attackDelay = 32;
            begin(REST, 0);
            setDeltaMovement(0, 0.36, 0);
        } else if (visible && delta.lengthSqr() < 81 && (delta.y < -1.3 || action() == DIVE && timer > 0)) {
            if (action() != DIVE) begin(DIVE, 18);
            setDeltaMovement(delta.normalize().scale(0.67));
        } else {
            if (action() == DIVE) begin(REST, 0);
            flyTo(aim.add(0, visible ? 2.8 : 0.6, 0), 1.12);
        }
    }

    private void forage() {
        if (tickCount < nextHunt) return;
        nextHunt = tickCount + 45 + random.nextInt(35);
        double best = 16 * 16;
        LivingEntity choice = null;
        for (Mob m : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16),
                m -> m instanceof AnglerSpider || m instanceof Broodling || m instanceof VenomWeaver)) {
            if (!m.isAlive() || m instanceof VenomWeaver && random.nextInt(5) != 0) continue;
            double d = distanceToSqr(m);
            if (d < best && canAttack(m) && hasLineOfSight(m)) {
                best = d;
                choice = m;
            }
        }
        if (choice != null) {
            begin(REST, 0);
            setTarget(choice);
            huntUntil = tickCount + 200;
        }
    }

    private void perch() {
        if (destination != null) {
            Vec3 feet = Vec3.atBottomCenterOf(destination);
            if (timer == 0 || !clear(destination) || !level().getBlockState(destination.below()).is(LEAVES.get())
                    || distanceToSqr(feet) < 0.5) {
                begin(REST, 0);
                nextFlight = tickCount + 220 + random.nextInt(280);
            } else {
                flyTo(feet, 0.94);
                return;
            }
        }
        if (tickCount >= nextFlight) {
            nextFlight = tickCount + 100;
            for (int i = 0; i < 24; i++) {
                BlockPos column = blockPosition().offset(random.nextInt(25) - 12, 0, random.nextInt(25) - 12);
                if (!level().isLoaded(column)) continue;
                for (int dy = 7; dy >= -8; dy--) {
                    BlockPos p = column.above(dy);
                    if (!level().getBlockState(p.below()).is(LEAVES.get()) || !clear(p)
                            || distanceToSqr(Vec3.atCenterOf(p)) < 9) continue;
                    destination = p;
                    timer = 140;
                    nextPath = 0;
                    setDeltaMovement(0, 0.28, 0);
                    return;
                }
            }
        }
        if (onGround() && tickCount % 40 == 0 && random.nextInt(6) == 0) begin(PREEN, 40);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel server = (ServerLevel) level();
        if (timer > 0) timer--;
        if (attackDelay > 0) attackDelay--;
        if (cooldown > 0) cooldown--;
        if (--featherTicks <= 0) {
            featherTicks = 12000 + random.nextInt(6001);
            if (!isBaby() && server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) spawnAtLocation(ForestMobs.GLOAM_FEATHER.get());
        }
        if (action() == ESCAPE) {
            if (timer > 0) {
                if (timer == 46 || timer == 34) playSound(ForestSounds.OWL_ALARM.get(), 2.4F, 1.2F);
                flyTo(retreat, 1.28);
                return;
            }
            begin(REST, 0);
        }
        var attacker = getLastHurtByMob();
        if (attacker != null && attacker.isAlive() && getLastHurtByMobTimestamp() != hurtStamp
                && !isOwnedBy(attacker) && canAttack(attacker)) {
            hurtStamp = getLastHurtByMobTimestamp();
            begin(REST, 0);
            setOrderedToSit(false);
            setTarget(attacker);
            huntUntil = tickCount + 160;
        }
        if (action() == LISTEN || action() == GUIDE || action() == CALL) {
            guide(server);
            return;
        }
        if (action() == SHAKE || action() == PREEN) {
            if (timer > 0) return;
            begin(REST, 0);
        }
        if (isOrderedToSit()) return;
        var prey = getTarget();
        if (prey != null) {
            hunt(server, prey);
            return;
        }
        if (action() == DIVE) begin(REST, 0);
        if (isTame()) {
            var owner = getOwner();
            if (owner != null && owner.isAlive() && distanceToSqr(owner) > 16) {
                flyTo(owner.position().add(0, 1.4, 0), 1.15);
                return;
            }
            getNavigation().stop();
        } else perch();
        if (destination == null) {
            var watcher = level().getNearestPlayer(getX(), getY(), getZ(), 7, p -> !p.isSpectator());
            if (watcher != null) getLookControl().setLookAt(watcher, 35, 40);
            if (onGround() && tickCount % 180 == 0 && random.nextInt(3) == 0) playSound(ForestSounds.OWL_HOOT.get(), 0.65F, 1);
            forage();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("OwlMolt", featherTicks);
        tag.putInt("OwlTrust", trust);
        tag.putInt("OwlCooldown", cooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int molt = tag.getInt("OwlMolt");
        if (molt > 0) featherTicks = Math.min(18000, molt);
        trust = Mth.clamp(tag.getInt("OwlTrust"), 0, 3);
        cooldown = Mth.clamp(tag.getInt("OwlCooldown"), 0, 1200);
    }
}
