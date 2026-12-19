package games.brennan.dungeonperks.client.perks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PointPreviewTest {
    @Test
    void nextPointWhileBelowTheUnlockLevel() {
        assertEquals(3, PointPreview.next(2, 5));
        assertEquals(1, PointPreview.next(0, 1));
    }

    @Test
    void noNextPointWhenFull() {
        assertEquals(-1, PointPreview.next(5, 5));
    }

    @Test
    void noNextPointWhenLocked() {
        assertEquals(-1, PointPreview.next(0, 0));
    }
}
