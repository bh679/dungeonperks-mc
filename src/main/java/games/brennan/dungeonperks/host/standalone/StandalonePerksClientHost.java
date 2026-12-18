package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.client.perks.DetailChip;
import games.brennan.dungeonperks.client.perks.host.PerksClientHost;
import games.brennan.dungeonperks.client.perks.host.SeenOnce;
import games.brennan.dungeonperks.perks.PerkEffectsView;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;

import java.util.function.Supplier;

/** Perk screens without Dungeon Train: vanilla text, the vanilla death screen, no tribute room. */
public final class StandalonePerksClientHost implements PerksClientHost {

    /** Dungeon Train's loading-screen tip grey. */
    static final int TIP_TEXT = 0xFF9A9EAC;

    static final long MIN_LINE_MS = 1200;
    static final long MAX_LINE_MS = 6000;
    static final long BASE_LINE_MS = 650;
    static final long PER_CHAR_MS = 55;

    private static final String BETTER_ADVANCEMENTS_SCREEN =
        "betteradvancements.common.gui.BetterAdvancementsScreen";

    private final SeenOnce firstActivation = SeenOnceFile.of("first-perk-activation.json");
    private final SeenOnce deathStory = SeenOnceFile.of("death-perks-story-seen.json");

    @Override
    public String perkEffectsView() {
        return PerkEffectsView.DEFAULT;
    }

    @Override
    public String starLayout() {
        return "bands";
    }

    /** Dungeon Train's own Controls category, so the perks key sits under the same heading. */
    @Override
    public String keyCategory() {
        return "key.categories.dungeontrain";
    }

    @Override
    public MutableComponent plural(String locale, String key, long n) {
        return PluralRules.clause(locale, key, n);
    }

    @Override
    public int hudTextWidth(Font font, Component text) {
        return font.width(text);
    }

    @Override
    public int hudTextHeight(Font font) {
        return font.lineHeight;
    }

    @Override
    public void drawHudText(GuiGraphics g, Font font, Component text, int x, int y, int colour) {
        g.drawString(font, text, x, y, colour, true);
    }

    @Override
    public void drawTip(GuiGraphics g, Font font, Component tip, int centreX, int y, int maxWidth, float alpha) {
        int a = Math.round(((TIP_TEXT >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, alpha)));
        if (a < 4) return;
        int colour = (a << 24) | (TIP_TEXT & 0xFFFFFF);
        int lineY = y;
        for (FormattedText line : font.getSplitter().splitLines(tip, maxWidth, tip.getStyle())) {
            g.drawCenteredString(font, Component.literal(line.getString()), centreX, lineY, colour);
            lineY += font.lineHeight + 2;
        }
    }

    @Override
    public long storyLineMs(String text) {
        return Math.max(MIN_LINE_MS, Math.min(MAX_LINE_MS, BASE_LINE_MS + PER_CHAR_MS * text.length()));
    }

    @Override
    public long minStoryLineMs() {
        return MIN_LINE_MS;
    }

    @Override
    public boolean isAdvancementsScreen(Screen screen) {
        return screen instanceof AdvancementsScreen
            || (screen != null && BETTER_ADVANCEMENTS_SCREEN.equals(screen.getClass().getName()));
    }

    @Override
    public boolean swallowRefocusClick() {
        return false;
    }

    @Override
    public void onPerksWorld() {}

    @Override
    public SeenOnce firstActivation() {
        return firstActivation;
    }

    @Override
    public SeenOnce deathStory() {
        return deathStory;
    }

    @Override
    public boolean unlocksInPlay() {
        return StandaloneConfig.unlockAnyTime();
    }

    /** Only classes with a perk built here: the Builder's perks need the train, so Builder is left out. */
    @Override
    public boolean listsClass(String classId) {
        return games.brennan.dungeonperks.perks.PerkTreeLoader.get().perksOf(classId).stream()
            .anyMatch(p -> games.brennan.dungeonperks.perks.PerkRegistry.isBuilt(p.id()));
    }

    /** Unknown: without the train nothing counts a life's earnings. */
    @Override
    public int[] lifeEarnings() {
        return null;
    }

    @Override
    public void prepareAfterDeath() {}

    @Override
    public boolean showNextInDeathRoom(Screen menu) {
        return false;
    }

    /** No room to carry on in: straight on to what follows (the death screen it was opened from). */
    @Override
    public void beginAfterDeath(Screen menu, Supplier<Screen> next) {
        net.minecraft.client.Minecraft.getInstance().setScreen(next.get());
    }

    @Override
    public boolean leaveDeathRoomZoom(Screen menu) {
        return false;
    }

    @Override
    public boolean showsCardButton(String perkId, int unlockLevel) {
        return false;
    }

    @Override
    public DetailChip.Hit drawCardButton(GuiGraphics g, Font font, int x, int y, int right, int h, int pad, int a,
                                         double mouseX, double mouseY) {
        return null;
    }

    @Override
    public void openCardButton() {}
}
