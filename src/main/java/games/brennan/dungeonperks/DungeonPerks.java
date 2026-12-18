package games.brennan.dungeonperks;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import games.brennan.dungeonperks.host.standalone.ChestAppleModifier;
import games.brennan.dungeonperks.host.standalone.StandaloneConfig;
import games.brennan.dungeonperks.host.standalone.StandaloneEvents;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.host.HostLoader;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.dungeonperks.perks.net.PerkPackets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

/**
 * Dungeon Perks: the perk constellation. Dungeon Train hosts it on the train (its hosts are named in
 * {@code META-INF/services}); with no host installed, the standalone hosts make perks playable in any
 * world ({@code host/standalone}).
 */
@Mod(PerksMod.MOD_ID)
public final class DungeonPerks {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The perk packets' version. Raise it when a packet's fields change. */
    public static final String PROTOCOL_VERSION = "1";

    /** Dungeon Train's mod id: it always hosts perks when it is loaded. */
    private static final String DUNGEON_TRAIN = "dungeontrain";

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
        DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PerksMod.MOD_ID);

    static {
        LOOT_MODIFIERS.register("chest_apples", () -> ChestAppleModifier.CODEC);
    }

    public DungeonPerks(IEventBus modBus, ModContainer container) {
        PerksMod.register(modBus);
        // the "unlock points spent" rule; a host installs the same one, so installing it twice is harmless
        games.brennan.dungeonperks.perks.PerkBalances.install();
        LOOT_MODIFIERS.register(modBus);
        modBus.addListener(DungeonPerks::registerPayloads);
        boolean hosted = HostLoader.installed(PerksHost.class);
        LOGGER.info("[DungeonPerks] {}", hosted ? "Hosted by a game mode." : "Standalone play.");
        if (!hosted && ModList.get().isLoaded(DUNGEON_TRAIN)) {
            // Dungeon Train always hosts perks: here it is loaded but its hosts weren't found, so perks
            // would run as if alone (apples in vanilla chests, unlocks any time) inside the train.
            LOGGER.error("[DungeonPerks] Dungeon Train is loaded but hosts no perks: perks run standalone. "
                + "Check that Dungeon Train's META-INF/services files reach Dungeon Perks.");
        }
        if (!hosted) {
            // standalone play's own rules; a host has its own, so no config file lands in its worlds
            container.registerConfig(ModConfig.Type.SERVER, StandaloneConfig.SPEC);
            games.brennan.dungeonperks.host.standalone.StandaloneBlocks.register(modBus);
            NeoForge.EVENT_BUS.register(StandaloneEvents.class);
            if (FMLEnvironment.dist.isClient()) ClientOnly.registerStandalone(modBus);
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PerkPackets.register(event.registrar(PerksMod.MOD_ID).versioned(PROTOCOL_VERSION));
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientOnly {
        static void registerStandalone(IEventBus modBus) {
            games.brennan.dungeonperks.host.standalone.StandaloneClientSetup.register(modBus, NeoForge.EVENT_BUS);
            NeoForge.EVENT_BUS.register(games.brennan.dungeonperks.host.standalone.StandaloneClientEvents.class);
            // ./gradlew runSelfTest: dev builds only, never a release jar
            if (Boolean.getBoolean("dungeonperks.selftest") && !net.neoforged.fml.loading.FMLLoader.isProduction()) {
                NeoForge.EVENT_BUS.register(games.brennan.dungeonperks.client.selftest.StandaloneSelfTest.class);
            }
        }
    }
}
