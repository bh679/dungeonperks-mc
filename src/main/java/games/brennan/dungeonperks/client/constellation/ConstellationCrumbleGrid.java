package games.brennan.dungeonperks.client.constellation;

import games.brennan.dungeonperks.client.perks.host.PerksClientHost;
import it.unimi.dsi.fastutil.ints.IntArrayList;

import java.util.Arrays;
import java.util.List;

/**
 * The crumbling rim's grid ({@link ConstellationCrumble}), kept between frames: which cells are night,
 * which of those lie on the picture, and the crack's tear. It is worked out every frame, or only when
 * {@link #due} under {@link PerksClientHost#fasterSky}. The shape creeps, so most times the cells come out
 * the same: they then keep the same arrays, so the meshes made from them ({@link ConstellationSkyMeshes})
 * are kept too.
 *
 * <p>Cells are packed as {@code i, j} pairs. Render thread only.</p>
 *
 * @param at     when this was worked out, in milliseconds
 * @param crack  worked out with the crack playing (its tear and reveal), or without
 * @param seed   the crack's seed, 0 without one
 * @param moving the crack was opening, closing or not at full size: the next frame needs its own
 * @param square the picture's sky square and size ({@code x, y, side, width, height})
 * @param onPic  night cells on the picture
 * @param offPic night cells drawn as plain night (past the picture, or under it while the crack plays)
 * @param tear   the tear's line and spark spots, null with no crack
 */
record ConstellationCrumbleGrid(long at, float core, boolean crack, int seed, boolean moving, float[] square,
                                int[] onPic, int[] offPic, ConstellationTearSpots tear) {

    /** How long the faster sky keeps a still grid, in milliseconds: its rim creeps in 20 steps a second. */
    static final long KEEP_MS = 50;
    /** How far the middle may move before a kept grid is dropped early, in radii. */
    private static final float CORE_SLACK = ConstellationCrumble.CELL / 4f;

    /** Takes one square, corners {@code (x0, y0)} and {@code (x1, y1)} in radii. */
    interface SquareSink {
        void square(float x0, float y0, float x1, float y1);
    }

    /** Must {@code g}, kept {@code keepMs} at most (0: never), be worked out again to draw at {@code now}? */
    static boolean due(ConstellationCrumbleGrid g, long now, long keepMs, float core,
                       ConstellationCrack.Opening op, float[] sq, float gw, float gh) {
        return g == null || g.moving || moving(op) || now - g.at >= keepMs || Math.abs(core - g.core) > CORE_SLACK
            || g.crack != (op != null) || g.seed != seed(op) || !Arrays.equals(g.square, square(sq, gw, gh));
    }

    private static boolean moving(ConstellationCrack.Opening op) {
        return op != null && (op.progress() < 1f || op.size() < 1f);
    }

    private static int seed(ConstellationCrack.Opening op) {
        return op == null ? 0 : op.seed();
    }

    private static float[] square(float[] sq, float gw, float gh) {
        return new float[] {sq[0], sq[1], sq[2], gw, gh};
    }

    /**
     * Work out the grid for a middle of {@code core}.
     *
     * @param last       the grid before this one, or null: its arrays are kept where nothing changed
     * @param op         the crack while it plays, else null
     * @param sq         the picture's sky square ({@code SkyViewAccess.skySquare})
     * @param labelDiscs discs {@code {x, y, radius}} the rim stays solid under (class titles, perk names)
     * @param seconds    the shape's time ({@link ConstellationCrumble#clock})
     */
    static ConstellationCrumbleGrid workOut(ConstellationCrumbleGrid last, long now, float core,
                                            ConstellationCrack.Opening op, float[] sq, float gw, float gh,
                                            List<float[]> labelDiscs, double seconds) {
        float cell = ConstellationCrumble.CELL;
        ConstellationCrumble.Shape shape = ConstellationCrumble.shape(core, seconds);
        // Opening: only what the cracks have reached shows, and the picture comes in after them.
        float p = op == null ? 1f : op.progress();
        float[][][] branches = op == null ? null : op.branches();
        int seed = seed(op);
        int n = (int) Math.ceil(Math.max(ConstellationCrumble.extent(core), op == null ? 0f : 2.3f) / cell);
        // Looked away from: the opening shrinks toward its middle, to a share of its full reach.
        float shrunk = op == null || op.size() >= 1f ? -1f
            : ConstellationGaze.shownReach(op.size(), ConstellationSky.starArea(), ConstellationCrumble.extent(core));
        // Which cells are night now: the tear's glow sits just outside them.
        boolean[][] nightCells = op == null ? null : new boolean[2 * n][2 * n];
        // Under a class title or perk name the patch stays solid: the rim crumbles round the words, never through them.
        boolean[][] labels = ConstellationCrumbleCells.labelGrid(labelDiscs, n, cell);
        IntArrayList onPic = new IntArrayList(), offPic = new IntArrayList();
        for (int i = -n; i < n; i++) {
            for (int j = -n; j < n; j++) {
                float x0 = i * cell, y0 = j * cell;
                if (!ConstellationCrumbleCells.night(i, j, labels[i + n][j + n], shape, shrunk, p, branches, seed)) continue;
                if (nightCells != null) nightCells[i + n][j + n] = true;
                boolean pic = ConstellationSky.onPicture(x0, y0, sq, gw, gh)
                    && ConstellationSky.onPicture(x0 + cell, y0 + cell, sq, gw, gh);
                (pic ? onPic : offPic).add(i);
                (pic ? onPic : offPic).add(j);
                // The picture fades in over night while the crack opens: night under it too.
                if (pic && op != null) {
                    offPic.add(i);
                    offPic.add(j);
                }
            }
        }
        float[] square = square(sq, gw, gh);
        boolean sameSquare = last != null && Arrays.equals(last.square, square);
        return new ConstellationCrumbleGrid(now, core, op != null, seed, moving(op), square,
            kept(sameSquare ? last.onPic : null, onPic.toIntArray()), kept(last == null ? null : last.offPic, offPic.toIntArray()),
            op == null ? null : ConstellationTearSpots.of(nightCells, n, cell, seed));
    }

    /** {@code before} when it holds the same cells as {@code now}, so a mesh made from it still stands. */
    private static int[] kept(int[] before, int[] now) {
        return Arrays.equals(before, now) ? before : now;
    }

    /** Each of {@code cells} as a square on the patch. Neighbours share their corners exactly. */
    static void squares(int[] cells, SquareSink out) {
        float cell = ConstellationCrumble.CELL;
        for (int k = 0; k + 1 < cells.length; k += 2) {
            int i = cells[k], j = cells[k + 1];
            out.square(i * cell, j * cell, (i + 1) * cell, (j + 1) * cell);
        }
    }
}
