package games.brennan.dungeonperks.client.selftest;

import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.client.perks.PerkMenuSnapshot;
import games.brennan.dungeonperks.client.perks.PerksScreen;
import games.brennan.dungeonperks.client.perks.host.PerksClientHost;
import games.brennan.dungeonperks.client.perks.host.SkyHost;
import games.brennan.dungeonperks.perks.Perks;
import games.brennan.dungeonperks.perks.PerkPoints;
import games.brennan.dungeonperks.perks.PerkRegistry;
import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.dungeonperks.perks.host.CarriageHost;
import games.brennan.dungeonperks.perks.host.PerksHost;
import games.brennan.dungeonperks.perks.net.PerkUnlockPacket;
import games.brennan.dungeonperks.perks.registry.PerkItems;
import games.brennan.playermob.PlayerMobConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Dev runs only ({@code ./gradlew runSelfTest}): plays standalone perks in a real client with nobody at
 * the keyboard, screenshots each step to {@code run-selftest/screenshots/} and writes
 * {@code run-selftest/selftest/report.txt}, then quits. Never registered in a release jar.
 */
public final class StandaloneSelfTest {

    private static final Logger LOGGER = LogUtils.getLogger();

    static final int WARM_UP_TICKS = 100;
    static final int STEP_TICKS = 60;
    static final String FIRST_PERK = "health";
    static final int LOOT_ROLLS = 400;

    private static final List<String> REPORT = new ArrayList<>();
    private static boolean worldRequested;
    private static int tick;
    private static int step = -1;

    private StandaloneSelfTest() {}

    private static void createWorld(Minecraft mc) {
        if (!(mc.screen instanceof TitleScreen || mc.screen instanceof CreateWorldScreen)) return;
        worldRequested = true;
        LevelSettings settings = new LevelSettings("Perks Self Test " + System.currentTimeMillis(), GameType.SURVIVAL,
            false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings, WorldOptions.defaultWithRandomSeed(),
            registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL)
                .value().createWorldDimensions(),
            new TitleScreen());
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (mc.player == null && server == null && !worldRequested) createWorld(mc);
        if (mc.player == null || server == null) return;
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof PauseScreen) mc.setScreen(null);
        tick++;
        if (tick < WARM_UP_TICKS) return;
        int now = (tick - WARM_UP_TICKS) / STEP_TICKS;
        int at = (tick - WARM_UP_TICKS) % STEP_TICKS;
        ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (player == null) return;
        try {
            if (at == 0 && now != step) {
                step = now;
                run(mc, server, player, now);
            }
            if (at == STEP_TICKS - 10) shoot(mc, now);
        } catch (Throwable t) {
            line("FAIL step " + now + ": " + t);
            LOGGER.error("[DungeonPerks] self-test step {} failed", now, t);
        }
    }

    private static void run(Minecraft mc, MinecraftServer server, ServerPlayer player, int n) {
        switch (n) {
            case 0 -> {
                line("hosts: " + PerksHost.get().getClass().getSimpleName() + ", " + CarriageHost.get().getClass().getSimpleName()
                    + ", " + PerksClientHost.get().getClass().getSimpleName() + ", " + SkyHost.get().getClass().getSimpleName());
                line("perks on: server " + PerksGate.isOn() + ", client " + PerksGate.isOnClient());
                line("PlayerMob natural spawning: " + PlayerMobConfig.naturalSpawnEnabled());
                line("unlock in play: server " + PerksHost.get().unlocksInPlay() + ", client " + PerksClientHost.get().unlocksInPlay());
                line("perks dir: " + PerksHost.get().perksDir());
                PerkRegistry.bootstrap();
                for (String id : List.of("bonus-blocks", "drift-chance", "fav-author", "vote-weight", FIRST_PERK)) {
                    line("built " + id + ": " + PerkRegistry.isBuilt(id));
                }
                line("unlock points before advancements: " + PerkPoints.unlockAvailable(player));
            }
            case 1 -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                "advancement grant " + player.getScoreboardName() + " only minecraft:story/mine_stone");
            case 2 -> {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                    "advancement grant " + player.getScoreboardName() + " from minecraft:story/root");
            }
            case 3 -> {
                line("unlock points after story advancements: server " + PerkPoints.unlockAvailable(player)
                    + ", client " + PerkMenuSnapshot.current().unlockPoints());
                PerksScreen.open(false);
            }
            case 4 -> {
                mc.setScreen(null);
                PacketDistributor.sendToServer(new PerkUnlockPacket(FIRST_PERK));
            }
            case 5 -> {
                line("unlocked " + FIRST_PERK + " in play: level " + Perks.state(player).unlockLevel(FIRST_PERK));
                lootCheck(server, player);
                PerksScreen.open(false);
            }
            case 6 -> {
                mc.setScreen(null);
                setUnlockAnyTime(false);
                line("unlock in play after config off: " + PerksHost.get().unlocksInPlay());
                player.kill();
            }
            case 7 -> line("death screen: " + (mc.screen instanceof DeathScreen) + ", buttons "
                + (mc.screen == null ? 0 : mc.screen.children().size()));
            case 8 -> {
                if (mc.screen instanceof DeathScreen death) PerksScreen.openForDeath(() -> death);
            }
            case 9 -> {
                setUnlockAnyTime(true);
                mc.setScreen(null);
                mc.player.respawn();
            }
            default -> finish(mc);
        }
    }

    /** Rolls vanilla chests and counts apples: more in rarer ones. */
    private static void lootCheck(MinecraftServer server, ServerPlayer player) {
        line("unlock points spent: " + games.brennan.dungeonperks.perks.PerkSpend.unlockSpent(player)
            + ", chest apples open: " + games.brennan.dungeonperks.host.standalone.ChestApples.open(server));
        for (String table : List.of("chests/village/village_plains_house", "chests/simple_dungeon",
                "chests/stronghold_library", "chests/end_city_treasure")) {
            LootTable loot = server.reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(table)));
            if (table.endsWith("simple_dungeon")) line("table id seen by loot modifiers: " + loot.getLootTableId());
            int apples = 0;
            for (int i = 0; i < LOOT_ROLLS; i++) {
                LootParams params = new LootParams.Builder(player.serverLevel())
                    .withParameter(LootContextParams.ORIGIN, player.position())
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .create(LootContextParamSets.CHEST);
                for (ItemStack s : loot.getRandomItems(params)) {
                    if (s.is(PerkItems.COSMIC_APPLE.get()) || s.is(PerkItems.CELESTIAL_BITE.get())
                        || s.is(PerkItems.VIOLET_CORE.get())) apples++;
                }
            }
            line("apples in " + LOOT_ROLLS + " rolls of " + table + ": " + apples);
        }
    }

    private static void setUnlockAnyTime(boolean on) {
        // the server config's own value, in this throwaway world only
        games.brennan.dungeonperks.host.standalone.StandaloneConfig.setForSelfTest(on);
    }

    private static void shoot(Minecraft mc, int n) {
        Screenshot.grab(mc.gameDirectory, String.format("%02d-step.png", n), mc.getMainRenderTarget(), msg -> {});
    }

    private static void line(String s) {
        REPORT.add(s);
        LOGGER.info("[DungeonPerks self-test] {}", s);
    }

    private static void finish(Minecraft mc) {
        try {
            Path out = mc.gameDirectory.toPath().resolve("selftest/report.txt");
            Files.createDirectories(out.getParent());
            Files.write(out, REPORT);
        } catch (IOException e) {
            LOGGER.error("[DungeonPerks] could not write the self-test report", e);
        }
        mc.stop();
    }
}
