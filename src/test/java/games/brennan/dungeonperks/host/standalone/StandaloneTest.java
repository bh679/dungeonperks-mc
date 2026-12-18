package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.RepoPaths;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Standalone play's rules that need no running game. */
class StandaloneTest {

    @Test
    void levelsStepEveryThousandBlocksUpToTheCap() {
        assertEquals(0, StandaloneLevels.tierAt(0));
        assertEquals(0, StandaloneLevels.tierAt(999));
        assertEquals(1, StandaloneLevels.tierAt(1000));
        assertEquals(5, StandaloneLevels.tierAt(5500));
        assertEquals(StandaloneLevels.MAX_LEVEL, StandaloneLevels.tierAt(1_000_000));
    }

    @Test
    void harderChestsHoldApplesMoreOften() {
        double village = ChestApples.appleChance("village/village_plains_house");
        double dungeon = ChestApples.appleChance("simple_dungeon");
        double stronghold = ChestApples.appleChance("stronghold_library");
        double endCity = ChestApples.appleChance("end_city_treasure");
        assertTrue(village < dungeon && dungeon < stronghold && stronghold < endCity);
        assertEquals(ChestApples.UNLISTED_CHANCE, ChestApples.appleChance("some_new_chest"));
    }

    @Test
    void rarerChestsHoldRarerApplesMoreOften() {
        ChestApples.Rarity previous = null;
        for (ChestApples.Rarity r : ChestApples.Rarity.values()) {
            assertTrue(r.bite + r.core < 1.0, r + " leaves room for plain cosmic apples");
            if (previous != null) {
                assertTrue(r.bite >= previous.bite && r.core >= previous.core, r + " is at least as rich as " + previous);
            }
            previous = r;
        }
    }

    @Test
    void everyListedTableHasARarity() {
        for (String table : new String[] {"village/village_armorer", "spawn_bonus_chest", "shipwreck_supply",
                "simple_dungeon", "abandoned_mineshaft", "desert_pyramid", "jungle_temple", "pillager_outpost",
                "trial_chambers/corridor", "stronghold_corridor", "nether_bridge", "bastion_other", "woodland_mansion",
                "ancient_city", "trial_chambers/reward_rare", "end_city_treasure", "bastion_treasure",
                "trial_chambers/reward_ominous_rare"}) {
            assertTrue(ChestApples.rarityOf(table) != null, table);
        }
        assertNull(ChestApples.rarityOf("not_a_vanilla_chest"));
    }

    @Test
    void unlockingAnyTimeIsTheDefault() {
        assertTrue(StandaloneConfig.DEFAULT_UNLOCK_ANY_TIME);
    }

    @Test
    void everyHostHasAStandaloneAnswer() throws IOException {
        Path dir = RepoPaths.root().resolve("src/main/java/games/brennan/dungeonperks/host/standalone");
        for (String host : new String[] {"StandalonePerksHost", "StandaloneCarriageHost",
                "StandalonePerksClientHost", "StandaloneSkyHost"}) {
            assertTrue(Files.exists(dir.resolve(host + ".java")), host);
        }
    }
}
