package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.perks.PerkSpend;
import games.brennan.dungeonperks.perks.PerksGate;
import games.brennan.dungeonperks.perks.registry.PerkItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

/**
 * Where cosmic apples turn up without the train: one in some vanilla chests, more often in the chests
 * that are harder to reach, and the rarer apples more often there too. Dungeon Train places its own
 * apples on the train, so {@link ChestAppleModifier} adds none when Dungeon Train is the host.
 */
public final class ChestApples {

    /** How rare a chest's loot usually is. */
    enum Rarity {
        // chance of an apple, then of it being a Celestial Bite, then a Violet Core (the rest are Cosmic Apples)
        COMMON(0.02, 0.05, 0.01),
        UNCOMMON(0.05, 0.10, 0.03),
        RARE(0.10, 0.20, 0.07),
        VERY_RARE(0.15, 0.25, 0.10);

        final double apple;
        final double bite;
        final double core;

        Rarity(double apple, double bite, double core) {
            this.apple = apple;
            this.bite = bite;
            this.core = core;
        }
    }

    /** Chests no-one listed: a little above common. */
    static final double UNLISTED_CHANCE = 0.03;

    /** Apples only turn up once someone online has spent an unlock point, as on the train. */
    static final int UNLOCK_SPENT_TO_OPEN = 1;

    private ChestApples() {}

    /** The rarity of a vanilla chest table, by its path under {@code chests/}; null when not listed. */
    static Rarity rarityOf(String chestPath) {
        String p = chestPath;
        if (p.startsWith("village/") || p.equals("spawn_bonus_chest") || p.equals("shipwreck_supply")
            || p.equals("underwater_ruin_small")) return Rarity.COMMON;
        if (p.equals("end_city_treasure") || p.equals("bastion_treasure") || p.equals("ancient_city_ice_box")
            || p.startsWith("trial_chambers/reward_ominous")) return Rarity.VERY_RARE;
        if (p.startsWith("stronghold_") || p.equals("nether_bridge") || p.startsWith("bastion_")
            || p.equals("woodland_mansion") || p.equals("buried_treasure") || p.equals("ancient_city")
            || p.startsWith("trial_chambers/reward")) return Rarity.RARE;
        if (p.equals("simple_dungeon") || p.equals("abandoned_mineshaft") || p.equals("desert_pyramid")
            || p.equals("jungle_temple") || p.startsWith("shipwreck_") || p.equals("underwater_ruin_big")
            || p.equals("pillager_outpost") || p.equals("igloo_chest") || p.equals("ruined_portal")
            || p.startsWith("trial_chambers/")) return Rarity.UNCOMMON;
        return null;
    }

    static double appleChance(String chestPath) {
        Rarity r = rarityOf(chestPath);
        return r == null ? UNLISTED_CHANCE : r.apple;
    }

    /** Which apple, given a roll in [0, 1). */
    static Item appleFor(String chestPath, double roll) {
        Rarity r = rarityOf(chestPath);
        if (r == null) r = Rarity.COMMON;
        if (roll < r.core) return PerkItems.VIOLET_CORE.get();
        if (roll < r.core + r.bite) return PerkItems.CELESTIAL_BITE.get();
        return PerkItems.COSMIC_APPLE.get();
    }

    /** The apple this chest gets, or null for none. */
    static Item roll(String chestPath, RandomSource random) {
        if (random.nextDouble() >= appleChance(chestPath)) return null;
        return appleFor(chestPath, random.nextDouble());
    }

    /** True once any online player has spent an unlock point. */
    public static boolean open(MinecraftServer server) {
        if (server == null || !PerksGate.isOn()) return false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (PerkSpend.unlockSpent(player) >= UNLOCK_SPENT_TO_OPEN) return true;
        }
        return false;
    }
}
