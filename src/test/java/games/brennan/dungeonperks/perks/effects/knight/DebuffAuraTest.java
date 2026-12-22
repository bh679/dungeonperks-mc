package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.aura.AuraLadder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Debuff Aura's ladder against the design's table (2026-10-29, four debuffs since Harm 2026-12-22). */
final class DebuffAuraTest {

    private static int[] ranges(int rank) {
        return DebuffAura.shape(rank).ranges();
    }

    @Test
    @DisplayName("nothing at 0 points")
    void offAtZero() {
        assertEquals(0, DebuffAura.shape(0).count());
    }

    @Test
    @DisplayName("the design's table, point by point (2 blocks to start since 2026-12-22)")
    void table() {
        assertArrayEquals(new int[] {2}, ranges(1));
        assertArrayEquals(new int[] {3}, ranges(2));
        assertArrayEquals(new int[] {3, 2}, ranges(3));
        assertArrayEquals(new int[] {3, 3}, ranges(4));
        assertArrayEquals(new int[] {4, 4}, ranges(5));
        assertArrayEquals(new int[] {4, 4, 2}, ranges(6));
        assertArrayEquals(new int[] {4, 4, 4}, ranges(8));
        assertArrayEquals(new int[] {5, 5, 5}, ranges(9));
        assertArrayEquals(new int[] {5, 5, 5, 2}, ranges(10));
        assertArrayEquals(new int[] {5, 5, 5, 5}, ranges(13));
        assertArrayEquals(new int[] {6, 6, 6, 6}, ranges(14));
        assertEquals(0, DebuffAura.shape(14).levelUps());
    }

    @Test
    @DisplayName("from 15: a level round, then +1 to all, alternating, no cap")
    void alternating() {
        assertArrayEquals(new int[] {6, 6, 6, 6}, ranges(15));
        assertEquals(1, DebuffAura.shape(15).levelUps());
        assertArrayEquals(new int[] {7, 7, 7, 7}, ranges(16));
        assertEquals(1, DebuffAura.shape(16).levelUps());
        assertEquals(2, DebuffAura.shape(17).levelUps());
        assertArrayEquals(new int[] {14, 14, 14, 14}, ranges(30));
        assertEquals(8, DebuffAura.shape(30).levelUps());
        AuraLadder.Shape far = DebuffAura.shape(130);
        assertEquals(64, far.range(0));
        assertEquals(58, far.levelUps());
    }

    @Test
    @DisplayName("each point after the first changes something")
    void everyPointCounts() {
        for (int r = 1; r < 80; r++) {
            AuraLadder.Shape a = DebuffAura.shape(r), b = DebuffAura.shape(r + 1);
            boolean same = java.util.Arrays.equals(a.ranges(), b.ranges()) && a.levelUps() == b.levelUps();
            assertEquals(false, same, "point " + (r + 1));
        }
    }

    @Test
    @DisplayName("aura Wither leaves half a heart")
    void witherFloor() {
        assertEquals(1F, DebuffAuraEvents.flooredDamage(2F, 1F));
        assertEquals(0.5F, DebuffAuraEvents.flooredDamage(1.5F, 1F));
        assertEquals(0F, DebuffAuraEvents.flooredDamage(1F, 1F));
        assertEquals(0F, DebuffAuraEvents.flooredDamage(0.5F, 1F));
    }

    @Test
    @DisplayName("Glowing skips level rounds")
    void glowingNoLevels() {
        assertEquals(true, DebuffAura.NO_LEVELS.contains(net.minecraft.resources.ResourceLocation.withDefaultNamespace("glowing")));
        assertEquals(4, DebuffAura.POOL.size());
    }

    @Test
    @DisplayName("Harm: Healing on undead, Poison where it works, Wither otherwise")
    void harmKind() {
        assertEquals(DebuffAura.HarmKind.HEALING, DebuffAura.harmKind(true, false));
        assertEquals(DebuffAura.HarmKind.HEALING, DebuffAura.harmKind(true, true));
        assertEquals(DebuffAura.HarmKind.POISON, DebuffAura.harmKind(false, true));
        assertEquals(DebuffAura.HarmKind.WITHER, DebuffAura.harmKind(false, false));
    }

    @Test
    @DisplayName("Harm replaces Poison and Wither in the pool, and older lives read them as Harm")
    void harmInPool() {
        assertEquals(true, DebuffAura.POOL.contains(DebuffAura.HARM));
        assertEquals(DebuffAura.HARM, DebuffAura.ALIASES.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("poison")));
        assertEquals(DebuffAura.HARM, DebuffAura.ALIASES.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("wither")));
    }

    private static final net.minecraft.resources.ResourceLocation W = net.minecraft.resources.ResourceLocation.withDefaultNamespace("weakness"),
        S = net.minecraft.resources.ResourceLocation.withDefaultNamespace("slowness"), G = DebuffAura.GLOWING, H = DebuffAura.HARM;

    private static int[] ranges(int rank, net.minecraft.resources.ResourceLocation... order) {
        return DebuffAura.shape(rank, new games.brennan.dungeonperks.perks.aura.AuraDraws(java.util.List.of(order), java.util.List.of())).ranges();
    }

    @Test
    @DisplayName("Glowing 2nd: in at full range at 3, the next debuff from 4")
    void glowingSecond() {
        assertArrayEquals(new int[] {3, 3}, ranges(3, W, G, S, H));
        assertArrayEquals(new int[] {3, 3, 2}, ranges(4, W, G, S, H));
        assertArrayEquals(new int[] {3, 3, 3}, ranges(5, W, G, S, H));
        assertArrayEquals(new int[] {4, 4, 4}, ranges(6, W, G, S, H));
        assertArrayEquals(new int[] {4, 4, 4, 4}, ranges(9, W, G, S, H));
        assertArrayEquals(new int[] {5, 5, 5, 5}, ranges(10, W, G, S, H));
    }

    @Test
    @DisplayName("Glowing 3rd: in at full range at 6, the 4th from 7")
    void glowingThird() {
        assertArrayEquals(new int[] {4, 4}, ranges(5, W, S, G, H));
        assertArrayEquals(new int[] {4, 4, 4}, ranges(6, W, S, G, H));
        assertArrayEquals(new int[] {4, 4, 4, 2}, ranges(7, W, S, G, H));
        assertArrayEquals(new int[] {4, 4, 4, 4}, ranges(9, W, S, G, H));
    }

    @Test
    @DisplayName("Glowing 4th: in at full range at 10, level rounds from 11, then alternating")
    void glowingFourth() {
        assertArrayEquals(new int[] {5, 5, 5}, ranges(9, W, S, H, G));
        assertArrayEquals(new int[] {5, 5, 5, 5}, ranges(10, W, S, H, G));
        var draws = new games.brennan.dungeonperks.perks.aura.AuraDraws(java.util.List.of(W, S, H, G), java.util.List.of());
        assertEquals(0, DebuffAura.shape(10, draws).levelUps());
        assertEquals(1, DebuffAura.shape(11, draws).levelUps());
        assertArrayEquals(new int[] {6, 6, 6, 6}, DebuffAura.shape(12, draws).ranges());
        assertEquals(2, DebuffAura.shape(13, draws).levelUps());
    }

    @Test
    @DisplayName("Glowing drawn first in an old life keeps today's ladder")
    void glowingFirstOldLife() {
        assertArrayEquals(ranges(9), ranges(9, G, W, S, H));
    }

    @Test
    @DisplayName("rolls never draw Glowing first, and a Glowing draw brings the next one at once")
    void rolls() {
        java.util.Random random = new java.util.Random(7);
        games.brennan.dungeonperks.perks.aura.AuraDef def = DebuffAura.def();
        for (int i = 0; i < 400; i++) {
            var d = games.brennan.dungeonperks.perks.aura.AuraRoller.extend(def,
                games.brennan.dungeonperks.perks.aura.AuraDraws.EMPTY, 30, java.util.Set.of(), random::nextInt);
            assertEquals(false, d.effects().get(0).equals(G), "first draw " + d.effects());
            assertEquals(4, d.effects().size());
            int rank = 4;
            var small = games.brennan.dungeonperks.perks.aura.AuraRoller.extend(def,
                games.brennan.dungeonperks.perks.aura.AuraDraws.EMPTY, rank, java.util.Set.of(), random::nextInt);
            int expected = small.effects().get(1).equals(G) ? 3 : 2;
            assertEquals(expected, small.effects().size(), "rank 4 draws " + small.effects());
            assertEquals(expected, DebuffAura.shape(rank, small).count());
        }
    }
}
