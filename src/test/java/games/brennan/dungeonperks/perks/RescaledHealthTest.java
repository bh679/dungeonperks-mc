package games.brennan.dungeonperks.perks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RescaledHealthTest {

    @Test
    void healthKeepsItsShareOfTheNewMax() {
        assertEquals(10f, PerkAttributeModifiers.rescaledHealth(20f, 20f, 10f), "full stays full");
        assertEquals(5f, PerkAttributeModifiers.rescaledHealth(10f, 20f, 10f), "half stays half");
        assertEquals(12f, PerkAttributeModifiers.rescaledHealth(10f, 20f, 24f), "and on the way up");
    }

    @Test
    void healthNeverPassesTheMaxOrReachesZero() {
        assertEquals(10f, PerkAttributeModifiers.rescaledHealth(25f, 20f, 10f));
        assertTrue(PerkAttributeModifiers.rescaledHealth(0.01f, 20f, 10f) > 0f);
    }
}
