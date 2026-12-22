package games.brennan.dungeonperks.perks.aura;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One aura perk: which effects it can draw ({@code firstPool} for the first draw, {@code pool} for the
 * rest), which ignore levels, its ladder, how long each application lasts and when it is topped up, and
 * who it lands on. {@code langGroup} picks the chip lines, {@code gui.dungeontrain.perks.aura.<group>.*}
 * (hint, new, all_new, all, level), and {@code chipColour} the chip border.
 *
 * <p>{@code custom} holds the pool's effects that are not registered effects ({@link AuraCustomEffect}),
 * and {@code aliases} maps ids an older version drew onto the ones that replaced them, so a life saved
 * before a pool changed reads as the new pool ({@link AuraDraws#normalized}).</p>
 */
public record AuraDef(String perkId, List<ResourceLocation> pool, List<ResourceLocation> firstPool,
                      Set<ResourceLocation> noLevels, AuraLadder ladder, int durationTicks, int topUpTicks,
                      boolean particles, Targets targets, String langGroup, int chipColour,
                      Map<ResourceLocation, AuraCustomEffect> custom, Map<ResourceLocation, ResourceLocation> aliases) {

    /** Who an aura's owner (a player or an echo) can give its effects to. Server side only. */
    @FunctionalInterface
    public interface Targets {
        boolean test(LivingEntity owner, LivingEntity entity);
    }

    public AuraDef {
        pool = List.copyOf(pool);
        firstPool = List.copyOf(firstPool);
        noLevels = Set.copyOf(noLevels);
        custom = Map.copyOf(custom);
        aliases = Map.copyOf(aliases);
    }

    /** An aura whose effects are all registered effects, with no older ids to read. */
    public AuraDef(String perkId, List<ResourceLocation> pool, List<ResourceLocation> firstPool,
                   Set<ResourceLocation> noLevels, AuraLadder ladder, int durationTicks, int topUpTicks,
                   boolean particles, Targets targets, String langGroup, int chipColour) {
        this(perkId, pool, firstPool, noLevels, ladder, durationTicks, topUpTicks, particles, targets, langGroup,
            chipColour, Map.of(), Map.of());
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

    /** Effects the first draw may be: {@code firstPool} when set, else the whole pool. */
    public List<ResourceLocation> firstCandidates() {
        return firstPool.isEmpty() ? pool : firstPool;
    }
}
