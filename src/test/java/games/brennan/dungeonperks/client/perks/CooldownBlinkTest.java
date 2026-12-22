package games.brennan.dungeonperks.client.perks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CooldownBlinkTest {

    private static final int TOTAL = 6000; // a five-minute cooldown

    @Test
    void neverBlinksBeforeTheLastFifteenPercent() {
        for (int left = TOTAL; left > TOTAL * CooldownBlink.BLINK_FRACTION; left--) {
            assertFalse(CooldownBlink.showReady(left, TOTAL), "left " + left);
        }
    }

    @Test
    void opensOnTheReadyColour() {
        assertTrue(CooldownBlink.showReady((long) (TOTAL * CooldownBlink.BLINK_FRACTION), TOTAL));
    }

    @Test
    void blinksThroughTheLastFifteenPercent() {
        int window = (int) (TOTAL * CooldownBlink.BLINK_FRACTION);
        int ready = 0;
        for (int left = window; left > 0; left--) {
            if (CooldownBlink.showReady(left, TOTAL)) ready++;
        }
        // about half the time on each look
        assertTrue(ready > window * 0.4 && ready < window * 0.6, "ready ticks " + ready + " of " + window);
    }

    @Test
    void blinksFasterNearZero() {
        int window = (int) (TOTAL * CooldownBlink.BLINK_FRACTION);
        assertTrue(switches(window, window - 200) < switches(200, 0),
            "early " + switches(window, window - 200) + " late " + switches(200, 0));
    }

    @Test
    void nothingToBlinkWithoutALength() {
        assertFalse(CooldownBlink.showReady(10, 0));
        assertFalse(CooldownBlink.showReady(10, -5));
        assertFalse(CooldownBlink.showReady(0, TOTAL));
    }

    @Test
    void fullLengthIsTheLongestTimeLeftSeen() {
        CooldownBlink.Seen seen = CooldownBlink.observe(null, 6000);
        seen = CooldownBlink.observe(seen, 5980);
        seen = CooldownBlink.observe(seen, 5995); // a server correction, not a new cooldown
        assertEquals(6000, seen.total());
        assertEquals(5995, seen.last());
    }

    @Test
    void aJumpUpStartsANewCooldown() {
        CooldownBlink.Seen seen = CooldownBlink.observe(CooldownBlink.observe(null, 8000), 30);
        seen = CooldownBlink.observe(seen, 4000);
        assertEquals(4000, seen.total());
    }

    private static int switches(int from, int to) {
        int count = 0;
        boolean was = CooldownBlink.showReady(from, TOTAL);
        for (int left = from - 1; left > to; left--) {
            boolean now = CooldownBlink.showReady(left, TOTAL);
            if (now != was) count++;
            was = now;
        }
        return count;
    }
}
