package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.StackStamp;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Clicking stacked books, potions or soups onto some in a chest never destroys any. Vanilla makes room by the
 * held stack's limit, then the chest trims the joined stack to the limit of the one already in it. Those match
 * for ordinary items, but the stacking perks stamp only what the player carries, so a stack left in a chest
 * at a lower rank has a lower limit, and everything past it was lost.
 */
@Mixin(Slot.class)
public abstract class SlotStackMergeMixin {

    @Shadow
    public abstract ItemStack getItem();

    @Shadow
    public abstract boolean mayPlace(ItemStack stack);

    @Shadow
    public abstract int getMaxStackSize(ItemStack stack);

    @Inject(method = "safeInsert(Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"), cancellable = true)
    private void dungeontrain$joinWithoutLoss(ItemStack held, int increment, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack inSlot = getItem();
        if (held.isEmpty() || inSlot.isEmpty() || increment <= 0 || !mayPlace(held)) return;
        if (!StackStamp.isStampedKind(held) || !StackStamp.sameIgnoringStamp(held, inSlot)) return;
        // No room by the held stack's limit: vanilla would pull some of the slot's back into the hand.
        if (inSlot.getCount() >= getMaxStackSize(held)) {
            cir.setReturnValue(held);
            return;
        }
        StackStamp.raiseLimit(inSlot, held.getMaxStackSize());
    }
}
