package games.brennan.dungeonperks.host.standalone;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * A fresh set of vanilla trades for a villager up to {@code level}, two per level, the way a new
 * villager rolls them. No Mending books, and no explorer maps: a map searches the world for a
 * structure on the server thread, which can freeze it.
 */
final class StandaloneTrades {

    static final int OFFERS_PER_LEVEL = 2;

    private StandaloneTrades() {}

    static Optional<MerchantOffers> roll(Villager villager, int targetLevel) {
        Int2ObjectMap<VillagerTrades.ItemListing[]> tradeMap =
            VillagerTrades.TRADES.get(villager.getVillagerData().getProfession());
        if (tradeMap == null) return Optional.empty();
        RandomSource rng = villager.getRandom();
        MerchantOffers offers = new MerchantOffers();
        for (int lv = 1; lv <= targetLevel; lv++) {
            VillagerTrades.ItemListing[] listings = tradeMap.get(lv);
            if (listings == null || listings.length == 0) continue;
            List<VillagerTrades.ItemListing> pool = new ArrayList<>();
            for (VillagerTrades.ItemListing listing : listings) if (!isMap(listing)) pool.add(listing);
            Collections.shuffle(pool, new Random(rng.nextLong()));
            int added = 0;
            for (VillagerTrades.ItemListing listing : pool) {
                if (added >= OFFERS_PER_LEVEL) break;
                MerchantOffer offer = listing.getOffer(villager, rng);
                if (offer == null || sellsMending(offer.getResult())) continue;
                offers.add(offer);
                added++;
            }
        }
        return Optional.of(offers);
    }

    private static boolean isMap(VillagerTrades.ItemListing listing) {
        return listing.getClass().getSimpleName().contains("TreasureMap");
    }

    private static boolean sellsMending(ItemStack result) {
        if (!result.is(Items.ENCHANTED_BOOK)) return false;
        for (Holder<Enchantment> e : EnchantmentHelper.getEnchantmentsForCrafting(result).keySet()) {
            if (e.is(Enchantments.MENDING)) return true;
        }
        return false;
    }
}
