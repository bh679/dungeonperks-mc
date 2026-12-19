package games.brennan.dungeonperks.perks.host;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Inside Dungeon Train: every host fits, perks run as the train says; one that is missing or lacks a method
 * switches perks off; no usable PerksHost stops loading. On its own the mod plays standalone.
 */
class HostLoaderTest {

    private static final String PERKS_HOST = "games.brennan.dungeonperks.perks.host.PerksHost";
    private static final String CARRIAGE_HOST = "games.brennan.dungeonperks.perks.host.CarriageHost";
    private static final String SKY_HOST = "games.brennan.dungeonperks.client.perks.host.SkyHost";

    @Test
    void fitsWhenEveryHostAnswersEverything() {
        assertEquals(HostFit.FITS, HostFit.of(Map.of(PERKS_HOST, Set.of(), CARRIAGE_HOST, Set.of())));
    }

    @Test
    void perksOffWhenAnotherHostIsMissing() {
        assertEquals(HostFit.PERKS_OFF, HostFit.of(Map.of(PERKS_HOST, Set.of(), SKY_HOST, Set.of(HostFit.WHOLE_HOST))));
    }

    @Test
    void perksOffWhenAMethodIsMissing() {
        assertEquals(HostFit.PERKS_OFF, HostFit.of(Map.of(PERKS_HOST, Set.of("levelTier"))));
        assertEquals(HostFit.PERKS_OFF, HostFit.of(Map.of(PERKS_HOST, Set.of(), CARRIAGE_HOST, Set.of("bringTo"))));
    }

    @Test
    void stopsWhenPerksHostIsMissing() {
        assertEquals(HostFit.STOP, HostFit.of(Map.of(PERKS_HOST, Set.of(HostFit.WHOLE_HOST))));
    }

    @Test
    void stopsWhenTestWorldsCannotBeRecognised() {
        assertEquals(HostFit.STOP, HostFit.of(Map.of(PERKS_HOST, Set.of("isPerksTestWorld"))));
        assertEquals(HostFit.STOP, HostFit.of(Map.of(PERKS_HOST, Set.of("markPerksTestWorld"))));
    }

    @Test
    void theMessageNamesWhatIsMissingAndBothVersions() {
        String message = HostLoader.describe(Map.of(PERKS_HOST, Set.of("levelTier"), SKY_HOST, Set.of(HostFit.WHOLE_HOST)),
            "0.4.0", "0.2562.0");
        assertTrue(message.contains("PerksHost.levelTier"), message);
        assertTrue(message.contains("SkyHost"), message);
        assertTrue(message.contains("0.4.0") && message.contains("0.2562.0"), message);
    }

    @Test
    void everyHostKindIsCheckedOnTheRightSide() {
        assertEquals(List.of(PERKS_HOST, CARRIAGE_HOST), HostLoader.COMMON_HOSTS);
        assertEquals(List.of("games.brennan.dungeonperks.client.perks.host.PerksClientHost", SKY_HOST),
            HostLoader.CLIENT_HOSTS);
    }

    @Test
    void noGameAndNoMismatchOutsideAModLoader() {
        assertFalse(HostLoader.hostGameLoaded());
        assertEquals(Optional.empty(), HostMismatch.current());
    }

    @Test
    void theStandaloneHostsAnswerEveryMethod() throws ClassNotFoundException {
        for (String kind : List.of("PerksHost", "CarriageHost", "PerksClientHost", "SkyHost")) {
            boolean client = kind.equals("PerksClientHost") || kind.equals("SkyHost");
            Class<?> type = Class.forName("games.brennan.dungeonperks." + (client ? "client." : "") + "perks.host." + kind,
                false, getClass().getClassLoader());
            Class<?> host = Class.forName("games.brennan.dungeonperks.host.standalone.Standalone" + kind,
                false, getClass().getClassLoader());
            assertEquals(Set.of(), HostFit.missingMethods(type, host), kind);
        }
    }
}
