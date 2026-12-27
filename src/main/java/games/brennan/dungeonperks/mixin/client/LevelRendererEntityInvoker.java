package games.brennan.dungeonperks.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * The level's own way of drawing one entity, so drawing it a second time lands on the same pixels: what
 * other mods change about it (Sable's carriages) holds for both. See {@code ConstellationMobs}.
 */
@Mixin(LevelRenderer.class)
public interface LevelRendererEntityInvoker {

    @Invoker("renderEntity")
    void dungeontrain$renderEntity(Entity entity, double camX, double camY, double camZ, float partialTick,
                                   PoseStack poseStack, MultiBufferSource buffers);
}
