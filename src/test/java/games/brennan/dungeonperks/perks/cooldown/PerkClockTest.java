package games.brennan.dungeonperks.perks.cooldown;

import games.brennan.dungeonperks.perks.effects.lover.SaveAllyEffects;
import games.brennan.dungeonperks.perks.effects.tank.TankTotemPerk;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PerkClockTest {

    private static final String KEY = TankTotemPerk.READY_AT_TAG;
    private static final long MINUTE = 1200;
    private static final long LONGEST = 28 * MINUTE;
    private static final long FIVE_HOURS = 300 * MINUTE;

    private static CompoundTag readyAt(long time) {
        CompoundTag data = new CompoundTag();
        data.putLong(KEY, time);
        return data;
    }

    private static long left(CompoundTag data, long now) {
        return PerkClock.ticksLeft(data, KEY, LONGEST, now);
    }

    @Test
    void aRestKeepsTheTimeLeft() {
        CompoundTag woken = PerkClock.rebased(readyAt(FIVE_HOURS + 12 * MINUTE), FIVE_HOURS);
        assertEquals(12 * MINUTE, left(woken, 0));
        assertEquals(2 * MINUTE, left(woken, 10 * MINUTE));
        assertEquals(0, left(woken, 12 * MINUTE));
    }

    @Test
    void aRestKeepsAFinishedCooldownFinished() {
        assertEquals(0, left(PerkClock.rebased(readyAt(FIVE_HOURS - 1), FIVE_HOURS), 0));
    }

    @Test
    void aRestMovesEveryPerkTimerAndNothingElse() {
        CompoundTag data = readyAt(FIVE_HOURS + 5);
        data.putLong(SaveAllyEffects.READY_AT_TAG, FIVE_HOURS + 7);
        data.putLong("othermod:time", FIVE_HOURS);
        data.putString("name", "x");
        CompoundTag before = data.copy();
        CompoundTag woken = PerkClock.rebased(data, FIVE_HOURS);
        assertEquals(before, data, "the player's own data is left alone");
        assertEquals(5, woken.getLong(KEY));
        assertEquals(7, woken.getLong(SaveAllyEffects.READY_AT_TAG));
        assertEquals(FIVE_HOURS, woken.getLong("othermod:time"));
        assertEquals("x", woken.getString("name"));
        assertEquals(4, woken.size(), "timers never set are not added");
    }

    @Test
    void anotherWorldsTimeIsReadyAndStaysReady() {
        CompoundTag stuck = readyAt(FIVE_HOURS);
        assertEquals(0, left(stuck, 0));
        assertFalse(stuck.contains(KEY));
        assertEquals(0, left(stuck, FIVE_HOURS - 10 * MINUTE), "no cooldown as the clock nears the old time");
    }

    @Test
    void aFullCooldownIsNotAnotherWorldsTime() {
        assertEquals(LONGEST, left(readyAt(FIVE_HOURS + LONGEST), FIVE_HOURS));
    }

    @Test
    void noTimeStoredIsReady() {
        assertEquals(0, left(new CompoundTag(), 5));
        assertEquals(0, left(null, 5));
    }
}
