package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.perks.effects.alchemist.PotionStacking;
import games.brennan.dungeonperks.perks.effects.tank.SoupStacking;
import games.brennan.dungeonperks.perks.tier1.BookQuillStacking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Shared by the perks that let an item stack higher by stamping a {@code MAX_STACK_SIZE} component on
 * it (Stackable Book and Quill, Stack Potions, Stack Soups). Two stacks that differ only by that stamp are
 * the same item for merging; see {@code mixin.ItemStackPotionStackingMixin} and, for shift-clicks,
 * {@code mixin.AbstractContainerMenuStackMergeMixin}. {@code mixin.SlotStackMergeMixin} keeps a click that
 * joins two different stamps from losing any.
 */
public final class StackStamp {

    /** The game's own ceiling: the max-stack-size component only encodes 1..99. Not a design cap. */
    public static final int MAX_STACK = 99;

    /** How many more of an item stack per rank of its perk. */
    public static final int PER_RANK = 5;

    private StackStamp() {}

    /** The stack size every stacking perk gives at {@code rank}: vanilla 1 at rank 0, then 5, 10, 15 ... up to 99. */
    public static int sizeForRank(int rank) {
        if (rank <= 0) return 1;
        return (int) Math.min(MAX_STACK, (long) PER_RANK * rank);
    }

    /** Items a stacking perk stamps: blank books and quills, potions and soups. */
    public static boolean isStampedKind(ItemStack stack) {
        return BookQuillStacking.isBlankBookAndQuill(stack) || PotionStacking.isPotion(stack) || SoupStacking.isSoup(stack);
    }

    /** Let {@code stack} hold up to {@code limit}; one that already holds more keeps its own limit. */
    public static void raiseLimit(ItemStack stack, int limit) {
        if (limit > stack.getMaxStackSize()) stack.set(DataComponents.MAX_STACK_SIZE, limit);
    }

    /** Same item, and components that differ at most by the stack-size stamp. */
    public static boolean sameIgnoringStamp(ItemStack a, ItemStack b) {
        if (!a.is(b.getItem())) return false;
        return a.getComponentsPatch().forget(t -> t == DataComponents.MAX_STACK_SIZE)
            .equals(b.getComponentsPatch().forget(t -> t == DataComponents.MAX_STACK_SIZE));
    }
}
