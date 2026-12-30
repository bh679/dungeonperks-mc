package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraLadder;
import games.brennan.dungeonperks.perks.effects.lover.LoverAura;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Debuff Aura's ladder against the design's table (2026-10-29, chosen since 2026-12-23, six debuffs since Mining Fatigue 2026-12-30). */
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
        assertArrayEquals(new int[] {6, 6, 6, 6, 2}, ranges(15));
        assertArrayEquals(new int[] {6, 6, 6, 6, 6}, ranges(19));
        assertArrayEquals(new int[] {7, 7, 7, 7, 7}, ranges(20));
        assertArrayEquals(new int[] {7, 7, 7, 7, 7, 2}, ranges(21));
        assertArrayEquals(new int[] {7, 7, 7, 7, 7, 3}, ranges(22));
        assertArrayEquals(new int[] {7, 7, 7, 7, 7, 6}, ranges(25));
        assertArrayEquals(new int[] {7, 7, 7, 7, 7, 7}, ranges(26));
        assertArrayEquals(new int[] {8, 8, 8, 8, 8, 8}, ranges(27));
        assertEquals(0, DebuffAura.shape(27).levelUps());
    }

    @Test
    @DisplayName("from 28: a level round, then +1 to all, alternating, no cap")
    void alternating() {
        assertArrayEquals(new int[] {8, 8, 8, 8, 8, 8}, ranges(28));
        assertEquals(1, DebuffAura.shape(28).levelUps());
        assertArrayEquals(new int[] {9, 9, 9, 9, 9, 9}, ranges(29));
        assertEquals(1, DebuffAura.shape(29).levelUps());
        assertEquals(2, DebuffAura.shape(30).levelUps());
        AuraLadder.Shape far = DebuffAura.shape(130);
        assertEquals(59, far.range(0));
        assertEquals(52, far.levelUps());
    }

    @Test
    @DisplayName("Mining Fatigue has the ladder's own range, says what it does, and gains the fourth level round")
    void miningFatigue() {
        AuraDef def = DebuffAura.def();
        ResourceLocation fatigue = ResourceLocation.withDefaultNamespace("mining_fatigue");
        assertEquals(true, def.pool().contains(fatigue));
        assertEquals(2, def.range(fatigue, DebuffAura.shape(1), 0));
        assertEquals("gui.dungeontrain.perks.aura.effect.mining_fatigue.desc", def.custom().get(fatigue).descKey());
        assertEquals(1, def.level(fatigue, DebuffAura.shape(33).levelUps()));
        assertEquals(2, def.level(fatigue, DebuffAura.shape(34).levelUps()));
        assertEquals(3, def.level(fatigue, DebuffAura.shape(42).levelUps()));
    }

    @Test
    @DisplayName("Blindness and Glowing reach 3 blocks further, in any place; nothing reaches past the ladder's end")
    void rangeBonus() {
        AuraDef def = DebuffAura.def();
        ResourceLocation blind = ResourceLocation.withDefaultNamespace("blindness"),
            glow = ResourceLocation.withDefaultNamespace("glowing");
        AuraLadder.Shape one = DebuffAura.shape(1), six = DebuffAura.shape(6);
        assertEquals(5, def.range(blind, one, 0));
        assertEquals(5, def.range(glow, one, 0));
        assertEquals(2, def.range(DebuffAura.START, one, 0));
        assertEquals(2, def.range(DebuffAura.HARM, one, 0));
        assertEquals(7, def.range(blind, six, 0));
        assertEquals(5, def.range(blind, six, 2));
        assertEquals(0, def.range(blind, one, 1));
        AuraDef lover = LoverAura.def();
        for (ResourceLocation id : lover.pool()) assertEquals(lover.ladder().shape(9).range(1), lover.range(id, lover.ladder().shape(9), 1));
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
