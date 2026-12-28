package games.brennan.dungeonperks.client.constellation;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Opening one render type must never close another: an enchanted item writes to two at once. */
class OwnBuffersTest {

    /** Stands in for Iris's wrapped copy of a type: same drawing, equal to nothing in vanilla. */
    private static RenderType wrapped(RenderType type) {
        return new RenderType("wrapped", type.format(), type.mode(), type.bufferSize(), false, false, () -> {}, () -> {}) {};
    }

    private static void bothStayOpen(RenderType shimmer, RenderType item) {
        OwnBuffers buffers = new OwnBuffers();
        VertexConsumer first = buffers.getBuffer(shimmer);
        VertexConsumer second = buffers.getBuffer(item);
        assertDoesNotThrow(() -> first.addVertex(0f, 0f, 0f), shimmer::toString);
        assertDoesNotThrow(() -> second.addVertex(0f, 0f, 0f), item::toString);
    }

    @Test
    void aShimmerAndItsItemStayOpenTogether() {
        for (RenderType shimmer : List.of(RenderType.armorEntityGlint(), RenderType.glint(), RenderType.glintTranslucent(),
                RenderType.entityGlint(), RenderType.entityGlintDirect())) {
            bothStayOpen(shimmer, RenderType.lines());
        }
    }

    @Test
    void soDoTheCopiesAShaderPackDrawsWith() {
        bothStayOpen(wrapped(RenderType.glint()), wrapped(RenderType.lines()));
    }

    @Test
    void aTypeAskedForAgainKeepsItsBuffer() {
        OwnBuffers buffers = new OwnBuffers();
        VertexConsumer first = buffers.getBuffer(RenderType.glint());
        buffers.getBuffer(RenderType.lines());
        assertSame(first, buffers.getBuffer(RenderType.glint()));
        assertEquals(2, buffers.types());
    }

    @Test
    void tooManyTypesAreFreedAfterADraw() {
        OwnBuffers buffers = new OwnBuffers();
        for (int i = 0; i <= OwnBuffers.MOST_TYPES; i++) {
            buffers.getBuffer(new RenderType("t" + i, DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 64, false, false,
                () -> {}, () -> {}) {});
        }
        buffers.endBatch();
        assertEquals(0, buffers.types());
        assertDoesNotThrow(() -> buffers.getBuffer(RenderType.glint()).addVertex(0f, 0f, 0f));
    }
}
