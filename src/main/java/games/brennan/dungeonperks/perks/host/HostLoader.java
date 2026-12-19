package games.brennan.dungeonperks.perks.host;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Finds the host of a kind. A game mode that carries perks (Dungeon Train) names its hosts in
 * {@code META-INF/services}, and those always win. With none installed, perks run on their own and
 * the built-in standalone host answers ({@code host/standalone}).
 *
 * <p>The standalone hosts are named, not referenced, so a dedicated server never loads the client
 * ones.</p>
 *
 * <p>With Dungeon Train installed perks never run standalone: that would switch them on for everyone. Hosts
 * that don't fit this build turn perks off instead ({@link #checkHosts}, {@link HostMismatch}).</p>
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

    /** What each host of the game lacks, by interface name. Filled by {@link #checkHosts}. */
    private static volatile Map<String, Set<String>> gaps = Map.of();

    private HostLoader() {}

    /**
     * The installed host for {@code type}, or the standalone one when no game mode installs one. In a mismatched
     * pair of builds the game's host has its gaps filled in and always says perks are not launched.
     */
    public static <T> T load(Class<T> type) {
        Optional<T> found = find(type);
        if (HostMismatch.present()) {
            LOGGER.warn("[DungeonPerks] {} answered with gaps filled in (perks are off)", type.getSimpleName());
            boolean perksHost = type.getName().equals(HostFit.PERKS_HOST);
            return GapFillingHost.wrap(type, found.orElse(null), gaps.getOrDefault(type.getName(), Set.of()),
                perksHost ? Map.of("launched", false) : Map.of(),
                perksHost ? HostFit.MUST_ANSWER : Set.of(),
                () -> standalone(type));
        }
        if (found.isPresent()) {
            LOGGER.info("[DungeonPerks] {} answered by {}", type.getSimpleName(), found.get().getClass().getName());
            return found.get();
        }
        // only before checkHosts has run; after it, a game without this host is a mismatch
        if (hostGameLoaded()) {
            throw new IllegalStateException(describe(Map.of(type.getName(), Set.of(HostFit.WHOLE_HOST)),
                perksVersion(), hostGameVersion()));
        }
        return standalone(type);
    }

    /**
     * With the host game installed, compares its hosts with what this build asks. Call once, before any host is
     * used. A gap turns perks off for the session ({@link HostMismatch}); no usable {@link PerksHost} stops loading.
     *
     * @return is the host game installed?
     */
    public static boolean checkHosts(List<String> hostTypes) {
        if (!hostGameLoaded()) return false;
        Map<String, Set<String>> found = new LinkedHashMap<>();
        for (String name : hostTypes) found.put(name, gapsOf(hostType(name)));
        HostFit fit = HostFit.of(found);
        if (fit == HostFit.FITS) return true;
        String message = describe(found, perksVersion(), hostGameVersion());
        LOGGER.error(message);
        if (fit == HostFit.STOP) throw new IllegalStateException(message);
        gaps = Map.copyOf(found);
        HostMismatch.set(new HostMismatch(perksVersion(), hostGameVersion(), hostSaysLaunched()));
        LOGGER.error("[DungeonPerks] Perks are off until the game restarts.");
        return true;
    }

    /**
     * The names of the methods the installed host for {@code type} lacks: empty when it fits this build,
     * {@code "*"} when there is no host. Dungeon Train's own tests ask too.
     */
    public static Set<String> gapsOf(Class<?> type) {
        try {
            Optional<?> host = find(type);
            return host.isPresent() ? HostFit.missingMethods(type, host.get().getClass()) : Set.of(HostFit.WHOLE_HOST);
        } catch (LinkageError e) {
            LOGGER.error("[DungeonPerks] {} could not be read", type.getSimpleName(), e);
            return Set.of(HostFit.WHOLE_HOST);
        }
    }

    /** The game's own answer, which {@link #load} hides in a mismatch. */
    private static boolean hostSaysLaunched() {
        try {
            return find(PerksHost.class).map(PerksHost::launched).orElse(false);
        } catch (LinkageError e) {
            return false;
        }
    }

    /** Whether a game mode installed its own host for {@code type}. */
    public static boolean installed(Class<?> type) {
        return find(type).isPresent();
    }

    /** The game mode's host, or empty when it names none or names one that cannot be loaded. */
    private static <T> Optional<T> find(Class<T> type) {
        try {
            return ServiceLoader.load(type, type.getClassLoader()).findFirst();
        } catch (ServiceConfigurationError e) {
            LOGGER.error("[DungeonPerks] the host for {} could not be loaded", type.getSimpleName(), e);
            return Optional.empty();
        }
    }

    /** What is missing and what to do about it, for the log. */
    static String describe(Map<String, Set<String>> gaps, String perksVersion, String gameVersion) {
        String lacks = gaps.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .flatMap(e -> e.getValue().stream().sorted().map(m ->
                m.equals(HostFit.WHOLE_HOST) ? simpleName(e.getKey()) : simpleName(e.getKey()) + "." + m))
            .collect(Collectors.joining(", "));
        return "[DungeonPerks] Dungeon Train " + gameVersion + " is installed but gave no " + lacks
            + ". This Dungeon Perks build (" + perksVersion + ") does not fit this Dungeon Train build:"
            + " remove any Dungeon Perks jar installed separately, or update Dungeon Train.";
    }

    private static String simpleName(String typeName) {
        return typeName.substring(typeName.lastIndexOf('.') + 1);
    }

    private static Class<?> hostType(String typeName) {
        try {
            return Class.forName(typeName, false, HostLoader.class.getClassLoader());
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
