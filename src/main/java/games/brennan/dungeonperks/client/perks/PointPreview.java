package games.brennan.dungeonperks.client.perks;

/**
 * The point the sky view's bar previews in gold while the crosshair is on the star already selected,
 * where a second click puts a point in ({@link PerkDetailsBar#previewNext}).
 */
final class PointPreview {
    private PointPreview() {}

    /** The perk's points after one more goes in, or -1 when none can (locked or full). */
    static int next(int points, int level) {
        return level <= 0 || points >= level ? -1 : points + 1;
    }
}
