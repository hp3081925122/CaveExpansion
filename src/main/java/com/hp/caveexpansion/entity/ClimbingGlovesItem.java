package com.hp.caveexpansion.entity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ClimbingGlovesItem extends Item {
    private static final String WEAR = "caveexpansion:glove_wear";
    private static final double SPEED = 0.165;
    private static final double WRAP_OUT_SPEED = 0.15;
    private static final double WRAP_CLEARANCE = 0.03;
    final int maxOverhang;
    private static final double CEILING_PROBE = 0.08;
    private static final double RISE_CLEAR_HEIGHT = 0.95;
    private static final double RISE_LATCH_OFFSET = 0.14;
    private final int maxOutTicks;
    private static final int MAX_RISE_TICKS = 10;

    // 仅由本地客户端维护悬挑外绕状态，服务端依据实际位移与邻近方块独立复核。
    private static OverhangWrap clientWrap;

    private static final class OverhangWrap {
        final ClimbingGlovesItem gloves;
        final int entityId;
        final Level level;
        final Direction wallDir;
        final double overhangOuterEdge;
        final double ceilingBottomY;
        boolean rising;
        int ticks;
        int lastTick;
        double lastRemaining;
        int stallTicks;

        OverhangWrap(ClimbingGlovesItem gloves, Player player, Direction wallDir, double overhangOuterEdge, double ceilingBottomY) {
            this.gloves = gloves;
            this.entityId = player.getId();
            this.level = player.level();
            this.wallDir = wallDir;
            this.overhangOuterEdge = overhangOuterEdge;
            this.ceilingBottomY = ceilingBottomY;
            this.lastTick = player.tickCount - 1;
        }

        boolean matches(Player player) {
            return this.level == player.level()
                    && this.entityId == player.getId()
                    && player.tickCount - this.lastTick <= 1;
        }
    }

    ClimbingGlovesItem(Properties properties, int maxOverhang) {
        super(properties.durability(240));
        this.maxOverhang = maxOverhang;
        this.maxOutTicks = 14 + (int) Math.ceil((maxOverhang - 1) / WRAP_OUT_SPEED);
    }

    // 按住前进自动绕过悬挑，服务端独立复核位移与邻近方块后再结算耐久。
    boolean climb(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isFallFlying()
                || player.getAbilities().flying || player.isInWaterOrBubble() || player.isInLava()
                || player.isShiftKeyDown()) {
            if (player.level().isClientSide && player.isLocalPlayer()) {
                clientWrap = null;
            }
            return false;
        }
        if (player.level().isClientSide) {
            if (!player.isLocalPlayer()) return false;
            return tickClientClimb(player);
        }
        if (!(player instanceof ServerPlayer server)) return false;
        var data = player.getPersistentData();
        double prevX = data.contains("CaveClimbX") ? data.getDouble("CaveClimbX") : player.getX();
        double prevY = data.contains("CaveClimbY") ? data.getDouble("CaveClimbY") : player.getY();
        double prevZ = data.contains("CaveClimbZ") ? data.getDouble("CaveClimbZ") : player.getZ();
        Vec3 move = new Vec3(player.getX() - prevX, player.getY() - prevY, player.getZ() - prevZ);
        data.putDouble("CaveClimbX", player.getX());
        data.putDouble("CaveClimbY", player.getY());
        data.putDouble("CaveClimbZ", player.getZ());
        if (player.onGround()) return false;
        double rise = move.y;
        AABB box = player.getBoundingBox();
        AABB sides = box.deflate(0, 0.08, 0).inflate(0.075, 0, 0.075);
        boolean climbing = rise > 0 && rise <= SPEED + 0.015 && hasBlockCollision(player.level(), player, sides);
        boolean wrapping = false;
        if (!climbing) {
            double horizSqr = move.x * move.x + move.z * move.z;
            if (rise >= -0.05 && rise <= 0.12 && horizSqr > 1.0E-4 && horizSqr <= 0.26 * 0.26) {
                AABB headProbe = new AABB(
                        box.minX - 0.10, box.maxY - 0.05, box.minZ - 0.10,
                        box.maxX + 0.10, box.maxY + 0.18, box.maxZ + 0.10
                );
                wrapping = hasBlockCollision(player.level(), player, headProbe);
            }
        }
        if (!climbing && !wrapping) return false;
        player.resetFallDistance();
        int wear = data.getInt(WEAR) + 1;
        data.putInt(WEAR, wear % 20);
        if (wear < 20) return false;
        server.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SCAFFOLDING_STEP,
                player.getSoundSource(), 0.55F, 1.35F);
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    private boolean tickClientClimb(Player player) {
        if (clientWrap != null) {
            if (clientWrap.gloves != this || !clientWrap.matches(player)) {
                clientWrap = null;
            } else {
                // 防止佩戴多只攀蜥手套在同一刻重复推进外绕计数。
                if (clientWrap.lastTick == player.tickCount) return false;
                if (stepOverhangWrap(player, clientWrap)) {
                    player.resetFallDistance();
                    return false;
                }
            }
        }
        if (!player.horizontalCollision) return false;
        if (player.zza > 0.1F) {
            OverhangWrap started = findOverhangWrap(player);
            if (started != null) {
                clientWrap = started;
                if (stepOverhangWrap(player, started)) {
                    player.resetFallDistance();
                    return false;
                }
            }
        }
        var motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.max(motion.y, SPEED), motion.z);
        player.resetFallDistance();
        return false;
    }

    private OverhangWrap findOverhangWrap(Player player) {
        Level level = player.level();
        AABB box = player.getBoundingBox();
        // 检测头顶紧贴的悬挑阻挡方块。
        AABB ceilingSlice = new AABB(
                box.minX + 0.01, box.maxY, box.minZ + 0.01,
                box.maxX - 0.01, box.maxY + CEILING_PROBE, box.maxZ - 0.01
        );
        List<AABB> ceilingBoxes = collectCollisionBounds(level, player, ceilingSlice);
        if (ceilingBoxes.isEmpty()) return null;

        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        OverhangWrap best = null;
        double bestDot = 0.35;

        for (Direction wallDir : Direction.Plane.HORIZONTAL) {
            double dot = forward.x * wallDir.getStepX() + forward.z * wallDir.getStepZ();
            if (dot <= bestDot) continue;

            // 确认玩家确实贴着该方向的墙面。
            AABB wallProbe = box.deflate(0, 0.08, 0)
                    .move(wallDir.getStepX() * 0.08, 0, wallDir.getStepZ() * 0.08);
            if (!hasBlockCollision(level, player, wallProbe)) continue;

            Direction outDir = wallDir.getOpposite();
            int sign = axisSign(wallDir);
            double wallSideEdge = getFaceCoord(box, wallDir);
            double ceilingBottomY = Double.POSITIVE_INFINITY;
            double overhangOuterEdge = sign > 0 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;

            for (AABB cb : ceilingBoxes) {
                ceilingBottomY = Math.min(ceilingBottomY, cb.minY);
                double edge = getFaceCoord(cb, outDir);
                overhangOuterEdge = sign > 0
                        ? Math.min(overhangOuterEdge, edge)
                        : Math.max(overhangOuterEdge, edge);
            }

            // 从当前外沿向外探测相连的下一段顶面，不能跨过空隙吸附到远处方块。
            double rawDepth = (wallSideEdge - overhangOuterEdge) * sign;
            if (rawDepth <= 0.02) continue;
            if (maxOverhang > 1 && rawDepth < maxOverhang) {
                AABB nextSlice = ceilingSlice.move(outDir.getStepX() * rawDepth, 0, outDir.getStepZ() * rawDepth);
                for (AABB cb : collectCollisionBounds(level, player, nextSlice)) {
                    double start = (wallSideEdge - getFaceCoord(cb, wallDir)) * sign;
                    double end = (wallSideEdge - getFaceCoord(cb, outDir)) * sign;
                    if (start > rawDepth + 0.001 || end <= rawDepth) continue;
                    overhangOuterEdge = getFaceCoord(cb, outDir);
                    rawDepth = end;
                    ceilingBottomY = Math.min(ceilingBottomY, cb.minY);
                }
            }
            double shift = rawDepth + WRAP_CLEARANCE;
            if (shift > maxOverhang + 0.12) continue;

            AABB outBox = box.move(outDir.getStepX() * shift, 0, outDir.getStepZ() * shift);
            // 校验向外滑出的横向通道无障碍。
            AABB sweptOut = box.minmax(outBox).deflate(0.005, 0.02, 0.005);
            if (hasBlockCollision(level, player, sweptOut)) continue;

            // 校验悬挑方块外侧（后方）没有其他方块阻挡继续上攀。
            double riseTop = Math.max(box.maxY, ceilingBottomY) + RISE_CLEAR_HEIGHT;
            AABB riseClear = new AABB(
                    outBox.minX + 0.005, outBox.minY + 0.02, outBox.minZ + 0.005,
                    outBox.maxX - 0.005, riseTop, outBox.maxZ - 0.005
            );
            if (hasBlockCollision(level, player, riseClear)) continue;

            // 确认绕到外侧后确实存在可吸附上攀的方块立面。
            AABB latchProbe = new AABB(
                    outBox.minX, ceilingBottomY + 0.02, outBox.minZ,
                    outBox.maxX, ceilingBottomY + RISE_CLEAR_HEIGHT, outBox.maxZ
            ).move(wallDir.getStepX() * 0.12, 0, wallDir.getStepZ() * 0.12);
            if (!hasBlockCollision(level, player, latchProbe)) continue;

            bestDot = dot;
            best = new OverhangWrap(this, player, wallDir, overhangOuterEdge, ceilingBottomY);
        }
        return best;
    }

    private static boolean stepOverhangWrap(Player player, OverhangWrap wrap) {
        if (player.zza <= 0.1F) {
            clientWrap = null;
            return false;
        }
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot());
        double dot = forward.x * wrap.wallDir.getStepX() + forward.z * wrap.wallDir.getStepZ();
        if (dot < 0.25) {
            clientWrap = null;
            return false;
        }

        Level level = player.level();
        AABB box = player.getBoundingBox();
        wrap.lastTick = player.tickCount;
        wrap.ticks++;

        if (!wrap.rising) {
            int sign = axisSign(wrap.wallDir);
            double targetEdge = wrap.overhangOuterEdge - sign * WRAP_CLEARANCE;
            double remaining = (getFaceCoord(box, wrap.wallDir) - targetEdge) * sign;
            AABB headClearProbe = new AABB(
                    box.minX, box.maxY, box.minZ,
                    box.maxX, box.maxY + CEILING_PROBE, box.maxZ
            );

            // 已完整绕出悬挑边缘或头顶已净空时，立即转入外侧上攀阶段。
            if (remaining <= 0.005 || !hasBlockCollision(level, player, headClearProbe)) {
                wrap.rising = true;
                wrap.ticks = 1;
            } else {
                if (wrap.ticks > wrap.gloves.maxOutTicks || box.maxY < wrap.ceilingBottomY - 0.55) {
                    clientWrap = null;
                    return false;
                }
                if (wrap.ticks > 1) {
                    if (wrap.lastRemaining - remaining < 0.015) {
                        if (++wrap.stallTicks >= 2) {
                            clientWrap = null;
                            return false;
                        }
                    } else {
                        wrap.stallTicks = 0;
                    }
                }
                wrap.lastRemaining = remaining;

                // 确认头顶悬挑方块仍在上方，防止方块被破坏后滞空。
                AABB ceilingStillThere = new AABB(
                        box.minX, box.maxY, box.minZ,
                        box.maxX, Math.max(box.maxY + 0.12, wrap.ceilingBottomY + 0.12), box.maxZ
                ).expandTowards(wrap.wallDir.getStepX() * 0.08, 0, wrap.wallDir.getStepZ() * 0.08);
                if (!hasBlockCollision(level, player, ceilingStillThere)) {
                    clientWrap = null;
                    return false;
                }

                double step = Math.min(WRAP_OUT_SPEED, remaining);
                double push = Math.max(0.0, expectedForwardPush(player, wrap.wallDir));
                double outVel = step + push;
                double vy = box.maxY < wrap.ceilingBottomY
                        ? Math.min(SPEED, (wrap.ceilingBottomY - box.maxY) + 0.03)
                        : 0.03;
                applyAxisMotion(player, wrap.wallDir, -outVel, vy);
                return true;
            }
        }

        // 外侧上攀阶段：贴上悬挑方块外立面后交回常规贴墙攀爬。
        if (player.horizontalCollision && box.maxY >= wrap.ceilingBottomY + 0.05) {
            clientWrap = null;
            return false;
        }
        if (wrap.ticks > MAX_RISE_TICKS
                || (wrap.ticks > 1 && player.verticalCollision && !player.verticalCollisionBelow)) {
            clientWrap = null;
            return false;
        }
        AABB overhangCheck = new AABB(
                box.minX, wrap.ceilingBottomY, box.minZ,
                box.maxX, wrap.ceilingBottomY + RISE_CLEAR_HEIGHT, box.maxZ
        ).move(wrap.wallDir.getStepX() * 0.25, 0, wrap.wallDir.getStepZ() * 0.25);
        if (!hasBlockCollision(level, player, overhangCheck)) {
            clientWrap = null;
            return false;
        }

        AABB aheadProbe = box.deflate(0, 0.05, 0)
                .move(wrap.wallDir.getStepX() * 0.18, 0, wrap.wallDir.getStepZ() * 0.18);
        boolean readyToLatch = box.maxY >= wrap.ceilingBottomY + RISE_LATCH_OFFSET
                && hasBlockCollision(level, player, aheadProbe);
        double push = Math.max(0.0, expectedForwardPush(player, wrap.wallDir));
        double wallAxisVel = readyToLatch ? Math.max(0.0, 0.08 - push) : -push;
        applyAxisMotion(player, wrap.wallDir, wallAxisVel, SPEED);
        return true;
    }

    private static void applyAxisMotion(Player player, Direction wallDir, double alongWall, double vy) {
        Vec3 motion = player.getDeltaMovement();
        if (wallDir.getAxis() == Direction.Axis.X) {
            player.setDeltaMovement(wallDir.getStepX() * alongWall, vy, motion.z * 0.5);
        } else {
            player.setDeltaMovement(motion.x * 0.5, vy, wallDir.getStepZ() * alongWall);
        }
    }

    // 估算下一刻原版 moveRelative 在墙面法向产生的输入分量，保证外绕步进精准可控。
    private static double expectedForwardPush(Player player, Direction wallDir) {
        Vec3 input = new Vec3(player.xxa, 0.0, player.zza);
        double lenSqr = input.lengthSqr();
        if (lenSqr < 1.0E-7) return 0.0;
        float scale;
        if (player.onGround()) {
            BlockPos below = BlockPos.containing(player.getX(), player.getBoundingBox().minY - 0.5000001, player.getZ());
            float friction = player.level().getBlockState(below).getFriction(player.level(), below, player);
            scale = player.getSpeed() * (0.21600002F / (friction * friction * friction));
        } else {
            scale = player.isSprinting() ? 0.025999999F : 0.02F;
        }
        Vec3 scaled = (lenSqr > 1.0 ? input.normalize() : input).scale(scale);
        float sin = Mth.sin(player.getYRot() * Mth.DEG_TO_RAD);
        float cos = Mth.cos(player.getYRot() * Mth.DEG_TO_RAD);
        double wx = scaled.x * cos - scaled.z * sin;
        double wz = scaled.z * cos + scaled.x * sin;
        return wx * wallDir.getStepX() + wz * wallDir.getStepZ();
    }

    private static List<AABB> collectCollisionBounds(Level level, Player player, AABB area) {
        List<AABB> bounds = new ArrayList<>();
        for (VoxelShape shape : level.getBlockCollisions(player, area)) {
            if (!shape.isEmpty()) {
                bounds.add(shape.bounds());
            }
        }
        return bounds;
    }

    private static boolean hasBlockCollision(Level level, Player player, AABB area) {
        return level.getBlockCollisions(player, area).iterator().hasNext();
    }

    private static int axisSign(Direction dir) {
        return dir.getStepX() + dir.getStepZ();
    }

    private static double getFaceCoord(AABB box, Direction dir) {
        return switch (dir) {
            case EAST -> box.maxX;
            case WEST -> box.minX;
            case SOUTH -> box.maxZ;
            case NORTH -> box.minZ;
            default -> 0.0;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.AQUA));
    }
}
