package com.kingsandmonsters.entity.client;

import com.kingsandmonsters.entity.MudsnoutBoar;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Trial: each of the Mudsnout Boar's hooves finds its own ground, and the body tips to suit. Drawn only: no
 * bone or animation is changed. To remove it, delete this class and the few lines that call it in
 * {@link MudsnoutBoarRenderer} and {@link MudsnoutBoarModel}.
 */
public final class BoarFootSteps {
    // Where the hooves are sampled, in blocks from the boar's centre. The front pair reaches a little ahead of
    // the model's legs so they lift onto a step as the boar climbs it, not after.
    private static final double FRONT = 0.95;
    private static final double BACK = -0.75;
    private static final double SIDE = 0.55;
    private static final float MAX_BODY_SHIFT = 0.6F;
    /** How far a leg may sit from the body before a gap shows at the hip. */
    private static final float MAX_LEG_REACH = 0.4F;
    private static final float MAX_PITCH = 22.0F * Mth.DEG_TO_RAD;
    private static final float TALL_PITCH = 32.0F * Mth.DEG_TO_RAD;
    /** Each hoof averages the ground this far ahead and behind, so an edge comes up gradually. */
    private static final double SPREAD = 0.3;
    /** Blocks a tick. Up to SLOW the pose eases softly; by FAST it moves twice as quickly. */
    private static final float SLOW = 0.12F;
    private static final float FAST = 0.4F;
    /** Ticks off the ground before the boar levels out, so a short drop does not flatten it. */
    private static final float DROP_TICKS = 6.0F;

    private static final String[] LEGS = {"left_front_leg", "right_front_leg", "left_back_leg", "right_back_leg"};

    /** Eased offsets for one boar: blocks up for each leg and the body, radians of nose-up pitch. */
    public static final class Pose {
        final float[] legs = new float[4];
        float body;
        float pitch;
        private float lastAge = Float.NaN;
        private double lastY;
        private boolean wasGrounded;
        private float airTicks;
        // Speeds of the four legs, the body and the pitch, so that each starts and stops gently.
        private final float[] speeds = new float[6];

        public float body() {
            return body;
        }

        public float pitch() {
            return pitch;
        }

        /** Blocks to raise this bone, or zero if it is not a leg. */
        public float leg(String bone) {
            for (int i = 0; i < LEGS.length; i++) {
                if (LEGS[i].equals(bone)) {
                    return legs[i];
                }
            }
            return 0.0F;
        }
    }

    private static final Map<MudsnoutBoar, Pose> POSES = new WeakHashMap<>();

    private BoarFootSteps() {}

    public static Pose pose(MudsnoutBoar boar) {
        return POSES.computeIfAbsent(boar, key -> new Pose());
    }

    public static void update(MudsnoutBoar boar, float partialTick) {
        Pose pose = pose(boar);
        float age = boar.tickCount + partialTick;
        float passed = Float.isNaN(pose.lastAge) ? 0.0F : Mth.clamp(age - pose.lastAge, 0.0F, 5.0F);
        pose.lastAge = age;

        float[] ground = new float[4];
        Vec3 at = boar.getPosition(partialTick);
        boolean grounded = !boar.isBaby() && boar.onGround() && !boar.isInWater();
        // One block, or two with Iron Trotter Shoes on.
        float reach = Math.max(1.0F, boar.maxUpStep());
        boolean tall = reach > 1.5F;
        float maxShift = tall ? 1.0F : MAX_BODY_SHIFT;
        float maxPitch = tall ? TALL_PITCH : MAX_PITCH;
        // Stepping up a block lifts the whole boar at once. Take that back out of the pose, so that the drawn
        // body and hooves stay where they were and then ease up.
        double climbed = at.y - pose.lastY;
        if (grounded && pose.wasGrounded && Math.abs(climbed) <= reach + 0.25F) {
            pose.body -= (float) climbed;
            for (int i = 0; i < 4; i++) {
                pose.legs[i] -= (float) climbed;
            }
        }
        pose.lastY = at.y;
        pose.wasGrounded = grounded;
        boolean falling = !grounded && !boar.isBaby() && !boar.isInWater() && !boar.isPoseLocked() && boar.isAlive()
                && boar.getY() <= boar.yo;
        pose.airTicks = falling ? pose.airTicks + passed : 0.0F;
        if (falling && pose.airTicks < DROP_TICKS) {
            return;
        }
        // Level in the air, in water and while sitting or lying down.
        if (grounded && !boar.isPoseLocked() && boar.isAlive()) {
            float yaw = Mth.rotLerp(partialTick, boar.yBodyRotO, boar.yBodyRot) * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
            Vec3 left = new Vec3(Mth.cos(yaw), 0.0, Mth.sin(yaw));
            for (int i = 0; i < 4; i++) {
                Vec3 foot = at.add(forward.scale(i < 2 ? FRONT : BACK)).add(left.scale(i % 2 == 0 ? SIDE : -SIDE));
                for (int step = -1; step <= 1; step++) {
                    ground[i] += FootGround.offset(boar.level(), foot.add(forward.scale(step * SPREAD)), reach) / 3.0F;
                }
            }
        }

        float body = Mth.clamp((ground[0] + ground[1] + ground[2] + ground[3]) / 4.0F, -maxShift, maxShift);
        float rise = (ground[0] + ground[1]) / 2.0F - (ground[2] + ground[3]) / 2.0F;
        float pitch = Mth.clamp((float) Math.atan2(rise, FRONT - BACK), -maxPitch, maxPitch);

        // The faster the boar goes, the faster it keeps up with the ground.
        float pace = (float) Math.hypot(boar.getX() - boar.xo, boar.getZ() - boar.zo);
        float quicken = 1.0F + Mth.clamp((pace - SLOW) / (FAST - SLOW), 0.0F, 1.0F);
        float ticks = passed * quicken;
        pose.body = FootGround.settle(pose.speeds, 4, pose.body, body, ticks);
        pose.pitch = FootGround.settle(pose.speeds, 5, pose.pitch, pitch, ticks);
        for (int i = 0; i < 4; i++) {
            // A raised leg can tuck further into the body than a lowered one can hang from it.
            float leg = Mth.clamp(ground[i], body - MAX_LEG_REACH, body + (tall ? 0.6F : MAX_LEG_REACH));
            pose.legs[i] = FootGround.settle(pose.speeds, i, pose.legs[i], leg, ticks);
        }
    }
}
