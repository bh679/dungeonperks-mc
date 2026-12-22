package games.brennan.dungeonperks.perks.effects.lover;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendKindTest {

    private static final UUID ME = UUID.randomUUID(), OTHER = UUID.randomUUID();

    @Test
    void ownSummonIsASummon() {
        assertEquals(FriendKind.SUMMONS, FriendKind.ownedKind(ME, ME, null));
    }

    @Test
    void ownConvertIsAConvert() {
        assertEquals(FriendKind.CONVERTS, FriendKind.ownedKind(ME, null, ME));
    }

    @Test
    void someoneElsesSummonOrConvertIsNoFriend() {
        assertNull(FriendKind.ownedKind(ME, OTHER, null));
        assertNull(FriendKind.ownedKind(ME, null, OTHER));
    }

    @Test
    void aSummonIsASummonFirst() {
        assertEquals(FriendKind.SUMMONS, FriendKind.ownedKind(ME, ME, OTHER));
        assertNull(FriendKind.ownedKind(ME, OTHER, ME));
    }

    @Test
    void ownedOnlyWithASummonerOrLiveConverter() {
        // an expired convert has no converter: it falls back to the ordinary rules
        assertFalse(FriendKind.isOwned(null, null));
        assertTrue(FriendKind.isOwned(ME, null));
        assertTrue(FriendKind.isOwned(null, OTHER));
    }

    @Test
    void onlyConvertsStartOff() {
        for (FriendKind k : FriendKind.values()) assertEquals(k != FriendKind.CONVERTS, k.onByDefault(), k.id());
    }

    @Test
    void idsRoundTrip() {
        for (FriendKind k : FriendKind.values()) assertEquals(k, FriendKind.byId(k.id()));
        assertNull(FriendKind.byId("nope"));
    }
}
