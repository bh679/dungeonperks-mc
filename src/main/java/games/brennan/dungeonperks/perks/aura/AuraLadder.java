package games.brennan.dungeonperks.perks.aura;

/**
 * An aura's ladder: at each rank, how many effects can be on at once, each one's range in blocks (index 0 is
 * the one longest on), and how many level rounds have passed. A pure function of rank.
 */
@FunctionalInterface
public interface AuraLadder {

    Shape shape(int rank);

    /** {@code ranges[i]} is the {@code i}th pick's range; {@code levelUps} counts the level rounds so far. */
    record Shape(int[] ranges, int levelUps) {
        public static final Shape NONE = new Shape(new int[0], 0);

        public int count() {
            return ranges.length;
        }

        public int range(int index) {
            return index >= 0 && index < ranges.length ? ranges[index] : 0;
        }
    }
}
