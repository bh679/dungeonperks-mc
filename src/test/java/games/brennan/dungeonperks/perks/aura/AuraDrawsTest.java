package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Reading draws saved before a pool changed ({@link AuraDraws#normalized}). */
final class AuraDrawsTest {

    private static final ResourceLocation WEAK = mc("weakness"), POISON = mc("poison"), WITHER = mc("wither"),
        SLOW = mc("slowness"), GLOW = mc("glowing"), HARM = ResourceLocation.fromNamespaceAndPath("dungeontrain", "harm");
    private static final Map<ResourceLocation, ResourceLocation> ALIASES = Map.of(POISON, HARM, WITHER, HARM);

    @Test
    @DisplayName("nothing to read: the same draws")
    void untouched() {
        AuraDraws d = new AuraDraws(List.of(WEAK, SLOW), List.of(0));
        assertSame(d, d.normalized(ALIASES));
        assertSame(d, d.normalized(Map.of()));
    }

    @Test
    @DisplayName("one old id becomes Harm in its own slot")
    void oneDrawn() {
        AuraDraws d = new AuraDraws(List.of(WEAK, WITHER, SLOW), List.of(1, 2));
        assertEquals(new AuraDraws(List.of(WEAK, HARM, SLOW), List.of(1, 2)), d.normalized(ALIASES));
    }

    @Test
    @DisplayName("both drawn: one Harm in the first one's slot, later draws move up, levels follow")
    void bothDrawn() {
        AuraDraws d = new AuraDraws(List.of(POISON, WEAK, WITHER, GLOW, SLOW), List.of(2, 4, 0, -1));
        AuraDraws n = d.normalized(ALIASES);
        assertEquals(List.of(HARM, WEAK, GLOW, SLOW), n.effects());
        assertEquals(List.of(0, 3, 0, -1), n.levelUps());
        assertEquals(3, n.level(0, 4));
        assertEquals(2, n.level(3, 4));
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
