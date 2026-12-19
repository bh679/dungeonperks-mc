package games.brennan.dungeonperks.client.constellation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ConstellationDrawStageTest {

    @Test
    void neverInsideAShaderPacksFrame() {
        // there the pack's fog hides the night and stars, and the tear's red mask lands in the scene
        assertFalse(ConstellationDrawStage.pick(true).insidePackFrame);
    }

    @Test
    void withoutAPackItStaysUnderTheHand() {
        assertEquals(ConstellationDrawStage.WEATHER, ConstellationDrawStage.pick(false));
    }
}
