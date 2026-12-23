package games.brennan.dungeonperks.perks.aura;

import games.brennan.dungeonperks.perks.effects.lover.LoverAura;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** When an aura renews its effect on a target, and what a hovered point says it does. */
final class AuraTopUpTest {

    @Test
    void topUpRule() {
        assertTrue(AuraTicker.needsTopUp(-1, 0, false, 0, 20));
        assertTrue(AuraTicker.needsTopUp(0, 20, false, 0, 20));
        assertTrue(!AuraTicker.needsTopUp(0, 21, false, 0, 20));
        assertTrue(!AuraTicker.needsTopUp(1, 5, false, 0, 20));
        assertTrue(AuraTicker.needsTopUp(0, 400, false, 1, 20));
        assertTrue(!AuraTicker.needsTopUp(0, 5, true, 0, 20));
    }

    @Test
    void previewKinds() {
        assertEquals(AuraPreview.Kind.ONE_RANGE, AuraPreview.between(LoverAura.shape(1), LoverAura.shape(2)).kind());
        assertEquals(AuraPreview.Kind.NEW, AuraPreview.between(LoverAura.shape(4), LoverAura.shape(5)).kind());
        assertEquals(AuraPreview.Kind.ALL_AND_NEW, AuraPreview.between(LoverAura.shape(7), LoverAura.shape(8)).kind());
        assertEquals(AuraPreview.Kind.ALL, AuraPreview.between(LoverAura.shape(32), LoverAura.shape(33)).kind());
        assertEquals(AuraPreview.Kind.LEVEL, AuraPreview.between(LoverAura.shape(33), LoverAura.shape(34)).kind());
    }
}
