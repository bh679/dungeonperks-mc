package games.brennan.dungeonperks.mixin;

import games.brennan.dungeonperks.perks.effects.warlock.ConvertMobEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.breeze.Breeze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A breeze only attacks players and iron golems. A converted one may also attack the enemy it was sent
 * at; only that kind of mob, so it doesn't pick fights with animals and villagers by itself.
 */
@Mixin(Breeze.class)
public abstract class BreezeConvertTargetMixin {

    @Inject(method = "canAttackType", at = @At("HEAD"), cancellable = true)
    private void dungeontrain$convertedFightsMonsters(EntityType<?> type, CallbackInfoReturnable<Boolean> cir) {
        Breeze self = (Breeze) (Object) this;
        if (self.level().isClientSide || !ConvertMobEvents.isConverted(self)) return;
        if (self.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).filter(t -> t.getType() == type).isPresent()) {
            cir.setReturnValue(true);
        }
    }
}
