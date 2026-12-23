package games.brennan.dungeonperks.perks.effects.tank;

import net.minecraft.world.entity.LivingEntity;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.dungeonperks.perks.PerksMod;
import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.perks.cooldown.PerkClock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.slf4j.Logger;

/**
 * Tank tier 3 "Totem": the Totem of Undying's save without holding one, once per cooldown
 * ({@link TankPerks#totemCooldownMinutes}: 27.9 minutes at rank 1, 14.5 at rank 10, shorter on with no
 * floor). Runs at HIGH priority so a saved death is cancelled before any of DT's death
 * reporters (Death Note, Discord, echo capture, run stats) see it.
 *
 * <p>Never fires when the player is in Free Play ({@link PerksHost#isFreePlay}), for a damage source
 * that bypasses invulnerability (what a real totem also refuses: {@code /kill}, the void, and every DT
 * abandon-run cause, which are all tagged so), or for an abandon cause by name as a belt-and-braces check.
 * The cooldown is stored on the entity's persistent data as the game time it is ready again, so it is
 * per life: the tag is not in {@code PlayerPersisted} and dies with the entity on a real death.</p>
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class TankTotemPerk {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final String READY_AT_TAG = PerksMod.NAMESPACE + ":perk_totem_ready_at";
    /** Vanilla's "totem of undying used" entity event id, which plays the client animation. */
    private static final byte TOTEM_ENTITY_EVENT = 35;

    private static final int REGEN_TICKS = 900;
    private static final int REGEN_AMPLIFIER = 1;
    private static final int ABSORPTION_TICKS = 100;
    private static final int ABSORPTION_AMPLIFIER = 1;
    private static final int FIRE_RESISTANCE_TICKS = 800;
    private static final float SAVED_HEALTH = 1.0F;

    private TankTotemPerk() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity player = event.getEntity(); // or an echo: anything else has rank 0
        if (event.isCanceled() || player.level().isClientSide()) return;
        int rank = EchoPerks.rank(player, TankPerks.TOTEM);
        if (rank <= 0) return;
        if (!canSave(player, event.getSource())) return;
        long now = player.level().getGameTime();
        if (!isReady(player.getPersistentData(), now)) return;

        event.setCanceled(true);
        save(player);
        long readyAt = now + TankPerks.totemCooldownTicks(rank);
        player.getPersistentData().putLong(READY_AT_TAG, readyAt);
        if (player instanceof ServerPlayer sp) games.brennan.dungeonperks.perks.cooldown.PerkCooldownEffects.sync(sp);
        LOGGER.info("[DungeonTrain] Totem perk (rank {}) saved {} from {}; ready again in {} min",
            rank, player.getName().getString(), event.getSource().getMsgId(), String.format(java.util.Locale.ROOT, "%.1f", TankPerks.totemCooldownMinutes(rank)));
    }

    /** True when this player's or echo's own Totem perk would save them from {@code source} now (Save Ally defers to it). */
    public static boolean wouldSave(LivingEntity player, DamageSource source) {
        return EchoPerks.rank(player, TankPerks.TOTEM) > 0 && canSave(player, source)
            && isReady(player.getPersistentData(), player.level().getGameTime());
    }

    /** The perk never overrides Free Play, forced deaths, or anything a real totem would not stop. */
    static boolean canSave(LivingEntity player, DamageSource source) {
        if (player instanceof ServerPlayer sp && PerksHost.get().isFreePlay(sp)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return !PerksHost.get().isAbandonedRun(source);
    }

    /** Ticks until the perk can save {@code player} again; 0 when ready (what {@link #isReady} reads). */
    public static long ticksLeft(ServerPlayer player) {
        return ticksLeft(player.getPersistentData(), player.level().getGameTime());
    }

    /** True when no cooldown is recorded or the recorded ready time has passed. */
    static boolean isReady(CompoundTag data, long now) {
        return ticksLeft(data, now) == 0;
    }

    private static long ticksLeft(CompoundTag data, long now) {
        return PerkClock.ticksLeft(data, READY_AT_TAG, TankPerks.totemCooldownTicks(1), now);
    }

    /** Mirror of vanilla's totem save: 1 HP, effects a totem cures cleared, Regen II, Absorption II, Fire Resistance. */
    private static void save(LivingEntity player) {
        player.setHealth(SAVED_HEALTH);
        player.removeEffectsCuredBy(EffectCures.PROTECTED_BY_TOTEM); // not all: Dungeon Totems curses stay
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGEN_TICKS, REGEN_AMPLIFIER));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ABSORPTION_TICKS, ABSORPTION_AMPLIFIER));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIRE_RESISTANCE_TICKS, 0));
        player.level().broadcastEntityEvent(player, TOTEM_ENTITY_EVENT);
    }
}
