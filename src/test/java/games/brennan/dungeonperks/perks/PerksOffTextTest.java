package games.brennan.dungeonperks.perks;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import games.brennan.dungeonperks.RepoPaths;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The perks-off texts exist in every language, with both versions in the body and no long dashes. */
class PerksOffTextTest {

    private static final List<String> KEYS = List.of(
        "gui.dungeontrain.perks_off.title", "gui.dungeontrain.perks_off.body", "gui.dungeontrain.perks_off.harder",
        "gui.dungeontrain.perks_off.fix", "gui.dungeontrain.perks_off.update", "gui.dungeontrain.perks_off.play",
        "gui.dungeontrain.perks_off.quit", "chat.dungeontrain.perks_off.apple", "chat.dungeontrain.perks_off.server");

    @Test
    void everyLanguageHasEveryText() throws IOException {
        Path dir = RepoPaths.root().resolve("src/main/resources/assets/dungeontrain/lang");
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> langs = files.filter(f -> f.toString().endsWith(".json")).toList();
            assertEquals(22, langs.size());
            for (Path file : langs) {
                JsonObject lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                for (String key : KEYS) {
                    assertTrue(lang.has(key), file.getFileName() + " lacks " + key);
                    String text = lang.get(key).getAsString();
                    assertFalse(text.isBlank() || text.contains("\u2014") || text.contains("\u2013"), file.getFileName() + " " + key);
                    int args = text.split("%[0-9$]*s", -1).length - 1;
                    assertEquals(key.endsWith(".body") ? 2 : 0, args, file.getFileName() + " " + key);
                }
            }
        }
    }
}
