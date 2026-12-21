package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.PerkUnlocks;
import net.minecraft.network.chat.Component;

/**
 * What a refused click says, and for how long. Most refusals are a fixed line; a perk at its unlock limit
 * names the total that has to be spent across the tree before it goes further ({@link PerkUnlocks}).
 */
record PerkRefusal(String perkId, Component text, long holdMs) {

    /** The client's own refusal at the unlock limit. */
    static final String LIMIT_KEY = "gui.dungeontrain.perks.refused.gate_total";
    /** The same refusal as the server sends it, without its numbers. */
    private static final String SERVER_LIMIT_KEY = "gui.dungeontrain.perks.refused.gate";
    static final long HOLD_MS = 2000, LIMIT_HOLD_MS = 4000;

    static PerkRefusal of(PerkMenuSnapshot snap, String perkId, String key) {
        if (!isLimitKey(key)) return new PerkRefusal(perkId, Component.translatable(key), HOLD_MS);
        return new PerkRefusal(perkId, Component.translatable(LIMIT_KEY, totalNeeded(snap.unlockLevel(perkId))), LIMIT_HOLD_MS);
    }

    static boolean isLimitKey(String key) {
        return LIMIT_KEY.equals(key) || SERVER_LIMIT_KEY.equals(key);
    }

    /** Is a perk unlocked {@code level} times as far as {@code spent} points let it go? Never a locked perk. */
    static boolean atLimit(int level, int spent) {
        return level > 0 && !PerkUnlocks.allowed(level + 1, spent);
    }

    /** Points spent across the whole tree, in all, before a perk at {@code level} can be unlocked again. */
    static int totalNeeded(int level) {
        return PerkUnlocks.spentNeeded(level + 1);
    }
}
