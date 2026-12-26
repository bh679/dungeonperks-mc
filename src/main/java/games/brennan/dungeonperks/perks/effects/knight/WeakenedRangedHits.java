package games.brennan.dungeonperks.perks.effects.knight;

import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.Projectile;

/**
 * Debuff Aura's Weakness on ranged hits (Brennan, 2026-12-26). Vanilla Weakness lowers only the attack
 * damage attribute, which arrows, fireballs, beams and fangs never read, so the aura takes the same
 * amount off those hits as they land. Weakness from anywhere else stays vanilla.
 */
final class WeakenedRangedHits {

    /** What vanilla Weakness takes off attack damage for each level. */
    static final float DAMAGE_PER_LEVEL = 4F;

    private WeakenedRangedHits() {}

    /** The level (1 = I) of the aura's Weakness on the mob behind a ranged hit; 0 when the hit is left alone. */
    static int level(DamageSource source) {
        if (!(source.getEntity() instanceof Mob mob) || !isRanged(source)) return 0;
        MobEffectInstance weakness = mob.getEffect(MobEffects.WEAKNESS);
        return weakness == null || !weakness.isAmbient() ? 0 : weakness.getAmplifier() + 1;
    }

    /** True for hits the attack damage attribute has no part in, so none is weakened twice. */
    private static boolean isRanged(DamageSource source) {
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile || direct instanceof EvokerFangs) return true;
        // A guardian's beam: magic straight from the mob itself.
        return direct == source.getEntity() && source.is(DamageTypes.INDIRECT_MAGIC);
    }

    /**
     * {@code damage} after {@code level} levels of Weakness, never below 0. {@code scaling} is the difficulty
     * vanilla has already scaled the hit by, or NORMAL when it did not: melee loses its Weakness before that
     * scaling, so the hit is unscaled, weakened and scaled again.
     */
    static float weakened(float damage, int level, Difficulty scaling) {
        return scale(Math.max(0F, unscale(damage, scaling) - DAMAGE_PER_LEVEL * level), scaling);
    }

    /** Vanilla's difficulty scaling of a mob's hit on a player ({@code Player#hurt}). */
    private static float scale(float raw, Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Math.min(raw / 2F + 1F, raw);
            case HARD -> raw * 3F / 2F;
            default -> raw;
        };
    }

    private static float unscale(float scaled, Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Math.max((scaled - 1F) * 2F, scaled);
            case HARD -> scaled * 2F / 3F;
            default -> scaled;
        };
    }
}
