package games.brennan.dungeonperks.client.selftest;

import games.brennan.dungeonperks.perks.registry.PerkItems;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Self-test only: draws the store page's bullet graphics (an advancement card and big item icons) on a
 * flat key colour, so a screenshot can be cut into transparent images.
 */
final class StoreArtScreen extends Screen {
    static final int KEY = 0xFFFF00FF;
    private static final ResourceLocation CARD = ResourceLocation.withDefaultNamespace("nether/netherite_armor");

    StoreArtScreen() {
        super(Component.empty());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, KEY);
        Minecraft mc = Minecraft.getInstance();
        AdvancementHolder card = mc.getConnection() == null ? null : mc.getConnection().getAdvancements().get(CARD);
        if (card != null) {
            g.pose().pushPose();
            g.pose().translate(10, 10, 0);
            g.pose().scale(2, 2, 1);
            new AdvancementToast(card).render(g, mc.getToasts(), 0L);
            g.pose().popPose();
        }
        ItemStack[] items = {
            new ItemStack(Items.CHEST), new ItemStack(PerkItems.COSMIC_APPLE.get()),
            new ItemStack(PerkItems.VIOLET_CORE.get()), new ItemStack(PerkItems.CELESTIAL_BITE.get())};
        for (int i = 0; i < items.length; i++) {
            g.pose().pushPose();
            g.pose().translate(10 + i * 140, 100, 0);
            g.pose().scale(8, 8, 1);
            g.renderItem(items[i], 0, 0);
            g.pose().popPose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
