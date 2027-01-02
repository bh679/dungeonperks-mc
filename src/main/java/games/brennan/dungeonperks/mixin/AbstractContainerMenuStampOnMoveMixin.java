package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.dungeonperks.perks.effects.alchemist.PotionStacking;
import games.brennan.dungeonperks.perks.effects.tank.SoupStacking;
import games.brennan.dungeonperks.perks.tier1.BookQuillStacking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Books, potions and soups shift-clicked in a quick run stack as they arrive. One that lands in an empty slot
 * has a limit of 1 until the perk stamps it, and the perks' own walk is once a second, so a run of clicks (a
 * sorting mod's "Move Same" sends them all in one tick) left every one in its own slot. Stamping after each
 * click lets the next join. The client is told by the menu's own update, which vanilla sends after the click.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuStampOnMoveMixin {

    @Inject(method = "clicked", at = @At("RETURN"))
    private void dungeontrain$stampArrivals(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        if (clickType != ClickType.QUICK_MOVE || !(player instanceof ServerPlayer sp) || !PerksGate.isOn()) return;
        BookQuillStacking.onShiftClick(sp);
        PotionStacking.onShiftClick(sp);
        SoupStacking.onShiftClick(sp);
    }
}
