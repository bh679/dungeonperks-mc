package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.perks.host.PerksHost;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Perks without Dungeon Train: on in every world, saved apart from any Dungeon Train progress, paid
 * for by every advancement. Nothing here reaches the relay or any other server.
 */
public final class StandalonePerksHost implements PerksHost {

    /** The one save profile: there are no difficulty partitions without the train. */
    public static final String PROFILE = "standalone";

    /** Everything standalone saves sits here, never in Dungeon Train's {@code dungeontrain/} folder. */
    static Path root() {
        return FMLPaths.GAMEDIR.get().resolve("dungeonperks");
    }

    @Override
    public boolean isDevBuild() {
        return !FMLLoader.isProduction();
    }

    /** Perks are always on in standalone play. Dungeon Train switches them off on the train itself. */
    @Override
    public boolean launched() {
        return true;
    }

    @Override
    public boolean isPerksTestWorld(ServerLevel overworld) {
        return false;
    }

    @Override
    public void markPerksTestWorld(ServerLevel overworld) {}

    @Override
    public boolean isFreePlay(ServerPlayer player) {
        return false;
    }

    @Override
    public String currentProfile(ServerPlayer player) {
        return PROFILE;
    }

    @Override
    public String profileFor(Difficulty difficulty) {
        return PROFILE;
    }

    @Override
    public Path perksDir() {
        return root().resolve("perks");
    }

    @Override
    public Path statsDir() {
        return root().resolve("stats");
    }

    @Override
    public void progressChanged(ServerPlayer player) {}

    @Override
    public boolean isReplayingAdvancements() {
        return false;
    }

    /** Every advancement with a card pays, vanilla's and any mod's (perk code skips those without one). */
    @Override
    public boolean paysUnlockPoints(ResourceLocation advancement) {
        return true;
    }

    @Override
    public boolean isCapstone(ResourceLocation advancement) {
        return false;
    }

    @Override
    public boolean isSecretMenu(ResourceLocation advancement) {
        return false;
    }

    @Override
    public boolean unlocksInPlay() {
        return StandaloneConfig.unlockAnyTime();
    }

    @Override
    public boolean isAbandonedRun(DamageSource source) {
        return false;
    }

    @Override
    public boolean isInDeathRoom(UUID player) {
        return false;
    }

    /** The source's causing entity, else whoever vanilla credits. */
    @Override
    public Optional<Entity> killer(LivingEntity victim, DamageSource source) {
        Entity direct = source.getEntity();
        if (direct != null) return Optional.of(direct);
        return Optional.<Entity>ofNullable(victim.getKillCredit()).filter(e -> e != victim);
    }

    @Override
    public boolean isLightningKill(LivingEntity victim, DamageSource source) {
        return source.is(DamageTypes.LIGHTNING_BOLT);
    }

    @Override
    public int levelTier(ServerPlayer player) {
        return StandaloneLevels.tier(player);
    }

    @Override
    public double statBonus(ItemStack stack, int tier) {
        return StandaloneLevels.primaryStatBonus(stack, tier);
    }

    @Override
    public double maxDurabilityFactor(ItemStack stack, int tier) {
        return StandaloneLevels.maxDurabilityFactor(stack, tier);
    }

    /** Minions keep whatever vanilla gave them. */
    @Override
    public void rollGear(ServerLevel level, Mob mob) {}

    @Override
    public Optional<MerchantOffers> rollTrades(Villager villager, ServerLevel serverLevel, int level) {
        return StandaloneTrades.roll(villager, level);
    }

    @Override
    public void onAppleEaten(ServerPlayer player) {}

    @Override
    public void stampPerkAllowance(ItemStack result, Player maker, List<ItemStack> inputs) {}

    @Override
    public boolean isVase(BlockState state) {
        return false;
    }

    /** No odds for vaults: Chest Sense reads chests, barrels and pots. */
    @Override
    public Map<ResourceLocation, Double> vaultChances(BlockEntity vault) {
        return Map.of();
    }

    /** Dungeon Train's friend line, so a friend is the same mob in both. */
    @Override
    public float friendFeelingMin() {
        return 6.0f;
    }

    @Override
    public boolean isLiveEye(ItemStack head) {
        return false;
    }

    @Override
    public boolean isWornTv(ItemStack head) {
        return false;
    }

    /** The train's own perks (Builder, Favourite Author, Vote Weight, Drift Chance) stay unbuilt and hidden. */
    @Override
    public void declarePerks(Slot slot) {}
}
