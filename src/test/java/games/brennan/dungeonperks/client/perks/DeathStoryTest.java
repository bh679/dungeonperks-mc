package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.client.perks.host.PerksClientHost;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Which lines the death perks menu tells, and how long each holds. */
class DeathStoryTest {

    private static final PerkMenuSnapshot POINTED =
        new PerkMenuSnapshot(Map.of("health", 3, "speed", 2), Map.of("health", 3, "speed", 1), 4, 2);
    private static final PerkMenuSnapshot NO_POINTS = new PerkMenuSnapshot(Map.of("health", 3), Map.of(), 4, 0);

    @Test
    @DisplayName("every beat has its line, each held for the host's time for it")
    void fullStory() {
        DeathStory s = DeathStory.of(new int[] {4, 7}, new int[] {71, 96}, POINTED, "en_us");
        for (int i = 0; i < MenuReveal.BEATS; i++) {
            assertNotNull(s.line(i), "beat " + i);
            assertEquals(PerksClientHost.get().storyLineMs(s.line(i).getString()), s.beats()[i], "beat " + i);
        }
    }

    @Test
    @DisplayName("no points this life: no active line and its beat takes no time")
    void noActive() {
        DeathStory s = DeathStory.of(new int[] {1, 1}, null, NO_POINTS, "en_us");
        assertNull(s.line(MenuReveal.BEAT_ACTIVE));
        assertEquals(0, s.beats()[MenuReveal.BEAT_ACTIVE]);
    }

    @Test
    @DisplayName("no stats from the server: no earned line, the stars hold the shortest time")
    void noStats() {
        DeathStory s = DeathStory.of(null, null, NO_POINTS, "en_us");
        assertNull(s.line(MenuReveal.BEAT_STARS));
        assertEquals(PerksClientHost.get().minStoryLineMs(), s.beats()[MenuReveal.BEAT_STARS]);
        assertNotNull(s.line(MenuReveal.BEAT_SELECT));
    }

    @Test
    @DisplayName("the line out of range is none")
    void outOfRange() {
        DeathStory s = DeathStory.of(null, null, NO_POINTS, "en_us");
        assertNull(s.line(-1));
        assertNull(s.line(MenuReveal.BEATS));
    }

    private static Object[] args(Component line) {
        return ((TranslatableContents) line.getContents()).getArgs();
    }

    /** The number in a line's one plural argument. */
    private static Object number(DeathStory s, int beat) {
        return args((Component) args(s.line(beat))[0])[0];
    }

    @Test
    @DisplayName("past lives have their own line, and their points join this life's")
    void pastLives() {
        DeathStory s = DeathStory.of(new int[] {0, 0}, new int[] {71, 96}, PerkMenuSnapshot.EMPTY, "en_us");
        assertEquals("0", number(s, MenuReveal.BEAT_STARS).toString());
        assertEquals("71", number(s, MenuReveal.BEAT_PAST).toString());
        assertEquals("96", number(s, MenuReveal.BEAT_EARNED).toString());
        DeathStory both = DeathStory.of(new int[] {3, 5}, new int[] {71, 96}, PerkMenuSnapshot.EMPTY, "en_us");
        assertEquals("101", number(both, MenuReveal.BEAT_EARNED).toString());
    }

    @Test
    @DisplayName("no past lives to tell: no line, no time, this life's points alone")
    void noPastLives() {
        DeathStory s = DeathStory.of(new int[] {3, 5}, null, NO_POINTS, "en_us");
        assertNull(s.line(MenuReveal.BEAT_PAST));
        assertEquals(0, s.beats()[MenuReveal.BEAT_PAST]);
        assertEquals("5", number(s, MenuReveal.BEAT_EARNED).toString());
    }

    @Test
    @DisplayName("past lives are told once: story unseen, nothing unlocked, and something to tell")
    void pastToldOnce() {
        int[] past = {71, 96};
        assertSame(past, DeathStory.pastToTell(past, true, PerkMenuSnapshot.EMPTY));
        assertNull(DeathStory.pastToTell(past, false, PerkMenuSnapshot.EMPTY), "the story has been seen");
        assertNull(DeathStory.pastToTell(past, true, NO_POINTS), "perks already unlocked");
        assertNull(DeathStory.pastToTell(new int[] {0, 0}, true, PerkMenuSnapshot.EMPTY), "a new player");
        assertNull(DeathStory.pastToTell(null, true, PerkMenuSnapshot.EMPTY), "a host that can't say");
    }
}
