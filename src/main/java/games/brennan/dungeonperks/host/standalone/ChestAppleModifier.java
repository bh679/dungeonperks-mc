package games.brennan.dungeonperks.host.standalone;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import games.brennan.dungeonperks.perks.host.PerksHost;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Adds a cosmic apple to some vanilla chests ({@link ChestApples}). Only in standalone play: with
 * Dungeon Train as the host it adds nothing.
 */
public final class ChestAppleModifier extends LootModifier {

    public static final MapCodec<ChestAppleModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
        codecStart(inst).apply(inst, ChestAppleModifier::new));

    private static final String CHESTS = "chests/";

    public ChestAppleModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(PerksHost.get() instanceof StandalonePerksHost)) return loot;
        ResourceLocation table = context.getQueriedLootTableId();
        if (!"minecraft".equals(table.getNamespace()) || !table.getPath().startsWith(CHESTS)) return loot;
        if (!ChestApples.open(context.getLevel().getServer())) return loot;
        Item apple = ChestApples.roll(table.getPath().substring(CHESTS.length()), context.getRandom());
        if (apple != null) loot.add(new ItemStack(apple));
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
