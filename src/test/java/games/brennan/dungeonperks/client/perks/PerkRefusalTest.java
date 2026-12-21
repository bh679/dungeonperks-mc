package games.brennan.dungeonperks.client.perks;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerkRefusalTest {

    @Test
    @DisplayName("a perk is at its limit only while the points spent don't open the next five")
    void atLimit() {
        assertTrue(PerkRefusal.atLimit(5, 38));
        assertTrue(PerkRefusal.atLimit(5, 49));
        assertFalse(PerkRefusal.atLimit(5, 50));
        assertFalse(PerkRefusal.atLimit(4, 0), "room left below the limit");
        assertTrue(PerkRefusal.atLimit(10, 99));
        assertFalse(PerkRefusal.atLimit(0, 0), "a locked perk has no limit to hit");
    }

    @Test
    @DisplayName("the note names the whole total, not what is left")
    void totalNeeded() {
        assertEquals(50, PerkRefusal.totalNeeded(5));
        assertEquals(100, PerkRefusal.totalNeeded(10));
        assertEquals(150, PerkRefusal.totalNeeded(15));
    }

    @Test
    @DisplayName("the server's limit refusal gets the same note as the client's")
    void limitKeys() {
        assertTrue(PerkRefusal.isLimitKey(PerkRefusal.LIMIT_KEY));
        assertTrue(PerkRefusal.isLimitKey("gui.dungeontrain.perks.refused.gate"));
        assertFalse(PerkRefusal.isLimitKey("gui.dungeontrain.perks.refused.points"));
        assertFalse(PerkRefusal.isLimitKey(null));
    }
}
