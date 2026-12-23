package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * The local player's aura state as the server last sent it. Plain data, safe to load on either side;
 * only the client writes it (from {@link AuraSyncPacket}).
 */
public final class AuraClientState {

    private static volatile AuraPicks picks = AuraPicks.EMPTY;

    private AuraClientState() {}

    static void set(AuraPicks p) {
        picks = p;
    }

    /** What is picked for {@code def}; before the server has said, what it starts with. */
    public static List<ResourceLocation> picks(AuraDef def) {
        return picks.of(def, AuraState.Draws.empty(), AuraState.Toggles.empty());
    }
}
