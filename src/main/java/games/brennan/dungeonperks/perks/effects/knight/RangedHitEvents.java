package games.brennan.dungeonperks.perks.effects.knight;

import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.perks.Perks;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.TierOnePerks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.slf4j.Logger;

/**
 * Applies the Damage and Crits perks to a player's bow, crossbow and thrown trident hits
 * ({@link RangedHits}). Kill perks need nothing here: {@link KnightCombatEvents#onKill} already credits
 * a projectile's owner.
 *
 * <p>The roll multiplies whatever the shot deals, a full draw's own random bonus included: nearly every
 * shot has that bonus, so a perk that gave way to it, as it does to a jump crit, would never show.</p>
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class RangedHitEvents {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The hit that last rolled a crit, until it lands. A shield or hurt immunity can still stop it. Server thread only. */
    private static DamageContainer pendingCrit;

    private RangedHitEvents() {}

    /** Low, so a hit another perk cancels is left alone. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0f) return;
        if (event.getEntity() == player || !RangedHits.isWeaponShot(source.getDirectEntity())) return;

        int damageRank = Perks.rank(player, TierOnePerks.DAMAGE);
        int critRank = Perks.rank(player, KnightPerks.CRITS);
        if (damageRank <= 0 && critRank <= 0) return;

        float before = event.getAmount();
        double power = RangedHits.power(source.getDirectEntity());
        float multiplier = KnightPerks.rollCritMultiplier(critRank, player.getRandom());
        event.setAmount(RangedHits.damage(before, damageRank, power, multiplier));
        if (multiplier > 1f) pendingCrit = event.getContainer();
        LOGGER.debug("[DT-Perks] ranged hit by {} on {}: {} -> {} (damage rank {} at {}, crit x{})",
            player.getScoreboardName(), event.getEntity().getName().getString(), before, event.getAmount(),
            damageRank, power, multiplier);
    }

    /** Shows the crit as melee does: crit particles on the target, the crit sound at the attacker. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLanded(LivingDamageEvent.Pre event) {
        if (pendingCrit == null || event.getContainer() != pendingCrit) return;
        pendingCrit = null;
        if (event.getNewDamage() <= 0f || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        player.crit(event.getEntity());
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
            SoundEvents.PLAYER_ATTACK_CRIT, player.getSoundSource(), 1.0F, 1.0F);
    }
}
