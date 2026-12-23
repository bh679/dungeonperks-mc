package games.brennan.dungeonperks.perks.effects.lover;

import java.util.ArrayList;
import java.util.List;
import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.playermob.entity.PlayerMobEntity;
import games.brennan.dungeonperks.perks.echo.EchoPerksNbt;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.dungeonperks.perks.PerksMod;
import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.perks.cooldown.PerkClock;
import games.brennan.dungeonperks.perks.effects.tank.TankTotemPerk;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.slf4j.Logger;

/**
 * Save Ally (Lover, tier 3): a friend ({@link LoverFriends}) who takes a killing hit within
 * {@link SaveAllyMath#range} of a Lover with the perk ready is saved as a totem of undying would save
 * them. The wait is the Lover's ({@link SaveAllyMath#everyTicks}), not the friend's, kept on the
 * Lover's entity data so a new life starts ready. Never the Lover themself; never void, {@code /kill}
 * or abandon deaths; never by a Lover in Free Play. The nearest ready Lover saves.
 *
 * <p>HIGH priority, so a saved death is cancelled before DT's death reporters see it.</p>
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class SaveAllyEffects {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String READY_AT_TAG = PerksMod.NAMESPACE + ":perk_save_ally_ready_at";
    private static final byte TOTEM_ENTITY_EVENT = 35;
    private static final float SAVED_HEALTH = 2.0F;
    private static final int REGEN_TICKS = 900;
    private static final int ABSORPTION_TICKS = 800;
    private static final int FIRE_RESISTANCE_TICKS = 800;

    private SaveAllyEffects() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) return;
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (!canSave(event.getSource())) return;
        // the friend's own Totem perk goes first (same priority, so whichever runs first, it wins)
        if (TankTotemPerk.wouldSave(victim, event.getSource())) return;
        long now = level.getGameTime();
        LivingEntity lover = nearestReadyLover(level, victim, now);
        if (lover == null) return;

        event.setCanceled(true);
        save(victim);
        int rank = EchoPerks.rank(lover, LoverPerkIds.SAVE_ALLY);
        lover.getPersistentData().putLong(READY_AT_TAG, now + SaveAllyMath.everyTicks(rank));
        if (lover instanceof ServerPlayer sp) games.brennan.dungeonperks.perks.cooldown.PerkCooldownEffects.sync(sp);
        LOGGER.info("[DungeonTrain] Save Ally (rank {}) by {} saved {} from {}", rank,
            lover.getScoreboardName(), victim.getName().getString(), event.getSource().getMsgId());
    }

    /** What a real totem also refuses: void and {@code /kill}, and every DT abandon cause. */
    static boolean canSave(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return !PerksHost.get().isAbandonedRun(source);
    }

    private static LivingEntity nearestReadyLover(ServerLevel level, LivingEntity victim, long now) {
        if (!PerksGate.isOn()) return null;
        List<LivingEntity> lovers = new ArrayList<>(level.players());
        lovers.addAll(level.getEntitiesOfClass(PlayerMobEntity.class,
            victim.getBoundingBox().inflate(SaveAllyMath.range(EchoPerksNbt.MAX_RANK)),
            echo -> EchoPerks.rank(echo, LoverPerkIds.SAVE_ALLY) > 0));
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity p : lovers) {
            if (p == victim || !p.isAlive() || p.isSpectator()) continue;
            int rank = EchoPerks.rank(p, LoverPerkIds.SAVE_ALLY);
            if (rank <= 0) continue;
            int range = SaveAllyMath.range(rank);
            double dist = p.distanceToSqr(victim);
            if (dist > (double) range * range || dist >= bestDist) continue;
            if (!isReady(p.getPersistentData(), now)) continue;
            if (p instanceof ServerPlayer sp && PerksHost.get().isFreePlay(sp)) continue;
            if (!LoverFriends.isFriendKind(LoverPerkIds.SAVE_ALLY, p, victim)) continue;
            best = p;
            bestDist = dist;
        }
        return best;
    }

    /** Ticks until {@code lover} can save a friend again; 0 when ready (what {@link #isReady} reads). */
    public static long ticksLeft(ServerPlayer lover) {
        return ticksLeft(lover.getPersistentData(), lover.level().getGameTime());
    }

    static boolean isReady(CompoundTag data, long now) {
        return ticksLeft(data, now) == 0;
    }

    private static long ticksLeft(CompoundTag data, long now) {
        return PerkClock.ticksLeft(data, READY_AT_TAG, SaveAllyMath.everyTicks(1), now);
    }

    /** As a totem of undying: one heart, effects a totem cures cleared, Regeneration II, Absorption II, Fire Resistance. */
    private static void save(LivingEntity victim) {
        victim.setHealth(SAVED_HEALTH);
        victim.removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM); // not all: Dungeon Totems curses stay
        victim.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_TICKS, 1));
        victim.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ABSORPTION_TICKS, 1));
        victim.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIRE_RESISTANCE_TICKS, 0));
        victim.level().broadcastEntityEvent(victim, TOTEM_ENTITY_EVENT);
    }
}
