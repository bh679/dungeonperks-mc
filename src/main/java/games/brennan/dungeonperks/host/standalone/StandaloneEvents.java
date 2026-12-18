package games.brennan.dungeonperks.host.standalone;

import com.mojang.logging.LogUtils;
import games.brennan.playermob.PlayerMobConfig;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

/**
 * Standalone play's server listeners. Registered only when no game mode hosts perks
 * ({@link games.brennan.dungeonperks.DungeonPerks}), so none of this runs in Dungeon Train.
 */
public final class StandaloneEvents {

    private static final Logger LOGGER = LogUtils.getLogger();

    private StandaloneEvents() {}

    /**
     * PlayerMobs spawn in the wild, so Lover and Warlock perks have someone to befriend and convert.
     * A session setting ({@link PlayerMobConfig#setNaturalSpawnEnabled}): PlayerMob's config file is
     * never written, so a later Dungeon Train install reads it exactly as before.
     */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!PlayerMobConfig.naturalSpawnEnabled()) {
            PlayerMobConfig.setNaturalSpawnEnabled(true);
            LOGGER.info("[DungeonPerks] Standalone play: PlayerMob natural spawning on for this session.");
        }
    }
}
