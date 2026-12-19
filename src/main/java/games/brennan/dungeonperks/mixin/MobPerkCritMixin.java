package games.brennan.dungeonperks.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.effects.knight.KnightPerks;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Crits on an echo. A mob's hit never fires the player crit event, so the roll multiplies the same
 * number it does for a player: the attack damage, before enchantments add theirs.
 */
@Mixin(Mob.class)
public abstract class MobPerkCritMixin {

    @Unique
    private boolean dungeontrain$perkCrit;

    @ModifyExpressionValue(method = "doHurtTarget", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/Mob;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double dungeontrain$rollCrit(double damage) {
        dungeontrain$perkCrit = false;
        if (!((Object) this instanceof PlayerMobEntity echo)) return damage;
        int rank = EchoPerks.rank(echo, KnightPerks.CRITS);
        if (rank <= 0) return damage;
        float multiplier = KnightPerks.rollCritMultiplier(rank, echo.getRandom());
        dungeontrain$perkCrit = multiplier > 1f;
        return damage * multiplier;
    }

    @Inject(method = "doHurtTarget", at = @At("RETURN"))
    private void dungeontrain$showCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!dungeontrain$perkCrit) return;
        dungeontrain$perkCrit = false;
        if (cir.getReturnValueZ() && target.level() instanceof ServerLevel level) {
            level.getChunkSource().broadcastAndSend(target,
                new ClientboundAnimatePacket(target, ClientboundAnimatePacket.CRITICAL_HIT));
        }
    }
}
