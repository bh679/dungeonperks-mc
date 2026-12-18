package games.brennan.dungeonperks.client.perks;

/**
 * What the details bar previews in gold when a points control is hovered ({@link PerkDetailsBar}).
 * Activate, and a block already filled (clicking it puts in a point too), both preview the next point.
 */
final class PointPreview {
    private PointPreview() {}

    /** The perk's points after one more goes in, or -1 when none can (locked, full, or unlocking only). */
    static int next(boolean unlockOnly, int points, int level) {
        return unlockOnly || level <= 0 || points >= level ? -1 : points + 1;
    }

    /**
     * A hovered block's preview: {@code next} for a block already filled, else the block's own level.
     * At a full rank there is no next point, so a filled block still shows its own (lower) level.
     */
    static int block(int blockPoints, int points, int next) {
        return blockPoints <= points && next >= 0 ? next : blockPoints;
    }
}
