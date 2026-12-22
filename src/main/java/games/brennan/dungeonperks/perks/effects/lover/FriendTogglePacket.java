package games.brennan.dungeonperks.perks.effects.lover;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: switch one friend kind on or off for one Lover perk. The server checks both names. */
public record FriendTogglePacket(String perkId, String kind) implements CustomPacketPayload {

    public static final Type<FriendTogglePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk_friend_toggle"));

    public static final StreamCodec<FriendlyByteBuf, FriendTogglePacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(64), FriendTogglePacket::perkId,
        ByteBufCodecs.stringUtf8(32), FriendTogglePacket::kind,
        FriendTogglePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FriendTogglePacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) FriendToggleSync.toggle(player, packet.perkId(), packet.kind());
        });
    }
}
