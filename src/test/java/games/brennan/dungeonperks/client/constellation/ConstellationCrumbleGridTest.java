package games.brennan.dungeonperks.client.constellation;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The night grid kept between frames: when it is worked out again, and that what is drawn from it is unchanged. */
class ConstellationCrumbleGridTest {

    private static final float GW = 640f, GH = 360f, CELL = ConstellationCrumble.CELL;
    private static final float[] SQ = {320f, 180f, 150f};

    private static ConstellationCrumbleGrid grid(ConstellationCrumbleGrid last, long at, float core, double seconds,
                                                 ConstellationCrack.Opening op) {
        return ConstellationCrumbleGrid.workOut(last, at, core, op, SQ, GW, GH, List.of(), seconds);
    }

    /** {@link ConstellationCrumbleGrid#due} with the faster sky on. */
    private static boolean due(ConstellationCrumbleGrid g, long now, float core, ConstellationCrack.Opening op,
                               float[] sq, float gw, float gh) {
        return ConstellationCrumbleGrid.due(g, now, ConstellationCrumbleGrid.KEEP_MS, core, op, sq, gw, gh);
    }

    private static ConstellationCrack.Opening open(float seconds) {
        ConstellationCrack.Opening op = new ConstellationCrack.Opening();
        op.advance(seconds, true);
        return op;
    }

    @Test
    void keptWhileNothingChanges() {
        ConstellationCrack.Opening op = open(60f);
        ConstellationCrumbleGrid g = grid(null, 1000, 1f, 1500, op);
        assertFalse(due(g, 1000, 1f, op, SQ, GW, GH));
        assertFalse(due(g, 1000 + ConstellationCrumbleGrid.KEEP_MS - 1, 1f, op, SQ, GW, GH));
        assertFalse(due(g, 1001, 1f + CELL / 5f, op, SQ, GW, GH), "a hair's move can wait");
    }

    /** With the faster sky off every frame gets its own shape, even two frames in one millisecond. */
    @Test
    void neverKeptWithTheFasterSkyOff() {
        ConstellationCrack.Opening op = open(60f);
        ConstellationCrumbleGrid g = grid(null, 1000, 1f, 1500, op);
        assertTrue(ConstellationCrumbleGrid.due(g, 1000, 0, 1f, op, SQ, GW, GH));
        assertTrue(ConstellationCrumbleGrid.due(g, 1016, 0, 1f, op, SQ, GW, GH));
    }

    @Test
    void workedOutAgainWhenAnythingThatShapesItChanges() {
        ConstellationCrack.Opening op = open(60f);
        ConstellationCrumbleGrid g = grid(null, 1000, 1f, 1500, op);
        assertTrue(due(null, 1000, 1f, op, SQ, GW, GH), "nothing yet");
        assertTrue(due(g, 1000 + ConstellationCrumbleGrid.KEEP_MS, 1f, op, SQ, GW, GH), "time is up");
        assertTrue(due(g, 1001, 1f + CELL / 3f, op, SQ, GW, GH), "the middle grew");
        assertTrue(due(g, 1001, 1f, op, new float[] {321f, 180f, 150f}, GW, GH), "picture moved");
        assertTrue(due(g, 1001, 1f, op, SQ, GW + 1f, GH), "picture resized");
        assertTrue(due(g, 1001, 1f, null, SQ, GW, GH), "the crack ended");
        ConstellationCrack.Opening next = open(60f);
        next.reset();
        next.advance(60f, true);
        assertTrue(due(g, 1001, 1f, next, SQ, GW, GH), "another crack");
    }

    @Test
    void workedOutEveryFrameWhileItMoves() {
        ConstellationCrack.Opening opening = open(0.5f);
        ConstellationCrumbleGrid g = grid(null, 1000, 1f, 1500, opening);
        assertTrue(due(g, 1001, 1f, opening, SQ, GW, GH), "opening");
        ConstellationCrack.Opening op = open(60f);
        g = grid(null, 1000, 1f, 1500, op);
        op.size(0.8f);
        assertTrue(due(g, 1001, 1f, op, SQ, GW, GH), "shrinking");
        // worked out while still moving: the frame it stops on needs its own
        g = grid(g, 1001, 1f, 1500, op);
        op.size(1f);
        assertTrue(due(g, 1002, 1f, op, SQ, GW, GH), "just stopped");
        g = grid(g, 1002, 1f, 1500, op);
        assertFalse(due(g, 1003, 1f, op, SQ, GW, GH), "still");
    }

    /** The meshes are kept by identity, so an unchanged grid must hand back the very same lists. */
    @Test
    void sameSquaresKeepTheSameLists() {
        ConstellationCrack.Opening op = open(60f);
        ConstellationCrumbleGrid a = grid(null, 1000, 1f, 1500, op), b = grid(a, 1050, 1f, 1500, op);
        assertSame(a.onPic(), b.onPic());
        assertSame(a.offPic(), b.offPic());
        ConstellationCrumbleGrid c = grid(b, 1100, 1f, 1530, op);
        assertNotSame(b.offPic(), c.offPic());
        // the same squares, but the picture sits elsewhere on them: its mesh must be made again
        ConstellationCrumbleGrid d = ConstellationCrumbleGrid.workOut(a, 1001, 1f, op, new float[] {320.01f, 180f, 150f},
            GW, GH, List.of(), 1500);
        assertArrayEquals(a.onPic(), d.onPic());
        assertNotSame(a.onPic(), d.onPic());
    }

    /** The solid line's mesh is kept by this count ({@link ConstellationSkyMeshes}). */
    @Test
    void solidLineIsKeptWhileTheShapeIs() {
        ConstellationCrack.Opening op = open(60f);
        ConstellationCrumbleGrid a = grid(null, 1000, 1f, 1500, op);
        int built = a.tear().builds();
        assertEquals(built, grid(a, 1050, 1f, 1500, op).tear().builds());
        assertEquals(built + 1, grid(a, 1100, 1f, 1530, op).tear().builds());
    }

    /** Every square is the one the old per-frame loop drew, on and off the picture, at several moments. */
    @Test
    void squaresAreTheOnesAlwaysDrawn() {
        for (double seconds : new double[] {1500, 1523.7, 1811, 2400}) {
            for (float opened : new float[] {0f, 0.7f, 1.6f, 60f}) {
                ConstellationCrack.Opening op = opened == 0f ? null : open(opened);
                List<String> on = new ArrayList<>(), off = new ArrayList<>();
                oldSquares(1f, seconds, op, on, off);
                ConstellationCrumbleGrid g = grid(null, 0, 1f, seconds, op);
                assertEquals(on, drawn(g.onPic()), "picture at " + seconds + " opened " + opened);
                assertEquals(off, drawn(g.offPic()), "night at " + seconds + " opened " + opened);
                assertTrue(on.size() + off.size() > 20);
            }
        }
    }

    private static List<String> drawn(int[] cells) {
        List<String> out = new ArrayList<>();
        ConstellationCrumbleGrid.squares(cells, (x0, y0, x1, y1) -> out.add(x0 + " " + y0 + " " + x1 + " " + y1));
        return out;
    }

    private static void oldSquares(float core, double seconds, ConstellationCrack.Opening op, List<String> on, List<String> off) {
        ConstellationCrumble.Shape shape = ConstellationCrumble.shape(core, seconds);
        float p = op == null ? 1f : op.progress();
        int n = (int) Math.ceil(Math.max(ConstellationCrumble.extent(core), op == null ? 0f : 2.3f) / CELL);
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                if (!ConstellationCrumbleCells.night(i, j, false, shape, -1f, p, op == null ? null : op.branches(),
                    op == null ? 0 : op.seed())) continue;
                float x = i * CELL, y = j * CELL;
                boolean pic = ConstellationSky.onPicture(x, y, SQ, GW, GH) && ConstellationSky.onPicture(x + CELL, y + CELL, SQ, GW, GH);
                String square = x + " " + y + " " + (i + 1) * CELL + " " + (j + 1) * CELL;
                if (pic) on.add(square);
                if (!pic || op != null) off.add(square);
            }
        }
    }

    /** A flat mesh under the patch's matrix lands where each corner used to be worked out. */
    @Test
    void patchMatrixPutsCornersWhereTheyWere() {
        Matrix4f m = ConstellationGeometry.patchMatrix(new Matrix4f());
        Vector3f at = new Vector3f(), was = new Vector3f();
        for (int i = -41; i <= 41; i++) {
            for (int j = -41; j <= 41; j++) {
                m.transformPosition(i * CELL, j * CELL, 0f, at);
                ConstellationGeometry.point(i * CELL, j * CELL, was);
                assertEquals(0f, at.distance(was), ConstellationGeometry.DISTANCE * 1e-5f);
            }
        }
    }
}
