package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.tier1.AttributePerks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * The Damage and Crits perks on ranged weapons: which hits count, and what they deal. Melee gets these
 * perks from the Attack Damage attribute and the melee crit event, neither of which a projectile sees.
 *
 * <p>The bonus goes on the hit, not on the arrow's base damage: vanilla rounds arrow damage up, which
 * would turn +0.25 into +1, and a thrown trident never reads its base damage.</p>
 */
public final class RangedHits {

    /** A player bow's arrow speed at full draw, in blocks per tick. */
    static final double FULL_DRAW_SPEED = 3.0;

    private RangedHits() {}

    /** Whether a hit by {@code direct} is a ranged weapon's: a bow or crossbow's arrow, or a thrown trident. */
    static boolean isWeaponShot(Entity direct) {
        if (direct instanceof ThrownTrident) return true;
        return direct instanceof AbstractArrow arrow && isLauncher(arrow.getWeaponItem());
    }

    static boolean isLauncher(ItemStack weapon) {
        return weapon != null && weapon.getItem() instanceof ProjectileWeaponItem;
    }

    /**
     * How much of the Damage perk this shot carries, 0 to 1. A bow's follows the arrow's speed, as its
     * vanilla damage does, so a weak draw earns less. Crossbows and tridents always fire at full power.
     */
    static double power(Entity direct) {
        boolean bow = direct instanceof AbstractArrow arrow && !(direct instanceof ThrownTrident)
            && arrow.getWeaponItem() != null && arrow.getWeaponItem().getItem() instanceof BowItem;
        return bow ? drawPower(direct.getDeltaMovement().length()) : 1.0;
    }

    static double drawPower(double speed) {
        return Math.max(0.0, Math.min(1.0, speed / FULL_DRAW_SPEED));
    }

    /** The hit's damage: the Damage perk's bonus first, then the crit, the order melee uses. */
    static float damage(float base, int damageRank, double power, float critMultiplier) {
        return (float) (base + AttributePerks.damageBonus(damageRank) * power) * critMultiplier;
    }
}
