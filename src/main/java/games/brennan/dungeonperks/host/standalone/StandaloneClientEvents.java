package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.client.perks.PerkMenuSnapshot;
import games.brennan.dungeonperks.client.perks.PerksScreen;
import games.brennan.dungeonperks.perks.PerksGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Standalone play's client listeners. When unlock points are spent after death only
 * ({@code unlockAnyTime = false}), the vanilla death screen gets a Perks button and a line saying
 * how many points there are to spend. Registered only without Dungeon Train.
 */
public final class StandaloneClientEvents {

    static final int BUTTON_W = 200;
    static final int BUTTON_H = 20;
    /** Below Respawn and Title Screen, which vanilla puts at height / 4 + 72 and + 96: the points line, then the button. */
    static final int BELOW_VANILLA = 122;
    static final int LINE_H = 14;

    private StandaloneClientEvents() {}

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof DeathScreen death)) return;
        if (!PerksGate.isOnClient() || StandaloneConfig.unlockAnyTime()) return;
        int x = death.width / 2 - BUTTON_W / 2;
        int y = death.height / 4 + BELOW_VANILLA;
        int points = PerkMenuSnapshot.current().unlockPoints();
        Component line = Component.translatable("gui.dungeontrain.perks.unlock_points", points);
        Minecraft mc = Minecraft.getInstance();
        event.addListener(new StringWidget(x, y, BUTTON_W, 10, line, mc.font).alignCenter());
        event.addListener(Button.builder(Component.translatable("gui.dungeontrain.perks.title"),
                b -> PerksScreen.openForDeath(() -> back(death)))
            .bounds(x, y + LINE_H, BUTTON_W, BUTTON_H).build());
    }

    /** Back to the same death screen, still dead. */
    private static Screen back(DeathScreen death) {
        return death;
    }
}
