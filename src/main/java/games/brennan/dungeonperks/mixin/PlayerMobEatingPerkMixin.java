package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.effects.speedster.SpeedsterPerks;
import games.brennan.playermob.entity.PlayerMobEntity;
import games.brennan.playermob.entity.goal.EatFoodGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Eating Speed on an echo. PlayerMob eats on its own 32-tick timer, so the use-item event never fires. */
@Mixin(value = EatFoodGoal.class, remap = false)
public abstract class PlayerMobEatingPerkMixin {

    @Shadow(remap = false)
    @Final
    private PlayerMobEntity mob;

    @ModifyConstant(method = "tick", constant = @Constant(intValue = 32))
    private int dungeontrain$eatFaster(int ticks) {
        return SpeedsterPerks.eatTicks(ticks, EchoPerks.rank(mob, SpeedsterPerks.EATING_SPEED));
    }
}
