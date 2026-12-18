package games.brennan.dungeonperks.perks;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One set of perk unlocks per difficulty: what a login loads, and how the save keeps them apart. */
class PerkProfilesTest {

    private static final Map<String, Integer> SAVED = Map.of("health", 3);
    private static final Map<String, Integer> WORLD = Map.of("health", 1, "speed", 2);

    @Test
    @DisplayName("an honest login takes the save, never the world's copy")
    void saveWins() {
        assertEquals(SAVED, PerkProfiles.loginUnlocks(true, SAVED, WORLD, false));
    }

    @Test
    @DisplayName("a difficulty with nothing saved starts empty, even when another difficulty has a save")
    void emptyProfile() {
        assertEquals(Map.of(), PerkProfiles.loginUnlocks(true, Map.of(), WORLD, false));
    }

    @Test
    @DisplayName("Free Play keeps this world's purchases on top of the save")
    void freePlayMerges() {
        assertEquals(Map.of("health", 3, "speed", 2), PerkProfiles.loginUnlocks(true, SAVED, WORLD, true));
    }

    @Test
    @DisplayName("a world from before the save is adopted once, and never from Free Play")
    void adoption() {
        assertEquals(WORLD, PerkProfiles.loginUnlocks(false, Map.of(), WORLD, false));
        assertTrue(PerkProfiles.adoptsWorldCopy(false, WORLD, false));
        assertFalse(PerkProfiles.adoptsWorldCopy(true, WORLD, false));
        assertFalse(PerkProfiles.adoptsWorldCopy(false, WORLD, true));
        assertFalse(PerkProfiles.adoptsWorldCopy(false, Map.of(), false));
    }

    @Test
    @DisplayName("active points are capped at the new unlock level, and dropped where locked")
    void clampsActive() {
        PerkState state = PerkState.of(Map.of("health", 2), Map.of("health", 5, "speed", 1));
        assertEquals(2, state.activePoints("health"));
        assertEquals(0, state.activePoints("speed"));
    }

    @Test
    @DisplayName("each difficulty's unlocks are saved apart")
    void partitionsApart() {
        CompoundTag root = PerkProfileStore.withUnlockLevel(new CompoundTag(), "normal", "health", 3);
        root = PerkProfileStore.withUnlockLevel(root, "hard", "speed", 1);
        assertEquals(Map.of("health", 3), PerkProfileStore.unlocksIn(root, "normal"));
        assertEquals(Map.of("speed", 1), PerkProfileStore.unlocksIn(root, "hard"));
        assertEquals(Map.of(), PerkProfileStore.unlocksIn(root, "easy"));
    }

    @Test
    @DisplayName("a level of zero removes the perk from that difficulty only")
    void levelZeroRemoves() {
        CompoundTag root = PerkProfileStore.withUnlocks(new CompoundTag(), "normal", Map.of("health", 3, "speed", 1));
        root = PerkProfileStore.withUnlockLevel(root, "normal", "health", 0);
        assertEquals(Map.of("speed", 1), PerkProfileStore.unlocksIn(root, "normal"));
    }

    @Test
    @DisplayName("parking keeps the unlocks, and writes never change the tag they were given")
    void parkingKeepsUnlocks() {
        CompoundTag before = PerkProfileStore.withUnlockLevel(new CompoundTag(), "normal", "health", 3);
        CompoundTag parked = PerkProfileStore.withParked(before, "normal",
            new PerkProfileStore.Parked(Map.of("health", 2), 4));
        assertEquals(Map.of("health", 3), PerkProfileStore.unlocksIn(parked, "normal"));
        assertEquals(new PerkProfileStore.Parked(Map.of("health", 2), 4), PerkProfileStore.parkedIn(parked, "normal"));
        assertEquals(PerkProfileStore.Parked.NONE, PerkProfileStore.parkedIn(before, "normal"));
    }

    @Test
    @DisplayName("parked ranks come back once: taking them leaves nothing behind")
    void parkedTakenOnce() {
        CompoundTag root = PerkProfileStore.withParked(new CompoundTag(), "normal",
            new PerkProfileStore.Parked(Map.of("health", 2), 4));
        CompoundTag taken = PerkProfileStore.withParked(root, "normal", PerkProfileStore.Parked.NONE);
        assertEquals(PerkProfileStore.Parked.NONE, PerkProfileStore.parkedIn(taken, "normal"));
    }

    @Test
    @DisplayName("Free Play unlocks save beside the profile and never into it")
    void freePlayPartitionApart() {
        String fp = PerkProfiles.freePlayKey("normal");
        assertNotEquals("normal", fp);
        assertNotEquals(PerkProfiles.freePlayKey(PerkProfiles.TEST_KEY), PerkProfiles.TEST_KEY);
        CompoundTag root = PerkProfileStore.withUnlockLevel(new CompoundTag(), fp, "health", 3);
        assertEquals(Map.of(), PerkProfileStore.unlocksIn(root, "normal"));
        assertEquals(Map.of("health", 3), PerkProfileStore.unlocksIn(root, fp));
    }

    @Test
    @DisplayName("a restore raises perks and never lowers one, and leaves the rest of the save alone")
    void restoreOnlyRaises() {
        CompoundTag before = PerkProfileStore.withUnlocks(
            PerkProfileStore.withFirstAppleFound(new CompoundTag()), "normal", Map.of("health", 3, "speed", 1));
        CompoundTag after = PerkProfileStore.withHigherUnlocks(before,
            Map.of("normal", Map.of("health", 1, "speed", 2), "hard_freeplay", Map.of("jump", 1)));
        assertEquals(Map.of("health", 3, "speed", 2), PerkProfileStore.unlocksIn(after, "normal"));
        assertEquals(Map.of("jump", 1), PerkProfileStore.unlocksIn(after, "hard_freeplay"));
        assertEquals(2, PerkProfileStore.raisedBetween(before, after));
        assertEquals(0, PerkProfileStore.raisedBetween(after, after));
        assertTrue(PerkProfileStore.firstAppleFoundIn(after));
        assertEquals(Map.of("normal", Map.of("health", 3, "speed", 1)), PerkProfileStore.allUnlocksIn(before));
    }

    @Test
    @org.junit.jupiter.api.Disabled("checks Dungeon Train as the host; runs in Dungeon Train")
    @DisplayName("only profiles this game has take restored perks")
    void restorableProfiles() {
        for (String key : java.util.List.of("peaceful", "easy", "normal", "hard", "hard_freeplay", "perktest", "perktest_freeplay", "all", "all_freeplay")) {
            assertTrue(PerkProfiles.isProfile(key), key);
        }
        assertFalse(PerkProfiles.isProfile("PastLives"));
        assertFalse(PerkProfiles.isProfile("shared"));
    }

    @Test
    @DisplayName("old per-difficulty unlocks fold into one shared set, once, each perk at its highest level")
    void foldsDifficulties() {
        CompoundTag root = PerkProfileStore.withUnlocks(new CompoundTag(), "normal", Map.of("health", 3, "speed", 1));
        root = PerkProfileStore.withUnlocks(root, "hard", Map.of("health", 1, "jump", 2));
        root = PerkProfileStore.withUnlocks(root, "hard_freeplay", Map.of("totem", 1));
        root = PerkProfileStore.withParked(root, "hard", new PerkProfileStore.Parked(Map.of("health", 1), 4));
        java.util.List<String> difficulties = java.util.List.of("peaceful", "easy", "normal", "hard");

        CompoundTag folded = PerkProfileStore.withSharedUnlocks(root, difficulties);
        assertEquals(Map.of("health", 3, "speed", 1, "jump", 2), PerkProfileStore.unlocksIn(folded, PerkProfiles.SHARED_KEY));
        assertEquals(Map.of("totem", 1), PerkProfileStore.unlocksIn(folded, PerkProfiles.freePlayKey(PerkProfiles.SHARED_KEY)));
        assertEquals(Map.of(), PerkProfileStore.unlocksIn(folded, "normal"));
        assertEquals(Map.of(), PerkProfileStore.unlocksIn(folded, "hard"));
        assertEquals(4, PerkProfileStore.parkedIn(folded, "hard").points(), "parked points stay on their difficulty");

        // A second pass changes nothing, even if an old set somehow came back.
        CompoundTag again = PerkProfileStore.withUnlocks(folded, "easy", Map.of("speed", 9));
        assertTrue(again == PerkProfileStore.withSharedUnlocks(again, difficulties));
    }

    @Test
    @DisplayName("an old backup's per-difficulty unlocks restore into the shared set")
    void backupFoldsIntoShared() {
        Map<String, Map<String, Integer>> restored = new java.util.LinkedHashMap<>();
        restored.put("normal", Map.of("health", 2));
        restored.put("hard", Map.of("health", 3, "speed", 1));
        restored.put("hard_freeplay", Map.of("jump", 1));
        restored.put("perktest", Map.of("totem", 1));
        Map<String, Map<String, Integer>> shared = PerkProfiles.toShared(restored, java.util.List.of("normal", "hard"));
        assertEquals(Map.of("health", 3, "speed", 1), shared.get(PerkProfiles.SHARED_KEY));
        assertEquals(Map.of("jump", 1), shared.get("all_freeplay"));
        assertEquals(Map.of("totem", 1), shared.get("perktest"));
        assertFalse(shared.containsKey("normal"));
    }

    @Test
    @DisplayName("a trim lowers the live levels it took from the save, and leaves Free Play's own alone")
    void trimLowersLive() {
        Map<String, Integer> live = Map.of("health", 3, "speed", 2, "jump", 4);
        Map<String, Integer> out = PerkProfiles.lowered(live, Map.of("health", 3, "speed", 2), Map.of("health", 1));
        assertEquals(Map.of("health", 1, "jump", 4), out);
    }
}
