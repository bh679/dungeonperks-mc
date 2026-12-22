package games.brennan.dungeonperks.perks.effects.lover;

import games.brennan.dungeonperks.perks.effects.warlock.ConvertMobEvents;
import games.brennan.dungeonperks.perks.effects.warlock.minion.Minions;
import games.brennan.dungeonperks.perks.registry.PerkAttachments;
import games.brennan.playermob.entity.DispositionResolver;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Who a Lover's perks (Share Hearts, Aura, Save Ally) count as a friend, by {@link FriendKind}: any
 * other player, any tamed pet (an owned entity), a PlayerMob that likes the Lover (its feeling toward
 * them is above {@link PerksHost#friendFeelingMin}, the same line run stats use), and the Lover's own
 * summons and converted mobs. Someone else's summon or convert never counts. Each perk helps only the
 * kinds its card has switched on ({@link FriendToggles}). Never the Lover.
 */
public final class LoverFriends {

    private LoverFriends() {}

    /** A living friend {@code perkId} helps, for gifts and the aura. */
    public static boolean isFriend(String perkId, LivingEntity lover, Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && isFriendKind(perkId, lover, entity);
    }

    /**
     * The kind test alone, without the liveness check: Save Ally asks it from {@code LivingDeathEvent},
     * where the victim's health is already 0.
     */
    public static boolean isFriendKind(String perkId, LivingEntity lover, Entity entity) {
        if (lover == null || !(entity instanceof LivingEntity) || entity == lover || entity.isSpectator()) return false;
        if (lover instanceof PlayerMobEntity echo) return isEchoFriend(echo, (LivingEntity) entity);
        FriendKind kind = kindOf(lover, entity);
        return kind != null && toggles(lover).allows(perkId, kind);
    }

    /** What kind of friend {@code entity} is to a player Lover, or null for none. */
    @Nullable
    static FriendKind kindOf(LivingEntity lover, Entity entity) {
        UUID summoner = Minions.ownerOf(entity);
        UUID converter = ConvertMobEvents.isConverted(entity) ? ConvertMobEvents.ownerOf(entity) : null;
        if (FriendKind.isOwned(summoner, converter)) return FriendKind.ownedKind(lover.getUUID(), summoner, converter);
        if (entity instanceof Player) return FriendKind.PLAYERS;
        if (entity instanceof OwnableEntity pet) {
            // a pet counts when its owner is a player (or not loaded); a pet a PlayerMob or Echo owns does not
            if (pet.getOwnerUUID() == null) return null;
            LivingEntity owner = pet.getOwner();
            return owner == null || owner instanceof Player ? FriendKind.PETS : null;
        }
        if (entity instanceof PlayerMobEntity mob) return likes(mob.feelingToward(lover)) ? FriendKind.FRIENDS : null;
        return null;
    }

    /** The Lover's switches; anything but a server player keeps the defaults. */
    private static FriendToggles toggles(LivingEntity lover) {
        return lover instanceof ServerPlayer sp ? sp.getData(PerkAttachments.PERK_FRIEND_TOGGLES.get()) : FriendToggles.empty();
    }

    /** An echo's friends: its own pets, and the players and PlayerMobs it loves. */
    private static boolean isEchoFriend(PlayerMobEntity echo, LivingEntity entity) {
        if (entity instanceof OwnableEntity pet) return echo.getUUID().equals(pet.getOwnerUUID());
        if (!(entity instanceof Player) && !(entity instanceof PlayerMobEntity)) return false;
        return echo.getTarget() != entity && echo.feelingToward(entity) >= DispositionResolver.FEELING_LOVE;
    }

    /** True when a PlayerMob's feeling toward the Lover counts as friendly. */
    static boolean likes(float feeling) {
        return feeling > PerksHost.get().friendFeelingMin();
    }
}
