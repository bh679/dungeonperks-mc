package games.brennan.dungeonperks.perks.echo;

import games.brennan.dungeonperks.perks.PerkState;
import games.brennan.dungeonperks.perks.Perks;
import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.dungeonperks.perks.aura.AuraPicks;
import games.brennan.dungeonperks.perks.aura.AuraState;
import games.brennan.dungeonperks.perks.aura.AuraTicker;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Map;

/**
 * The perks an echo (a PlayerMob made from a player's last life) carries: the points that were active
 * when the player died and the aura effects they had chosen. {@code draws} and {@code toggles} are only in echoes from
 * before auras were chosen (2026-12-23). Immutable.
 *
 * <p>Saved in the echo's own NBT ({@link EchoPerksNbt}) by two mixins, so it travels with the life
 * wherever PlayerMob sends it. Every rank is kept, even for perks an echo has no use for yet.</p>
 *
 * <p>{@link #rank} is the one question effect code asks: it answers for players and echoes alike, and
 * reads 0 while perks are off ({@link PerksGate}).</p>
 */
public record EchoPerks(Map<String, Integer> ranks, AuraPicks picks, AuraState.Draws draws, AuraState.Toggles toggles) {

    public static final EchoPerks EMPTY = new EchoPerks(Map.of(), AuraPicks.EMPTY);

    public EchoPerks {
        ranks = Map.copyOf(ranks);
    }

    public EchoPerks(Map<String, Integer> ranks, AuraPicks picks) {
        this(ranks, picks, AuraState.Draws.empty(), AuraState.Toggles.empty());
    }

    public boolean isEmpty() {
        return ranks.isEmpty();
    }

    /** The stored rank, whether or not perks are on. */
    public int storedRank(String perkId) {
        return ranks.getOrDefault(perkId, 0);
    }

    /** What {@code player} holds right now; empty while perks are off. Call before a death clears it. */
    public static EchoPerks capture(ServerPlayer player) {
        PerkState state = Perks.state(player);
        if (state.active().isEmpty()) return EMPTY;
        Map<String, Integer> ranks = new java.util.HashMap<>();
        for (String id : state.active().keySet()) {
            int rank = state.rank(id);
            if (rank > 0) ranks.put(id, rank);
        }
        return new EchoPerks(ranks, AuraTicker.allPicks(player));
    }

    /** The record {@code mob} carries; empty for a PlayerMob that is nobody's echo. */
    public static EchoPerks of(PlayerMobEntity mob) {
        return ((EchoPerksHolder) mob).dungeontrain$echoPerks();
    }

    public static void set(PlayerMobEntity mob, EchoPerks perks) {
        ((EchoPerksHolder) mob).dungeontrain$setEchoPerks(perks);
    }

    /** The perk's rank on a player or an echo; 0 for anything else, and while perks are off. */
    public static int rank(LivingEntity entity, String perkId) {
        if (entity instanceof Player player) return Perks.rank(player, perkId);
        if (!(entity instanceof PlayerMobEntity mob)) return 0;
        EchoPerks perks = of(mob);
        return perks.isEmpty() || !PerksGate.isOn() ? 0 : perks.storedRank(perkId);
    }
}
