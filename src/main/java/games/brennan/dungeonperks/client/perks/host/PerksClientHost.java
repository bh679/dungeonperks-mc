package games.brennan.dungeonperks.client.perks.host;

import games.brennan.dungeonperks.client.perks.DetailChip;
import games.brennan.dungeonperks.perks.host.HostLoader;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What perk screens ask the game mode they run in. Client only. */
public interface PerksClientHost {

    static PerksClientHost get() {
        return Holder.HOST;
    }

    /** Loaded on first use, so it does not matter which mod loads first. */
    final class Holder {
        private static final PerksClientHost HOST = HostLoader.load(PerksClientHost.class);

        private Holder() {}
    }

    // ---- settings ----

    /** How perks show among the effects: a {@code PerkEffectsView} id. */
    String perkEffectsView();

    /** The layout the Engine Star draws in, by id. */
    String starLayout();

    /** Draw the perk sky's edge as one still white line, which is faster, instead of moving sparks? */
    default boolean solidSkyEdge() {
        return false;
    }

    /** Let the perk sky's edge creep 20 times a second, which is faster, instead of every frame? */
    default boolean fasterSky() {
        return false;
    }

    /** The Controls category the perks key sits in. */
    String keyCategory();

    // ---- text ----

    /** {@code key} in the plural form {@code locale} wants for {@code n}, with {@code n} as its argument. */
    MutableComponent plural(String locale, String key, long n);

    int hudTextWidth(Font font, Component text);

    int hudTextHeight(Font font);

    void drawHudText(GuiGraphics g, Font font, Component text, int x, int y, int colour);

    /** One centred tip line, as loading screens draw them. */
    void drawTip(GuiGraphics g, Font font, Component tip, int centreX, int y, int maxWidth, float alpha);

    /** How long a line of story stays up. */
    long storyLineMs(String text);

    long minStoryLineMs();

    /** May unlock points be spent from the menu in play? Mirrors {@code PerksHost#unlocksInPlay}. */
    default boolean unlocksInPlay() {
        return false;
    }

    /** Does the menu's class list show this class? Every class, unless the host plays without some. */
    default boolean listsClass(String classId) {
        return true;
    }

    // ---- screens ----

    boolean isAdvancementsScreen(Screen screen);

    /** True for the click that only brought the window back into focus. */
    boolean swallowRefocusClick();

    /** The server said perks are on in this world. */
    void onPerksWorld();

    /** Has the player put a point into a perk before? */
    SeenOnce firstActivation();

    /** Has the player seen the death menu's story before? */
    SeenOnce deathStory();

    // ---- death ----

    /** What the life that just ended earned, {advancements, unlock points}; null when unknown. */
    int[] lifeEarnings();

    /**
     * What the player's lives before the one that just ended earned, {advancements, unlock points}; null
     * when unknown. Told once, to a player whose advancements are older than their perks.
     */
    default int[] pastEarnings() {
        return null;
    }

    /** The death menu has opened: get ready for what follows it. */
    void prepareAfterDeath();

    /** The menu closed where it has already moved on: true when the host showed the next screen. */
    boolean showNextInDeathRoom(Screen menu);

    /** Carry the open death menu on into what follows; {@code next} is the screen after it. */
    void beginAfterDeath(Screen menu, Supplier<Screen> next);

    /** Step back from a close-up of the menu; true when there was one to leave. */
    boolean leaveDeathRoomZoom(Screen menu);

    // ---- a button of the host's own on a perk's card ----

    boolean showsCardButton(String perkId, int unlockLevel);

    /** Draws the button; null when there is no room before {@code right}. */
    DetailChip.Hit drawCardButton(GuiGraphics g, Font font, int x, int y, int right, int h, int pad, int a,
                                  double mouseX, double mouseY);

    void openCardButton();
}
