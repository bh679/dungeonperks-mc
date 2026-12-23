package games.brennan.dungeonperks.perks.cooldown;

import games.brennan.dungeonperks.perks.effects.hoarder.ChestSenseEvents;
import games.brennan.dungeonperks.perks.effects.hoarder.HoarderLuck;
import games.brennan.dungeonperks.perks.effects.lover.SaveAllyEffects;
import games.brennan.dungeonperks.perks.effects.tank.TankTotemPerk;
import games.brennan.dungeonperks.perks.effects.warlock.ConvertMobEvents;
import games.brennan.dungeonperks.perks.effects.warlock.SummonLightning;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.List;

/**
 * The perk timers kept in a player's persistent data as times on the world's clock
 * ({@code Level#getGameTime}). That clock starts at 0 in every world, so a time taken into another
 * world as it stands is wrong by the first world's whole age.
 */
public final class PerkClock {

    /** Every world-clock time a perk stores on a player. A new one belongs in this list. */
    private static final List<String> TIMES = List.of(
        TankTotemPerk.READY_AT_TAG, SaveAllyEffects.READY_AT_TAG, ConvertMobEvents.COOLDOWN_KEY,
        ChestSenseEvents.NEXT_KEY, HoarderLuck.NBT_KEY, SummonLightning.LAST_CAST_KEY);

    private PerkClock() {}

    /**
     * A copy of {@code persistentData} for a world whose clock starts at 0: each perk timer keeps the
     * time it had left when the old world's clock read {@code gameTime}. Everything else is unchanged.
     * Dungeon Train calls this when a rest is saved.
     */
    public static CompoundTag rebased(CompoundTag persistentData, long gameTime) {
        CompoundTag out = persistentData.copy();
        for (String key : TIMES) {
            if (out.contains(key, Tag.TAG_LONG)) out.putLong(key, out.getLong(key) - gameTime);
        }
        return out;
    }

    /**
     * Ticks from {@code now} until the ready time stored under {@code key}; 0 when ready or none is stored.
     *
     * <p>More than {@code longest} (the perk's longest cooldown, at rank 1) can only be another world's
     * clock. That time is deleted, so the perk is ready and stays ready as this world's clock catches up.</p>
     */
    public static long ticksLeft(CompoundTag data, String key, long longest, long now) {
        if (data == null || !data.contains(key)) return 0;
        long left = data.getLong(key) - now;
        if (left > longest) {
            data.remove(key);
            return 0;
        }
        return Math.max(0, left);
    }
}
