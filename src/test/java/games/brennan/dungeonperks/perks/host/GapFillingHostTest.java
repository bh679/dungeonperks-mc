package games.brennan.dungeonperks.perks.host;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The train answers what it can; the standalone host answers the rest. */
class GapFillingHostTest {

    public interface Host {
        String name();
        int level(int at);
        boolean launched();
        default String extra() {
            return "default";
        }
    }

    /** An old host: no {@code level}, and {@code launched} returns another type. */
    public static class OldHost {
        public String name() {
            return "old";
        }
        public Boolean launched() {
            return true;
        }
    }

    public static class Train implements Host {
        @Override public String name() {
            return "train";
        }
        @Override public int level(int at) {
            if (at == 1) throw new NoSuchMethodError("gone");
            if (at == 2) throw new IllegalStateException("real bug");
            return at;
        }
        @Override public boolean launched() {
            return true;
        }
    }

    public static class Alone implements Host {
        @Override public String name() {
            return "alone";
        }
        @Override public int level(int at) {
            return -at;
        }
        @Override public boolean launched() {
            return true;
        }
    }

    @Test
    void findsMethodsTheHostLacks() {
        assertEquals(Set.of("level", "launched"), HostFit.missingMethods(Host.class, OldHost.class));
        assertEquals(Set.of(), HostFit.missingMethods(Host.class, Train.class));
    }

    @Test
    void aMethodStillAbstractInTheHostCountsAsMissing() {
        assertEquals(Set.of("name", "level", "launched"), HostFit.missingMethods(Host.class, Host.class));
    }

    private static Host host(Set<String> missing, Set<String> mustAnswer) {
        return GapFillingHost.wrap(Host.class, new Train(), missing, Map.of("launched", false), mustAnswer, Alone::new);
    }

    @Test
    void theTrainAnswersWhatItCan() {
        Host host = host(Set.of("level"), Set.of());
        assertEquals("train", host.name());
        assertEquals("default", host.extra());
        assertEquals(-5, host.level(5));
    }

    @Test
    void launchedIsAlwaysNo() {
        assertFalse(host(Set.of(), Set.of()).launched());
    }

    @Test
    void aBrokenLinkInTheTrainIsFilledToo() {
        assertEquals(-1, host(Set.of(), Set.of()).level(1));
    }

    @Test
    void answersThatMustBeRightAreNeverFilled() {
        assertThrows(NoSuchMethodError.class, () -> host(Set.of(), Set.of("level")).level(1));
    }

    @Test
    void realErrorsComeThroughUnwrapped() {
        assertThrows(IllegalStateException.class, () -> host(Set.of(), Set.of()).level(2));
    }

    @Test
    void aWhollyMissingHostIsAllStandalone() {
        Host host = GapFillingHost.wrap(Host.class, null, Set.of(), Map.of(), Set.of(), Alone::new);
        assertEquals("alone", host.name());
        assertEquals("default", host.extra());
        assertEquals(host, host);
        host.hashCode();
        host.toString();
    }
}
