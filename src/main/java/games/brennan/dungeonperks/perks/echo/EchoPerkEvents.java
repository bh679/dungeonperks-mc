package games.brennan.dungeonperks.perks.echo;

import games.brennan.dungeonperks.perks.PerksMod;
import games.brennan.dungeonperks.perks.aura.AuraTicker;
import games.brennan.dungeonperks.perks.effects.lover.LoverPerkIds;
import games.brennan.dungeonperks.perks.effects.lover.PetHealthEffects;
import games.brennan.dungeonperks.perks.effects.speedster.SpeedsterEvents;
import games.brennan.dungeonperks.perks.effects.tank.TankArmourPerk;
import games.brennan.dungeonperks.perks.effects.tank.TankHealingPerk;
import games.brennan.dungeonperks.perks.tier1.AttributePerks;
import games.brennan.playermob.entity.PlayerMobEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Switches an echo's perks on when it enters a world, and runs the ones that work over time. The
 * one-off ones (Totem, Crits, kills, Looting, Save Ally) sit in their own handlers, shared with players.
 */
@EventBusSubscriber(modid = PerksMod.MOD_ID)
public final class EchoPerkEvents {

    /** Pets return beside their echo, just before it enters the world, so they are looked up from it. */
    private static final double PET_RANGE = 64.0;

    private EchoPerkEvents() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PlayerMobEntity mob)) return;
        if (!EchoPerks.of(mob).isEmpty()) refresh(mob);
    }

    /**
     * Sets every lasting bonus to the echo's ranks. Safe to repeat: hearts are healed only when the
     * maximum really rises. With perks off every rank reads 0, so this also takes the bonuses away.
     */
    public static void refresh(PlayerMobEntity mob) {
        AttributePerks.applyAll(mob);
        TankArmourPerk.apply(mob);
        int petRank = EchoPerks.rank(mob, LoverPerkIds.PET_HEALTH);
        for (LivingEntity pet : mob.level().getEntitiesOfClass(LivingEntity.class,
                mob.getBoundingBox().inflate(PET_RANGE),
                e -> e instanceof OwnableEntity o && mob.getUUID().equals(o.getOwnerUUID()))) {
            PetHealthEffects.apply(pet, petRank);
        }
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof PlayerMobEntity mob) || mob.level().isClientSide()) return;
        if (EchoPerks.of(mob).isEmpty() || !mob.isAlive()) return;
        TankHealingPerk.tickEcho(mob);
        SpeedsterEvents.tickSprintSpeed(mob);
        AuraTicker.tickEcho(mob);
    }
}
