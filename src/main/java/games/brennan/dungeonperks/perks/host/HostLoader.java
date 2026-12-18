package games.brennan.dungeonperks.perks.host;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.Map;
import java.util.ServiceLoader;

/**
 * Finds the host of a kind. A game mode that carries perks (Dungeon Train) names its hosts in
 * {@code META-INF/services}, and those always win. With none installed, perks run on their own and
 * the built-in standalone host answers ({@code host/standalone}).
 *
 * <p>The standalone hosts are named, not referenced, so a dedicated server never loads the client
 * ones.</p>
 */
public final class HostLoader {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String STANDALONE = "games.brennan.dungeonperks.host.standalone.";

    /** The built-in host of each kind, by the interface's name. */
    private static final Map<String, String> FALLBACKS = Map.of(
        "games.brennan.dungeonperks.perks.host.PerksHost", STANDALONE + "StandalonePerksHost",
        "games.brennan.dungeonperks.perks.host.CarriageHost", STANDALONE + "StandaloneCarriageHost",
        "games.brennan.dungeonperks.client.perks.host.PerksClientHost", STANDALONE + "StandalonePerksClientHost",
        "games.brennan.dungeonperks.client.perks.host.SkyHost", STANDALONE + "StandaloneSkyHost");

    private HostLoader() {}

    /** The installed host for {@code type}, or the standalone one when no game mode installs one. */
    public static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst()
            .map(host -> {
                LOGGER.info("[DungeonPerks] {} answered by {}", type.getSimpleName(), host.getClass().getName());
                return host;
            })
            .orElseGet(() -> standalone(type));
    }

    /**
     * Whether a game mode installed its own host for {@code type}. Looks without creating the host: this
     * runs while Dungeon Perks starts, before the game mode's own mod has started.
     */
    public static boolean installed(Class<?> type) {
        return ServiceLoader.load(type, type.getClassLoader()).stream().findAny().isPresent();
    }

    private static <T> T standalone(Class<T> type) {
        String name = FALLBACKS.get(type.getName());
        if (name == null) throw new IllegalStateException("[DungeonPerks] no host for " + type.getName());
        try {
            Object host = Class.forName(name, true, type.getClassLoader()).getDeclaredConstructor().newInstance();
            LOGGER.info("[DungeonPerks] {} answered by the standalone host", type.getSimpleName());
            return type.cast(host);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("[DungeonPerks] standalone host " + name + " failed to load", e);
        }
    }
}
