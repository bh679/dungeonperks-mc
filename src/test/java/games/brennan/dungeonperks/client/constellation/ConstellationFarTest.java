package games.brennan.dungeonperks.client.constellation;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstellationFarTest {

    private static final float NEAR = 0.05f, FAR = 1024f;
    private static final Matrix4f PROJECTION =
        new Matrix4f().setPerspective((float) Math.toRadians(70), 16f / 9f, NEAR, FAR);

    @Test
    void depthRunsFromTheNearPlaneToTheFar() {
        assertEquals(0.0, ConstellationFar.windowDepth(PROJECTION, NEAR), 1.0e-4);
        assertEquals(1.0, ConstellationFar.windowDepth(PROJECTION, FAR), 1.0e-6);
        assertEquals(1.0, ConstellationFar.windowDepth(PROJECTION, FAR * 2), 0.0, "never past the far plane");
    }

    @Test
    void theCutoffTellsNearFromFarFromSky() {
        double cut = ConstellationFar.windowDepth(PROJECTION, ConstellationFar.DISTANCE);
        assertTrue(ConstellationFar.windowDepth(PROJECTION, ConstellationFar.DISTANCE - 1) < cut);
        assertTrue(ConstellationFar.windowDepth(PROJECTION, ConstellationFar.DISTANCE + 1) > cut);
        // apart by more than a 24-bit depth buffer's step, on the sky's side too
        assertTrue(1.0 - ConstellationFar.windowDepth(PROJECTION, 512) > 4.0 / (1 << 24));
    }

    @Test
    void raysTakeOverWellBeforeTheyRunOut() {
        assertTrue(ConstellationFar.DISTANCE < ConstellationOcclusion.REACH);
    }

    @Test
    void aLabelBecomesAPaddedBoxRoundThePatchCentre() {
        // a square centred at (100, 50), 40 px to a radius; y runs up in the patch
        assertArrayEquals(new float[] {-0.25f, 0.25f, 0.75f, -0.5f},
            ConstellationFar.box(new float[] {95, 45, 125, 65}, 5f, new float[] {100, 50, 40}), 1.0e-6f);
    }

    @Test
    void aBoxPartlyPastTheTearIsLeftOut() {
        float[] box = {0.1f, 0.4f, 0.3f, 0.2f};
        assertTrue(ConstellationFar.within(box, 0.5f));
        assertFalse(ConstellationFar.within(box, 0.45f));
    }
}
