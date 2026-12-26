package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One aura perk: the effects its player can choose from ({@code pool}, in the order its card shows them), the
 * one that is on before they choose ({@code start}), the order level rounds go round ({@code levelOrder}; the
 * rest never gain levels), its ladder, how long each application lasts and when it is topped up, and who it
 * lands on. {@code langGroup} picks the chip lines, {@code gui.dungeontrain.perks.aura.<group>.*}
 * (hint, new, all_new, all, level).
 *
 * <p>{@code custom} holds the pool's effects that are not registered effects ({@link AuraCustomEffect}),
 * and {@code aliases} maps ids an older version used onto the ones that replaced them, so a life saved
 * before a pool changed reads as the new pool ({@link AuraPicks#of}). {@code rangeBonus} holds the blocks an
 * effect reaches past its place on the ladder ({@link #range}).</p>
 */
public record AuraDef(String perkId, List<ResourceLocation> pool, ResourceLocation start,
                      List<ResourceLocation> levelOrder, AuraLadder ladder, int durationTicks, int topUpTicks,
                      boolean particles, Targets targets, String langGroup,
                      Map<ResourceLocation, AuraCustomEffect> custom, Map<ResourceLocation, ResourceLocation> aliases,
                      Map<ResourceLocation, Integer> rangeBonus) {

    /** Who an aura's owner (a player or an echo) can give its effects to. Server side only. */
    @FunctionalInterface
    public interface Targets {
        boolean test(LivingEntity owner, LivingEntity entity);
    }

    public AuraDef {
        pool = List.copyOf(pool);
        levelOrder = List.copyOf(levelOrder);
        custom = Map.copyOf(custom);
        aliases = Map.copyOf(aliases);
        rangeBonus = Map.copyOf(rangeBonus);
    }

    /** An aura whose effects are all registered effects, with no older ids to read and no range of their own. */
    public AuraDef(String perkId, List<ResourceLocation> pool, ResourceLocation start,
                   List<ResourceLocation> levelOrder, AuraLadder ladder, int durationTicks, int topUpTicks,
                   boolean particles, Targets targets, String langGroup) {
        this(perkId, pool, start, levelOrder, ladder, durationTicks, topUpTicks, particles, targets, langGroup,
            Map.of(), Map.of(), Map.of());
    }

    /** The registered effect whose icon {@code id} shows: its own, or a custom effect's stand-in. */
    public ResourceLocation iconOf(ResourceLocation id) {
        AuraCustomEffect c = custom.get(id);
        return c == null ? id : c.iconEffect();
    }

    /** {@code off} with every older id read as its replacement. */
    public Set<ResourceLocation> normalizedOff(Set<ResourceLocation> off) {
        if (aliases.isEmpty() || off.stream().noneMatch(aliases::containsKey)) return off;
        java.util.HashSet<ResourceLocation> out = new java.util.HashSet<>();
        for (ResourceLocation id : off) out.add(aliases.getOrDefault(id, id));
        return Set.copyOf(out);
    }

    /**
     * {@code id}'s level (1 = I) after {@code rounds} level rounds. Each round raises the next effect in
     * {@code levelOrder}, on or off, so switching effects never moves levels from one to another.
     */
    public int level(ResourceLocation id, int rounds) {
        int at = levelOrder.indexOf(id), n = levelOrder.size();
        return at < 0 ? 1 : 1 + (rounds + n - 1 - at) / n;
    }

    /** Blocks {@code id} reaches as the {@code index}th pick: the ladder's range and its own bonus, or 0 past the ladder's end. */
    public int range(ResourceLocation id, AuraLadder.Shape shape, int index) {
        int range = shape.range(index);
        return range <= 0 ? 0 : range + rangeBonus.getOrDefault(id, 0);
    }

    /** The level the round after {@code rounds} raises its effect to. */
    public int nextLevel(int rounds) {
        return levelOrder.isEmpty() ? 1 : rounds / levelOrder.size() + 2;
    }
}
