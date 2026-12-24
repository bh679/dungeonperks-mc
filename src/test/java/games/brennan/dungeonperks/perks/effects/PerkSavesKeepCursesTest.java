package games.brennan.dungeonperks.perks.effects;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A perk that saves someone from death clears only what a totem of undying clears, so Dungeon Totems
 * curses (which carry no totem cure) stay. Clearing every effect lifted Zombified on a perk save.
 */
class PerkSavesKeepCursesTest {

    private static final Path EFFECTS = Path.of(System.getProperty("dungeontrain.test.repoDir", "."))
        .resolve("src/main/java/games/brennan/dungeonperks/perks/effects");
    private static final String CLEAR_ALL = "removeAllEffects(";
    private static final String CLEAR_AS_TOTEM = "removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM)";

    @Test
    void noPerkEffectClearsEveryEffect() throws IOException {
        List<Path> offenders;
        try (Stream<Path> files = Files.walk(EFFECTS)) {
            offenders = files.filter(p -> p.toString().endsWith(".java"))
                .filter(p -> read(p).contains(CLEAR_ALL))
                .toList();
        }
        assertEquals(List.of(), offenders, "these would lift Dungeon Totems curses");
    }

    @Test
    void theTwoSavesClearAsATotemDoes() {
        assertTrue(read(EFFECTS.resolve("tank/TankTotemPerk.java")).contains(CLEAR_AS_TOTEM));
        assertTrue(read(EFFECTS.resolve("lover/SaveAllyEffects.java")).contains(CLEAR_AS_TOTEM));
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("could not read " + file, e);
        }
    }
}
