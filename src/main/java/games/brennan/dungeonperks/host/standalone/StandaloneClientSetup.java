package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.client.perks.PocketBrewingScreen;
import games.brennan.dungeonperks.client.perks.state.PerkClientBalances;
import games.brennan.dungeonperks.client.perks.state.PerkClientLives;
import games.brennan.dungeonperks.client.perks.state.PerkClientState;
import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.dungeonperks.perks.registry.PerkMenus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * The client wiring a host does for perks, done here when there is none: the Pocket Brewing screen, and
 * clearing the perk state on logout so a new world never inherits the last one's perks.
 */
public final class StandaloneClientSetup {

    private StandaloneClientSetup() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(StandaloneClientSetup::onMenuScreens);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) ->
            event.enqueueWork(StandaloneSkyHost::requestStencil));
        gameBus.register(StandaloneClientSetup.class);
    }

    private static void onMenuScreens(RegisterMenuScreensEvent event) {
        event.register(PerkMenus.POCKET_BREWING.get(), PocketBrewingScreen::new);
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        PerkClientState.clear();
        PerksGate.clearClient();
        PerkClientBalances.clear();
        PerkClientLives.clear();
    }
}
