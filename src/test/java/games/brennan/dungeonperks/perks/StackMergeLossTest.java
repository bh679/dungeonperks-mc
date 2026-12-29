package games.brennan.dungeonperks.perks;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Clicking a held stack onto one in a chest never destroys any, whatever stack-size stamp each carries. */
class StackMergeLossTest {

    /** A chest that kept its books between lives, and an ordinary one: both trim a stack to its own limit. */
    private static final List<Supplier<Container>> CHESTS = List.of(PlayerEnderChestContainer::new,
        () -> new BarrelBlockEntity(BlockPos.ZERO, Blocks.BARREL.defaultBlockState()));

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<ItemStack> stampedKinds() {
        return List.of(new ItemStack(Items.WRITABLE_BOOK), PotionContents.createItemStack(Items.POTION, Potions.HEALING),
            PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING));
    }

    /** {@code limit} 1 is an item no perk has stamped. */
    private static ItemStack stack(ItemStack kind, int count, int limit) {
        ItemStack out = kind.copyWithCount(count);
        if (limit > 1) out.set(DataComponents.MAX_STACK_SIZE, limit);
        return out;
    }

    /** Click {@code clicked} of {@code held} onto {@code inChest}, for every kind and chest; check what each ends with. */
    private static void click(int inChest, int chestLimit, int held, int heldLimit, int clicked,
                              int chestAfter, int chestLimitAfter, int heldAfter) {
        for (Supplier<Container> chests : CHESTS) {
            for (ItemStack kind : stampedKinds()) {
                Container chest = chests.get();
                chest.setItem(0, stack(kind, inChest, chestLimit));
                ItemStack left = new Slot(chest, 0, 0, 0).safeInsert(stack(kind, held, heldLimit), clicked);
                String what = kind.getItem() + " in " + chest.getClass().getSimpleName();
                assertEquals(chestAfter, chest.getItem(0).getCount(), what);
                assertEquals(chestLimitAfter, chest.getItem(0).getMaxStackSize(), what + " limit");
                assertEquals(heldAfter, left.getCount(), what + " still held");
            }
        }
    }

    @Test
    void aHigherLimitCarriesOverToTheChest() {
        click(5, 5, 5, 10, 5, 10, 10, 0);
        click(5, 5, 10, 15, 10, 15, 15, 0);
    }

    @Test
    void whatDoesNotFitStaysHeld() {
        click(5, 5, 8, 10, 8, 10, 10, 3);
    }

    @Test
    void anUnstampedOneInTheChestJoinsToo() {
        click(1, 1, 4, 5, 4, 5, 5, 0);
    }

    @Test
    void aRightClickAddsOne() {
        click(5, 5, 5, 10, 1, 6, 10, 4);
    }

    @Test
    void equalLimitsJoinAsBefore() {
        click(3, 10, 4, 10, 4, 7, 10, 0);
    }

    @Test
    void aLowerLimitStillFillsUpToItself() {
        click(3, 10, 4, 5, 4, 5, 10, 2);
    }

    @Test
    void aStackPastTheHeldLimitIsLeftAlone() {
        click(10, 10, 3, 5, 3, 10, 10, 3);
        click(5, 5, 3, 5, 3, 5, 5, 3);
    }
}
