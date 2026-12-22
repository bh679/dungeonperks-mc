package games.brennan.dungeonperks.perks.effects.lover;

/**
 * The local player's Helps switches as the server last sent them. Plain data, safe to load on either
 * side; only the client writes it (from {@link FriendTogglesSyncPacket}).
 */
public final class FriendTogglesClientState {

    private static volatile FriendToggles toggles = FriendToggles.empty();

    private FriendTogglesClientState() {}

    static void set(FriendToggles t) {
        toggles = t;
    }

    public static FriendToggles get() {
        return toggles;
    }
}
