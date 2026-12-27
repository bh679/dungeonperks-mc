package games.brennan.dungeonperks.client.constellation;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;

import java.util.List;

/**
 * Far land and water in front of the stars. Rays ({@link ConstellationOcclusion}) spread out with
 * distance and miss blocks between them, so past {@link #DISTANCE} the frame's own depth decides:
 * wherever a star's or a word's clearing meets anything drawn farther than that, it is marked hidden.
 * Open sky and clouds are left alone: the patch draws over those its own way.
 * Mobs, players and shots get their pixels back afterwards ({@link ConstellationMobs}).
 */
final class ConstellationFar {

    /**
     * Past this many blocks from the eye, depth fills in between the hidden blocks. Seen along a sea or a
     * roof at a low angle the rays already leave gaps about 20 blocks off.
     */
    static final float DISTANCE = 16f;

    private static final int SEGMENTS = 24;

    /** Where to clear, in patch radii: {@code discs} {@code {x, y, radius}}, {@code boxes} {@code {x0, y0, x1, y1}},
     *  {@code joins} convex outlines of {@code {x, y}} corners ({@link ConstellationJoins}). */
    record Shapes(List<float[]> discs, List<float[]> boxes, List<List<float[]>> joins) {
        boolean isEmpty() {
            return discs.isEmpty() && boxes.isEmpty() && joins.isEmpty();
        }
    }

    private ConstellationFar() {}

    /** The window depth (0 to 1) of something {@code blocks} straight ahead through {@code projection}. */
    static double windowDepth(Matrix4f projection, float blocks) {
        Vector4f clip = projection.transform(new Vector4f(0f, 0f, -blocks, 1f));
        return Math.clamp((clip.z / clip.w + 1.0) / 2.0, 0.0, 1.0);
    }

    /** A label {@code {x0, y0, x1, y1}} in GUI px, {@code padding} px wider each way, in patch radii. */
    static float[] box(float[] label, float padding, float[] square) {
        return new float[] {(label[0] - padding - square[0]) / square[2], -(label[1] - padding - square[1]) / square[2],
            (label[2] + padding - square[0]) / square[2], -(label[3] + padding - square[1]) / square[2]};
    }

    /** Is all of {@code box} within {@code reach} radii of the patch's centre? */
    static boolean within(float[] box, float reach) {
        float x = Math.max(Math.abs(box[0]), Math.abs(box[2])), y = Math.max(Math.abs(box[1]), Math.abs(box[3]));
        return x * x + y * y <= reach * reach;
    }

    /**
     * Stamp {@code bit} over {@code shapes} wherever the frame holds something past {@link #DISTANCE}.
     * The stencil test is on and writes only {@code bit}, cleared; depth writes are off. The depth range
     * is back to normal when it returns; the stencil function is the caller's to set again.
     */
    static void mark(Matrix4f view, Matrix4f projection, Shapes shapes, int bit) {
        if (shapes.isEmpty()) return;
        RenderSystem.colorMask(false, false, false, false);
        try {
            // Farther than that, sky included, clouds not.
            double depth = windowDepth(projection, DISTANCE);
            GL11.glDepthRange(depth, depth);
            RenderSystem.depthFunc(GL11.GL_LESS);
            // the cloud bit only means something on a frame that stamped it
            int clouds = ConstellationClouds.markedThisFrame() ? ConstellationClouds.BIT : 0;
            RenderSystem.stencilFunc(GL11.GL_EQUAL, bit, clouds);
            draw(view, shapes);
            // The sky again: depth still at the far plane.
            GL11.glDepthRange(1.0, 1.0);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.stencilFunc(GL11.GL_ALWAYS, 0, bit);
            draw(view, shapes);
        } finally {
            GL11.glDepthRange(0.0, 1.0);
            RenderSystem.colorMask(true, true, true, true);
        }
    }

    static void draw(Matrix4f view, Shapes shapes) {
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionShader);
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        Vector3f at = new Vector3f();
        for (float[] d : shapes.discs()) {
            for (int s = 0; s < SEGMENTS; s++) {
                vertex(bb, view, d[0], d[1], at);
                rim(bb, view, d, s, at);
                rim(bb, view, d, s + 1, at);
            }
        }
        for (float[] b : shapes.boxes()) {
            vertex(bb, view, b[0], b[1], at);
            vertex(bb, view, b[2], b[1], at);
            vertex(bb, view, b[2], b[3], at);
            vertex(bb, view, b[0], b[1], at);
            vertex(bb, view, b[2], b[3], at);
            vertex(bb, view, b[0], b[3], at);
        }
        for (List<float[]> join : shapes.joins()) {
            for (int i = 2; i < join.size(); i++) {
                for (float[] p : List.of(join.getFirst(), join.get(i - 1), join.get(i))) vertex(bb, view, p[0], p[1], at);
            }
        }
        MeshData mesh = bb.build();
        if (mesh != null) BufferUploader.drawWithShader(mesh);
        RenderSystem.enableCull();
    }

    private static void rim(BufferBuilder bb, Matrix4f view, float[] disc, int segment, Vector3f at) {
        double angle = 2 * Math.PI * segment / SEGMENTS;
        vertex(bb, view, disc[0] + disc[2] * (float) Math.cos(angle), disc[1] + disc[2] * (float) Math.sin(angle), at);
    }

    private static void vertex(BufferBuilder bb, Matrix4f view, float x, float y, Vector3f at) {
        ConstellationGeometry.point(x, y, at);
        bb.addVertex(view, at.x, at.y, at.z);
    }
}
