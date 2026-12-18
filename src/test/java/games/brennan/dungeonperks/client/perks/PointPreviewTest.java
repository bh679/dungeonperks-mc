package games.brennan.dungeonperks.client.perks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PointPreviewTest {
    @Test
    void nextPointWhileBelowTheUnlockLevel() {
        assertEquals(3, PointPreview.next(false, 2, 5));
        assertEquals(1, PointPreview.next(false, 0, 1));
    }

    @Test
    void noNextPointWhenFullLockedOrUnlockingOnly() {
        assertEquals(-1, PointPreview.next(false, 5, 5));
        assertEquals(-1, PointPreview.next(false, 0, 0));
        assertEquals(-1, PointPreview.next(true, 2, 5));
    }

    @Test
    void filledBlockPreviewsTheNextPoint() {
        assertEquals(3, PointPreview.block(1, 2, 3));
        assertEquals(3, PointPreview.block(2, 2, 3));
    }

    @Test
    void fullRankFilledBlockKeepsItsOwnLevel() {
        assertEquals(3, PointPreview.block(3, 5, -1));
    }

    @Test
    void openBlockPreviewsItsOwnLevel() {
        assertEquals(4, PointPreview.block(4, 2, 3));
    }
}
