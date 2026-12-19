package games.brennan.dungeonperks.mixin;

import com.mojang.logging.LogUtils;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.echo.EchoPerksNbt;
import games.brennan.playermob.player.PlayerLifeRecord;
import games.brennan.playermob.player.PlayerReincarnation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the dying player's active perks to the life PlayerMob stores for their echo. PlayerMob takes it
 * at the head of {@code die()}, while the points are still there.
 */
@Mixin(PlayerReincarnation.class)
public abstract class PlayerReincarnationPerksMixin {

    @Unique
    private static final Logger dungeontrain$LOGGER = LogUtils.getLogger();

    @Inject(method = "buildSnapshot", at = @At("RETURN"))
    private static void dungeontrain$addPerks(ServerLevel level, ServerPlayer player, PlayerLifeRecord record,
                                              CallbackInfoReturnable<CompoundTag> cir) {
        try {
            EchoPerksNbt.write(cir.getReturnValue(), EchoPerks.capture(player));
        } catch (RuntimeException e) {
            // an echo without perks beats no echo at all
            dungeontrain$LOGGER.error("[DungeonTrain] Could not save perks on the echo of {}", player.getScoreboardName(), e);
        }
    }
}
