package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.aura.AuraLadder;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Debuff Aura's ladder against the design's table (2026-10-29, four debuffs since Harm 2026-12-22, chosen since 2026-12-23). */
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
}
