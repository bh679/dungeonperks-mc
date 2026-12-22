package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.effects.crafter.CrafterPerks;
import games.brennan.dungeonperks.perks.effects.knight.DebuffAura;
import games.brennan.dungeonperks.perks.effects.lover.LoverPerkIds;
import games.brennan.dungeonperks.perks.effects.trader.PersuadeEnemy;
import games.brennan.dungeonperks.perks.effects.warlock.WarlockPerks;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/**
 * A perk's second screen: more about the perk than its card has room for, shown in the card's place
 * ({@link PerkPaneHost}). Add one by writing it and listing it in {@link #of}.
 */
interface PerkPane {

    /** The space a screen draws in: between {@code x} and {@code right}, below {@code top}, with Back starting at {@code backX}.
     *  {@code thisLife} is false on the death menu, whose points are the next life's. */
    record Area(int x, int right, int top, int backX, boolean thisLife) {}

    /** The word on the card's button. */
    Component label();

    /** The button's picture, {@code size} square; it may change with {@code nowMs}. */
    void icon(GuiGraphics g, int x, int y, int size, long nowMs, int a);

    /** The screen, all but its Back button. {@code points} are the perk's, 0 before any. */
    void render(GuiGraphics g, Font font, String name, int colour, Area area, int points, int a, double mx, double my);

    /** Whether the card's icon chip always shows all its icons, each with {@link #iconDetails} when pointed at. */
    default boolean detailsIcons() {
        return false;
    }

    /** The details of the card's icon {@code index} ({@code PerkStats#icons}), in a box over {@code cx} ending at {@code bottom}. */
    default void iconDetails(Font font, int index, int points, int cx, int bottom, int screenW, int a) {}

    /** A click on the open screen; true when it acted. */
    default boolean click(double mx, double my) {
        return false;
    }

    /** The perk's first extra screen, or null when it has none. */
    static PerkPane of(String perkId) {
        List<PerkPane> all = all(perkId);
        return all.isEmpty() ? null : all.get(0);
    }

    /** All the perk's extra screens, in button order (second page, third page...); empty for none. */
    static List<PerkPane> all(String perkId) {
        return Panes.BY_PERK.getOrDefault(perkId, List.of());
    }

    final class Panes {
        private static final Map<String, List<PerkPane>> BY_PERK = Map.of(
            PersuadeEnemy.ID, List.of(new PersuadeGiftsPane()),
            WarlockPerks.THROWABLES, List.of(new ThrowablesPane()),
            CrafterPerks.ENCHANT_MAX, List.of(new EnchantGroupsPane(true)),
            CrafterPerks.ENCHANT_BONUS, List.of(new EnchantGroupsPane(false)),
            LoverPerkIds.GOOD_GIFTER, List.of(new GoodGifterPane()),
            LoverPerkIds.SHARE_HEARTS, List.of(new FriendsPane(LoverPerkIds.SHARE_HEARTS)),
            LoverPerkIds.AURA, List.of(new AuraPane(LoverPerkIds.AURA, "buffs"), new FriendsPane(LoverPerkIds.AURA)),
            LoverPerkIds.SAVE_ALLY, List.of(new FriendsPane(LoverPerkIds.SAVE_ALLY)),
            DebuffAura.ID, List.of(new AuraPane(DebuffAura.ID, "debuffs")));

        private Panes() {}
    }
}
