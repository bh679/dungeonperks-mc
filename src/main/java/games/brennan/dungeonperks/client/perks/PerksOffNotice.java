package games.brennan.dungeonperks.client.perks;

import games.brennan.dungeonperks.perks.host.HostMismatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Puts the "Perks are off" card over the title screen, once each launch, before a run can start. It waits for
 * the title screen itself, so a notice of Dungeon Train's that covers it goes first. Registered only in a
 * mismatch ({@link HostMismatch}).
 */
public final class PerksOffNotice {

    private static boolean shown;

    private PerksOffNotice() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTick(ClientTickEvent.Post event) {
        if (shown) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || !(mc.screen instanceof TitleScreen title)) return;
        HostMismatch.current().ifPresent(mismatch -> {
            shown = true;
            mc.setScreen(new PerksOffScreen(title, mismatch));
        });
    }
}
