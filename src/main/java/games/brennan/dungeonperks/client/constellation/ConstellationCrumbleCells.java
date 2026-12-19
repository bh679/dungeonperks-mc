package games.brennan.dungeonperks.client.constellation;

import java.util.List;

/**
 * One frame's crumbling rim: the kept grid ({@link ConstellationCrumbleGrid}) and what moves every frame,
 * the sparks' clock and the strengths. The frame's passes (sky, cloud tint, cloud stamp) all draw from it,
 * each at its own strength.
 *
 * <p>Render thread only.</p>
 *
 * @param frame     the frame this was made for ({@link ConstellationSky#newFrame})
 * @param picReveal how strongly the picture shows over the night (below 1 while the crack opens)
 * @param tearTime  the clock the sparks roll at ({@link ConstellationTearSpots#roll})
 * @param tearFlow  how the sparks move this frame
 * @param tearGlow  how strongly the tear glows, 0 with no crack
 */
record ConstellationCrumbleCells(long frame, ConstellationCrumbleGrid grid, float picReveal, double tearTime,
                                 ConstellationCrack.Flow tearFlow, float tearGlow) {

    /** {@code grid} as it shows on frame {@code frame}, with the crack {@code op} while it plays, else null. */
    static ConstellationCrumbleCells of(long frame, ConstellationCrumbleGrid grid, ConstellationCrack.Opening op) {
        return new ConstellationCrumbleCells(frame, grid, op == null ? 1f : ConstellationCrack.reveal(op.progress()),
            (System.nanoTime() % 3_600_000_000_000L) / 1.0e9, ConstellationCrack.flow(),
            op == null ? 0f : ConstellationCrack.glow(op.seconds()));
    }

    /**
     * Is cell {@code (i, j)} night this frame: on the crumble's shape (or under a label, {@code label}),
     * inside a shrunk opening ({@code shrunk} radii, below 0 when not shrunk), and opened by the crack
     * ({@code p} of the way, along {@code branches}, null with no crack)? Each test only drops a cell, so
     * their order changes nothing: the cheap ones go first, and the crack's own test, the costly one,
     * runs only on a cell that would be night without it ({@link ConstellationCrack#opens}).
     */
    static boolean night(int i, int j, boolean label, ConstellationCrumble.Shape shape, float shrunk,
                         float p, float[][][] branches, int seed) {
        if (!label && !ConstellationCrumble.on(i, j, shape)) return false;
        if (shrunk >= 0f && ConstellationCrack.pastShrunkEdge(i, j, shrunk, seed)) return false;
        return branches == null || p >= 1f || ConstellationCrack.opens(i, j, p, branches, seed);
    }

    /**
     * How far {@code (x, y)} (disc radii) is from the nearest night cell: 0 inside the tear, else the
     * distance to its edge. {@code Float.MAX_VALUE} with no night at all.
     */
    float distanceToNight(float x, float y) {
        float cell = ConstellationCrumble.CELL;
        float best = Float.MAX_VALUE;
        for (int[] cells : new int[][] {grid.onPic(), grid.offPic()}) {
            for (int k = 0; k + 1 < cells.length; k += 2) {
                float x0 = cells[k] * cell, y0 = cells[k + 1] * cell;
                float dx = Math.max(0f, Math.max(x0 - x, x - (x0 + cell)));
                float dy = Math.max(0f, Math.max(y0 - y, y - (y0 + cell)));
                float d = dx * dx + dy * dy;
                if (d < best) {
                    if (d == 0f) return 0f;
                    best = d;
                }
            }
        }
        return best == Float.MAX_VALUE ? best : (float) Math.sqrt(best);
    }

    /**
     * Which cells of the {@code 2n x 2n} grid have their centre inside any of {@code discs}: the same
     * test as {@link ConstellationSky#inAny} on each cell's centre, but each disc visits only the
     * cells under it.
     */
    static boolean[][] labelGrid(List<float[]> discs, int n, float cell) {
        boolean[][] out = new boolean[2 * n][2 * n];
        for (float[] d : discs) {
            int i0 = Math.max(-n, (int) Math.floor((d[0] - d[2]) / cell) - 1);
            int i1 = Math.min(n - 1, (int) Math.ceil((d[0] + d[2]) / cell) + 1);
            int j0 = Math.max(-n, (int) Math.floor((d[1] - d[2]) / cell) - 1);
            int j1 = Math.min(n - 1, (int) Math.ceil((d[1] + d[2]) / cell) + 1);
            for (int i = i0; i <= i1; i++) {
                float x = i * cell + cell / 2f;
                for (int j = j0; j <= j1; j++) {
                    if (out[i + n][j + n]) continue;
                    float y = j * cell + cell / 2f;
                    float dx = x - d[0], dy = y - d[1];
                    if (dx * dx + dy * dy <= d[2] * d[2]) out[i + n][j + n] = true;
                }
            }
        }
        return out;
    }
}
