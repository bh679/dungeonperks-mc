package games.brennan.dungeonperks.perks.effects.knight;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Damage and Crits perks' ranged maths: {@link RangedHits}. */
class RangedHitsTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void noPerksLeaveTheHitAlone() {
        assertEquals(6f, RangedHits.damage(6f, 0, 1.0, 1f));
    }

    @Test
    void damageAddsAQuarterPerRankScaledByPower() {
        assertEquals(6.25f, RangedHits.damage(6f, 1, 1.0, 1f));
        assertEquals(7f, RangedHits.damage(6f, 4, 1.0, 1f));
        assertEquals(3.5f, RangedHits.damage(3f, 4, 0.5, 1f));
    }

    @Test
    void critMultipliesTheBonusToo() {
        assertEquals(10.5f, RangedHits.damage(6f, 4, 1.0, 1.5f));
        assertEquals(9f, RangedHits.damage(6f, 0, 1.0, 1.5f));
    }

    @Test
    void drawPowerFollowsArrowSpeedUpToAFullDraw() {
        assertEquals(0.0, RangedHits.drawPower(0.0));
        assertEquals(0.5, RangedHits.drawPower(1.5));
        assertEquals(1.0, RangedHits.drawPower(3.0));
        assertEquals(1.0, RangedHits.drawPower(5.0));
    }

    @Test
    void onlyBowsAndCrossbowsLaunchCountingArrows() {
        assertTrue(RangedHits.isLauncher(new ItemStack(Items.BOW)));
        assertTrue(RangedHits.isLauncher(new ItemStack(Items.CROSSBOW)));
        assertFalse(RangedHits.isLauncher(new ItemStack(Items.SNOWBALL)));
        assertFalse(RangedHits.isLauncher(ItemStack.EMPTY));
        assertFalse(RangedHits.isLauncher(null));
        assertFalse(RangedHits.isWeaponShot(null));
    }
}
