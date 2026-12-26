package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * An aura effect that is not one registered effect: it is chosen and levelled like any other,
 * but {@link #applier} decides what each target gets. {@code iconEffect} is the registered effect whose
 * icon its chip shows, {@code nameKey} its name {@code descKey} the extra tooltip line (or null)
 * and {@code descNumbers} the numbers that line takes.
 */
public record AuraCustomEffect(ResourceLocation iconEffect, String nameKey, String descKey, List<Double> descNumbers,
                               Applier applier) {

    public AuraCustomEffect {
        descNumbers = List.copyOf(descNumbers);
    }

    /** Gives the effect at {@code amplifier} to one target in range, once per aura tick. Server side only. */
    @FunctionalInterface
    public interface Applier {
        void apply(AuraDef def, LivingEntity owner, LivingEntity target, int amplifier);
    }
}
