package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.client.perks.host.PerksClientHost;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * The lines the death perks menu tells as it builds up, one per {@link MenuReveal} beat, and how long
 * each holds: the loading screen's rule ({@link PerksClientHost#storyLineMs}), longer for a longer line.
 *
 * <ol>
 *   <li>the advancements earned this life (left out, at the shortest hold, with no stats from the server)</li>
 *   <li>the advancements of past lives (left out, and its beat skipped, but for the one time they are told)</li>
 *   <li>the unlock points all those earned, a line on its own (left out with no stats)</li>
 *   <li>the points put into perks this life (left out, and its beat skipped, with none)</li>
 *   <li>this can help the next life (the unlock points, shown in the centre)</li>
 *   <li>perks unlock more play styles</li>
 *   <li>select a perk to see what it does; stays until they hover one</li>
 * </ol>
 *
 * @param lines one per beat; null where that beat has no line
 * @param beats each beat's time on screen, ms
 */
record DeathStory(List<Component> lines, long[] beats) {

    static final String KEY = "gui.dungeontrain.perks.story.";

    /**
     * @param stats     this life's {advancements that earn unlock points, unlock points they earned}, or
     *                  null when the server sent none
     * @param past      the same for the lives before this one, or null to leave them out
     * @param atDeath   the perks as the player died (their points this life)
     * @param locale    the client's language, for the plural forms
     */
    static DeathStory of(int @Nullable [] stats, int @Nullable [] past, PerkMenuSnapshot atDeath, String locale) {
        Component[] lines = new Component[MenuReveal.BEATS];
        if (stats != null) {
            lines[MenuReveal.BEAT_STARS] = Component.translatable(KEY + "earned",
                PerksClientHost.get().plural(locale, KEY + "advancements", stats[0]));
            if (past != null) {
                lines[MenuReveal.BEAT_PAST] = Component.translatable(KEY + "past",
                    PerksClientHost.get().plural(locale, KEY + "advancements", past[0]));
            }
            lines[MenuReveal.BEAT_EARNED] = Component.translatable(KEY + "earned_points",
                PerksClientHost.get().plural(locale, KEY + "points", stats[1] + (past == null ? 0 : past[1])));
        }
        int ranks = atDeath.ranksBought();
        if (ranks > 0) {
            long perks = atDeath.active().values().stream().filter(n -> n > 0).count();
            lines[MenuReveal.BEAT_ACTIVE] = Component.translatable("gui.dungeontrain.perks.death.question", ranks, perks);
        }
        lines[MenuReveal.BEAT_CENTRE] = Component.translatable(KEY + "next_life");
        lines[MenuReveal.BEAT_PERKS] = Component.translatable(KEY + "unlock");
        lines[MenuReveal.BEAT_SELECT] = Component.translatable(KEY + "select");
        long[] beats = new long[MenuReveal.BEATS];
        for (int i = 0; i < beats.length; i++) {
            if (lines[i] != null) beats[i] = PerksClientHost.get().storyLineMs(lines[i].getString());
            else beats[i] = MenuReveal.optional(i) ? 0 : PerksClientHost.get().minStoryLineMs();
        }
        return new DeathStory(java.util.Collections.unmodifiableList(Arrays.asList(lines)), beats);
    }

    /**
     * The past lives to tell of, or null: only until the story has once played to its end, only to a player
     * with no perk unlocked yet (a second computer has not seen the story either), and only if they hold any.
     */
    static int @Nullable [] pastToTell(int @Nullable [] past, boolean storyUnseen, PerkMenuSnapshot atDeath) {
        return past != null && past[0] > 0 && storyUnseen && atDeath.unlocks().isEmpty() ? past : null;
    }

    /** The line for beat {@code i}, or null. */
    @Nullable Component line(int i) {
        return i < 0 || i >= lines.size() ? null : lines.get(i);
    }
}
