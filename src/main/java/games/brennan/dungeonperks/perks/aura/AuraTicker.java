package games.brennan.dungeonperks.perks.aura;

import games.brennan.playermob.entity.PlayerMobEntity;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import net.neoforged.neoforge.network.PacketDistributor;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.registry.PerkAttachments;
import games.brennan.dungeonperks.perks.PerkEffect;
import games.brennan.dungeonperks.perks.PerkProfiles;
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
 * Runs every aura once a second: gives each effect the player has on ({@link AuraPicks}) to the
 * targets within its range. An application lasts {@link AuraDef#durationTicks}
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
        AuraLadder.Shape shape = def.ladder().shape(rank);
        List<ResourceLocation> on = AuraPicks.on(picks(player, def), shape.count());
        int count = on.size();
        int maxRange = 0;
        for (int i = 0; i < count; i++) maxRange = Math.max(maxRange, def.range(on.get(i), shape, i));
        if (maxRange <= 0) return;
        List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class,
            player.getBoundingBox().inflate(maxRange), e -> def.targets().test(player, e));
        if (near.isEmpty()) return;
        for (int i = 0; i < count; i++) {
            ResourceLocation id = on.get(i);
            int level = def.level(id, shape.levelUps()) - 1;
            double reach = def.range(id, shape, i);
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

    /** What a player or an echo has picked for {@code def}, longest on first. */
    private static List<ResourceLocation> picks(LivingEntity owner, AuraDef def) {
        if (owner instanceof PlayerMobEntity echo) {
            EchoPerks perks = EchoPerks.of(echo);
            return perks.picks().of(def, perks.draws(), perks.toggles());
        }
        return owner.getData(PerkAttachments.PERK_AURA_PICKS.get()).of(def,
            owner.getData(PerkAttachments.PERK_AURA_DRAWS.get()), owner.getData(PerkAttachments.PERK_AURA_TOGGLES.get()));
    }

    /** Everything {@code player} has picked, with the auras they never picked for at what those work from now. */
    public static AuraPicks allPicks(ServerPlayer player) {
        AuraPicks out = AuraPicks.EMPTY;
        for (AuraDef def : Auras.all()) out = out.with(def.perkId(), picks(player, def));
        return out;
    }

    /**
     * A click on an effect in the player's menu. {@code nextLife} counts the points unlocked rather than the
     * ones in it now, as the death menu's card does. The choice is saved outside the world too.
     */
    public static void toggle(ServerPlayer player, String auraId, ResourceLocation effect, boolean nextLife) {
        AuraDef def = Auras.of(auraId);
        if (def == null || !def.pool().contains(effect)) return;
        int points = nextLife ? Perks.state(player).unlockLevel(auraId) : Perks.rank(player, auraId);
        List<ResourceLocation> before = picks(player, def);
        List<ResourceLocation> after = AuraPicks.clicked(before, effect, def.ladder().shape(points).count());
        if (!after.equals(before)) {
            AuraPicks next = player.getData(PerkAttachments.PERK_AURA_PICKS.get()).with(auraId, after);
            player.setData(PerkAttachments.PERK_AURA_PICKS.get(), next);
            PerkProfiles.saveAuraPicks(player, next);
        }
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new AuraSyncPacket(allPicks(player)));
    }
}
