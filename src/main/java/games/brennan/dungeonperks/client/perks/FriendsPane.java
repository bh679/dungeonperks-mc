package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.effects.lover.FriendKind;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * A Lover perk's Helps page: the card's {@link FriendChips} as big cells, each with its name and On or
 * Off. Clicking a cell switches it.
 */
@OnlyIn(Dist.CLIENT)
final class FriendsPane implements PerkPane {

    private static final int ICON = 22, ICON_TOP = 15, NAME_TOP = 38;
    private static final long CYCLE_MS = 1000;

    private final String perkId;
    private Area last;

    FriendsPane(String perkId) {
        this.perkId = perkId;
    }

    @Override
    public Component label() {
        return Component.translatable("gui.dungeontrain.perks.helps");
    }

    @Override
    public void icon(GuiGraphics g, int x, int y, int size, long nowMs, int a) {
        FriendKind[] kinds = FriendKind.values();
        PaneCells.item(FriendChips.icon(kinds[(int) (nowMs / CYCLE_MS % kinds.length)])).draw(g, x, y, size, true, a);
    }

    @Override
    public void render(GuiGraphics g, Font font, String name, int colour, Area area, int points, int a, double mx, double my) {
        last = area;
        g.drawString(font, name, area.x(), area.top() + 5, (a << 24) | (colour & 0xFFFFFF), true);
        List<PaneCells.Cell> cells = new ArrayList<>();
        for (FriendKind kind : FriendKind.values()) {
            boolean on = FriendChips.on(perkId, kind);
            Component value = Component.translatable(FriendChips.KEY + (on ? "on" : "off"));
            cells.add(new PaneCells.Cell(PaneCells.item(FriendChips.icon(kind)), FriendChips.name(kind), value, on, !on, List.of()));
        }
        PaneCells.over(g, font, cells, area.x(), area.right(), area.top() + ICON_TOP, ICON, area.top() + NAME_TOP,
            area, colour, a, mx, my);
    }

    /** The cell under the mouse, as {@link PaneCells#over} lays them out, switches. */
    @Override
    public boolean click(double mx, double my) {
        if (last == null) return false;
        FriendKind[] kinds = FriendKind.values();
        int cellW = Math.max(1, (last.right() - last.x()) / kinds.length);
        if (my < last.top() + ICON_TOP || my >= last.top() + PerkDetailsBar.HEIGHT || mx < last.x()) return false;
        int i = (int) ((mx - last.x()) / cellW);
        if (i < 0 || i >= kinds.length) return false;
        FriendChips.toggle(perkId, kinds[i]);
        return true;
    }
}
