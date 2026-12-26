package games.brennan.dungeonperks.client.constellation;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/**
 * Fabulous graphics keep water and other see-through blocks in a layer of their own, laid over the
 * frame after the sky has drawn, which would tint the stars. So the layer is cleared where the sky is.
 */
final class ConstellationFabulous {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static int framebuffer;
    private static boolean broken;

    private ConstellationFabulous() {}

    /** See-through blocks have their own layer this frame. */
    static boolean active() {
        return Minecraft.getInstance().levelRenderer.getTranslucentTarget() != null;
    }

    /**
     * Fade the layer out by {@code alpha} where the frame's stencil holds {@code bit}, and over
     * {@code shapes} wherever the layer is past {@link ConstellationFar#DISTANCE} (far water with only
     * sky behind it marks nothing). Back on the frame when it returns, blending off, stencil test off.
     */
    static void clear(Matrix4f view, Matrix4f projection, ConstellationFar.Shapes shapes, int bit, float alpha) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget layer = mc.levelRenderer.getTranslucentTarget();
        RenderTarget main = mc.getMainRenderTarget();
        if (layer == null || alpha <= 0f) return;
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.setShaderColor(0f, 0f, 0f, alpha);
        try {
            if (attach(layer, main)) {
                GL11.glEnable(GL11.GL_STENCIL_TEST);
                RenderSystem.stencilMask(0x00);
                RenderSystem.stencilFunc(GL11.GL_EQUAL, bit, bit);
                RenderSystem.stencilOp(GL11.GL_KEEP, GL11.GL_KEEP, GL11.GL_KEEP);
                RenderSystem.depthFunc(GL11.GL_ALWAYS);
                ConstellationTearMask.fullScreen(GameRenderer::getPositionShader);
            }
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            if (!shapes.isEmpty()) {
                layer.bindWrite(false);
                double depth = ConstellationFar.windowDepth(projection, ConstellationFar.DISTANCE);
                GL11.glDepthRange(depth, depth);
                RenderSystem.depthFunc(GL11.GL_LESS);
                ConstellationFar.draw(view, shapes);
            }
        } finally {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.stencilMask(0xFF);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            GL11.glDisable(GL11.GL_STENCIL_TEST);
            GL11.glDepthRange(0.0, 1.0);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            main.bindWrite(true);
        }
    }

    /** Bind a framebuffer of the layer's colour with the frame's own depth and stencil. */
    private static boolean attach(RenderTarget layer, RenderTarget main) {
        if (broken || !main.isStencilEnabled()) return false;
        if (framebuffer == 0) framebuffer = GL30.glGenFramebuffers();
        ConstellationTearMask.bindFramebuffer(framebuffer);
        // every time: both targets remake their textures on resize
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
            layer.getColorTextureId(), 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_STENCIL_ATTACHMENT, GL11.GL_TEXTURE_2D,
            main.getDepthTextureId(), 0);
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        if (status == GL30.GL_FRAMEBUFFER_COMPLETE) return true;
        LOGGER.warn("[DungeonTrain] sky can't clear the see-through layer ({})", Integer.toHexString(status));
        broken = true; // don't try again every frame
        return false;
    }

    /** Let the framebuffer go: the patch has closed, or the world is left. */
    static void release() {
        if (framebuffer != 0) GL30.glDeleteFramebuffers(framebuffer);
        framebuffer = 0;
    }
}
