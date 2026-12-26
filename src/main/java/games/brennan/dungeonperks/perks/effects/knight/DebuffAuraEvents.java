package games.brennan.dungeonperks.perks.effects.knight;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What Debuff Aura's effects do beyond vanilla: its Weakness also lowers ranged hits
 * ({@link WeakenedRangedHits}), and its Wither has a half-heart floor, so its kills stay the player's.
 * Vanilla Poison already stops at half a heart; Wither does not, so wither damage from an aura copy (aura copies are ambient, a wither
 * skeleton's hit is not) is cut to leave the mob at half a heart. The aura itself runs in
 * {@link games.brennan.dungeonperks.perks.aura.AuraTicker}.
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class DebuffAuraEvents {

    /** Health the aura's Wither never takes a mob below: half a heart. */
    static final float FLOOR_HEALTH = 1.0F;

    private DebuffAuraEvents() {}

    /**
     * High, so the hit is weakened before other perks change it, as melee is. A hit weakened to nothing is
     * cancelled, as vanilla drops a 0 damage melee hit on a player.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || event.getAmount() <= 0F) return;
        DamageSource source = event.getSource();
        int level = WeakenedRangedHits.level(source);
        if (level <= 0) return;
        Difficulty scaling = victim instanceof Player && source.scalesWithDifficulty()
            ? victim.level().getDifficulty() : Difficulty.NORMAL;
        float damage = WeakenedRangedHits.weakened(event.getAmount(), level, scaling);
        if (damage <= 0F) event.setCanceled(true);
        else event.setAmount(damage);
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        if (!event.getSource().is(DamageTypes.WITHER) || event.getSource().getEntity() != null) return;
        LivingEntity victim = event.getEntity();
        MobEffectInstance wither = victim.getEffect(MobEffects.WITHER);
        if (wither == null || !wither.isAmbient()) return;
        event.setNewDamage(flooredDamage(victim.getHealth(), event.getNewDamage()));
    }

    /** The damage that leaves {@code health} at no less than {@link #FLOOR_HEALTH}; never negative. */
    static float flooredDamage(float health, float damage) {
        return Math.max(0F, Math.min(damage, health - FLOOR_HEALTH));
    }
}
