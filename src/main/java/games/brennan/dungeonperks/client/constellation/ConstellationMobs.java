package games.brennan.dungeonperks.client.constellation;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.mixin.client.LevelRendererEntityInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.common.util.TriState;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;

/**
 * Keeps far mobs, players and shots in front of the constellation. {@link ConstellationFar} hides
 * everything past {@link ConstellationFar#DISTANCE} blocks in a star's way by depth alone, which can't
 * tell a ghast from a hill. So they are drawn once more, writing no colour, only to take that mark off
 * the pixels they show on, and to keep the tear's line off them: it would cover one that small.
 * Paintings, frames, stands and boats go with the land they are on.
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID, value = Dist.CLIENT)
final class ConstellationMobs {

    /** At most this many a frame, nearest first. */
    static final int MOST = 64;
    /** The clearing round the outermost stars and words reaches a little past the patch. */
    private static final double SPARE = 1.25;
    private static final int BUFFER_BYTES = 1536;

    /** Something that may be in the way: where it is from the eye, and how far it reaches from there. */
    record Candidate<T>(T thing, Vec3 from, double size) {}

    private static MultiBufferSource.BufferSource buffers;
    private static boolean marking;

    private ConstellationMobs() {}

    /** Can {@code entity} matter to the player from afar? */
    static boolean matters(Entity entity) {
        return entity instanceof Projectile || entity instanceof LivingEntity && !(entity instanceof ArmorStand);
    }

    /**
     * Which of {@code all} reach past {@link ConstellationFar#DISTANCE} and into the cone of
     * {@code halfAngle} radians round {@code forward} (a unit vector): the {@link #MOST} nearest.
     */
    static <T> List<T> pick(List<Candidate<T>> all, Vector3f forward, double halfAngle) {
        return all.stream()
            .filter(c -> inTheWay(c, forward, halfAngle))
            .sorted(Comparator.comparingDouble(c -> c.from().lengthSqr()))
            .limit(MOST)
            .map(Candidate::thing)
            .toList();
    }

    private static boolean inTheWay(Candidate<?> c, Vector3f forward, double halfAngle) {
        double far = c.from().length();
        if (far + c.size() <= ConstellationFar.DISTANCE) return false; // depth never hides it
        if (far <= c.size()) return true;
        double cos = c.from().dot(new Vec3(forward)) / far;
        return Math.acos(Math.clamp(cos, -1.0, 1.0)) <= halfAngle + Math.asin(c.size() / far);
    }

    /**
     * Take {@code hidden} off every pixel a far mob shows on, and put {@code shown} there and nowhere
     * else. Inside a mark pass (stencil test on, writing only {@code hidden}) with an identity model view,
     * which it leaves as it found; depth writes off, colour on and the stencil function the caller's to
     * set again.
     *
     * @param reach how much of the patch is open, in its radii
     */
    static void unmark(Matrix4f view, Vec3 cam, float partialTick, int hidden, int shown, float reach) {
        clear(shown);
        RenderSystem.stencilMask(hidden);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        List<Entity> mobs = pick(candidates(mc, cam), ConstellationGeometry.forward(), halfAngle(reach));
        if (mobs.isEmpty()) return;
        if (buffers == null) buffers = newBuffers();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        LevelRendererEntityInvoker level = (LevelRendererEntityInvoker) mc.levelRenderer;
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(view); // exactly the level's, or the depths would not meet
        RenderSystem.applyModelViewMatrix();
        RenderSystem.colorMask(false, false, false, false);
        RenderSystem.stencilMask(hidden | shown);
        RenderSystem.stencilFunc(GL11.GL_ALWAYS, shown, hidden | shown);
        dispatcher.setRenderShadow(false); // its shadow lies on the land
        marking = true;
        try {
            PoseStack pose = new PoseStack();
            for (Entity mob : mobs) {
                level.dungeontrain$renderEntity(mob, cam.x, cam.y, cam.z,
                    mc.getTimer().getGameTimeDeltaPartialTick(!mc.level.tickRateManager().isEntityFrozen(mob)), pose, buffers);
            }
            buffers.endBatch();
        } finally {
            marking = false;
            dispatcher.setRenderShadow(mc.options.entityShadows().get());
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.stencilMask(hidden);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(false);
        }
    }

    /**
     * One buffer for everything but the enchantment shimmers, which get their own as in vanilla's
     * {@code RenderBuffers}: an enchanted item writes its shimmer and itself together, and on one buffer
     * opening the second closes the first ("Not building!").
     */
    static MultiBufferSource.BufferSource newBuffers() {
        SequencedMap<RenderType, ByteBufferBuilder> shimmers = new LinkedHashMap<>();
        for (RenderType type : List.of(RenderType.armorEntityGlint(), RenderType.glint(), RenderType.glintTranslucent(),
                RenderType.entityGlint(), RenderType.entityGlintDirect())) {
            shimmers.put(type, new ByteBufferBuilder(type.bufferSize()));
        }
        return MultiBufferSource.immediateWithBuffers(shimmers, new ByteBufferBuilder(BUFFER_BYTES));
    }

    /** Clear {@code bit} over the whole frame, leaving every other bit as it was. */
    static void clear(int bit) {
        RenderSystem.stencilMask(bit);
        GL11.glClearStencil(0);
        GL11.glClear(GL11.GL_STENCIL_BUFFER_BIT);
    }

    private static List<Candidate<Entity>> candidates(Minecraft mc, Vec3 cam) {
        Frustum frustum = mc.levelRenderer.getFrustum();
        Entity eye = mc.gameRenderer.getMainCamera().getEntity();
        List<Candidate<Entity>> out = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == eye || !matters(e)) continue;
            if (!mc.getEntityRenderDispatcher().shouldRender(e, frustum, cam.x, cam.y, cam.z)) continue;
            out.add(new Candidate<>(e, e.getBoundingBox().getCenter().subtract(cam), e.getBoundingBox().getSize() * SPARE));
        }
        return out;
    }

    private static double halfAngle(float reach) {
        return Math.atan(Math.min(1f, reach) * SPARE * ConstellationGeometry.radius() / ConstellationGeometry.DISTANCE);
    }

    /** A name is drawn through walls: its box would take the mark off the land behind it. */
    @SubscribeEvent
    public static void onNameTag(RenderNameTagEvent event) {
        if (marking) event.setCanRender(TriState.FALSE);
    }
}
