package games.brennan.dungeonperks.host.standalone;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.client.perks.host.SkyHost;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/**
 * The perk sky without Dungeon Train. There are no constellation windows or Engine Star floors to
 * look through (those are the train's blocks), but the sky patch still needs a stencil buffer to keep
 * clouds and nearby blocks off the constellation, so this asks for one at client setup
 * ({@link #requestStencil}), as Dungeon Train does.
 */
public final class StandaloneSkyHost implements SkyHost {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Ask NeoForge for a stencil attachment on the main render target. GL work: render thread only. */
    public static void requestStencil() {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        if (target == null) {
            LOGGER.warn("[DungeonPerks] No main render target at setup; clouds may cover the perk sky.");
            return;
        }
        target.enableStencil();
        LOGGER.info("[DungeonPerks] Perk sky stencil requested; enabled={}", target.isStencilEnabled());
    }

    @Override
    public Cubes windows() {
        return Cubes.NONE;
    }

    @Override
    public Cubes stars() {
        return Cubes.NONE;
    }

    @Override
    public boolean stencilAvailable() {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        return target != null && target.isStencilEnabled();
    }

    /** Stamp one stencil bit, after clearing only that bit, leaving the others alone. */
    @Override
    public void beginMarkPass(int bit) {
        RenderSystem.stencilMask(bit);
        RenderSystem.clearStencil(0);
        RenderSystem.clear(GL11.GL_STENCIL_BUFFER_BIT, Minecraft.ON_OSX);
        GL11.glEnable(GL11.GL_STENCIL_TEST);
        RenderSystem.stencilMask(bit);
        RenderSystem.stencilFunc(GL11.GL_ALWAYS, bit, bit);
        RenderSystem.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_REPLACE);
    }

    @Override
    public String boundStencil() {
        int type = GL30.glGetFramebufferAttachmentParameteri(GL30.GL_FRAMEBUFFER,
            GL30.GL_STENCIL_ATTACHMENT, GL30.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
        if (type == GL11.GL_TEXTURE) return "texture";
        if (type == GL30.GL_RENDERBUFFER) return "renderbuffer";
        return "none";
    }

    @Override
    public boolean shadersActive() {
        return IrisShaders.inUse();
    }

    @Override
    public String shaderPackName() {
        return IrisShaders.packName();
    }

    /** As in Dungeon Train: the cover is stencil and vanilla programs, which work with or without a pack. */
    @Override
    public boolean allowsHiddenBlocks() {
        return true;
    }
}
