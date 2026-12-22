package games.brennan.dungeonperks.perks.effects.lover;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: the player's Helps switches for the Lover perks, for the card and its Helps page. */
public record FriendTogglesSyncPacket(FriendToggles toggles) implements CustomPacketPayload {

    public static final Type<FriendTogglesSyncPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk_friend_toggles_sync"));

    public static final StreamCodec<FriendlyByteBuf, FriendTogglesSyncPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.fromCodec(FriendToggles.CODEC), FriendTogglesSyncPacket::toggles,
        FriendTogglesSyncPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FriendTogglesSyncPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> FriendTogglesClientState.set(packet.toggles()));
    }
}
