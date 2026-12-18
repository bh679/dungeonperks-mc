package games.brennan.dungeonperks.host.standalone;

import com.mojang.serialization.MapCodec;
import games.brennan.dungeonperks.perks.block.ConstellationBlocks;
import games.brennan.dungeonperks.perks.block.ConstellationWindow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The cosmic carpet: walked through, mined like glass for nothing; no outline where perks are off. */
public class StandaloneConstellationWindowBlock extends Block implements ConstellationWindow {

    public static final MapCodec<StandaloneConstellationWindowBlock> CODEC = simpleCodec(StandaloneConstellationWindowBlock::new);

    private static final VoxelShape CARPET = Shapes.box(0, 0, 0, 1, ConstellationBlocks.WINDOW_HEIGHT, 1);

    public StandaloneConstellationWindowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ConstellationBlocks.active() ? CARPET : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }
}
