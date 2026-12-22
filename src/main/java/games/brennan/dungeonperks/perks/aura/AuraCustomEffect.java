package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * An aura effect that is not one registered effect: it is drawn, levelled and switched like any other,
 * but {@link #applier} decides what each target gets. {@code iconEffect} is the registered effect whose
 * icon its chip shows, {@code nameKey} its name and {@code descKey} the extra tooltip line (or null).
 */
public record AuraCustomEffect(ResourceLocation iconEffect, String nameKey, String descKey, Applier applier) {

    /** Gives the effect at {@code amplifier} to one target in range, once per aura tick. Server side only. */
    @FunctionalInterface
    public interface Applier {
        void apply(AuraDef def, LivingEntity owner, LivingEntity target, int amplifier);
    }
}
