package games.brennan.dungeonperks.client.perks.draw;

import games.brennan.ediblebackpacks.client.BackpackEffectPlacement;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.neoforged.fml.ModList;

import java.util.Optional;

/**
 * Where the inventory's effect list is drawn. Vanilla puts it beside the inventory, level with its top;
 * Edible Backpacks moves it when a backpack panel is in the way.
 *
 * @param left          the cards' left edge
 * @param top           the first card's top edge
 * @param wide          full-size cards rather than icon-only ones
 * @param besideBackpack Edible Backpacks placed it, so a backpack panel may cover part of it
 */
public record EffectListPosition(int left, int top, boolean wide, boolean besideBackpack) {

    private static final String BACKPACKS = "ediblebackpacks";
    /** Vanilla's gap between the inventory and the list. */
    private static final int GAP = 2;

    /**
     * Where {@code screen}'s list is this frame. Ask while the screen's own position is untouched: Edible
     * Backpacks works its answer out from that.
     */
    public static EffectListPosition of(EffectRenderingInventoryScreen<?> screen) {
        Optional<EffectListPosition> moved = ModList.get().isLoaded(BACKPACKS) ? Backpacks.position(screen) : Optional.empty();
        return moved.orElseGet(() -> vanilla(screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.width));
    }

    /** Vanilla's own spot. */
    static EffectListPosition vanilla(int guiLeft, int guiTop, int guiWidth, int screenWidth) {
        int left = guiLeft + guiWidth + GAP;
        return new EffectListPosition(left, guiTop, screenWidth - left >= EffectCardTooltip.WIDE_WIDTH, false);
    }

    /** The top edge of the card in {@code row}. */
    public int cardTop(int row, int step) {
        return top + row * step;
    }

    /** Does the list fit on a screen this wide? Vanilla draws none with less room than one icon-only card. */
    public boolean fits(int screenWidth) {
        return screenWidth - left >= EffectCardTooltip.COMPACT_WIDTH;
    }

    public int cardWidth() {
        return wide ? EffectCardTooltip.WIDE_WIDTH : EffectCardTooltip.COMPACT_WIDTH;
    }

    /** Its own class, so nothing of Edible Backpacks loads without the mod. */
    private static final class Backpacks {
        static Optional<EffectListPosition> position(EffectRenderingInventoryScreen<?> screen) {
            return Optional.ofNullable(BackpackEffectPlacement.resolve(screen))
                .map(p -> new EffectListPosition(p.left(), p.top(), !p.compact(), true));
        }
    }
}
