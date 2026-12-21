package games.brennan.dungeonperks.perks;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Shared helper for attribute-based perks: one permanent modifier per (perk, attribute), keyed
 * by {@code dungeontrain:perk/<id>}, replaced whenever the rank changes and removed at rank 0.
 * Permanent modifiers persist with the entity, so {@link PerkEffect#onPlayerReady} re-applying
 * them is idempotent (the old one is removed first).
 */
public final class PerkAttributeModifiers {

    private PerkAttributeModifiers() {}

    public static ResourceLocation idFor(String perkId) {
        return ResourceLocation.fromNamespaceAndPath(PerksMod.NAMESPACE, "perk/" + perkId);
    }

    /**
     * Set the perk's modifier on {@code attribute} to {@code amount}; {@code amount == 0} removes
     * it. Returns true when the attribute exists on the entity.
     */
    public static boolean apply(LivingEntity entity, Holder<Attribute> attribute, String perkId,
                                double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return false;
        replace(instance, perkId, amount, operation);
        return true;
    }

    /** Puts the perk's modifier in place of the one it had, so setting it again never stacks; 0 leaves none. */
    public static void replace(AttributeInstance instance, String perkId, double amount,
                               AttributeModifier.Operation operation) {
        ResourceLocation id = idFor(perkId);
        instance.removeModifier(id);
        if (amount != 0.0) {
            instance.addPermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    /**
     * {@link #apply} for max health, keeping the share of health the entity has: one at half health
     * stays at half.
     */
    public static void applyMaxHealth(LivingEntity entity, String perkId, double amount,
                                      AttributeModifier.Operation operation) {
        float before = entity.getMaxHealth();
        float health = entity.getHealth();
        apply(entity, Attributes.MAX_HEALTH, perkId, amount, operation);
        float after = entity.getMaxHealth();
        if (after != before) entity.setHealth(rescaledHealth(health, before, after));
    }

    /** Health after max health goes from {@code before} to {@code after}: the same share of it, and never dead. */
    static float rescaledHealth(float health, float before, float after) {
        float fraction = before > 0f ? health / before : 1f;
        return Math.min(after, Math.max(Float.MIN_VALUE, fraction * after));
    }

    public static void remove(LivingEntity entity, Holder<Attribute> attribute, String perkId) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) instance.removeModifier(idFor(perkId));
    }
}
