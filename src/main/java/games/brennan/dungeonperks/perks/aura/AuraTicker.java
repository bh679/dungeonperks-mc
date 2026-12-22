package games.brennan.dungeonperks.perks.aura;

import java.util.Set;
import games.brennan.playermob.entity.PlayerMobEntity;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import net.neoforged.neoforge.network.PacketDistributor;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.registry.PerkAttachments;
import games.brennan.dungeonperks.perks.PerkEffect;
import games.brennan.dungeonperks.perks.Perks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;
import java.util.Optional;

/**
 * Runs every aura once a second: rolls a player's draws forward to their rank's shape, then gives each
 * switched-on effect to the targets within its range. An application lasts {@link AuraDef#durationTicks}
 * and is topped up only once it is down to {@link AuraDef#topUpTicks}, so a timer-driven effect
 * (Regeneration's heal beat, Absorption's refill) runs at its normal pace rather than restarting each
 * second. A target already holding a stronger or longer copy keeps it.
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class AuraTicker {

    private static final int PERIOD = 20;

    /** Resends the aura state when a player is a fresh entity (login, respawn, dimension change). */
    public static final PerkEffect READY = new PerkEffect() {
        @Override
        public void onPlayerReady(ServerPlayer player) {
            sync(player);
        }
    };

    private AuraTicker() {}

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % PERIOD != 0) return;
        List<AuraDef> defs = List.copyOf(Auras.all());
        if (defs.isEmpty()) return;
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            for (AuraDef def : defs) tick(player, def);
        }
    }

    /** An echo's auras, once a second, spread over ticks by its id. */
    public static void tickEcho(PlayerMobEntity echo) {
        if ((echo.tickCount + echo.getId()) % PERIOD != 0) return;
        for (AuraDef def : Auras.all()) tick(echo, def);
    }

    private static void tick(LivingEntity player, AuraDef def) {
        int rank = EchoPerks.rank(player, def.perkId());
        if (rank <= 0) return;
        if (def.ladder().shape(rank).count() == 0) return;
        AuraDraws draws = ensureDraws(player, def, rank);
        AuraLadder.Shape shape = def.ladder().shape(rank, draws);
        Set<ResourceLocation> off = def.normalizedOff(toggles(player).off(def.perkId()));

        int count = Math.min(shape.count(), draws.effects().size());
        int maxRange = 0;
        for (int i = 0; i < count; i++) maxRange = Math.max(maxRange, shape.range(i));
        if (maxRange <= 0) return;
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class,
            player.getBoundingBox().inflate(maxRange), e -> def.targets().test(player, e));
        if (near.isEmpty()) return;
        for (int i = 0; i < count; i++) {
            ResourceLocation id = draws.effects().get(i);
            if (off.contains(id)) continue;
            int level = draws.level(i, shape.levelUps()) - 1;
            double reach = shape.range(i);
            AuraCustomEffect custom = def.custom().get(id);
            if (custom != null) {
                for (LivingEntity target : near) {
                    if (target.distanceToSqr(player) <= reach * reach) custom.applier().apply(def, player, target, level);
                }
                continue;
            }
            Optional<Holder.Reference<MobEffect>> effect = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, id));
            if (effect.isEmpty()) continue;
            for (LivingEntity target : near) {
                if (target.distanceToSqr(player) > reach * reach) continue;
                give(def, target, effect.get(), level);
            }
        }
    }

    /** Gives {@code target} an aura copy of {@code effect}, unless what it holds is stronger or not yet due a top-up. */
    public static void give(AuraDef def, LivingEntity target, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance current = target.getEffect(effect);
        if (!needsTopUp(current == null ? -1 : current.getAmplifier(), current == null ? 0 : current.getDuration(),
                current != null && current.isInfiniteDuration(), amplifier, def.topUpTicks())) return;
        target.addEffect(new MobEffectInstance(effect, def.durationTicks(), amplifier, true, def.particles(), true));
    }

    /** True when an aura copy at {@code amplifier} should be given over what the target holds. */
    static boolean needsTopUp(int heldAmplifier, int heldTicks, boolean heldInfinite, int amplifier, int topUpTicks) {
        if (heldAmplifier < 0) return true;
        if (heldAmplifier != amplifier) return heldAmplifier < amplifier;
        return !heldInfinite && heldTicks <= topUpTicks;
    }

    /** Roll the player's draws forward to {@code shape}; stores and syncs only when something new was rolled. */
    private static AuraDraws ensureDraws(LivingEntity player, AuraDef def, int rank) {
        AuraState.Draws all = draws(player);
        AuraDraws before = all.of(def.perkId());
        AuraState.Toggles toggles = toggles(player);
        Set<ResourceLocation> storedOff = toggles.off(def.perkId());
        Set<ResourceLocation> off = def.normalizedOff(storedOff);
        AuraDraws after = AuraRoller.extend(def, before.normalized(def.aliases()), rank, off,
            bound -> player.getRandom().nextInt(bound));
        if (player instanceof ServerPlayer sp && !off.equals(storedOff)) {
            sp.setData(PerkAttachments.PERK_AURA_TOGGLES.get(), toggles.with(def.perkId(), off));
            if (after.equals(before)) sync(sp);
        }
        if (!after.equals(before)) {
            if (player instanceof PlayerMobEntity echo) {
                EchoPerks.set(echo, EchoPerks.of(echo).withDraws(def.perkId(), after));
            } else if (player instanceof ServerPlayer sp) {
                sp.setData(PerkAttachments.PERK_AURA_DRAWS.get(), all.with(def.perkId(), after));
                sync(sp);
            }
        }
        return after;
    }

    private static AuraState.Draws draws(LivingEntity owner) {
        return owner instanceof PlayerMobEntity echo ? EchoPerks.of(echo).draws()
            : owner.getData(PerkAttachments.PERK_AURA_DRAWS.get());
    }

    private static AuraState.Toggles toggles(LivingEntity owner) {
        return owner instanceof PlayerMobEntity echo ? EchoPerks.of(echo).toggles()
            : owner.getData(PerkAttachments.PERK_AURA_TOGGLES.get());
    }

    /** A switched-on/off request from the player's menu. Only an effect they have drawn can flip. */
    public static void toggle(ServerPlayer player, String auraId, ResourceLocation effect) {
        if (Auras.of(auraId) == null) return;
        if (!player.getData(PerkAttachments.PERK_AURA_DRAWS.get()).of(auraId).effects().contains(effect)) return;
        AuraState.Toggles toggles = player.getData(PerkAttachments.PERK_AURA_TOGGLES.get());
        AuraDef def = Auras.of(auraId);
        toggles = toggles.with(auraId, def.normalizedOff(toggles.off(auraId)));
        player.setData(PerkAttachments.PERK_AURA_TOGGLES.get(), toggles.flipped(auraId, effect));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new AuraSyncPacket(
            player.getData(PerkAttachments.PERK_AURA_DRAWS.get()),
            player.getData(PerkAttachments.PERK_AURA_TOGGLES.get())));
    }
}
