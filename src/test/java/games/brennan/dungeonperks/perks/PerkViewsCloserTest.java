package games.brennan.dungeonperks.perks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PerkViewsCloserTest {

    @Test
    void closesHalfASecondAfterTheLastPoint() {
        assertEquals(500, PerkViewsCloser.DELAY_MS);
        assertFalse(PerkViewsCloser.closeNow(499, 500, false));
        assertTrue(PerkViewsCloser.closeNow(500, 500, false));
    }

    @Test
    void anAffordablePerkKeepsThemOpen() {
        assertFalse(PerkViewsCloser.closeNow(9000, 500, true));
    }
}
