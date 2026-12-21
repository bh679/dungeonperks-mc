package games.brennan.dungeonperks.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import games.brennan.dungeonperks.client.perks.draw.EffectCardTooltip;
import games.brennan.dungeonperks.client.perks.draw.EffectListPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Draws the inventory effect list one whole card at a time. A list too long for the screen has its
 * cards squeezed so they overlap, but vanilla draws every background, then every icon, then every
 * label, so each card's name and time showed through the cards stacked over it. Here each card's
 * background, icon and label are drawn before the next card covers it; vanilla's own per-card
 * drawing (and every mod's effect renderer) is used unchanged, at the same positions.
 *
 * <p>Each card is moved down with the pose, never by changing {@code topPos}: Edible Backpacks places
 * the list from {@code topPos}, so changing it sent later cards somewhere else.</p>
 *
 * <p>The full-size cards also get our effects' hover tooltips, which vanilla leaves out there
 * ({@link EffectCardTooltip}).</p>
 */
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectCardOrderMixin extends AbstractContainerScreen<AbstractContainerMenu> {

    private EffectCardOrderMixin(AbstractContainerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** How far each card sits in front of the one before it; well under tooltip depth (400). */
    private static final float CARD_DEPTH = 1.0F;

    @Shadow
    private void renderBackgrounds(GuiGraphics graphics, int x, int step,
                                              Iterable<MobEffectInstance> effects, boolean wide) {
        throw new AssertionError();
    }

    @Shadow
    private void renderIcons(GuiGraphics graphics, int x, int step,
                                        Iterable<MobEffectInstance> effects, boolean wide) {
        throw new AssertionError();
    }

    @Shadow
    private void renderLabels(GuiGraphics graphics, int x, int step,
                                         Iterable<MobEffectInstance> effects) {
        throw new AssertionError();
    }

    @Shadow
    private Component getEffectName(MobEffectInstance effect) {
        throw new AssertionError();
    }

    @Redirect(method = "renderEffects",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;renderBackgrounds(Lnet/minecraft/client/gui/GuiGraphics;IILjava/lang/Iterable;Z)V"))
    private void dungeontrain$drawCardByCard(EffectRenderingInventoryScreen<?> self, GuiGraphics graphics, int x,
                                             int step, Iterable<MobEffectInstance> effects, boolean wide) {
        EffectListPosition list = EffectListPosition.of(self);
        int row = 0;
        graphics.pose().pushPose();
        try {
            Iterator<MobEffectInstance> cards = effects.iterator();
            while (cards.hasNext()) {
                List<MobEffectInstance> one = List.of(cards.next());
                renderBackgrounds(graphics, x, step, one, wide);
                dungeontrain$drawIconClipped(graphics, x, list.cardTop(row), step, one, wide, !cards.hasNext());
                if (wide) renderLabels(graphics, x, step, one);
                row++;
                // Text sits slightly in front of its card (shadow offset), so the next card must sit
                // in front of that or the depth test lets the text show through it.
                graphics.pose().translate(0.0F, step, CARD_DEPTH);
            }
        } finally {
            graphics.pose().popPose();
            if (list.besideBackpack()) dungeontrain$forgetDepth(graphics);
        }
    }

    /**
     * Lets whatever is drawn next cover the cards. Edible Backpacks draws the list before its panels so the
     * slots sit on top where the two overlap, but {@link #CARD_DEPTH} (and item icons) put the cards in front.
     */
    @Unique
    private static void dungeontrain$forgetDepth(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    /**
     * Draws one card's icon, cut off where the next card starts. An item icon (the Perks apple) is drawn
     * 150 in front of the screen, far past {@link #CARD_DEPTH}, so the next card can't cover it.
     */
    @Unique
    private void dungeontrain$drawIconClipped(GuiGraphics graphics, int x, int top, int step, List<MobEffectInstance> card,
                                              boolean wide, boolean last) {
        int width = wide ? EffectCardTooltip.WIDE_WIDTH : EffectCardTooltip.COMPACT_WIDTH;
        int height = EffectCardTooltip.visibleHeight(step, last);
        graphics.enableScissor(x, top, x + width, top + height);
        try {
            renderIcons(graphics, x, step, card, wide);
        } finally {
            graphics.disableScissor();
        }
    }

    @Redirect(method = "renderEffects",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;renderIcons(Lnet/minecraft/client/gui/GuiGraphics;IILjava/lang/Iterable;Z)V"))
    private void dungeontrain$iconsAlreadyDrawn(EffectRenderingInventoryScreen<?> self, GuiGraphics graphics, int x,
                                                int step, Iterable<MobEffectInstance> effects, boolean wide) {
    }

    @Redirect(method = "renderEffects",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;IILjava/lang/Iterable;)V"))
    private void dungeontrain$tooltipInsteadOfLabels(EffectRenderingInventoryScreen<?> self, GuiGraphics graphics,
                                                     int x, int step, Iterable<MobEffectInstance> effects,
                                                     GuiGraphics screenGraphics, int mouseX, int mouseY) {
        // Labels are already drawn, card by card. Vanilla reaches this call only for full-size cards.
        List<MobEffectInstance> shown = new ArrayList<>();
        effects.forEach(shown::add);
        EffectCardTooltip.renderWide(self, graphics, x, EffectListPosition.of(self).top(), step, shown, this::getEffectName,
            mouseX, mouseY);
    }
}
