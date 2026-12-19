package games.brennan.dungeonperks.perks.effects.tank;

import net.minecraft.world.entity.LivingEntity;
import games.brennan.dungeonperks.perks.echo.EchoPerks;
import games.brennan.dungeonperks.perks.PerkAttributeModifiers;
import games.brennan.dungeonperks.perks.PerkEffect;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Tank Armour: a permanent {@code ARMOR} modifier of {@link TankPerks#armourBonus}, set when the rank
 * changes and again when the player entity is fresh (login, respawn, dimension change).
 */
public final class TankArmourPerk implements PerkEffect {

    @Override
    public void onRankChanged(ServerPlayer player, String perkId, int oldRank, int newRank) {
        if (TankPerks.ARMOUR.equals(perkId)) apply(player, newRank);
    }

    @Override
    public void onPlayerReady(ServerPlayer player) {
        apply(player);
    }

    /** Sets the bonus to the rank {@code entity}, a player or an echo, holds now. */
    public static void apply(LivingEntity entity) {
        apply(entity, EchoPerks.rank(entity, TankPerks.ARMOUR));
    }

    private static void apply(LivingEntity player, int rank) {
        PerkAttributeModifiers.apply(player, Attributes.ARMOR, TankPerks.ARMOUR,
            TankPerks.armourBonus(rank), AttributeModifier.Operation.ADD_VALUE);
    }
}
