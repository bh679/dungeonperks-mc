package games.brennan.dungeonperks.perks.aura;

import games.brennan.dungeonperks.perks.PerksMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: a click on one of an aura's effects ({@link AuraPicks#clicked}). {@code nextLife} is true on
 * the death menu, whose card shows the unlocked points. The server checks the effect and counts the points itself.
 */
public record AuraTogglePacket(String auraId, ResourceLocation effect, boolean nextLife) implements CustomPacketPayload {

    public static final Type<AuraTogglePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk_aura_toggle"));

    public static final StreamCodec<FriendlyByteBuf, AuraTogglePacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.stringUtf8(64), AuraTogglePacket::auraId,
        ResourceLocation.STREAM_CODEC, AuraTogglePacket::effect,
        ByteBufCodecs.BOOL, AuraTogglePacket::nextLife,
        AuraTogglePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AuraTogglePacket packet, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) AuraTicker.toggle(player, packet.auraId(), packet.effect(), packet.nextLife());
        });
    }
}
