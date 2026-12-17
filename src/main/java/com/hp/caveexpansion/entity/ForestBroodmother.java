package com.hp.caveexpansion.entity;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.slf4j.Logger;

public final class ForestBroodmother extends Monster {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int BAR_RANGE = 32;
    public static final byte IDLE = 0, EMERGE = 1, SWEEP = 2, WEAVE = 3, CALL = 4, MOLT = 5;
    public static final byte QUAKE = 6, RAZOR = 7, FALL = 8;
    public static final int INTRO = 72, STRIKE = 9, SPIN = 13;
    public static final int SLAM = 15, RELEASE = 13, IMPACT = 21, WAVE_TICKS = 13, BLADE_TICKS = 12;
    public static final float WAVE_RANGE = 10, WAVE_WIDTH = 0.59F, BLADE_RANGE = 13, LANE = 0.84F,
            FAN_ANGLE = 29, DROP_RADIUS = 1.95F, DROP_SPACING = 4.25F, REACH = 4, SWEEP_ANGLE = 75;
    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(ForestBroodmother.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(ForestBroodmother.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Byte> PHASE =
            SynchedEntityData.defineId(ForestBroodmother.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> HEADING =
            SynchedEntityData.defineId(ForestBroodmother.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<BlockPos> MARK =
            SynchedEntityData.defineId(ForestBroodmother.class, EntityDataSerializers.BLOCK_POS);
    private final ServerBossEvent bar = new ServerBossEvent(net.minecraft.util.Mth.createInsecureUUID(this.random), getDisplayName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    // 血条观众可以包含创造、旁观玩家，伤害与救援奖励只使用参战名单。
    private final Set<ServerPlayer> tracking = new HashSet<>();
    private final List<ServerPlayer> participants = new ArrayList<>();
    private final List<Broodling> swarm = new ArrayList<>();
    private final List<MosskinArcher> archers = new ArrayList<>();
    private final List<BroodWeb> webs = new ArrayList<>();
    private BlockPos home;
    private boolean configured, bound, rejected;
    private final Set<UUID> struck = new HashSet<>();
    private int nextWeb, nextCall, nextSwing, nextSpecial, rotation;
    private float aim;

    public ForestBroodmother(EntityType<? extends ForestBroodmother> type, Level level) {
        super(type, level);
        xpReward = 65;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 300)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.MOVEMENT_SPEED, 0.255)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 6)
                .add(Attributes.ATTACK_KNOCKBACK, 0).add(Attributes.KNOCKBACK_RESISTANCE, 0.85);
    }

    public static void awaken(ServerLevel level, BlockPos anchor, ServerPlayer player) {
        if (!BroodConfig.ENABLED.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || !eligible(player, anchor, 13) || !level.isPositionEntityTicking(anchor)
                || !level.isAreaLoaded(anchor, 3)) return;
        var nests = BroodNests.get(level);
        if (nests.occupied(anchor)) return;
        var boss = ForestMobs.BROODMOTHER.get().create(level, EntitySpawnReason.STRUCTURE);
        if (boss == null) return;
        boss.home = anchor;
        boss.bound = true;
        boss.snapTo(anchor, 0, 0);
        if (!level.noCollision(boss) || !boss.hasLineOfSight(player)) return;
        boss.face(player);
        EventHooks.finalizeMobSpawn(boss, level, level.getCurrentDifficultyAt(anchor), EntitySpawnReason.STRUCTURE, null);
        if (nests.claim(anchor, boss.getUUID()) && !level.addFreshEntity(boss)) {
            nests.finish(anchor, boss.getUUID(), false);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACTION, IDLE);
        data.define(START, 0L);
        data.define(PHASE, (byte) 1);
        data.define(HEADING, 0F);
        data.define(MARK, BlockPos.ZERO);
    }

    public byte action() {
        return entityData.get(ACTION);
    }

    public int phase() {
        return entityData.get(PHASE);
    }

    public float elapsed(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START)) + partial;
    }

    private void begin(byte state) {
        getNavigation().stop();
        struck.clear();
        entityData.set(HEADING, aim);
        entityData.set(START, level().getGameTime());
        entityData.set(ACTION, state);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!(level() instanceof ServerLevel server)) return;
        if (home == null) home = blockPosition();
        if (bound && !BroodNests.get(server).claim(home, getUUID())) {
            rejected = true;
            return;
        }
        if (configured) return;
        float fraction = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BroodConfig.HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(BroodConfig.ATTACK.get());
        setHealth(fraction * getMaxHealth());
        configured = true;
        aim = getYRot();
        begin(EMERGE);
        playSound(SoundEvents.BONE_BLOCK_BREAK, 1.5F, 0.52F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (home != null) output.putLong("BroodHome", home.asLong());
        output.putBoolean("NestBound", bound);
        output.putBoolean("BroodConfigured", configured);
        output.putInt("BroodPhase", phase());
        output.putInt("NextWeb", Math.max(0, nextWeb - tickCount));
        output.putInt("NextCall", Math.max(0, nextCall - tickCount));
        output.putInt("NextSpecial", Math.max(0, nextSpecial - tickCount));
        output.putInt("BroodRotation", rotation);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        home = input.getLong("BroodHome").map(BlockPos::of).orElse(null);
        bound = home != null && input.getBooleanOr("NestBound", false);
        configured = input.getBooleanOr("BroodConfigured", false);
        entityData.set(PHASE, (byte) Mth.clamp(input.getIntOr("BroodPhase", 1), 1, 3));
        nextWeb = tickCount + input.getIntOr("NextWeb", 0);
        nextCall = tickCount + input.getIntOr("NextCall", 0);
        nextSpecial = tickCount + input.getIntOr("NextSpecial", 0);
        rotation = Mth.clamp(input.getIntOr("BroodRotation", 0), 0, 2);
        aim = getYRot();
    }

    private static boolean eligible(Player player, BlockPos center, int radius) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator()
                && Math.abs(player.getY() - center.getY()) < 6
                && center.closerToCenterThan(player.position(), radius);
    }

    boolean opponent(Player player) {
        return player.level() == level() && eligible(player, home, 16) && canAttack(player) && !isAlliedTo(player);
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (action() == EMERGE
                || source.getEntity() instanceof Broodling || source.getEntity() instanceof MosskinArcher
                || source.getEntity() instanceof Player player && bound && !opponent(player))) return false;
        return super.hurtServer(level, source, damage);
    }

    private void face(Player target) {
        aim = (float) Mth.atan2(getX() - target.getX(), target.getZ() - getZ()) * Mth.RAD_TO_DEG;
        lockFacing();
    }

    private void lockFacing() {
        setYRot(aim);
        setYBodyRot(aim);
        setYHeadRot(aim);
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && action() != IDLE) {
            lockFacing();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.travel(Vec3.ZERO);
        } else super.travel(input);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        tracking.add(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        tracking.remove(player);
        participants.remove(player);
        bar.removePlayer(player);
    }

    private void updateBossBar() {
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        bar.setColor(phase() == 3 ? BossEvent.BossBarColor.RED
                : phase() == 2 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE);
        if (tickCount % 5 != 1) return;
        bar.setName(getDisplayName());
        for (var viewer : tracking) {
            boolean visible = viewer.level() == level() && viewer.isAlive()
                    && (distanceToSqr(viewer) <= BAR_RANGE * BAR_RANGE || participants.contains(viewer));
            if (visible == bar.getPlayers().contains(viewer)) continue;
            if (visible) bar.addPlayer(viewer);
            else bar.removePlayer(viewer);
            LOGGER.debug("Broodmother {} boss bar visible={} player={} creative={} spectator={} noAI={}",
                    getId(), visible, viewer.getUUID(), viewer.isCreative(), viewer.isSpectator(), isNoAi());
        }
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && (rejected || !BroodConfig.ENABLED.get())) {
            discard();
            return;
        }
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (action() == EMERGE) {
            int time = (int) elapsed(0);
            if (time == 15) playSound(SoundEvents.WOOL_BREAK, 1.5F, 0.63F);
            if (time == 34) playSound(ForestSounds.BROODMOTHER_EMERGE.get(), 1.2F, 1);
            if (time >= INTRO) {
                begin(IDLE);
                nextWeb = tickCount + 12;
                nextSwing = tickCount + 6;
                nextSpecial = tickCount + 48;
            }
        }
        if (isNoAi()) {
            clearBattle();
        } else if (tickCount % 5 == 1) {
            participants.clear();
            ServerPlayer nearest = null;
            double best = Double.MAX_VALUE;
            for (var player : server.getEntitiesOfClass(ServerPlayer.class, new AABB(home).inflate(16, 6, 16))) {
                if (!opponent(player)) continue;
                participants.add(player);
                double distance = distanceToSqr(player) + (hasLineOfSight(player) ? 0 : 1024);
                if (distance < best) {
                    best = distance;
                    nearest = player;
                }
            }
            if (getTarget() != nearest) setTarget(nearest);
            if (nearest == null) clearBattle();
        }
        updateBossBar();
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        if (action() == EMERGE) return;
        swarm.removeIf(Entity::isRemoved);
        archers.removeIf(Entity::isRemoved);
        webs.removeIf(Entity::isRemoved);
        if (!(getTarget() instanceof ServerPlayer target) || !opponent(target)) {
            if (action() != IDLE) begin(IDLE);
            if (!home.closerToCenterThan(position(), 2) && tickCount % 20 == 0) {
                getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1);
            }
            return;
        }
        if (!home.closerToCenterThan(position(), 14)) {
            getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.1);
            if (action() != IDLE) begin(IDLE);
            return;
        }
        if (action() != IDLE) {
            advance(server, (int) elapsed(0));
            return;
        }
        float ratio = getHealth() / getMaxHealth();
        if ((phase() == 1 && ratio <= 0.5F) || (phase() == 2 && ratio <= 0.25F)) {
            entityData.set(PHASE, (byte) (phase() + 1));
            rotation = phase() - 1;
            begin(MOLT);
            playSound(ForestSounds.BROODMOTHER_MOLT.get(), 1.2F, 1);
            return;
        }
        if (phase() > 1 && tickCount >= nextCall && swarm.size() < BroodConfig.LIMIT.get()) {
            begin(CALL);
            playSound(ForestSounds.BROODMOTHER_CALL.get(), 0.95F, 1);
            return;
        }
        boolean visible = hasLineOfSight(target);
        if (visible && tickCount >= nextSpecial) {
            face(target);
            byte skill = (byte) (QUAKE + rotation % phase());
            rotation = (rotation + 1) % phase();
            if (skill == FALL) {
                BlockPos mark = target.blockPosition();
                for (int i = 0; i < 4 && !server.getBlockState(mark.below()).isFaceSturdy(server, mark.below(), Direction.UP); i++) {
                    mark = mark.below();
                }
                entityData.set(MARK, mark);
            }
            begin(skill);
            nextSpecial = tickCount + BroodConfig.SPECIAL_DELAY.get();
            if (skill == QUAKE) playSound(ForestSounds.BROODMOTHER_QUAKE.get(), 1.25F, 1);
            else playSound(skill == RAZOR ? SoundEvents.TRIDENT_RETURN : SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.25F, 0.72F);
        } else if (visible && tickCount >= nextWeb && webs.size() < 4) {
            face(target);
            begin(WEAVE);
            layWeb(server, target.position());
            if (phase() == 3) {
                Vec3 side = Vec3.directionFromRotation(0, aim + 90).scale(3.6);
                layWeb(server, target.position().add(side));
                layWeb(server, target.position().subtract(side));
            }
            nextWeb = tickCount + BroodConfig.SILK_DELAY.get() * (phase() == 3 ? 2 : 3) / 3;
            playSound(SoundEvents.TRIPWIRE_ATTACH, 1.4F, 0.6F);
        } else if (visible && distanceToSqr(target) < 12.25 && tickCount >= nextSwing) {
            face(target);
            begin(SWEEP);
            playSound(SoundEvents.SPIDER_AMBIENT, 1, 0.52F);
        } else {
            getLookControl().setLookAt(target, 45, 35);
            if (tickCount % 8 == 0) getNavigation().moveTo(target, phase() == 3 ? 1.25 : 1.08);
        }
    }

    private void advance(ServerLevel server, int time) {
        switch (action()) {
            case SWEEP -> {
                if (time == STRIKE - 2) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 0.72F);
                if (time == STRIKE) {
                    playSound(ForestSounds.BROODMOTHER_SWEEP.get(), 1.15F, 1);
                    playSound(SoundEvents.PLAYER_ATTACK_STRONG, 1.1F, 0.78F);
                    Vec3 front = Vec3.directionFromRotation(0, aim);
                    for (var player : participants) {
                        Vec3 delta = player.position().subtract(position());
                        if (opponent(player) && distanceToSqr(player) <= REACH * REACH && hasLineOfSight(player)
                                && front.dot(delta.with(Direction.Axis.Y, 0).normalize()) >= Mth.cos(SWEEP_ANGLE * Mth.DEG_TO_RAD)) {
                            strike(player, BroodConfig.BITE.get());
                        }
                    }
                }
                if (time >= 20) {
                    nextSwing = tickCount + (phase() == 3 ? 5 : 11);
                    begin(IDLE);
                }
            }
            case WEAVE -> {
                if (time == SPIN) playSound(SoundEvents.TRIPWIRE_CLICK_ON, 1.4F, 0.65F);
                if (time >= SPIN + 9) begin(IDLE);
            }
            case QUAKE, RAZOR, FALL -> advanceSpecial(time);
            case MOLT, CALL -> {
                if (time == 14) {
                    if (action() == MOLT) callArcher(server);
                    summon(server);
                    nextCall = tickCount + BroodConfig.SWARM_DELAY.get();
                    if (phase() == 3) nextWeb = tickCount;
                    if (action() == MOLT) playSound(SoundEvents.MACE_SMASH_GROUND, 1.2F, 0.85F);
                }
                if (time >= 28) begin(IDLE);
            }
        }
    }

    public Vec3 lane(int index) {
        return Vec3.directionFromRotation(0, entityData.get(HEADING) + FAN_ANGLE * index);
    }

    public Vec3 drop(int index) {
        return Vec3.atBottomCenterOf(entityData.get(MARK))
                .add(Vec3.directionFromRotation(0, entityData.get(HEADING) + 90).scale(DROP_SPACING * index));
    }

    public static float waveRadius(float age) {
        return WAVE_RANGE * Mth.clamp((age - SLAM) / WAVE_TICKS, 0, 1);
    }

    public static float bladeDistance(float age) {
        return BLADE_RANGE * Mth.clamp((age - RELEASE) / BLADE_TICKS, 0, 1);
    }

    private void advanceSpecial(int time) {
        byte skill = action();
        int hit = skill == QUAKE ? SLAM : skill == RAZOR ? RELEASE : IMPACT;
        int end = hit + (skill == QUAKE ? WAVE_TICKS : skill == RAZOR ? BLADE_TICKS : 0);
        if (time == hit - 4) playSound(SoundEvents.TRIDENT_RETURN, 0.85F, 1.56F);
        if (time == hit) {
            playSound(skill == RAZOR ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.MACE_SMASH_GROUND_HEAVY,
                    1.45F, skill == FALL ? 0.68F : 0.88F);
            playSound(skill == QUAKE ? SoundEvents.BONE_BLOCK_BREAK : SoundEvents.AMETHYST_CLUSTER_BREAK, 1.45F, 0.75F);
        }
        if (time >= hit && time <= end) {
            for (var player : participants) {
                if (struck.contains(player.getUUID()) || !opponent(player)
                        || !inSpecial(player.position(), skill, time) || !hasLineOfSight(player)) continue;
                struck.add(player.getUUID());
                strike(player, (skill == QUAKE ? BroodConfig.QUAKE : skill == RAZOR
                        ? BroodConfig.RAZOR : BroodConfig.FALL).get());
            }
        }
        if (time >= end + (skill == FALL ? 11 : 7)) begin(IDLE);
    }

    // 波前与刃尖逐刻推进。跳过波峰后，不会再被后方的残影命中。
    private boolean inSpecial(Vec3 feet, byte skill, int time) {
        Vec3 delta = feet.subtract(position());
        if (skill == QUAKE) {
            return delta.y >= -1 && delta.y < 0.68 && Math.abs(delta.horizontalDistance() - waveRadius(time)) <= WAVE_WIDTH;
        }
        for (int i = -1; i <= 1; i++) {
            if (skill == FALL) {
                Vec3 offset = feet.subtract(drop(i));
                if (offset.y >= -1 && offset.y < 5 && offset.horizontalDistanceSqr() <= DROP_RADIUS * DROP_RADIUS) return true;
            } else {
                Vec3 axis = lane(i);
                double along = delta.dot(axis);
                if (delta.y >= -1 && delta.y < 2.4 && along >= 0 && along <= BLADE_RANGE
                        && Math.abs(along - bladeDistance(time)) <= 0.85
                        && Math.abs(axis.z * delta.x - axis.x * delta.z) <= LANE) return true;
            }
        }
        return false;
    }

    void strike(Player target, double factor) {
        if (level() instanceof ServerLevel server) {
            target.hurtServer(server, damageSources().mobAttack(this),
                    (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * factor));
        }
    }

    private void layWeb(ServerLevel server, Vec3 point) {
        if (webs.size() >= 4) return;
        BlockPos foot = BlockPos.containing(point);
        if (!server.isAreaLoaded(foot, 2)) return;
        for (int i = 0; i < 4; i++, foot = foot.below()) {
            if (!server.getBlockState(foot.below()).isFaceSturdy(server, foot.below(), Direction.UP)) continue;
            var web = ForestMobs.BROOD_WEB.get().create(server, EntitySpawnReason.MOB_SUMMONED);
            if (web == null) return;
            web.bind(this, new Vec3(point.x, foot.getY(), point.z));
            if (server.noCollision(web) && server.addFreshEntity(web)) webs.add(web);
            return;
        }
    }

    private void callArcher(ServerLevel server) {
        if (archers.size() >= BroodConfig.ARCHERS.get()) return;
        var archer = ForestMobs.ARCHER.get().create(server, EntitySpawnReason.MOB_SUMMONED);
        if (archer == null) return;
        // 两次蜕变优先从不同侧翼牵出弓手。只检查巢内已加载的落脚点。
        for (int i = 0; i < 8; i++) {
            float angle = aim + (phase() == 2 ? 90 : -90) + i * 135;
            var side = position().add(Vec3.directionFromRotation(0, angle).scale(6));
            BlockPos feet = BlockPos.containing(side).above();
            if (!server.isAreaLoaded(feet, 2)) continue;
            for (int n = 0; n < 3; n++, feet = feet.below()) {
                if (!server.getBlockState(feet.below()).isFaceSturdy(server, feet.below(), Direction.UP)) continue;
                var point = Vec3.atBottomCenterOf(feet);
                if (!home.closerToCenterThan(point, 14)) continue;
                archer.snapTo(point, aim, 0);
                if (!server.noCollision(archer)) continue;
                archer.bind(this);
                if (server.addFreshEntity(archer)) {
                    archers.add(archer);
                    archer.playSound(SoundEvents.TRIPWIRE_CLICK_ON, 1.2F, 0.8F);
                }
                return;
            }
        }
    }

    private void summon(ServerLevel server) {
        for (int i = 0, born = 0; i < 8 && born < 2 && swarm.size() < BroodConfig.LIMIT.get(); i++) {
            Vec3 point = position().add(Vec3.directionFromRotation(0, aim + 90 + i * 135).scale(3));
            BlockPos feet = BlockPos.containing(point);
            if (!home.closerToCenterThan(point, 14) || !server.isLoaded(feet)
                    || !server.getBlockState(feet.below()).isFaceSturdy(server, feet.below(), Direction.UP)) continue;
            var child = ForestMobs.BROODLING.get().create(server, EntitySpawnReason.MOB_SUMMONED);
            if (child == null) return;
            child.bind(this, Vec3.atBottomCenterOf(feet));
            if (server.noCollision(child) && server.addFreshEntity(child)) {
                swarm.add(child);
                born++;
            }
        }
    }

    private void freeArchers(ServerLevel server) {
        boolean rescued = false;
        for (var archer : archers) {
            if (!archer.isAlive()) continue;
            // 只在确认死亡后解救本场还活着的弓手，不继承巢母的目标。
            var resident = archer.convertTo(ForestMobs.FREED_ARCHER.get(),
                    ConversionParams.single(archer, true, true), converted -> {});
            if (resident == null || !resident.isAddedToLevel()) continue;
            rescued = true;
            resident.setHomeTo(resident.blockPosition(), 10);
            resident.playSound(SoundEvents.WOOL_BREAK, 0.8F, 1.3F);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, resident.getX(), resident.getY(0.75), resident.getZ(),
                    7, 0.3, 0.35, 0.3, 0.02);
        }
        // 按本场仍在巢内的参战者发放，救下两名弓手也只送一次。
        if (rescued) {
            for (var player : participants) {
                if (player.level() == server && eligible(player, home, 16)) MosskinQuiverItem.giveTo(player);
            }
        }
    }

    private void clearBattle() {
        if (action() != IDLE && action() != EMERGE) begin(IDLE);
        participants.clear();
        for (var child : swarm) child.discard();
        for (var archer : archers) if (!archer.isRemoved()) archer.discard();
        for (var web : webs) web.discard();
        swarm.clear();
        archers.clear();
        webs.clear();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!dead || !(level() instanceof ServerLevel server)) return;
        if (bound) BroodNests.get(server).finish(home, getUUID(), true);
        freeArchers(server);
        bar.removeAllPlayers();
        clearBattle();
    }

    @Override
    public void onRemovedFromLevel() {
        if (level() instanceof ServerLevel server) {
            bar.removeAllPlayers();
            tracking.clear();
            clearBattle();
            if (bound && getRemovalReason() != null && getRemovalReason().shouldDestroy()) {
                BroodNests.get(server).finish(home, getUUID(), dead);
            }
        }
        super.onRemovedFromLevel();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }
}
