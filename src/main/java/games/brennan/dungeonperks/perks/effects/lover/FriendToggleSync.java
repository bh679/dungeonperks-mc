package games.brennan.dungeonperks.perks.effects.lover;

import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.registry.PerkAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Flips a player's Helps switches on request and keeps their client's copy current. Server side. */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class FriendToggleSync {

    private FriendToggleSync() {}

    /** Flip {@code kindId} for {@code perkId}; names the client made up are ignored. */
    static void toggle(ServerPlayer player, String perkId, String kindId) {
        FriendKind kind = FriendKind.byId(kindId);
        if (kind == null || !FriendToggles.PERKS.contains(perkId)) return;
        FriendToggles now = player.getData(PerkAttachments.PERK_FRIEND_TOGGLES.get());
        player.setData(PerkAttachments.PERK_FRIEND_TOGGLES.get(), now.flipped(perkId, kind));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new FriendTogglesSyncPacket(player.getData(PerkAttachments.PERK_FRIEND_TOGGLES.get())));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }
}
