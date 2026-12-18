package games.brennan.dungeonperks.host.standalone;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;

/**
 * The level gear is crafted at, without a train to measure depth by: one level per {@link #BLOCKS_PER_LEVEL}
 * blocks from world spawn, Nether blocks counting eight. The stat scaling per level is Dungeon Train's
 * ({@code difficulty/ItemStatLevelScaling}), so a level means the same gear in both.
 */
public final class StandaloneLevels {

    static final int BLOCKS_PER_LEVEL = 1000;
    static final int MAX_LEVEL = 20;

    static final double PER_LEVEL_DEFAULT = 0.10;
    static final double PER_LEVEL_AXE = 0.15;
    static final double MAX_DURABILITY_PER_LEVEL = 0.02;
    static final double MAX_DURABILITY_PER_LEVEL_PROTECTIVE = 2.0 * MAX_DURABILITY_PER_LEVEL;

    private StandaloneLevels() {}

    static int tier(ServerPlayer player) {
        BlockPos spawn = player.serverLevel().getServer().overworld().getSharedSpawnPos();
        double scale = player.level().dimension() == Level.NETHER ? 8.0 : 1.0;
        double dx = player.getX() * scale - spawn.getX();
        double dz = player.getZ() * scale - spawn.getZ();
        return tierAt(Math.sqrt(dx * dx + dz * dz));
    }

    static int tierAt(double blocksFromSpawn) {
        return (int) Math.min(MAX_LEVEL, Math.max(0, Math.floor(blocksFromSpawn / BLOCKS_PER_LEVEL)));
    }

    static double primaryStatBonus(ItemStack stack, int tier) {
        if (tier <= 0) return 0.0;
        return (stack.getItem() instanceof AxeItem ? PER_LEVEL_AXE : PER_LEVEL_DEFAULT) * tier;
    }

    static double maxDurabilityFactor(ItemStack stack, int tier) {
        boolean protective = stack.getItem() instanceof ArmorItem || stack.getItem() instanceof ShieldItem;
        double rate = protective ? MAX_DURABILITY_PER_LEVEL_PROTECTIVE : MAX_DURABILITY_PER_LEVEL;
        return 1.0 + rate * Math.max(0, tier);
    }
}
