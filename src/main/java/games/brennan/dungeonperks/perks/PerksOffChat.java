package games.brennan.dungeonperks.perks;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Tells everyone who joins a mismatched server that its perks are off. The owner of a single player world
 * already saw the title screen card. Registered only in a mismatch
 * ({@link games.brennan.dungeonperks.perks.host.HostMismatch}).
 */
public final class PerksOffChat {

    private static final String KEY = "chat.dungeontrain.perks_off.server";
    /** For a client whose own Dungeon Perks is too old to know the text. */
    private static final String ENGLISH =
        "Perks are off on this server. Its Dungeon Perks and Dungeon Train don't match.";

    private PerksOffChat() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.server.isSingleplayerOwner(player.getGameProfile())) return;
        player.sendSystemMessage(Component.translatableWithFallback(KEY, ENGLISH).withStyle(ChatFormatting.YELLOW));
    }
}
