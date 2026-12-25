package games.brennan.dungeonperks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import games.brennan.dungeonperks.perks.StackStamp;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Shift-clicking a book, potion or soup out of a chest joins the player's stacked ones. The one in the chest
 * has no stack-size stamp yet, so vanilla sees an item that can't stack and goes straight to an empty slot.
 * Letting these kinds through is safe: vanilla still fills each stack only to that stack's own limit, so an
 * unstamped one (limit 1) never grows.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuStackMergeMixin {

    @ModifyExpressionValue(method = "moveItemStackTo",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isStackable()Z"))
    private boolean dungeontrain$stampedKindsMayMerge(boolean stackable, @Local(argsOnly = true) ItemStack moving) {
        return stackable || StackStamp.isStampedKind(moving);
    }
}
