package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.client.enginestar.EngineStarIndex;
import games.brennan.dungeonperks.perks.EngineStarPlacement;
import games.brennan.dungeonperks.perks.block.OwnedStar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Who an Engine Star belongs to; a star its owner no longer owns goes by itself (same as the host's). */
public class StandaloneEngineStarBlockEntity extends BlockEntity implements OwnedStar {

    static final int CHECK_TICKS = 40;
    private static final String OWNER = "owner";

    private UUID owner;

    public StandaloneEngineStarBlockEntity(BlockPos pos, BlockState state) {
        super(StandaloneBlocks.ENGINE_STAR_ENTITY.get(), pos, state);
    }

    @Override
    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, StandaloneEngineStarBlockEntity be) {
        if (!(level instanceof ServerLevel server) || (level.getGameTime() + pos.hashCode()) % CHECK_TICKS != 0) return;
        ServerPlayer player = be.owner == null ? null : server.getServer().getPlayerList().getPlayer(be.owner);
        if (player != null && EngineStarPlacement.ownsStar(player, server, pos)) return;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID(OWNER, owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID(OWNER) ? tag.getUUID(OWNER) : null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide) EngineStarIndex.add(worldPosition);
    }

    @Override
    public void setRemoved() {
        if (level != null && level.isClientSide) EngineStarIndex.remove(worldPosition);
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (level != null && level.isClientSide) EngineStarIndex.remove(worldPosition);
        super.onChunkUnloaded();
    }
}
