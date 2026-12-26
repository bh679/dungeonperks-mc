package games.brennan.dungeonperks.perks;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Perks effect's icon: which perks it shows, and where. */
class PerksEffectIconTest {

    /** Every perk unlocked far enough for its points, activated in the order given. */
    private static PerkState held(Object... idsAndRanks) {
        Map<String, Integer> active = new LinkedHashMap<>();
        for (int i = 0; i < idsAndRanks.length; i += 2) active.put((String) idsAndRanks[i], (Integer) idsAndRanks[i + 1]);
        return PerkState.of(active, active);
    }

    @Test
    void mostPointsFirst() {
        assertEquals(List.of("luck", "speed", "damage", "health"),
            PerksEffectIcon.topPerks(held("health", 1, "damage", 2, "speed", 3, "luck", 4)));
    }

    @Test
    void onlyTheTopFour() {
        assertEquals(List.of("crits", "luck", "speed", "damage"),
            PerksEffectIcon.topPerks(held("health", 1, "damage", 2, "speed", 3, "luck", 4, "crits", 5)));
    }

    @Test
    void tiesGoToThePerkActivatedFirst() {
        assertEquals(List.of("speed", "luck", "health", "damage"),
            PerksEffectIcon.topPerks(held("luck", 2, "health", 2, "speed", 3, "damage", 2, "crits", 2)));
    }

    @Test
    void fewerThanFourShowsWhatIsHeld() {
        assertEquals(List.of("damage", "health"), PerksEffectIcon.topPerks(held("health", 1, "damage", 2)));
        assertEquals(List.of(), PerksEffectIcon.topPerks(PerkState.EMPTY));
    }

    @Test
    void lockedPerksAndPerksWithoutAPictureAreLeftOut() {
        PerkState state = PerkState.of(Map.of("health", 1, "not-a-perk", 9), Map.of("health", 1, "speed", 5, "not-a-perk", 9));
        assertEquals(List.of("health"), PerksEffectIcon.topPerks(state));
    }

    @Test
    void oneCellPerPictureInsideTheIconAndNoneOverlap() {
        for (int n = 0; n <= PerksEffectIcon.MAX_PERKS; n++) {
            List<PerksEffectIcon.Cell> cells = PerksEffectIcon.cells(n);
            assertEquals(n, cells.size());
            for (int i = 0; i < n; i++) {
                PerksEffectIcon.Cell a = cells.get(i);
                assertTrue(a.x() >= 0 && a.y() >= 0 && a.x() + a.size() <= PerksEffectIcon.SIZE
                    && a.y() + a.size() <= PerksEffectIcon.SIZE, n + " perks: " + a + " leaves the icon");
                for (int j = i + 1; j < n; j++) {
                    PerksEffectIcon.Cell b = cells.get(j);
                    assertFalse(a.x() < b.x() + b.size() && b.x() < a.x() + a.size()
                        && a.y() < b.y() + b.size() && b.y() < a.y() + a.size(), n + " perks: " + a + " overlaps " + b);
                }
            }
        }
    }
}
