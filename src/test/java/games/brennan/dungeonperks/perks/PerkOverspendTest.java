package games.brennan.dungeonperks.perks;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unlock levels never cost more Advancement Points than were earned. */
class PerkOverspendTest {

    private static final PerkTree TREE = PerkTreeLoader.parse(new StringReader("""
        {"v":1,
         "classes":[{"id":"c7","name":"Tank","color":"#e8956a"}],
         "perks":[
          {"id":"root","cls":null,"name":"The Engine","desc":"","x":400,"y":400},
          {"id":"health","cls":"c7","name":"Health","desc":"","tier":1,"x":460,"y":486},
          {"id":"speed","cls":"c7","name":"Speed","desc":"","tier":1,"x":336,"y":483},
          {"id":"armour","cls":"c7","name":"Armour","desc":"","tier":2,"x":479,"y":599},
          {"id":"totem","cls":"c7","name":"Totem","desc":"","tier":3,"x":541,"y":639}],
         "links":[
          {"a":"root","b":"health","kind":"req","oneWay":false},
          {"a":"root","b":"speed","kind":"req","oneWay":false},
          {"a":"health","b":"armour","kind":"req","oneWay":false},
          {"a":"armour","b":"totem","kind":"req","oneWay":false}]}
        """));

    private static Map<String, Integer> levels(Object... pairs) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], (Integer) pairs[i + 1]);
        return out;
    }

    @Test
    @DisplayName("unlocks the points cover are left exactly as they are")
    void coveredIsUntouched() {
        Map<String, Integer> unlocks = levels("health", 2, "armour", 1, "totem", 1);
        // 1*2 + 2 + 3 = 7
        PerkOverspend.Result r = PerkOverspend.trim(unlocks, levels("health", 2), 7, TREE);
        assertFalse(r.changed());
        assertEquals(unlocks, r.unlocks());
        assertEquals(0, r.refund());
    }

    @Test
    @DisplayName("the outermost tier goes first, and only as much as the shortfall needs")
    void outermostFirst() {
        Map<String, Integer> unlocks = levels("health", 2, "armour", 1, "totem", 1);
        PerkOverspend.Result r = PerkOverspend.trim(unlocks, Map.of(), 4, TREE);
        assertEquals(levels("health", 2, "armour", 1), r.unlocks());
        assertEquals(1, r.levelsRemoved());
        assertTrue(TREE.unlockCostOf(r.unlocks()) <= 4);
    }

    @Test
    @DisplayName("within a tier, the highest level comes down first")
    void highestLevelFirst() {
        PerkOverspend.Result r = PerkOverspend.trim(levels("health", 1, "speed", 3), Map.of(), 3, TREE);
        assertEquals(levels("health", 1, "speed", 2), r.unlocks());
    }

    @Test
    @DisplayName("nothing earned takes every paid unlock back")
    void nothingEarned() {
        PerkOverspend.Result r = PerkOverspend.trim(levels("health", 2, "totem", 1), Map.of(), 0, TREE);
        assertEquals(Map.of(), r.unlocks());
        assertEquals(3, r.levelsRemoved());
    }

    @Test
    @DisplayName("ranks above a lowered level go, and what they cost this life comes back")
    void ranksRefunded() {
        // 12 levels on 6 points: speed comes down to health's level, then they take turns, ending 3 and 3.
        Map<String, Integer> active = levels("health", 5, "speed", 7);
        PerkOverspend.Result r = PerkOverspend.trim(levels("health", 5, "speed", 7), active, 6, TREE);
        assertEquals(levels("health", 3, "speed", 3), r.unlocks());
        assertEquals(levels("health", 3, "speed", 3), r.active());
        assertEquals(PerkRankCost.totalCost(12) - PerkRankCost.totalCost(6), r.refund());
    }

    @Test
    @DisplayName("perks this tree doesn't know cost nothing and are never touched")
    void unknownLeftAlone() {
        PerkOverspend.Result r = PerkOverspend.trim(levels("retired_perk", 4, "health", 1), Map.of(), 0, TREE);
        assertEquals(levels("retired_perk", 4), r.unlocks());
    }

    @Test
    @DisplayName("active ranks keep their activation order")
    void keepsActiveOrder() {
        Map<String, Integer> active = levels("speed", 1, "health", 1);
        PerkOverspend.Result r = PerkOverspend.trim(levels("health", 1, "speed", 1, "totem", 1), active, 2, TREE);
        assertEquals(java.util.List.of("speed", "health"), java.util.List.copyOf(r.active().keySet()));
    }

    @Test
    @DisplayName("on the real tree, every unlock a trim leaves still has its path from the Engine")
    void neverStrandsOnBundledTree() throws java.io.IOException {
        PerkTree tree;
        try (var in = PerkOverspendTest.class.getResourceAsStream("/data/dungeontrain/perks/tree.json")) {
            tree = PerkTreeLoader.parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        Map<String, Integer> all = new LinkedHashMap<>();
        int i = 0;
        for (PerkTree.Perk p : tree.perks()) if (!p.isRoot()) all.put(p.id(), 1 + (i++ % 3));
        int total = tree.unlockCostOf(all);
        assertTrue(total > 0);
        for (int earned = total; earned >= 0; earned -= 7) {
            Map<String, Integer> left = PerkOverspend.trim(all, Map.of(), earned, tree).unlocks();
            assertTrue(tree.unlockCostOf(left) <= earned, "fits " + earned);
            java.util.Set<String> open = tree.openSet(left::containsKey, other -> false, false);
            for (String id : left.keySet()) assertTrue(open.contains(id), id + " stranded at " + earned);
        }
    }
}
