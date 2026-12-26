package games.brennan.dungeonperks.perks;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.WritableBookContent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which items the stacking perks stamp, and when a stamped and an unstamped one count as the same. */
class StackStampTest {

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ItemStack stamped(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.set(DataComponents.MAX_STACK_SIZE, 4);
        return copy;
    }

    private static ItemStack writtenIn() {
        ItemStack book = new ItemStack(Items.WRITABLE_BOOK);
        book.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("hello"))));
        return book;
    }

    @Test
    void blankBooksAndPotionsAreStampedKinds() {
        assertTrue(StackStamp.isStampedKind(new ItemStack(Items.WRITABLE_BOOK)));
        assertTrue(StackStamp.isStampedKind(stamped(new ItemStack(Items.WRITABLE_BOOK))));
        assertTrue(StackStamp.isStampedKind(new ItemStack(Items.POTION)));
        assertTrue(StackStamp.isStampedKind(new ItemStack(Items.SPLASH_POTION)));
    }

    @Test
    void otherItemsAreNot() {
        assertFalse(StackStamp.isStampedKind(ItemStack.EMPTY));
        assertFalse(StackStamp.isStampedKind(writtenIn()));
        assertFalse(StackStamp.isStampedKind(new ItemStack(Items.WRITTEN_BOOK)));
        assertFalse(StackStamp.isStampedKind(new ItemStack(Items.IRON_SWORD)));
    }

    @Test
    void theStampAloneNeverKeepsTwoApart() {
        for (ItemStack plain : List.of(new ItemStack(Items.WRITABLE_BOOK), new ItemStack(Items.MUSHROOM_STEW),
                PotionContents.createItemStack(Items.POTION, Potions.HEALING))) {
            assertTrue(StackStamp.sameIgnoringStamp(stamped(plain), plain));
            assertTrue(StackStamp.sameIgnoringStamp(plain, stamped(plain)));
        }
    }

    @Test
    void realDifferencesStillDo() {
        assertFalse(StackStamp.sameIgnoringStamp(stamped(new ItemStack(Items.WRITABLE_BOOK)), writtenIn()));
        assertFalse(StackStamp.sameIgnoringStamp(stamped(PotionContents.createItemStack(Items.POTION, Potions.HEALING)),
            PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS)));
    }

    @Test
    void everyRankIsWorthFive() {
        int[] sizes = {1, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50};
        for (int rank = 0; rank < sizes.length; rank++) assertEquals(sizes[rank], StackStamp.sizeForRank(rank));
        assertEquals(95, StackStamp.sizeForRank(19));
        assertEquals(99, StackStamp.sizeForRank(20));
        assertEquals(99, StackStamp.sizeForRank(Integer.MAX_VALUE));
        assertEquals(1, StackStamp.sizeForRank(-3));
    }
}
