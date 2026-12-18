package games.brennan.dungeonperks.perks;

import net.neoforged.neoforge.network.PacketDistributor;
import games.brennan.dungeonperks.perks.net.OpenPerksMenuPacket;
import net.minecraft.server.level.ServerPlayer;

/** Server side door into the perks menu: asks the player's client to open it. */
public final class PerkMenu {

    private PerkMenu() {}

    public static void openPerksMenu(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenPerksMenuPacket(PerkPoints.active(player)));
    }
}
