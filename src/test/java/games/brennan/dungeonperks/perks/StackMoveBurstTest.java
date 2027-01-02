package games.brennan.dungeonperks.perks;

import games.brennan.dungeonperks.perks.effects.alchemist.PotionStacking;
import games.brennan.dungeonperks.perks.tier1.BookQuillStacking;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.WritableBookContent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A quick run of shift-clicks, with the perks' walk after each as the click hook does it. Soups need the game's
 * tags, which unit tests don't load; they share the same code and are checked in game.
 */
class StackMoveBurstTest {

    private static final int SLOTS = 36;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** Just enough menu to run vanilla's own shift-click merge. */
    private static final class Menu extends AbstractContainerMenu {
        Menu(Container inventory) {
            super(null, 0);
            for (int i = 0; i < inventory.getContainerSize(); i++) addSlot(new Slot(inventory, i, 0, 0));
        }

        void arrive(ItemStack stack) {
            assertTrue(moveItemStackTo(stack, 0, slots.size(), false));
            assertTrue(stack.isEmpty());
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    private static List<ItemStack> kinds() {
        return List.of(new ItemStack(Items.WRITABLE_BOOK), PotionContents.createItemStack(Items.POTION, Potions.HEALING),
            PotionContents.createItemStack(Items.SPLASH_POTION, Potions.HEALING));
    }

    private static void stamp(Container inventory, int rank) {
        if (rank <= 0) return;
        BookQuillStacking.conformAll(inventory, rank);
        PotionStacking.conformAll(inventory, rank);
    }

    private static List<Integer> counts(Container inventory) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!inventory.getItem(i).isEmpty()) out.add(inventory.getItem(i).getCount());
        }
        return out;
    }

    private static void burst(Container inventory, ItemStack kind, int clicks, int rank) {
        stamp(inventory, rank);
        Menu menu = new Menu(inventory);
        for (int i = 0; i < clicks; i++) {
            menu.arrive(kind.copyWithCount(1));
            stamp(inventory, rank);
        }
    }

    @Test
    void aRunIntoAnEmptyInventoryStacks() {
        for (ItemStack kind : kinds()) {
            Container inventory = new SimpleContainer(SLOTS);
            burst(inventory, kind, 8, 1);
            assertEquals(List.of(5, 3), counts(inventory), kind.toString());
        }
    }

    @Test
    void aRunPastAFullStackStartsNewStacks() {
        for (ItemStack kind : kinds()) {
            Container inventory = new SimpleContainer(SLOTS);
            ItemStack full = kind.copyWithCount(5);
            full.set(DataComponents.MAX_STACK_SIZE, 5);
            inventory.setItem(0, full);
            burst(inventory, kind, 8, 1);
            assertEquals(List.of(5, 5, 3), counts(inventory), kind.toString());
        }
    }

    @Test
    void aWrittenInBookStaysAsItIs() {
        ItemStack written = new ItemStack(Items.WRITABLE_BOOK);
        written.set(DataComponents.WRITABLE_BOOK_CONTENT, new WritableBookContent(List.of(Filterable.passThrough("day one"))));
        Container inventory = new SimpleContainer(SLOTS);
        inventory.setItem(0, written.copy());
        burst(inventory, new ItemStack(Items.WRITABLE_BOOK), 4, 1);
        assertEquals(List.of(1, 4), counts(inventory));
        assertTrue(ItemStack.matches(written, inventory.getItem(0)));
    }

    @Test
    void withoutThePerkTheyStaySingle() {
        for (ItemStack kind : kinds()) {
            Container inventory = new SimpleContainer(SLOTS);
            burst(inventory, kind, 4, 0);
            assertEquals(List.of(1, 1, 1, 1), counts(inventory), kind.toString());
        }
    }
}
