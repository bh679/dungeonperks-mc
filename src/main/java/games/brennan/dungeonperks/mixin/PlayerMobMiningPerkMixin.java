package games.brennan.dungeonperks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import games.brennan.dungeonperks.perks.effects.speedster.SpeedsterPerks;
import games.brennan.playermob.entity.PlayerMobEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Haste on an echo: it breaks blocks in less time, at both places PlayerMob times a break. */
@Mixin(targets = {
    "games.brennan.playermob.entity.goal.ReachDriver",
    "games.brennan.playermob.entity.goal.TrainRecoveryGoal"
}, remap = false)
public abstract class PlayerMobMiningPerkMixin {

    @Shadow(remap = false)
    @Final
    private PlayerMobEntity mob;

    @ModifyExpressionValue(method = {"mine", "breakTicksFor"}, at = @At(value = "INVOKE",
        target = "Lgames/brennan/playermob/entity/MiningMath;breakTicks(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)I"))
    private int dungeontrain$haste(int ticks) {
        return SpeedsterPerks.breakTicks(ticks, mob);
    }
}
