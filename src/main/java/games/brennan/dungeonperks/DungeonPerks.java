package games.brennan.dungeonperks;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.MapCodec;
import games.brennan.dungeonperks.host.standalone.ChestAppleModifier;
import games.brennan.dungeonperks.host.standalone.StandaloneConfig;
import games.brennan.dungeonperks.host.standalone.StandaloneEvents;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.host.HostLoader;
import games.brennan.dungeonperks.perks.host.HostMismatch;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.dungeonperks.perks.net.PerkPackets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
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

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
        DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, PerksMod.MOD_ID);

    static {
        LOOT_MODIFIERS.register("chest_apples", () -> ChestAppleModifier.CODEC);
    }

    public DungeonPerks(IEventBus modBus, ModContainer container) {
        // First, before any perk code asks a host: inside Dungeon Train a mismatch turns perks off, never standalone.
        java.util.List<String> hostTypes = new java.util.ArrayList<>(HostLoader.COMMON_HOSTS);
        if (FMLEnvironment.dist.isClient()) hostTypes.addAll(HostLoader.CLIENT_HOSTS);
        boolean hosted = HostLoader.checkHosts(hostTypes) || HostLoader.installed(PerksHost.class);
        LOGGER.info("[DungeonPerks] {}", hosted ? "Hosted by a game mode." : "Standalone play.");
        PerksMod.register(modBus);
        // the "unlock points spent" rule; a host installs the same one, so installing it twice is harmless
        games.brennan.dungeonperks.perks.PerkBalances.install();
        LOOT_MODIFIERS.register(modBus);
        modBus.addListener(DungeonPerks::registerPayloads);

        if (!hosted) {
            // a host (Dungeon Train) sets its own rules, so its players get no dungeonperks-server.toml
            container.registerConfig(ModConfig.Type.SERVER, StandaloneConfig.SPEC);
            games.brennan.dungeonperks.host.standalone.StandaloneBlocks.register(modBus);
            NeoForge.EVENT_BUS.register(StandaloneEvents.class);
            if (FMLEnvironment.dist.isClient()) ClientOnly.registerStandalone(modBus);
        }
        if (HostMismatch.present()) {
            NeoForge.EVENT_BUS.register(games.brennan.dungeonperks.perks.PerksOffChat.class);
            if (FMLEnvironment.dist.isClient()) ClientOnly.registerPerksOffNotice();
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PerkPackets.register(event.registrar(PerksMod.MOD_ID).versioned(PROTOCOL_VERSION));
    }

    /** Kept apart so a dedicated server never loads client classes. */
    private static final class ClientOnly {
        static void registerPerksOffNotice() {
            NeoForge.EVENT_BUS.register(games.brennan.dungeonperks.client.perks.PerksOffNotice.class);
        }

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
