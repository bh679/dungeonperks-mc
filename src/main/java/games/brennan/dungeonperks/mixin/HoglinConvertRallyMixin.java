package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.effects.warlock.ConvertMobEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.hoglin.HoglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A hoglin that hits something sends every hoglin it sees after it. Vanilla hoglins never fight each
 * other, but a converted one does, and its victim, told to attack itself, would stand still hitting itself.
 */
@Mixin(HoglinAi.class)
public abstract class HoglinConvertRallyMixin {

    @Inject(method = "broadcastAttackTarget", at = @At("HEAD"), cancellable = true)
    private static void dungeontrain$convertsDontRallyAgainstHoglins(Hoglin hoglin, LivingEntity target, CallbackInfo ci) {
        if (target instanceof Hoglin && ConvertMobEvents.isConverted(hoglin)) ci.cancel();
    }
}
