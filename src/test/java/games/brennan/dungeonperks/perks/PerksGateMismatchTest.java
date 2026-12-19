package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.perks.host.HostMismatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A mismatch turns perks off everywhere, but a test world is still known as one (it stays off the record). */
class PerksGateMismatchTest {

    @AfterEach
    void reset() {
        HostMismatch.setForTests(null);
        PerksGate.setTestWorldForTests(false);
        PerksGate.clearClient();
    }

    @Test
    void onWithoutAMismatch() {
        PerksGate.setTestWorldForTests(true);
        assertTrue(PerksGate.isOn());
        PerksGate.setClient(true);
        assertTrue(PerksGate.isOnClient());
    }

    @Test
    void offWithAMismatchEvenInATestWorld() {
        HostMismatch.setForTests(new HostMismatch("0.4.0", "0.2562.0", true));
        PerksGate.setTestWorldForTests(true);
        PerksGate.setClient(true);
        assertFalse(PerksGate.isOn());
        assertFalse(PerksGate.isOnClient());
        assertTrue(PerksGate.isTestWorld());
    }
}
