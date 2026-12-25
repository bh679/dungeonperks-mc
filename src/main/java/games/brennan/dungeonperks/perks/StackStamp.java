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
 * {@code mixin.AbstractContainerMenuStackMergeMixin}.
 */
public final class StackStamp {

    /** The game's own ceiling: the max-stack-size component only encodes 1..99. Not a design cap. */
    public static final int MAX_STACK = 99;

    private StackStamp() {}

    /** Items a stacking perk stamps: blank books and quills, potions and soups. */
    public static boolean isStampedKind(ItemStack stack) {
        return BookQuillStacking.isBlankBookAndQuill(stack) || PotionStacking.isPotion(stack) || SoupStacking.isSoup(stack);
    }

    /** Same item, and components that differ at most by the stack-size stamp. */
    public static boolean sameIgnoringStamp(ItemStack a, ItemStack b) {
        if (!a.is(b.getItem())) return false;
        return a.getComponentsPatch().forget(t -> t == DataComponents.MAX_STACK_SIZE)
            .equals(b.getComponentsPatch().forget(t -> t == DataComponents.MAX_STACK_SIZE));
    }
}
