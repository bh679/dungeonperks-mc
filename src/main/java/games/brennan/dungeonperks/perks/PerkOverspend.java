package games.brennan.dungeonperks.perks;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Keeps Advancement Points honest: the unlock levels a player holds may never cost more than the
 * advancements they earned are worth. A revoked advancement, a perk whose tier cost went up, or a
 * restored backup can leave them short; {@link #trim} takes unlock levels back until they fit.
 *
 * <p>Levels come off the outermost tier first (then the highest level, then the perk furthest along the
 * tree's own order), skipping a perk whose last level would cut another off from the Engine. Saves don't
 * record which perk was unlocked last, and taking from the outside in never leaves a perk standing behind
 * one that was removed. Pure: every call returns new maps.</p>
 */
public final class PerkOverspend {

    private PerkOverspend() {}

    /** What a trim leaves: the unlock levels, the ranks still held, and the active points to give back. */
    public record Result(Map<String, Integer> unlocks, Map<String, Integer> active, int refund, int levelsRemoved) {
        public boolean changed() {
            return levelsRemoved > 0;
        }
    }

    /**
     * Lower unlock levels until {@code tree.unlockCostOf(unlocks) <= earned}. Ranks above a perk's new
     * level go, and what they added to this life's spend comes back as {@code refund} (each rank costs
     * more than the last, so it is the cost of all held less the cost of those kept, as
     * {@link PerkRetired} works it out). Perks the tree doesn't know cost nothing and are left alone.
     */
    public static Result trim(Map<String, Integer> unlocks, Map<String, Integer> active, int earned, PerkTree tree) {
        Map<String, Integer> levels = new LinkedHashMap<>(unlocks);
        int cost = tree.unlockCostOf(levels);
        int removed = 0;
        List<PerkTree.Perk> order = tree.perks();
        while (cost > Math.max(0, earned)) {
            PerkTree.Perk next = nextToLower(levels, order, tree);
            if (next == null) break;
            int level = levels.get(next.id()) - 1;
            if (level > 0) levels.put(next.id(), level); else levels.remove(next.id());
            cost -= next.unlockCost();
            removed++;
        }
        if (removed == 0) return new Result(copy(unlocks), copy(active), 0, 0);
        Map<String, Integer> kept = PerkState.of(levels, active).active();
        int refund = PerkRankCost.totalCost(ranks(active)) - PerkRankCost.totalCost(ranks(kept));
        return new Result(copy(levels), copy(kept), Math.max(0, refund), removed);
    }

    /**
     * The unlocked, paid-for perk to lower next: outermost tier, then highest level, then latest in tree
     * order, skipping any whose last level would cut another unlocked perk off from the Engine. Null when
     * nothing paid is left.
     */
    private static PerkTree.Perk nextToLower(Map<String, Integer> levels, List<PerkTree.Perk> order, PerkTree tree) {
        List<PerkTree.Perk> candidates = new java.util.ArrayList<>();
        for (PerkTree.Perk perk : order) {
            if (levels.getOrDefault(perk.id(), 0) > 0 && perk.unlockCost() > 0) candidates.add(perk);
        }
        if (candidates.isEmpty()) return null;
        // Stable sort keeps tree order among equals, so the latest in tree order is last.
        candidates.sort(java.util.Comparator.<PerkTree.Perk>comparingInt(PerkTree.Perk::tier)
            .thenComparingInt(p -> levels.get(p.id())));
        java.util.Collections.reverse(candidates);
        Set<String> open = openSet(tree, levels.keySet());
        for (PerkTree.Perk perk : candidates) {
            if (levels.get(perk.id()) > 1 || keepsConnected(tree, levels.keySet(), open, perk.id())) return perk;
        }
        return candidates.get(0);
    }

    /** Would every perk {@code open} holds, bar {@code id}, still have its path from the Engine without {@code id}? */
    private static boolean keepsConnected(PerkTree tree, Set<String> unlocked, Set<String> open, String id) {
        Set<String> without = new java.util.HashSet<>(unlocked);
        without.remove(id);
        Set<String> after = openSet(tree, without);
        for (String other : open) {
            if (!other.equals(id) && without.contains(other) && !after.contains(other)) return false;
        }
        return true;
    }

    /** The unlocked perks with a solid path from the Engine, as buying them requires. */
    private static Set<String> openSet(PerkTree tree, Set<String> unlocked) {
        return tree.openSet(unlocked::contains, other -> false, false);
    }

    /** An unmodifiable copy that keeps the order (active ranks iterate in activation order). */
    private static Map<String, Integer> copy(Map<String, Integer> in) {
        return java.util.Collections.unmodifiableMap(new LinkedHashMap<>(in));
    }

    private static int ranks(Map<String, Integer> active) {
        int total = 0;
        for (Integer n : active.values()) total += Math.max(0, n == null ? 0 : n);
        return total;
    }
}
