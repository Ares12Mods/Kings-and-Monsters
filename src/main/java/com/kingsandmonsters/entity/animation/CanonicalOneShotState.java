package com.kingsandmonsters.entity.animation;

import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationProcessor;

import java.util.function.IntUnaryOperator;

/**
 * The single client-side owner of a synchronized full-body one-shot.
 *
 * <p>An accepted event is immutable until its authored absolute end. Server cleanup may clear the
 * observed fields early, but it cannot shorten the visual event. Conversely, a separately synced
 * ID can never replace the clip while the accepted timestamp is still active.</p>
 */
public final class CanonicalOneShotState {
    public enum Lifecycle {
        NONE,
        ACTIVE_VISIBLE,
        ACTIVE_AFTER_RENDER_GAP,
        EXPIRED
    }

    private int eventType;
    private long startGameTime = Long.MIN_VALUE;
    private int durationTicks;
    // Extra ticks the visual runs past the event, so the clip is seen to its end.
    private int tailTicks;
    private long lastEvaluationGameTime = Long.MIN_VALUE;
    private Lifecycle lifecycle = Lifecycle.NONE;

    /**
     * Reconciles one cheap synchronized snapshot and returns the immutable active event type, or 0.
     */
    public int update(AnimationController<?> controller, int observedType, long observedStartGameTime,
                      IntUnaryOperator durationForType, long currentGameTime) {
        expireIfNecessary(currentGameTime);

        boolean validObservation = observedType > 0 && observedStartGameTime > 0L;
        if (validObservation) {
            int observedDuration = Math.max(1, durationForType.applyAsInt(observedType));
            long observedEnd = observedStartGameTime + observedDuration;

            if (lifecycle == Lifecycle.NONE || lifecycle == Lifecycle.EXPIRED) {
                // Accept a fresh, currently valid event immediately. Waiting for a second
                // controller evaluation left King and Brute in locomotion during real attacks.
                // The strictly newer timestamp still prevents an expired event from replaying.
                if (observedStartGameTime > startGameTime && currentGameTime < observedEnd) {
                    accept(observedType, observedStartGameTime, observedDuration);
                }
            } else if (observedType == eventType && observedStartGameTime == startGameTime) {
                // Same immutable event; normal continuous playback needs no reset.
            } else if (currentGameTime >= startGameTime + durationTicks
                    && observedStartGameTime > startGameTime && currentGameTime < observedEnd) {
                accept(observedType, observedStartGameTime, observedDuration);
            }
            // A different ID/start cannot mutate a still-active event. If the server genuinely
            // begins it after this event ends, the newer timestamp is accepted on a later frame.
        }

        if (lifecycle != Lifecycle.ACTIVE_VISIBLE && lifecycle != Lifecycle.ACTIVE_AFTER_RENDER_GAP) {
            lastEvaluationGameTime = currentGameTime;
            return 0;
        }

        boolean renderGap = lastEvaluationGameTime != Long.MIN_VALUE
                && currentGameTime - lastEvaluationGameTime > 2L;
        if (renderGap) {
            AnimationDebug.log("render gap: type={} start={} now={} lastSeen={} elapsed={}/{}",
                    eventType, startGameTime, currentGameTime, lastEvaluationGameTime,
                    currentGameTime - startGameTime, durationTicks);
        }
        lifecycle = renderGap ? Lifecycle.ACTIVE_AFTER_RENDER_GAP : Lifecycle.ACTIVE_VISIBLE;
        lastEvaluationGameTime = currentGameTime;

        if (!SynchronizedAnimationController.revalidateEvent(
                controller, eventType, startGameTime, durationTicks + tailTicks, currentGameTime)) {
            lifecycle = Lifecycle.EXPIRED;
            return 0;
        }

        keepClipWhole(controller);

        // revalidateEvent performs the one catch-up seek. The state immediately returns to normal
        // natural playback; ACTIVE_AFTER_RENDER_GAP never persists into another evaluation.
        lifecycle = Lifecycle.ACTIVE_VISIBLE;
        return eventType;
    }

    public Lifecycle lifecycle() {
        return lifecycle;
    }

    /** Ends a cancellable one-shot, such as a physical hop whose lifecycle is bounded by landing. */
    public void clear() {
        lifecycle = Lifecycle.NONE;
        lastEvaluationGameTime = Long.MIN_VALUE;
    }

    /** Intentional terminal override for exceptional states such as the Ogre King's death. */
    public int updateTerminal(AnimationController<?> controller, int terminalType,
                              long terminalStartGameTime, int terminalDurationTicks,
                              long currentGameTime) {
        int safeDuration = Math.max(1, terminalDurationTicks);
        if (eventType != terminalType || startGameTime != terminalStartGameTime
                || lifecycle == Lifecycle.NONE || lifecycle == Lifecycle.EXPIRED) {
            accept(terminalType, terminalStartGameTime, safeDuration);
        }
        if (!SynchronizedAnimationController.revalidateEvent(
                controller, eventType, startGameTime, durationTicks, currentGameTime)) {
            lifecycle = Lifecycle.EXPIRED;
            return 0;
        }
        lifecycle = Lifecycle.ACTIVE_VISIBLE;
        return eventType;
    }

    /**
     * A clip only starts once the blend into it is done, so an event timed to the clip's own length would
     * cut its end off and the limbs would snap home. A newer event may still take over as soon as this
     * one is over.
     */
    private void keepClipWhole(AnimationController<?> controller) {
        AnimationProcessor.QueuedAnimation current = controller.getCurrentAnimation();
        if (controller instanceof SynchronizedAnimationController<?> synchronizedController && current != null
                && controller.getAnimationState() == AnimationController.State.RUNNING
                && current.loopType() != Animation.LoopType.LOOP) {
            tailTicks = Math.max(tailTicks,
                    synchronizedController.ticksPastEvent(current.animation().length(), durationTicks));
        }
    }

    private void accept(int type, long start, int duration) {
        AnimationDebug.log("accept: type={} start={} duration={} (previous type={} start={})",
                type, start, duration, eventType, startGameTime);
        eventType = type;
        startGameTime = start;
        durationTicks = duration;
        tailTicks = 0;
        lastEvaluationGameTime = Long.MIN_VALUE;
        lifecycle = Lifecycle.ACTIVE_VISIBLE;
    }

    private void expireIfNecessary(long currentGameTime) {
        if ((lifecycle == Lifecycle.ACTIVE_VISIBLE || lifecycle == Lifecycle.ACTIVE_AFTER_RENDER_GAP)
                && currentGameTime >= startGameTime + durationTicks + tailTicks) {
            AnimationDebug.log("expired: type={} start={} now={}", eventType, startGameTime, currentGameTime);
            lifecycle = Lifecycle.EXPIRED;
        }
    }
}
