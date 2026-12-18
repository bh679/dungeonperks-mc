package games.brennan.dungeonperks.host.standalone;

import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.client.perks.host.SeenOnce;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** A marker file under {@code <game>/dungeonperks/}: its presence means "seen". */
final class SeenOnceFile implements SeenOnce {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Path file;

    private SeenOnceFile(Path file) {
        this.file = file;
    }

    static SeenOnceFile of(String name) {
        return new SeenOnceFile(StandalonePerksHost.root().resolve(name));
    }

    @Override
    public boolean isFirstEver() {
        return !Files.exists(file);
    }

    @Override
    public void markSeen() {
        try {
            Files.createDirectories(file.getParent());
            if (!Files.exists(file)) Files.writeString(file, "{\"seen\":true}\n");
        } catch (IOException e) {
            LOGGER.warn("[DungeonPerks] Could not save {}: {}", file.getFileName(), e.toString());
        }
    }
}
