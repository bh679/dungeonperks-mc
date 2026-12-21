package games.brennan.dungeonperks.client.perks.draw;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where the effect list and its cards sit. */
class EffectListPositionTest {

    private static final int GUI_WIDTH = 176;

    @Test
    void vanillaListIsBesideTheInventory() {
        EffectListPosition list = EffectListPosition.vanilla(232, 97, GUI_WIDTH, 640, 3);
        assertEquals(new EffectListPosition(410, 97, true, 33, false), list);
        assertEquals(EffectCardTooltip.WIDE_WIDTH, list.cardWidth());
        assertTrue(list.fits(640));
    }

    @Test
    void cardsShrinkToIconsWithoutRoomForFullOnes() {
        assertTrue(EffectListPosition.vanilla(100, 0, GUI_WIDTH, 278 + 120, 3).wide());
        EffectListPosition narrow = EffectListPosition.vanilla(100, 0, GUI_WIDTH, 278 + 119, 3);
        assertFalse(narrow.wide());
        assertEquals(EffectCardTooltip.COMPACT_WIDTH, narrow.cardWidth());
        assertTrue(narrow.fits(278 + 32));
        assertFalse(narrow.fits(278 + 31));
    }

    @Test
    void everyCardFollowsAMovedList() {
        EffectListPosition lifted = new EffectListPosition(487, 61, true, 33, true);
        assertEquals(61, lifted.cardTop(0));
        assertEquals(61 + 4 * 33, lifted.cardTop(4));
        EffectListPosition squeezed = new EffectListPosition(487, 2, false, 20, true);
        assertEquals(2 + 7 * 20, squeezed.cardTop(7));
    }
}
