package games.brennan.dungeonperks.perks;

import java.util.Comparator;
import java.util.List;

/**
 * What the single Perks effect's icon is made of: the held perks with the most active points, most first,
 * as small pictures ({@link PerkEffectIcons}) in a 2x2 grid. Plain data, no client classes, so it is unit
 * tested; {@code client/perks/PerksEffectClient} draws it.
 */
public final class PerksEffectIcon {

    /** Most perks one icon shows. */
    public static final int MAX_PERKS = 4;
    /** The icon's side, an item picture's, and a small picture's: two of them fill a side. */
    public static final int SIZE = 16;
    static final int SMALL = SIZE / 2;

    /** Where one picture goes in the icon: its top left corner and its side. */
    public record Cell(int x, int y, int size) {}

    private static final Cell TOP_LEFT = new Cell(0, 0, SMALL);
    private static final Cell TOP_RIGHT = new Cell(SMALL, 0, SMALL);
    private static final Cell BOTTOM_LEFT = new Cell(0, SMALL, SMALL);
    private static final Cell BOTTOM_RIGHT = new Cell(SMALL, SMALL, SMALL);
    private static final Cell BOTTOM_MIDDLE = new Cell(SMALL / 2, SMALL, SMALL);

    private PerksEffectIcon() {}

    /**
     * Up to {@link #MAX_PERKS} held perks that have a picture, by rank, highest first. Equal ranks keep
     * the order the perks were activated in ({@link PerkState#active}; the sort is stable).
     */
    public static List<String> topPerks(PerkState state) {
        return state.active().keySet().stream()
            .filter(id -> state.rank(id) > 0 && PerkEffectIcons.icon(id).isPresent())
            .sorted(Comparator.comparingInt(state::rank).reversed())
            .limit(MAX_PERKS)
            .toList();
    }

    /** The cells for {@code count} pictures, in {@link #topPerks} order: one alone fills the icon. */
    public static List<Cell> cells(int count) {
        return switch (Math.min(Math.max(count, 0), MAX_PERKS)) {
            case 0 -> List.of();
            case 1 -> List.of(new Cell(0, 0, SIZE));
            case 2 -> List.of(TOP_LEFT, BOTTOM_RIGHT);
            case 3 -> List.of(TOP_LEFT, TOP_RIGHT, BOTTOM_MIDDLE);
            default -> List.of(TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT);
        };
    }
}
