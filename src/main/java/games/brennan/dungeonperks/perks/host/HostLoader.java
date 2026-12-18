package games.brennan.dungeonperks.perks.host;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.stream.Collectors;

/**
 * Finds the host of a kind. A game mode that carries perks (Dungeon Train) names its hosts in
 * {@code META-INF/services}, and those always win. With none installed, perks run on their own and
 * the built-in standalone host answers ({@code host/standalone}).
 *
 * <p>The standalone hosts are named, not referenced, so a dedicated server never loads the client
 * ones.</p>
 *
 * <p>With Dungeon Train installed there is no fallback: a missing host stops mod loading with a message
 * ({@link #requireHostsIfHosted}), because standalone play inside the train would switch perks on for everyone.</p>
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

    /** The game mode that hosts these perks. With it installed, perks never fall back to standalone play. */
    public static final String HOST_GAME_ID = "dungeontrain";

    /** The host kinds every side needs, by interface name. */
    public static final List<String> COMMON_HOSTS = List.of(
        "games.brennan.dungeonperks.perks.host.PerksHost",
        "games.brennan.dungeonperks.perks.host.CarriageHost");

    /** The host kinds only a client needs, by interface name. */
    public static final List<String> CLIENT_HOSTS = List.of(
        "games.brennan.dungeonperks.client.perks.host.PerksClientHost",
        "games.brennan.dungeonperks.client.perks.host.SkyHost");

    private HostLoader() {}

    /** The installed host for {@code type}, or the standalone one when no game mode installs one. */
    public static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst()
            .map(host -> {
                LOGGER.info("[DungeonPerks] {} answered by {}", type.getSimpleName(), host.getClass().getName());
                return host;
            })
            .orElseGet(() -> {
                refusal(hostGameLoaded(), List.of(type.getName()), perksVersion(), hostGameVersion())
                    .ifPresent(message -> { throw new IllegalStateException(message); });
                return standalone(type);
            });
    }

    /** Whether a game mode installed its own host for {@code type}. */
    public static boolean installed(Class<?> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst().isPresent();
    }

    /**
     * Stops mod loading when the host game is installed but any of {@code hostTypes} has no host from it,
     * instead of quietly running standalone inside it (perks on for everyone, standalone saves and rules).
     */
    public static void requireHostsIfHosted(List<String> hostTypes) {
        boolean gameLoaded = hostGameLoaded();
        if (!gameLoaded) return;
        List<String> missing = new ArrayList<>();
        for (String name : hostTypes) {
            if (!installedByName(name)) missing.add(name);
        }
        Optional<String> message = refusal(true, missing, perksVersion(), hostGameVersion());
        if (message.isPresent()) {
            LOGGER.error(message.get());
            throw new IllegalStateException(message.get());
        }
    }

    /**
     * Why loading must stop, or empty when it may go on: only when the host game is installed and some host
     * kinds have no host from it. Package-visible for unit testing.
     */
    static Optional<String> refusal(boolean hostGameLoaded, List<String> missingTypes, String perksVersion,
                                    String gameVersion) {
        if (!hostGameLoaded || missingTypes.isEmpty()) return Optional.empty();
        String kinds = missingTypes.stream().map(HostLoader::simpleName).collect(Collectors.joining(", "));
        return Optional.of("[DungeonPerks] Dungeon Train " + gameVersion + " is installed but gave no " + kinds
            + ". This Dungeon Perks build (" + perksVersion + ") does not fit this Dungeon Train build:"
            + " remove any Dungeon Perks jar installed separately, or update Dungeon Train.");
    }

    private static String simpleName(String typeName) {
        return typeName.substring(typeName.lastIndexOf('.') + 1);
    }

    private static boolean installedByName(String typeName) {
        try {
            Class<?> type = Class.forName(typeName, false, HostLoader.class.getClassLoader());
            return installed(type);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("[DungeonPerks] unknown host kind " + typeName, e);
        }
    }

    /** Whether the host game's jar is installed. False outside a mod loader (unit tests). */
    static boolean hostGameLoaded() {
        return modVersion(HOST_GAME_ID) != null;
    }

    private static String perksVersion() {
        String v = modVersion("dungeonperks");
        return v == null ? "unknown" : v;
    }

    private static String hostGameVersion() {
        String v = modVersion(HOST_GAME_ID);
        return v == null ? "unknown" : v;
    }

    private static String modVersion(String modId) {
        try {
            LoadingModList list = LoadingModList.get();
            if (list == null) return null;
            ModFileInfo file = list.getModFileById(modId);
            if (file == null) return null;
            return file.getMods().stream().filter(m -> m.getModId().equals(modId)).findFirst()
                .map(m -> m.getVersion().toString()).orElse("unknown");
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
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
