package com.kingsandmonsters.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lets a chasing mob walk straight at its target over open ground. Node paths run in 8-way segments, so
 * a big body shows the diagonal jog as an angled, zigzagging approach. Wherever the way is flat and clear
 * a mob steers directly at the target instead, and anything in the way falls back to normal pathing.
 */
final class OpenGroundChase {
    private static final double MAX_DISTANCE = 28.0;
    private static final double MAX_HEIGHT_DIFFERENCE = 1.5;

    private OpenGroundChase() {
    }

    /**
     * Whether the way to the target is flat and clear for the mob's whole width: no blocks in the way,
     * solid ground under every step, no water, and the target within the mob's home area.
     */
    /** Whether a straight line from the mob to {@code end} would take it through fire, lava or a lit campfire. */
    static boolean crossesFire(Mob mob, Vec3 end) {
        Vec3 line = new Vec3(end.x - mob.getX(), 0.0, end.z - mob.getZ());
        int steps = (int) Math.ceil(line.length());
        for (int i = 1; i <= steps; i++) {
            if (burns(mob, mob.getBoundingBox().move(line.scale(i / (double) steps)))) {
                return true;
            }
        }
        return false;
    }

    /** Open fire has no collision, so a collision check alone walks a mob straight into it. */
    private static boolean burns(Mob mob, AABB box) {
        return !mob.fireImmune() && mob.level().getBlockStates(box.deflate(1.0E-4)).anyMatch(WalkNodeEvaluator::isBurningBlock);
    }

    static boolean isClear(Mob mob, LivingEntity target) {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 1.0 || distance > MAX_DISTANCE || Math.abs(target.getY() - mob.getY()) > MAX_HEIGHT_DIFFERENCE
                || !mob.getSensing().hasLineOfSight(target) || !mob.isWithinRestriction(target.blockPosition())) {
            return false;
        }
        int steps = (int) Math.ceil(distance);
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps;
            double px = mob.getX() + dx * t;
            double pz = mob.getZ() + dz * t;
            AABB there = mob.getBoundingBox().move(px - mob.getX(), 0.0, pz - mob.getZ());
            if (!mob.level().noCollision(mob, there) || burns(mob, there)) {
                return false;
            }
            BlockPos below = BlockPos.containing(px, mob.getY() - 0.5, pz);
            if (!mob.level().getBlockState(below).isFaceSturdy(mob.level(), below, Direction.UP)
                    || !mob.level().getFluidState(BlockPos.containing(px, mob.getY(), pz)).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
