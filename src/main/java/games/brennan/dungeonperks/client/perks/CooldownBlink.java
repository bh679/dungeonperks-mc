package games.brennan.dungeonperks.client.perks;

/**
 * When a perk cooldown icon ({@link PerkCooldownIcons}) blinks: through the last {@link #BLINK_FRACTION}
 * of the cooldown's full length it swaps between its grey look and its ready colour, slowly at first
 * and faster as the cooldown runs out. Pure maths on ticks, so it can be tested without a game.
 *
 * <p>The client is only sent the time left, so the full length is the longest time left seen since
 * the cooldown began ({@link #observe}). A player who joins partway through sees that one blink late.
 */
final class CooldownBlink {

    /** The share of the full cooldown, at its end, that blinks. */
    static final double BLINK_FRACTION = 0.15;
    /** Blinks a second as the blinking starts, and as the cooldown reaches zero. */
    static final double SLOW_HZ = 1.5;
    static final double FAST_HZ = 5.0;
    /**
     * The server re-sets the effect when it drifts more than a second from the perk; a time left that
     * jumps up by more than this is a new cooldown, not a correction.
     */
    static final int NEW_COOLDOWN_JUMP_TICKS = 40;
    private static final double TICKS_PER_SECOND = 20.0;

    /** The full length so far and the time left last seen, in ticks. */
    record Seen(int total, int last) {}

    private CooldownBlink() {}

    /** The record after seeing {@code left} ticks left; {@code prev} is null for a cooldown not seen before. */
    static Seen observe(Seen prev, int left) {
        if (prev == null || left > prev.last() + NEW_COOLDOWN_JUMP_TICKS) return new Seen(left, left);
        return new Seen(Math.max(prev.total(), left), left);
    }

    /**
     * Whether the icon shows its ready colour now, with {@code left} ticks of a {@code total}-tick
     * cooldown to go. The blink's phase is the time since blinking began, at a rate rising straight
     * from {@link #SLOW_HZ} to {@link #FAST_HZ}, so it opens on colour and speeds up without jumps.
     */
    static boolean showReady(long left, long total) {
        if (total <= 0 || left <= 0) return false;
        double window = total * BLINK_FRACTION;
        if (left > window) return false;
        double windowSeconds = window / TICKS_PER_SECOND;
        double elapsed = (window - left) / TICKS_PER_SECOND;
        double cycles = SLOW_HZ * elapsed + (FAST_HZ - SLOW_HZ) * elapsed * elapsed / (2.0 * windowSeconds);
        return cycles - Math.floor(cycles) < 0.5;
    }
}
