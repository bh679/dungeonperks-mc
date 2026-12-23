package games.brennan.dungeonperks.perks.aura;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: what the player has picked for every aura, for the menu's cards. */
public record AuraSyncPacket(AuraPicks picks) implements CustomPacketPayload {

    public static final Type<AuraSyncPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk_aura_sync"));

    public static final StreamCodec<FriendlyByteBuf, AuraSyncPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.fromCodec(AuraPicks.CODEC), AuraSyncPacket::picks,
        AuraSyncPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AuraSyncPacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> AuraClientState.set(packet.picks()));
    }
}
