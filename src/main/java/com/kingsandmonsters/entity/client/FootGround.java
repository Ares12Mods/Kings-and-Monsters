package com.kingsandmonsters.entity.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** For foot stepping: finding the ground under a foot, and easing a pose toward it. */
final class FootGround {
    /** How quickly a pose settles, per tick. Lower is softer and lazier. */
    private static final float STIFFNESS = 0.4F;

    private FootGround() {}

    /**
     * How far above (or below) the mob's own feet the ground is here, in blocks. Anything higher than it can
     * step is a wall and counts as level.
     */
    static float offset(Level level, Vec3 foot, float reach) {
        float highest = reach + 0.05F;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = Mth.floor(foot.y + highest); y >= Mth.floor(foot.y - 1.05); y--) {
            pos.set(Mth.floor(foot.x), y, Mth.floor(foot.z));
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                float offset = (float) (y + shape.max(Direction.Axis.Y) - foot.y);
                return offset > highest ? 0.0F : Math.max(offset, -1.0F);
            }
        }
        // A drop: let the foot hang a little.
        return -0.5F;
    }

    /**
     * Moves a value toward its target like a damped spring, so it starts and stops gently. {@code speeds}
     * remembers how fast each channel is moving between frames.
     */
    static float settle(float[] speeds, int channel, float value, float target, float ticks) {
        float away = value - target;
        float push = (speeds[channel] + STIFFNESS * away) * ticks;
        float decay = (float) Math.exp(-STIFFNESS * ticks);
        speeds[channel] = (speeds[channel] - STIFFNESS * push) * decay;
        return target + (away + push) * decay;
    }
}
