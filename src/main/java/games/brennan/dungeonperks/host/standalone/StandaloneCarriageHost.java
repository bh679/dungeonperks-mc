package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.perks.host.CarriageHost;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** No carriages without Dungeon Train: perks that follow a player do it on plain ground. */
public final class StandaloneCarriageHost implements CarriageHost {

    /** How far round the player a free spot is looked for. */
    static final int SEARCH = 3;

    @Override
    public boolean isCarriage(SubLevel sub) {
        return false;
    }

    @Override
    public BlockState blockInPlot(LevelPlot plot, BlockPos local) {
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public boolean ridingDeck(ServerPlayer player) {
        return false;
    }

    @Override
    public boolean isCarried(Entity entity) {
        return false;
    }

    /** The nearest spot beside the player with room to stand and ground below; the player's own spot if none. */
    @Override
    public Vec3 landingAmong(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos at = player.blockPosition();
        for (int r = 1; r <= SEARCH; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    for (int dy = 1; dy >= -1; dy--) {
                        BlockPos p = at.offset(dx, dy, dz);
                        if (standable(level, p)) return Vec3.atBottomCenterOf(p);
                    }
                }
            }
        }
        return player.position();
    }

    @Override
    public void bringTo(Mob mob, ServerPlayer player) {
        Vec3 spot = landingAmong(player);
        if (mob.level() != player.level()) {
            mob.changeDimension(new net.minecraft.world.level.portal.DimensionTransition(player.serverLevel(), spot,
                Vec3.ZERO, mob.getYRot(), mob.getXRot(), net.minecraft.world.level.portal.DimensionTransition.DO_NOTHING));
            return;
        }
        mob.teleportTo(spot.x, spot.y, spot.z);
        mob.getNavigation().stop();
    }

    @Override
    public boolean isHiddenRoom(ServerLevel level, int x, double y) {
        return false;
    }

    static boolean standable(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty()
            && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
            && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP);
    }
}
