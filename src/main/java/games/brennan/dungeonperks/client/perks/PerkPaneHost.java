package games.brennan.dungeonperks.client.perks;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;

import java.util.ArrayList;
import java.util.List;

/**
 * The way into and out of a perk's extra screens ({@link PerkPane}): one button each at the right end of
 * the card's stat row, in page order, the Back button, and which perk's screen is open.
 */
final class PerkPaneHost {

    private static final int ICON = 9, ICON_GAP = 3, BUTTON_GAP = 3;
    private static final String ARROW = " >";
    private static final int BG = 0x2A2F55, BG_HOVER = 0x3C4378, EDGE = 0x556088;

    private String openFor;
    private int openIndex;
    private final List<DetailChip.Hit> buttonHits = new ArrayList<>();
    private DetailChip.Hit backHit;

    /** Whether one of {@code perkId}'s screens is the one to show. */
    boolean showing(String perkId) {
        return openFor != null && openFor.equals(perkId);
    }

    /** The open screen among {@code panes}, or null. */
    PerkPane open(String perkId, List<PerkPane> panes) {
        return showing(perkId) && openIndex < panes.size() ? panes.get(openIndex) : null;
    }

    void close() {
        openFor = null;
        backHit = null;
    }

    /** Another perk was kept, or none: its screen is done with. A star only brushed past leaves it open. */
    void keptPerk(String perkId) {
        if (openFor != null && !openFor.equals(perkId)) close();
    }

    /** A click on a button or Back. Returns true when it acted. */
    boolean click(String perkId, double mx, double my) {
        if (showing(perkId)) {
            if (backHit == null || !backHit.contains(mx, my)) return false;
            close();
            return true;
        }
        for (int i = 0; i < buttonHits.size(); i++) {
            if (!buttonHits.get(i).contains(mx, my)) continue;
            close();
            openFor = perkId;
            openIndex = i;
            buttonHits.clear();
            return true;
        }
        return false;
    }

    static int buttonWidth(Font font, PerkPane pane, int pad) {
        return pad * 2 + ICON + ICON_GAP + font.width(pane.label()) + font.width(ARROW);
    }

    /** All the buttons with the gaps between them; 0 for none. */
    static int buttonsWidth(Font font, List<PerkPane> panes, int pad) {
        int w = 0;
        for (PerkPane pane : panes) w += buttonWidth(font, pane, pad);
        return panes.isEmpty() ? 0 : w + BUTTON_GAP * (panes.size() - 1);
    }

    /** The buttons, the last ending at {@code right}; none for a perk with no extra screen. */
    void renderButtons(GuiGraphics g, Font font, List<PerkPane> panes, int right, int y, int h, int pad, int a, double mx, double my) {
        buttonHits.clear();
        int x = right - buttonsWidth(font, panes, pad);
        for (PerkPane pane : panes) {
            int w = buttonWidth(font, pane, pad);
            DetailChip.Hit hit = new DetailChip.Hit(x, y, x + w, y + h);
            buttonHits.add(hit);
            g.fill(x, y, x + w, y + h, ((int) (a * 0.95) << 24) | (hit.contains(mx, my) ? BG_HOVER : BG));
            g.renderOutline(x, y, w, h, (a << 24) | EDGE);
            pane.icon(g, x + pad, y + (h - ICON) / 2, ICON, net.minecraft.Util.getMillis(), a);
            g.drawString(font, pane.label().getString() + ARROW, x + pad + ICON + ICON_GAP, y + (h - font.lineHeight) / 2 + 1,
                (a << 24) | (SkyPalette.FG & 0xFFFFFF), false);
            x += w + BUTTON_GAP;
        }
    }

    /** The open screen with its Back button, in the bar whose top is {@code top}. */
    void render(GuiGraphics g, Font font, PerkPane pane, String name, int colour, int x, int right, int top, int chipH, int pad,
                int points, boolean thisLife, int a, double mx, double my) {
        int backX = right - font.width(CommonComponents.GUI_BACK) - pad * 2;
        backHit = DetailChip.draw(g, font, CommonComponents.GUI_BACK, backX, top + 3, right, chipH, pad, a, mx, my);
        pane.render(g, font, name, colour, new PerkPane.Area(x, right, top, backX, thisLife), points, a, mx, my);
    }
}
