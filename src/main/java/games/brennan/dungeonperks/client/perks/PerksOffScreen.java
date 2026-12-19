package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.host.HostMismatch;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * "Perks are off": this Dungeon Perks doesn't fit the installed Dungeon Train. Drawn as Dungeon Train's own
 * title screen notices are. Get the update, play on without perks (Esc does the same), or quit.
 */
public final class PerksOffScreen extends Screen {

    private static final String KEY = "gui.dungeontrain.perks_off.";
    private static final String UPDATE_URL = "https://modrinth.com/mod/dungeon-train";

    // Flat card geometry and colours: Dungeon Train's notice cards.
    private static final int CARD_W = 300;
    private static final int PAD = 14;
    private static final int LINE_STEP = 12;
    private static final int BUTTON_H = 20;
    private static final int BUTTON_GAP = 8;
    private static final int GAP = 9;
    private static final int MIN_TOP = 4;
    private static final int BACKDROP_DIM = 0x99000000;
    private static final int CARD_BG = 0xF01A1A1E;
    private static final int CARD_BORDER = 0xFF3A3A42;
    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_BODY = 0xFFE0E0E0;
    private static final int COLOR_FOOTNOTE = 0xFF808080;

    private record Line(FormattedCharSequence text, int y, int colour) {}

    private final Screen previous;
    private final HostMismatch mismatch;
    private List<Line> lines = List.of();
    private int panelX;
    private int panelY;
    private int panelH;

    public PerksOffScreen(Screen previous, HostMismatch mismatch) {
        super(Component.translatable(KEY + "title"));
        this.previous = previous;
        this.mismatch = mismatch;
    }

    @Override
    protected void init() {
        int inner = CARD_W - 2 * PAD;
        List<Line> placed = new ArrayList<>();
        int y = place(placed, title, 0, inner, COLOR_TITLE);
        y = place(placed, Component.translatable(KEY + "body", mismatch.perksVersion(), mismatch.gameVersion()),
            y, inner, COLOR_BODY);
        if (mismatch.launched()) y = place(placed, Component.translatable(KEY + "harder"), y, inner, COLOR_BODY);
        y = place(placed, Component.translatable(KEY + "fix"), y, inner, COLOR_FOOTNOTE);

        panelH = PAD + y + BUTTON_H + BUTTON_GAP + BUTTON_H + PAD;
        panelX = (width - CARD_W) / 2;
        panelY = Math.max(MIN_TOP, (height - panelH) / 2);
        int top = panelY + PAD;
        lines = placed.stream().map(l -> new Line(l.text(), l.y() + top, l.colour())).toList();

        int left = panelX + PAD;
        int half = (inner - BUTTON_GAP) / 2;
        int row = top + y;
        button("update", left, row, inner, this::openUpdate);
        row += BUTTON_H + BUTTON_GAP;
        button("play", left, row, half, this::onClose);
        button("quit", left + half + BUTTON_GAP, row, inner - half - BUTTON_GAP, minecraft::stop);
    }

    /** Adds {@code text} wrapped from {@code y} down; returns where the next block starts. */
    private int place(List<Line> into, Component text, int y, int inner, int colour) {
        int at = y;
        for (FormattedCharSequence line : font.split(text, inner)) {
            into.add(new Line(line, at, colour));
            at += LINE_STEP;
        }
        return at + GAP;
    }

    private void button(String key, int x, int y, int w, Runnable press) {
        addRenderableWidget(Button.builder(Component.translatable(KEY + key), b -> press.run())
            .bounds(x, y, w, BUTTON_H).build());
    }

    private void openUpdate() {
        ConfirmLinkScreen.confirmLinkNow(this, UPDATE_URL);
    }

    @Override
    public Component getNarrationMessage() {
        return Component.empty().append(title).append(". ").append(
            Component.translatable(KEY + "body", mismatch.perksVersion(), mismatch.gameVersion()));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        for (Line line : lines) g.drawCenteredString(font, line.text(), width / 2, line.y(), line.colour());
    }

    /** The card sits behind the buttons, which {@link Screen#render} draws right after this. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(0, 0, width, height, BACKDROP_DIM);
        g.fill(panelX, panelY, panelX + CARD_W, panelY + panelH, CARD_BG);
        g.renderOutline(panelX, panelY, CARD_W, panelH, CARD_BORDER);
    }

    /** Play without perks. */
    @Override
    public void onClose() {
        minecraft.setScreen(previous);
    }
}
