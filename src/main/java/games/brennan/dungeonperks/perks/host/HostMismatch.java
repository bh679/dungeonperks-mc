package games.brennan.dungeonperks.perks.host;

import java.util.Optional;

/**
 * This Dungeon Perks build does not fit the host game's build, so perks are off until the game restarts.
 * Set once while mods load ({@link HostLoader#checkHosts}), before any perk code asks.
 *
 * @param perksVersion this mod's version
 * @param gameVersion  the host game's version
 * @param launched     are perks live for everyone in the host game? Then their absence is felt.
 */
public record HostMismatch(String perksVersion, String gameVersion, boolean launched) {

    private static volatile HostMismatch current;

    /** The mismatch, or empty when everything fits (and always in standalone play). */
    public static Optional<HostMismatch> current() {
        return Optional.ofNullable(current);
    }

    /** Cheap enough for hot paths. */
    public static boolean present() {
        return current != null;
    }

    static void set(HostMismatch mismatch) {
        current = mismatch;
    }

    /** Unit tests only. Null clears it. */
    public static void setForTests(HostMismatch mismatch) {
        current = mismatch;
    }
}
