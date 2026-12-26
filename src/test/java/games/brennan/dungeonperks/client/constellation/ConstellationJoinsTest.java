package games.brennan.dungeonperks.client.constellation;

import games.brennan.dungeonperks.client.constellation.ConstellationJoins.Piece;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConstellationJoinsTest {

    private static final Piece MIDDLE = Piece.disc(100, 100, 30);
    private static final Piece STAR = Piece.disc(200, 100, 10);
    private static final Piece NAME = Piece.box(new float[] {190, 40, 240, 50}, 5f);

    @Test
    void theGapRunsFromEdgeToEdge() {
        assertEquals(60f, MIDDLE.gap(STAR), 1.0e-4f);
        assertEquals(35f, STAR.gap(NAME), 1.0e-4f, "a disc under a box");
        assertEquals(-10f, MIDDLE.gap(Piece.disc(130, 100, 10)), 1.0e-4f, "overlapping");
    }

    @Test
    void everyPieceEndsUpInOneOpening() {
        List<Piece> pieces = List.of(MIDDLE, STAR, NAME, Piece.box(new float[] {0, 180, 40, 190}, 5f));
        List<List<float[]>> joins = ConstellationJoins.between(pieces);
        assertEquals(3, joins.size());
        // walk from the middle: a join carries on to whatever centre it holds
        List<float[]> centres = pieces.stream().map(p -> new float[] {(p.x0() + p.x1()) / 2, (p.y0() + p.y1()) / 2}).toList();
        List<Integer> reached = new ArrayList<>(List.of(0));
        for (int i = 0; i < reached.size(); i++) {
            for (List<float[]> j : joins) {
                if (!holds(j, centres.get(reached.get(i)))) continue;
                for (int k = 0; k < centres.size(); k++) if (holds(j, centres.get(k)) && !reached.contains(k)) reached.add(k);
            }
        }
        assertEquals(4, reached.size());
    }

    @Test
    void theNameJoinsItsNearestStarNotTheMiddle() {
        List<List<float[]>> joins = ConstellationJoins.between(List.of(MIDDLE, STAR, NAME));
        assertTrue(joins.stream().anyMatch(j -> holds(j, new float[] {200, 75}) && !holds(j, new float[] {100, 100})));
    }

    @Test
    void theOutlineWrapsBothEndsAndNothingMore() {
        List<float[]> join = ConstellationJoins.between(List.of(STAR, NAME)).getFirst();
        for (float[] corner : new float[][] {{185, 35}, {245, 35}, {185, 55}, {245, 55}, {200, 109}}) assertTrue(holds(join, corner));
        assertFalse(holds(join, new float[] {183, 45}));
        assertFalse(holds(join, new float[] {240, 100}));
    }

    @Test
    void piecesWellOverlappedNeedNoJoin() {
        assertTrue(ConstellationJoins.between(List.of(MIDDLE, Piece.disc(130, 100, 10))).isEmpty());
        assertTrue(ConstellationJoins.between(List.of(MIDDLE)).isEmpty());
        assertTrue(ConstellationJoins.between(List.of()).isEmpty());
    }

    @Test
    void raysFillOnlyTheSpaceBetween() {
        List<Piece> pieces = List.of(STAR, NAME);
        List<float[]> join = ConstellationJoins.between(pieces).getFirst(), at = new ArrayList<>();
        ConstellationJoins.samples(join, pieces, 4f, at);
        assertTrue(at.size() > 30, "filled, not a line: " + at.size());
        for (float[] p : at) {
            assertTrue(holds(join, p));
            assertFalse(STAR.contains(p[0], p[1]) || NAME.contains(p[0], p[1]));
        }
    }

    private static boolean holds(List<float[]> outline, float[] p) {
        return ConstellationJoins.inside(outline, p[0], p[1]);
    }
}
