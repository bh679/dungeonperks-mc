package games.brennan.dungeonperks.perks.effects.lover;

import games.brennan.dungeonperks.perks.aura.AuraDef;
import games.brennan.dungeonperks.perks.aura.AuraLadder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Lover's Aura (Brennan, 2026-10-29): friends near the Lover get buffs, each buff with its own range. The Lover
 * chooses which are on, up to as many as the ladder holds (Brennan, 2026-12-23; they were drawn at random).
 *
 * <p>Ladder: the first buff grows 2 to 5 blocks over points 1 to 4. A new buff enters at 2 and grows a
 * block on each of the next two points; on the point after, it jumps to 5, every older buff gains a block
 * and there is room for one more, at 2 (every third point from 8). The ranges stay one block apart, oldest
 * widest. With room for all ten (point 29) and the tenth at 5 (point 32), points alternate: +1 block to
 * all, then a level round. No cap.</p>
 */
public final class LoverAura {

    public static final int POOL_SIZE = 10;
    private static final int FULL = 32;

    public static final List<ResourceLocation> POOL = List.of(
        mc("regeneration"), mc("speed"), mc("resistance"), mc("strength"), mc("haste"),
        mc("jump_boost"), mc("fire_resistance"), mc("absorption"), mc("slow_falling"), mc("water_breathing"));
    /** On before the player chooses. */
    public static final ResourceLocation START = mc("strength");
    /** Level rounds go round these. Fire Resistance and Water Breathing are left out: a level changes nothing on them. */
    public static final List<ResourceLocation> LEVEL_ORDER = List.of(
        mc("strength"), mc("resistance"), mc("absorption"), mc("regeneration"), mc("speed"), mc("haste"),
        mc("jump_boost"), mc("slow_falling"));

    /** Six seconds a copy; topped up in its last second, so it fades about five seconds after a friend leaves. */
    static final int DURATION_TICKS = 120;
    static final int TOP_UP_TICKS = 20;

    private LoverAura() {}

    public static final AuraLadder LADDER = LoverAura::shape;

    public static AuraDef def() {
        return new AuraDef(LoverPerkIds.AURA, POOL, START, LEVEL_ORDER, LADDER, DURATION_TICKS, TOP_UP_TICKS,
            false, (owner, e) -> LoverFriends.isFriend(LoverPerkIds.AURA, owner, e), "buff");
    }

    /** The shape at {@code rank}: one range per buff (oldest first) and the level rounds so far. */
    public static AuraLadder.Shape shape(int rank) {
        if (rank <= 0) return AuraLadder.Shape.NONE;
        if (rank <= 4) return new AuraLadder.Shape(new int[] {1 + rank}, 0);
        if (rank < FULL) {
            int stage = (rank - 5) / 3, step = (rank - 5) % 3;
            int count = Math.min(POOL_SIZE, stage + 2);
            int[] ranges = new int[count];
            for (int i = 0; i < count; i++) {
                ranges[i] = i == stage + 1 ? 2 + step : 5 + (stage - i);
            }
            return new AuraLadder.Shape(ranges, 0);
        }
        int past = rank - FULL;
        int plus = (past + 1) / 2, levelUps = past / 2;
        int[] ranges = new int[POOL_SIZE];
        for (int i = 0; i < POOL_SIZE; i++) ranges[i] = 5 + (POOL_SIZE - 1 - i) + plus;
        return new AuraLadder.Shape(ranges, levelUps);
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
