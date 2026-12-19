package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.echo.EchoPerkEvents;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.echo.EchoPerksHolder;
import games.brennan.dungeonperks.perks.echo.EchoPerksNbt;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Carries an echo's {@link EchoPerks} in the PlayerMob's own save data. Every way PlayerMob builds an
 * echo (train spawn, friend echo, spawn egg, summon) and every chunk save goes through these two methods.
 */
@Mixin(PlayerMobEntity.class)
public abstract class PlayerMobPerksMixin implements EchoPerksHolder {

    @Unique
    private EchoPerks dungeontrain$perks = EchoPerks.EMPTY;

    @Override
    public EchoPerks dungeontrain$echoPerks() {
        // null while the superclass constructor runs, before this field is set
        return dungeontrain$perks == null ? EchoPerks.EMPTY : dungeontrain$perks;
    }

    @Override
    public void dungeontrain$setEchoPerks(EchoPerks perks) {
        dungeontrain$perks = perks;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void dungeontrain$savePerks(CompoundTag tag, CallbackInfo ci) {
        EchoPerksNbt.write(tag, dungeontrain$echoPerks());
    }

    /** A tag without perks leaves them alone: an egg or command may merge in only some of the data. */
    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void dungeontrain$loadPerks(CompoundTag tag, CallbackInfo ci) {
        if (!EchoPerksNbt.isIn(tag)) return;
        dungeontrain$setEchoPerks(EchoPerksNbt.read(tag));
        PlayerMobEntity self = (PlayerMobEntity) (Object) this;
        // Already in the world (a summon command applies its data late), so the join event has passed.
        if (self.isAddedToLevel() && !self.level().isClientSide()) EchoPerkEvents.refresh(self);
    }
}
