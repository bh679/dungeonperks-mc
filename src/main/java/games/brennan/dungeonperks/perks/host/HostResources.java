package games.brennan.dungeonperks.perks.host;

import com.mojang.logging.LogUtils;
import java.io.InputStream;
import org.slf4j.Logger;

/**
 * Opens a file this mod reads from its own jar, preferring the host's copy. Dungeon Train edits the perk tree
 * on its own side (the perks site writes it there), so when it hosts the mod its copy is the one that counts.
 */
public final class HostResources {

    private static final Logger LOGGER = LogUtils.getLogger();

    private HostResources() {}

    /** The host's copy of {@code path} if it has one, else the copy beside {@code owner} in this jar. Null if neither. */
    public static InputStream open(Class<?> owner, String path) {
        try {
            InputStream hosted = PerksHost.get().bundledResource(path);
            if (hosted != null) {
                LOGGER.info("[DungeonPerks] {} read from the host", path);
                return hosted;
            }
        } catch (RuntimeException e) {
            LOGGER.error("[DungeonPerks] the host could not open {}; using this mod's copy", path, e);
        }
        return owner.getResourceAsStream(path);
    }
}
