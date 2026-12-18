package games.brennan.dungeonperks.host.standalone;

import com.mojang.serialization.MapCodec;
import games.brennan.dungeonperks.perks.block.PerkBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Engine Star a cosmic apple puts at the player's feet: a thin plate, walked through, mined like glass. */
public class StandaloneEngineStarBlock extends Block implements EntityBlock {

    public static final MapCodec<StandaloneEngineStarBlock> CODEC = simpleCodec(StandaloneEngineStarBlock::new);

    private static final VoxelShape PLATE = Shapes.box(0, 0, 0, 1, PerkBlocks.STAR_HEIGHT, 1);

    public StandaloneEngineStarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return PLATE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StandaloneEngineStarBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != StandaloneBlocks.ENGINE_STAR_ENTITY.get()) return null;
        return (l, pos, st, be) -> StandaloneEngineStarBlockEntity.serverTick(l, pos, (StandaloneEngineStarBlockEntity) be);
    }
}
