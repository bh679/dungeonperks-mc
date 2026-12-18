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
    /** Perks unlocked (a rank each pass) for the listing shots, across the classes. */
    static final List<String> SHOWCASE = List.of("armour", "healing", "damage", "crits", "speed", "sprint-speed",
        "haste", "luck", "looting", "pet-health", "friendliness", "enchant-cost", "stack-potions", "throwables",
        "standless-brewing", "summon-mob", "reduced-reduction", "chest-sense");
    static final int LOOT_ROLLS = 400;

    private static final List<String> REPORT = new ArrayList<>();
    private static boolean worldRequested;
    private static int tick;
    private static int step = -1;
    private static int levelBefore;
    static final int EAT_DELAY = 10;
    /** Longer than eating takes (16 ticks for a fast food). */
    static final int EAT_HOLD = 30;
    private static int eatAt = -1;
    private static float eatPitch;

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
        // no chat in the shots: Player Mob messages can carry other players' names
        mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
        if (mc.screen instanceof PauseScreen) mc.setScreen(null);
        tick++;
        if (tick < WARM_UP_TICKS) return;
        int now = (tick - WARM_UP_TICKS) / STEP_TICKS;
        int at = (tick - WARM_UP_TICKS) % STEP_TICKS;
        ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (player == null) return;
        try {
            if (tick == eatAt) {
                // held, as a player holds it: the client lets go of any use the key isn't holding
                mc.player.setXRot(eatPitch);
                mc.options.keyUse.setDown(true);
            }
            if (tick == eatAt + EAT_HOLD) mc.options.keyUse.setDown(false);
            if (at == 0 && now != step) {
                step = now;
                run(mc, server, player, now);
            }
            if (at >= STEP_TICKS - 20) mc.getToasts().clear(); // gone a few frames before the shot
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
                games.brennan.dungeonperks.perks.PerkDisplay.set(player, games.brennan.dungeonperks.perks.PerkDisplayMode.THREE_D);
                clearGround(server, player);
                eat(mc, player, 30.0F);
            }
            case 7 -> {
                line("ate a cosmic apple (3D): active points " + PerkPoints.active(player));
                line("engine star placed: " + starNear(player, 4));
                net.minecraft.core.BlockPos star = starAt(player, 4);
                if (star != null) mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    net.minecraft.world.phys.Vec3.atBottomCenterOf(star).add(0, 1.5, 0));
            }
            case 8 -> {
                setUnlockAnyTime(false);
                line("unlock in play after config off: " + PerksHost.get().unlocksInPlay());
                levelBefore = Perks.state(player).unlockLevel(FIRST_PERK);
                PacketDistributor.sendToServer(new PerkUnlockPacket(FIRST_PERK));
            }
            case 9 -> {
                line("alive unlock with config off refused: "
                    + (Perks.state(player).unlockLevel(FIRST_PERK) == levelBefore));
                player.kill();
            }
            case 10 -> {
                line("death screen: " + (mc.screen instanceof DeathScreen) + ", buttons "
                    + (mc.screen == null ? 0 : mc.screen.children().size()));
                levelBefore = Perks.state(player).unlockLevel(FIRST_PERK);
                PacketDistributor.sendToServer(new PerkUnlockPacket(FIRST_PERK));
            }
            case 11 -> {
                line("dead unlock with config off: level " + levelBefore + " -> "
                    + Perks.state(player).unlockLevel(FIRST_PERK));
                if (mc.screen instanceof DeathScreen death) PerksScreen.openForDeath(() -> death);
            }
            case 12 -> {
                line("engine star still there " + STEP_TICKS * 5 + " ticks after placing: " + starNear(player, 4));
                setUnlockAnyTime(true);
                mc.setScreen(null);
                mc.player.respawn();
            }
            case 13 -> {
                games.brennan.dungeonperks.perks.PerkDisplay.set(player, games.brennan.dungeonperks.perks.PerkDisplayMode.SKY);
                eat(mc, player, -35.0F);
            }
            case 14 -> line("ate a cosmic apple (sky): active points " + PerkPoints.active(player)
                + ", sky open " + games.brennan.dungeonperks.client.constellation.ConstellationClient.patchOpen());
            // listing shots: a fuller constellation
            case 15 -> {
                // a tree at a time: "everything" at once tripped a concurrent-modification crash in advancement flushing
                for (String tree : List.of("adventure", "nether", "end", "husbandry")) {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                        "advancement grant " + player.getScoreboardName() + " from minecraft:" + tree + "/root");
                }
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            }
            case 16, 17, 18 -> {
                for (String id : SHOWCASE) PacketDistributor.sendToServer(new PerkUnlockPacket(id));
            }
            case 19 -> {
                line("unlock points after showcase: " + PerkPoints.unlockAvailable(player)
                    + ", unlocked " + Perks.state(player).unlocks().size());
                games.brennan.dungeonperks.perks.PerkDisplay.set(player, games.brennan.dungeonperks.perks.PerkDisplayMode.THREE_D);
                clearGround(server, player);
                eat(mc, player, 30.0F, new ItemStack(PerkItems.VIOLET_CORE.get()));
            }
            case 20 -> {
                net.minecraft.core.BlockPos star = starAt(player, 4);
                if (star != null) mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    net.minecraft.world.phys.Vec3.atBottomCenterOf(star).add(0, 1.2, 0));
            }
            case 21 -> PerksScreen.open(false);
            case 22 -> mc.setScreen(null);
            case 23 -> {
                games.brennan.dungeonperks.perks.PerkDisplay.set(player, games.brennan.dungeonperks.perks.PerkDisplayMode.SKY);
                eat(mc, player, -35.0F);
            }
            // the whole tree, for the store page: every built perk, a few rounds so each can reach the next
            case 24, 25, 26, 27, 28, 29, 30, 31 -> {
                for (var p : games.brennan.dungeonperks.perks.PerkTreeLoader.get().perks()) {
                    if (!p.isRoot() && PerkRegistry.isBuilt(p.id())) PacketDistributor.sendToServer(new PerkUnlockPacket(p.id()));
                }
            }
            case 32 -> PerksScreen.open(false);
            case 33 -> mc.setScreen(new StoreArtScreen());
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

    /** A clear, flat patch of grass around the player, so a star shot shows the star and not leaves. */
    private static void clearGround(MinecraftServer server, ServerPlayer player) {
        var src = server.createCommandSourceStack().withPosition(player.position()).withLevel(player.serverLevel());
        server.getCommands().performPrefixedCommand(src, "fill ~-7 ~ ~-7 ~7 ~12 ~7 air");
        server.getCommands().performPrefixedCommand(src, "fill ~-7 ~-1 ~-7 ~7 ~-1 ~7 grass_block");
        server.getCommands().performPrefixedCommand(src, "time set noon");
    }

    /** Puts an apple in the hand and eats it the way a player does (the client starts it, 32 ticks). */
    private static void eat(Minecraft mc, ServerPlayer player, float pitch) {
        eat(mc, player, pitch, new ItemStack(PerkItems.COSMIC_APPLE.get()));
    }

    private static void eat(Minecraft mc, ServerPlayer player, float pitch, ItemStack apple) {
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, apple);
        eatPitch = pitch;
        eatAt = tick + EAT_DELAY; // once the hand's new item has reached the client
    }

    /** True when a dungeontrain:engine_star stands within {@code r} blocks of the player. */
    private static boolean starNear(ServerPlayer player, int r) {
        return starAt(player, r) != null;
    }

    private static net.minecraft.core.BlockPos starAt(ServerPlayer player, int r) {
        net.minecraft.core.BlockPos at = player.blockPosition();
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(at.offset(-r, -2, -r), at.offset(r, 2, r))) {
            if (player.serverLevel().getBlockState(pos).is(games.brennan.dungeonperks.perks.block.PerkBlocks.ENGINE_STAR.get())) return pos.immutable();
        }
        return null;
    }

    private static void setUnlockAnyTime(boolean on) {
        // the server config's own value, in this throwaway world only
        games.brennan.dungeonperks.host.standalone.StandaloneConfig.setForSelfTest(on);
    }

    private static void shoot(Minecraft mc, int n) {
        // no toasts or chat in the shots: they name the test player and cover the view
        mc.getToasts().clear();
        mc.gui.getChat().clearMessages(false);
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
