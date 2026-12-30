package games.brennan.dungeonperks.perks.aura;

import games.brennan.dungeonperks.perks.effects.knight.DebuffAura;
import games.brennan.dungeonperks.perks.effects.lover.LoverAura;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Choosing an aura's effects: what a click does, what older saves turn into, and how levels go round. */
final class AuraPicksTest {

    private static final ResourceLocation WEAK = mc("weakness"), SLOW = mc("slowness"), GLOW = mc("glowing"),
        HARM = DebuffAura.HARM;
    private static final AuraDef DEBUFF = DebuffAura.def(), BUFF = LoverAura.def();
    private static final AuraState.Draws NO_DRAWS = AuraState.Draws.empty();
    private static final AuraState.Toggles NONE_OFF = AuraState.Toggles.empty();

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    @Test
    @DisplayName("a click turns an effect on, or off again")
    void onAndOff() {
        assertEquals(List.of(WEAK, SLOW), AuraPicks.clicked(List.of(WEAK), SLOW, 2));
        assertEquals(List.of(SLOW), AuraPicks.clicked(List.of(WEAK, SLOW), WEAK, 2));
        assertEquals(List.of(), AuraPicks.clicked(List.of(WEAK), WEAK, 1));
    }

    @Test
    @DisplayName("at the limit, one more on turns the oldest off")
    void oldestGoes() {
        assertEquals(List.of(HARM), AuraPicks.clicked(List.of(WEAK), HARM, 1));
        assertEquals(List.of(SLOW, HARM), AuraPicks.clicked(List.of(WEAK, SLOW), HARM, 2));
        assertEquals(WEAK, AuraPicks.makesRoom(List.of(WEAK, SLOW), HARM, 2));
        assertNull(AuraPicks.makesRoom(List.of(WEAK, SLOW), SLOW, 2));
        assertNull(AuraPicks.makesRoom(List.of(WEAK, SLOW), HARM, 3));
        assertNull(AuraPicks.makesRoom(List.of(WEAK), HARM, 0));
    }

    @Test
    @DisplayName("with fewer points, later picks wait; a click forgets them so none comes on by itself")
    void fewerPoints() {
        List<ResourceLocation> picks = List.of(WEAK, SLOW, HARM);
        assertEquals(List.of(WEAK), AuraPicks.on(picks, 1));
        assertEquals(List.of(), AuraPicks.on(picks, 0));
        assertEquals(picks, AuraPicks.on(picks, 4));
        assertEquals(List.of(), AuraPicks.clicked(picks, WEAK, 1));
        assertEquals(List.of(HARM), AuraPicks.clicked(picks, HARM, 1));
        assertEquals(picks, AuraPicks.clicked(picks, HARM, 0));
    }

    @Test
    @DisplayName("before any choice, an aura has its starting effect on")
    void start() {
        assertEquals(List.of(WEAK), AuraPicks.EMPTY.of(DEBUFF, NO_DRAWS, NONE_OFF));
        assertEquals(List.of(mc("strength")), AuraPicks.EMPTY.of(BUFF, NO_DRAWS, NONE_OFF));
    }

    @Test
    @DisplayName("everything switched off stays off")
    void allOff() {
        assertEquals(List.of(), AuraPicks.EMPTY.with(DebuffAura.ID, List.of()).of(DEBUFF, NO_DRAWS, NONE_OFF));
    }

    @Test
    @DisplayName("a life drawn before choosing keeps what it had on, Poison and Wither as Harm")
    void olderLife() {
        AuraState.Draws draws = new AuraState.Draws(Map.of(DebuffAura.ID,
            new AuraDraws(List.of(mc("wither"), GLOW, mc("poison"), SLOW), List.of(0))));
        assertEquals(List.of(HARM, GLOW, SLOW), AuraPicks.EMPTY.of(DEBUFF, draws, NONE_OFF));
        AuraState.Toggles off = new AuraState.Toggles(Map.of(DebuffAura.ID, Set.of(GLOW)));
        assertEquals(List.of(HARM, SLOW), AuraPicks.EMPTY.of(DEBUFF, draws, off));
        assertEquals(List.of(WEAK), AuraPicks.EMPTY.with(DebuffAura.ID, List.of(WEAK)).of(DEBUFF, draws, off));
    }

    @Test
    @DisplayName("a life with all five older debuffs on keeps them, with room for a sixth from 21 points")
    void fiveFromBeforeMiningFatigue() {
        List<ResourceLocation> five = List.of(WEAK, SLOW, HARM, mc("blindness"), GLOW);
        List<ResourceLocation> picks = AuraPicks.EMPTY.with(DebuffAura.ID, five).of(DEBUFF, NO_DRAWS, NONE_OFF);
        int limit = DebuffAura.shape(25).count();
        assertEquals(five, AuraPicks.on(picks, limit));
        assertNull(AuraPicks.makesRoom(picks, mc("mining_fatigue"), limit));
        assertEquals(6, AuraPicks.clicked(picks, mc("mining_fatigue"), limit).size());
    }

    @Test
    @DisplayName("effects the aura hasn't got, and repeats, are dropped")
    void strangers() {
        AuraPicks picks = AuraPicks.EMPTY.with(DebuffAura.ID, List.of(mc("instant_damage"), SLOW, SLOW));
        assertEquals(List.of(SLOW), picks.of(DEBUFF, NO_DRAWS, NONE_OFF));
    }

    @Test
    @DisplayName("levels go round in turn, and never to the effects a level changes nothing on")
    void levels() {
        for (AuraDef def : List.of(DEBUFF, BUFF)) {
            int n = def.levelOrder().size();
            assertTrue(def.pool().containsAll(def.levelOrder()));
            assertTrue(def.pool().contains(def.start()));
            for (int rounds = 0; rounds < 40; rounds++) {
                int raised = 0;
                for (ResourceLocation id : def.pool()) {
                    int up = def.level(id, rounds + 1) - def.level(id, rounds);
                    raised += up;
                    if (up > 0) {
                        assertEquals(def.levelOrder().get(rounds % n), id);
                        assertEquals(def.nextLevel(rounds), def.level(id, rounds + 1));
                    }
                }
                assertEquals(1, raised, def.perkId() + " round " + rounds);
            }
        }
        assertEquals(1, DEBUFF.level(GLOW, 50));
        assertEquals(1, DEBUFF.level(mc("blindness"), 50));
        assertEquals(1, BUFF.level(mc("fire_resistance"), 50));
        assertEquals(1, BUFF.level(mc("water_breathing"), 50));
        assertEquals(8, BUFF.levelOrder().size());
    }

    @Test
    @DisplayName("how many can be on at the points the design gives")
    void limits() {
        int[][] debuffs = {{0, 0}, {1, 1}, {2, 1}, {3, 2}, {5, 2}, {6, 3}, {9, 3}, {10, 4}, {14, 4}, {15, 5}, {20, 5}, {21, 6}, {60, 6}};
        for (int[] c : debuffs) assertEquals(c[1], DebuffAura.shape(c[0]).count(), "debuffs at " + c[0]);
        int[][] buffs = {{0, 0}, {1, 1}, {4, 1}, {5, 2}, {8, 3}, {11, 4}, {28, 9}, {29, 10}, {60, 10}};
        for (int[] c : buffs) assertEquals(c[1], LoverAura.shape(c[0]).count(), "buffs at " + c[0]);
    }
}
