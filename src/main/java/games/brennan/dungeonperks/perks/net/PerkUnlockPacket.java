package games.brennan.dungeonperks.perks.net;

import games.brennan.dungeonperks.perks.host.PerksHost;
import net.neoforged.neoforge.network.PacketDistributor;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.PerkActionGuard;
import games.brennan.dungeonperks.perks.PerkBalances;
import games.brennan.dungeonperks.perks.PerkPoints;
import games.brennan.dungeonperks.perks.PerkRegistry;
import games.brennan.dungeonperks.perks.PerkState;
import games.brennan.dungeonperks.perks.PerkTree;
import games.brennan.dungeonperks.perks.PerkSpend;
import games.brennan.dungeonperks.perks.PerkTreeLoader;
import games.brennan.dungeonperks.perks.PerkUnlocks;
import games.brennan.dungeonperks.perks.Perks;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client → server: unlock a perk with unlock points. The server is the judge: the id must be in the
 * tree and the registry, reachable along a solid path from the Engine ({@link PerkTree#reachableNow}, every unlock), under the
 * spent-gated level limit ({@link PerkUnlocks}), and affordable. An unlocked perk unlocks again to hold
 * one more point. Unlocking happens after death only: while dead, or standing in the tribute room the
 * death menu carries on in ({@link #afterDeath}); in play the menu only activates.
 * A refusal answers with {@link PerkRefusedPacket} plus a fresh state and balance sync so a stale
 * client corrects itself. Free Play buys like everyone else.
 */
public record PerkUnlockPacket(String perkId) implements CustomPacketPayload {

    static final int MAX_ID_CHARS = 64;

    public static final Type<PerkUnlockPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk_unlock"));

    public static final StreamCodec<FriendlyByteBuf, PerkUnlockPacket> STREAM_CODEC =
        StreamCodec.of((buf, p) -> buf.writeUtf(p.perkId == null ? "" : p.perkId, MAX_ID_CHARS),
            buf -> new PerkUnlockPacket(buf.readUtf(MAX_ID_CHARS)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PerkUnlockPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer player)) return;
            // Perks off in this world: a forged request buys nothing.
            if (!games.brennan.dungeonperks.perks.PerksGate.isOn()) return;
            String id = packet.perkId;
            if (id == null || id.isEmpty() || !PerkActionGuard.allow(player, id)) return;
            String refusal = refusal(player, id);
            if (refusal != null) {
                PacketDistributor.sendToPlayer(player, new PerkRefusedPacket(id, refusal));
                Perks.sync(player);
                PerkBalances.sync(player);
                return;
            }
            Perks.unlock(player, id);
            PerkBalances.sync(player);
        });
    }

    /** The refusal lang key, or null when the unlock may go ahead. Package-visible for tests. */
    static String refusal(ServerPlayer player, String id) {
        if (!PerksHost.get().unlocksInPlay()
                && !afterDeath(player.isDeadOrDying(), PerksHost.get().isInDeathRoom(player.getUUID()))) {
            return "gui.dungeontrain.perks.death.unlock_hint";
        }
        PerkTree tree = PerkTreeLoader.get();
        PerkTree.Perk perk = tree.perk(id).orElse(null);
        if (perk == null || perk.isRoot()) return "gui.dungeontrain.perks.refused.unknown";
        PerkRegistry.bootstrap();
        if (!PerkRegistry.isBuilt(id)) return "gui.dungeontrain.perks.refused.not_built";
        PerkState state = Perks.state(player);
        if (!tree.reachableNow(id, state::isUnlocked)) return "gui.dungeontrain.perks.refused.reach";
        if (!PerkUnlocks.allowed(state.unlockLevel(id) + 1, PerkSpend.unlockSpent(player))) {
            return "gui.dungeontrain.perks.refused.gate";
        }
        if (PerkPoints.unlockAvailable(player) < perk.unlockCost()) return "gui.dungeontrain.perks.refused.points";
        return null;
    }

    /**
     * Whether unlock points can be spent now: dead, or respawned into the tribute room while the death
     * menu still shows on its TV. Package-visible for tests.
     */
    static boolean afterDeath(boolean dead, boolean visitingTributeRoom) {
        return dead || visitingTributeRoom;
    }
}
