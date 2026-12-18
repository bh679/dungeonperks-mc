package games.brennan.dungeonperks.perks.host;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Inside Dungeon Train a missing host stops loading; on its own the mod falls back to standalone play. */
class HostLoaderTest {

    private static final String PERKS_HOST = "games.brennan.dungeonperks.perks.host.PerksHost";
    private static final String SKY_HOST = "games.brennan.dungeonperks.client.perks.host.SkyHost";

    @Test
    void standaloneWhenTheGameIsNotInstalled() {
        assertEquals(Optional.empty(), HostLoader.refusal(false, List.of(PERKS_HOST), "0.1.4", "unknown"));
    }

    @Test
    void goesOnWhenTheGameGaveEveryHost() {
        assertEquals(Optional.empty(), HostLoader.refusal(true, List.of(), "0.1.4", "0.2562.0"));
    }

    @Test
    void stopsWhenTheGameIsInstalledButAHostIsMissing() {
        Optional<String> message = HostLoader.refusal(true, List.of(PERKS_HOST, SKY_HOST), "0.1.4", "0.2562.0");
        assertTrue(message.isPresent());
        assertTrue(message.get().contains("PerksHost, SkyHost"), message.get());
        assertTrue(message.get().contains("0.1.4"), message.get());
        assertTrue(message.get().contains("0.2562.0"), message.get());
    }

    @Test
    void everyHostKindIsCheckedOnTheRightSide() {
        assertEquals(List.of(PERKS_HOST, "games.brennan.dungeonperks.perks.host.CarriageHost"), HostLoader.COMMON_HOSTS);
        assertEquals(List.of("games.brennan.dungeonperks.client.perks.host.PerksClientHost", SKY_HOST),
            HostLoader.CLIENT_HOSTS);
    }

    @Test
    void noGameOutsideAModLoader() {
        assertFalse(HostLoader.hostGameLoaded());
    }
}
