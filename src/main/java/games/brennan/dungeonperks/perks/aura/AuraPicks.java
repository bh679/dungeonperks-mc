package games.brennan.dungeonperks.perks.aura;

import com.mojang.serialization.Codec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which effects a player has on, per aura perk id, longest on first (Brennan, 2026-12-23: chosen, not drawn).
 * The points decide how many of them work at once ({@link AuraLadder.Shape#count}): the first that many are
 * on, and any past that wait for more points. An aura that is missing has never been picked for; an empty
 * list means everything was switched off. Immutable; every change is a copy.
 */
public record AuraPicks(Map<String, List<ResourceLocation>> byAura) {

    public static final AuraPicks EMPTY = new AuraPicks(Map.of());

    public static final Codec<AuraPicks> CODEC = Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC.listOf())
        .xmap(AuraPicks::new, AuraPicks::byAura);

    public AuraPicks {
        Map<String, List<ResourceLocation>> copy = new HashMap<>();
        byAura.forEach((id, picks) -> copy.put(id, List.copyOf(picks)));
        byAura = Map.copyOf(copy);
    }

    public boolean isEmpty() {
        return byAura.isEmpty();
    }

    public AuraPicks with(String auraId, List<ResourceLocation> picks) {
        Map<String, List<ResourceLocation>> next = new HashMap<>(byAura);
        next.put(auraId, picks);
        return new AuraPicks(next);
    }

    /**
     * The picks {@code def} works from: the player's own; before any, what an older version drew this life less
     * what was switched off; with neither, the effect the aura starts with. Only effects it really has.
     */
    public List<ResourceLocation> of(AuraDef def, AuraState.Draws draws, AuraState.Toggles toggles) {
        List<ResourceLocation> own = byAura.get(def.perkId());
        if (own != null) return known(def, own);
        List<ResourceLocation> drawn = known(def, draws.of(def.perkId()).effects());
        if (drawn.isEmpty()) return List.of(def.start());
        Set<ResourceLocation> off = def.normalizedOff(toggles.off(def.perkId()));
        return drawn.stream().filter(e -> !off.contains(e)).toList();
    }

    /** {@code effects} as {@code def} knows them: older ids replaced, strangers and repeats dropped. */
    private static List<ResourceLocation> known(AuraDef def, List<ResourceLocation> effects) {
        Set<ResourceLocation> out = new LinkedHashSet<>();
        for (ResourceLocation id : effects) {
            ResourceLocation now = def.aliases().getOrDefault(id, id);
            if (def.pool().contains(now)) out.add(now);
        }
        return List.copyOf(out);
    }

    /** The picks that are on when {@code limit} can be. */
    public static List<ResourceLocation> on(List<ResourceLocation> picks, int limit) {
        return picks.subList(0, Math.max(0, Math.min(limit, picks.size())));
    }

    /**
     * {@code picks} after a click on {@code effect}: one that is on goes off; one that is off goes on, taking
     * the place of the one longest on when all {@code limit} are used. Picks still waiting for points are
     * forgotten, so none of them comes on by itself. Nothing changes when none can be on.
     */
    public static List<ResourceLocation> clicked(List<ResourceLocation> picks, ResourceLocation effect, int limit) {
        if (limit <= 0) return picks;
        List<ResourceLocation> next = new ArrayList<>(on(picks, limit));
        if (!next.remove(effect)) {
            if (next.size() >= limit) next.remove(0);
            next.add(effect);
        }
        return List.copyOf(next);
    }

    /** The effect a click on {@code effect} would switch off to make room, or null for none. */
    public static ResourceLocation makesRoom(List<ResourceLocation> picks, ResourceLocation effect, int limit) {
        List<ResourceLocation> on = on(picks, limit);
        return limit <= 0 || on.contains(effect) || on.size() < limit ? null : on.get(0);
    }
}
