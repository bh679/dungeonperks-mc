package games.brennan.dungeonperks.perks.effects.knight;

import net.minecraft.world.Difficulty;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Debuff Aura's Weakness on ranged hits: the same loss as melee, at every difficulty. */
final class WeakenedRangedHitsTest {

    private static final float CLOSE = 1.0e-4F;

    /** What vanilla deals a player with melee: Weakness first, then the difficulty. */
    private static float melee(float raw, int level, Difficulty difficulty) {
        float weak = Math.max(0F, raw - 4F * level);
        return switch (difficulty) {
            case EASY -> Math.min(weak / 2F + 1F, weak);
            case HARD -> weak * 1.5F;
            default -> weak;
        };
    }

    @Test
    @DisplayName("4 damage a level, never below 0")
    void perLevel() {
        assertEquals(6F, WeakenedRangedHits.weakened(10F, 1, Difficulty.NORMAL), CLOSE);
        assertEquals(2F, WeakenedRangedHits.weakened(10F, 2, Difficulty.NORMAL), CLOSE);
        assertEquals(0F, WeakenedRangedHits.weakened(10F, 3, Difficulty.NORMAL), CLOSE);
        assertEquals(0F, WeakenedRangedHits.weakened(3F, 1, Difficulty.NORMAL), CLOSE);
    }

    @Test
    @DisplayName("level 0 changes nothing at any difficulty")
    void noWeakness() {
        for (Difficulty d : Difficulty.values()) {
            for (float hit = 0.5F; hit < 20F; hit += 0.5F) {
                assertEquals(hit, WeakenedRangedHits.weakened(hit, 0, d), CLOSE, d + " " + hit);
            }
        }
    }

    @Test
    @DisplayName("matches weakened melee on Easy, Normal and Hard")
    void matchesMelee() {
        for (Difficulty d : new Difficulty[] {Difficulty.EASY, Difficulty.NORMAL, Difficulty.HARD}) {
            for (int level = 1; level <= 3; level++) {
                for (float raw = 0.5F; raw < 30F; raw += 0.5F) {
                    float scaled = melee(raw, 0, d);
                    assertEquals(melee(raw, level, d), WeakenedRangedHits.weakened(scaled, level, d), CLOSE,
                        d + " level " + level + " raw " + raw);
                }
            }
        }
    }
}
