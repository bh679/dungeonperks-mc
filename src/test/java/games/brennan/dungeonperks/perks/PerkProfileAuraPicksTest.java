package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.perks.aura.AuraPicks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aura choices in the perk save, which outlives the world. */
final class PerkProfileAuraPicksTest {

    private static final AuraPicks PICKS = AuraPicks.EMPTY
        .with("debuff-aura", List.of(ResourceLocation.withDefaultNamespace("slowness"), ResourceLocation.withDefaultNamespace("weakness")))
        .with("aura", List.of());

    @Test
    @DisplayName("saved in order, all-off included, and nothing else in the save changes")
    void roundTrip() {
        CompoundTag root = PerkProfileStore.withUnlocks(new CompoundTag(), "all", Map.of("aura", 3));
        CompoundTag next = PerkProfileStore.withAuraPicks(root, null, PICKS);
        assertEquals(PICKS, PerkProfileStore.auraPicksIn(next, null));
        assertEquals(PerkProfileStore.allUnlocksIn(root), PerkProfileStore.allUnlocksIn(next));
        assertTrue(PerkProfileStore.auraPicksIn(root, null).isEmpty());
    }

    @Test
    @DisplayName("a test world's choices stay in its own part")
    void testWorldApart() {
        CompoundTag next = PerkProfileStore.withAuraPicks(new CompoundTag(), "test", PICKS);
        assertEquals(PICKS, PerkProfileStore.auraPicksIn(next, "test"));
        assertTrue(PerkProfileStore.auraPicksIn(next, null).isEmpty());
    }

    @Test
    @DisplayName("junk reads as never chosen")
    void junk() {
        CompoundTag root = new CompoundTag();
        root.putString(PerkProfileStore.TAG_AURA_PICKS, "junk");
        assertTrue(PerkProfileStore.auraPicksIn(root, null).isEmpty());
    }
}
