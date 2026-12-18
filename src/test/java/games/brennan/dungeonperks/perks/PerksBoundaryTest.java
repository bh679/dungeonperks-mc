package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.RepoPaths;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dungeon Perks never names Dungeon Train's code: it asks its host (perks/host, client/perks/host),
 * which Dungeon Train or the standalone hosts answer. A reference to {@code games.brennan.dungeontrain}
 * would load only with Dungeon Train installed. (Ids keep the {@code dungeontrain:} namespace; that is
 * a string, not a package.)
 */
class PerksBoundaryTest {

    private static final Path ROOT = RepoPaths.root().resolve("src/main/java/games/brennan/dungeonperks");

    @Test
    void neverNamesDungeonTrainCode() throws IOException {
        Set<String> crossings = new TreeSet<>();
        for (Path file : javaFiles()) {
            List<String> lines = Files.readAllLines(file);
            for (int i = 0; i < lines.size(); i++) {
                if (lines.get(i).contains("games.brennan.dungeontrain.")) crossings.add(ROOT.relativize(file) + ":" + (i + 1));
            }
        }
        assertEquals(Set.of(), crossings, "ask the host through perks/host instead");
    }

    @Test
    void allThePerkCodeIsHere() throws IOException {
        assertTrue(javaFiles().size() > 300, "found only " + javaFiles().size() + " files");
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> walk = Files.walk(ROOT)) {
            return walk.filter(f -> f.toString().endsWith(".java")).toList();
        }
    }
}
