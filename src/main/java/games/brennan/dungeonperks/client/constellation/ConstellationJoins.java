package games.brennan.dungeonperks.client.constellation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Makes everything cleared for the constellation one opening: a class name or an outer star whose
 * clearing stands apart gets the space between it and the nearest other clearing cleared too. In the
 * picture's GUI units. Pure maths, unit-tested.
 */
final class ConstellationJoins {

    /** Clearings overlapping by at least this much, GUI px, already read as one. */
    static final float OVERLAP = 4f;
    /** Points round a rounded piece's corner circle. */
    private static final int ROUND = 24;

    /** One clearing: the box {@code (x0, y0)} to {@code (x1, y1)}, grown by {@code round} all round. */
    record Piece(float x0, float y0, float x1, float y1, float round) {
        static Piece disc(float x, float y, float radius) {
            return new Piece(x, y, x, y, radius);
        }

        static Piece box(float[] label, float pad) {
            return new Piece(Math.min(label[0], label[2]) - pad, Math.min(label[1], label[3]) - pad,
                Math.max(label[0], label[2]) + pad, Math.max(label[1], label[3]) + pad, 0f);
        }

        /** The space between two pieces' edges; negative by how far they overlap. */
        float gap(Piece o) {
            float dx = Math.max(0f, Math.max(o.x0 - x1, x0 - o.x1));
            float dy = Math.max(0f, Math.max(o.y0 - y1, y0 - o.y1));
            return (float) Math.hypot(dx, dy) - round - o.round;
        }

        boolean contains(float x, float y) {
            return gap(disc(x, y, 0f)) <= 0f;
        }
    }

    private ConstellationJoins() {}

    /**
     * The outlines ({@code {x, y}} corners, convex) that make {@code pieces} one: starting from the first,
     * the nearest piece left out is wrapped together with the one it is nearest to, until none is left.
     */
    static List<List<float[]>> between(List<Piece> pieces) {
        List<List<float[]>> out = new ArrayList<>();
        int n = pieces.size();
        float[] gap = new float[n];
        int[] nearest = new int[n];
        boolean[] in = new boolean[n];
        java.util.Arrays.fill(gap, Float.MAX_VALUE);
        for (int added = 0, last = 0; added < n; added++) {
            in[last] = true;
            if (added > 0 && gap[last] > -OVERLAP) out.add(wrap(pieces.get(last), pieces.get(nearest[last])));
            int next = -1;
            for (int i = 0; i < n; i++) {
                if (in[i]) continue;
                float g = pieces.get(i).gap(pieces.get(last));
                if (g < gap[i]) {
                    gap[i] = g;
                    nearest[i] = last;
                }
                if (next < 0 || gap[i] < gap[next]) next = i;
            }
            if (next < 0) break;
            last = next;
        }
        return out;
    }

    /** Points {@code spacing} apart across {@code outline}, but for those {@code pieces} already cover. */
    static void samples(List<float[]> outline, List<Piece> pieces, float spacing, List<float[]> out) {
        float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (float[] p : outline) {
            left = Math.min(left, p[0]);
            right = Math.max(right, p[0]);
            top = Math.min(top, p[1]);
            bottom = Math.max(bottom, p[1]);
        }
        for (float x = left; x <= right; x += spacing) {
            for (float y = top; y <= bottom; y += spacing) {
                float px = x, py = y;
                if (inside(outline, x, y) && pieces.stream().noneMatch(p -> p.contains(px, py))) out.add(new float[] {x, y});
            }
        }
    }

    /** Is {@code (x, y)} in the convex {@code outline}, edges included? */
    static boolean inside(List<float[]> outline, float x, float y) {
        for (int i = 0; i < outline.size(); i++) {
            float[] a = outline.get(i), b = outline.get((i + 1) % outline.size());
            if (turn(a, b, new float[] {x, y}) < -1.0e-3f) return false;
        }
        return true;
    }

    /** The smallest convex outline round both. */
    private static List<float[]> wrap(Piece a, Piece b) {
        List<float[]> points = new ArrayList<>();
        rim(a, points);
        rim(b, points);
        points.sort(Comparator.<float[]>comparingDouble(p -> p[0]).thenComparingDouble(p -> p[1]));
        List<float[]> out = new ArrayList<>(half(points));
        out.addAll(half(points.reversed()));
        return List.copyOf(out);
    }

    /** One side of the outline over {@code sorted} points, its last point left for the other side. */
    private static List<float[]> half(List<float[]> sorted) {
        List<float[]> side = new ArrayList<>();
        for (float[] p : sorted) {
            while (side.size() > 1 && turn(side.get(side.size() - 2), side.getLast(), p) <= 0) side.removeLast();
            side.add(p);
        }
        side.removeLast();
        return side;
    }

    private static void rim(Piece p, List<float[]> out) {
        for (int i = 0; i < ROUND; i++) {
            double t = 2 * Math.PI * (i + 0.5) / ROUND;
            double c = Math.cos(t), s = Math.sin(t);
            out.add(new float[] {(c < 0 ? p.x0 : p.x1) + p.round * (float) c, (s < 0 ? p.y0 : p.y1) + p.round * (float) s});
        }
    }

    private static float turn(float[] a, float[] b, float[] c) {
        return (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
    }
}
