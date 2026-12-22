package games.brennan.dungeonperks.perks.effects.lover;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendTogglesTest {

    private static final String SHARE = LoverPerkIds.SHARE_HEARTS, AURA = LoverPerkIds.AURA;

    @Test
    void defaultsHelpAllButConverts() {
        FriendToggles t = FriendToggles.empty();
        for (FriendKind k : FriendKind.values()) assertEquals(k.onByDefault(), t.allows(SHARE, k));
    }

    @Test
    void flipSwitchesOneKindOfOnePerk() {
        FriendToggles t = FriendToggles.empty().flipped(SHARE, FriendKind.CONVERTS).flipped(SHARE, FriendKind.PETS);
        assertTrue(t.allows(SHARE, FriendKind.CONVERTS));
        assertFalse(t.allows(SHARE, FriendKind.PETS));
        assertFalse(t.allows(AURA, FriendKind.CONVERTS));
        assertTrue(t.allows(AURA, FriendKind.PETS));
    }

    @Test
    void flippingTwiceIsBackToDefault() {
        FriendToggles t = FriendToggles.empty().flipped(AURA, FriendKind.SUMMONS).flipped(AURA, FriendKind.SUMMONS);
        assertTrue(t.isEmpty());
        assertTrue(t.allows(AURA, FriendKind.SUMMONS));
    }

    @Test
    void codecRoundTrips() {
        FriendToggles t = FriendToggles.empty().flipped(SHARE, FriendKind.CONVERTS).flipped(AURA, FriendKind.PLAYERS);
        JsonElement json = FriendToggles.CODEC.encodeStart(JsonOps.INSTANCE, t).getOrThrow();
        assertEquals(t, FriendToggles.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void unknownKindsInASaveAreDropped() {
        JsonElement json = com.google.gson.JsonParser.parseString("{\"" + SHARE + "\":[\"pets\",\"dragons\"]}");
        FriendToggles t = FriendToggles.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertFalse(t.allows(SHARE, FriendKind.PETS));
    }
}
