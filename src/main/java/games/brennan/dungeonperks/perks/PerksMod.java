package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.perks.registry.PerkAttachments;
import games.brennan.dungeonperks.perks.registry.PerkComponents;
import games.brennan.dungeonperks.perks.registry.PerkItems;
import games.brennan.dungeonperks.perks.registry.PerkMenus;
import games.brennan.dungeonperks.perks.registry.PerkMobEffects;
import net.neoforged.bus.api.IEventBus;

/**
 * The perks side's own names and registration. Perk code never imports Dungeon Train's code; what it
 * needs from the train it asks {@link games.brennan.dungeonperks.perks.host.PerksHost}
 * ({@code PerksBoundaryTest} checks this).
 */
public final class PerksMod {

    /** The mod whose event bus perk listeners join. */
    public static final String MOD_ID = "dungeonperks";

    /**
     * The namespace of every perk id, text key and asset. Saves, recipes, packets and train code all
     * hold these ids, so it stays {@code dungeontrain} whichever mod the code lives in.
     */
    public static final String NAMESPACE = "dungeontrain";

    private PerksMod() {}

    /** Called once from the mod constructor ({@link games.brennan.dungeonperks.DungeonPerks}). */
    public static void register(IEventBus modBus) {
        PerkItems.register(modBus);
        PerkMobEffects.register(modBus);
        PerkMenus.register(modBus);
        PerkAttachments.register(modBus);
        PerkComponents.register(modBus);
    }
}
