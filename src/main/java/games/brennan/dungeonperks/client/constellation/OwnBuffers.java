package games.brennan.dungeonperks.client.constellation;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.LinkedHashMap;

/**
 * A buffer source where every render type has a buffer of its own, so opening one never closes another.
 *
 * <p>An enchanted item writes its shimmer and itself together; on one shared buffer that ends in "Not
 * building!". Vanilla lists the shimmers as fixed buffers, but a list can't be enough here: under a
 * shader pack Iris hands over its own wrapped copy of each type, which equals none of vanilla's.</p>
 */
final class OwnBuffers extends MultiBufferSource.BufferSource {

    /** Past this many types (a mod making new ones as it goes) the buffers are freed after a draw. */
    static final int MOST_TYPES = 256;
    private static final int SPARE_BYTES = 256;

    OwnBuffers() {
        super(new ByteBufferBuilder(SPARE_BYTES), new LinkedHashMap<>());
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        fixedBuffers.computeIfAbsent(type, t -> new ByteBufferBuilder(t.bufferSize()));
        return super.getBuffer(type);
    }

    @Override
    public void endBatch() {
        super.endBatch();
        if (fixedBuffers.size() <= MOST_TYPES) return;
        fixedBuffers.values().forEach(ByteBufferBuilder::close);
        fixedBuffers.clear();
    }

    int types() {
        return fixedBuffers.size();
    }
}
