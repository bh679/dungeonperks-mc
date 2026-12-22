package games.brennan.dungeonperks.perks.effects.lover;

import com.mojang.serialization.Codec;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Which friend kinds each Lover perk helps, stored as the kinds the player flipped away from their
 * default ({@link FriendKind#onByDefault}), per perk id. Immutable: every change is a copy. Kept
 * across deaths. Unknown kind names in a save are dropped.
 */
public record FriendToggles(Map<String, Set<FriendKind>> flippedByPerk) {

    private static final Codec<Set<FriendKind>> KINDS = Codec.STRING.listOf().xmap(
        names -> {
            Set<FriendKind> out = EnumSet.noneOf(FriendKind.class);
            names.stream().map(FriendKind::byId).filter(Objects::nonNull).forEach(out::add);
            return Set.copyOf(out);
        },
        kinds -> kinds.stream().sorted().map(FriendKind::id).toList());

    public static final Codec<FriendToggles> CODEC =
        Codec.unboundedMap(Codec.STRING, KINDS).xmap(FriendToggles::new, FriendToggles::flippedByPerk);

    public FriendToggles {
        Map<String, Set<FriendKind>> copy = new HashMap<>();
        flippedByPerk.forEach((perk, kinds) -> { if (!kinds.isEmpty()) copy.put(perk, Set.copyOf(kinds)); });
        flippedByPerk = Map.copyOf(copy);
    }

    public static FriendToggles empty() {
        return new FriendToggles(Map.of());
    }

    public boolean isEmpty() {
        return flippedByPerk.isEmpty();
    }

    /** Whether {@code perkId} helps friends of {@code kind}. */
    public boolean allows(String perkId, FriendKind kind) {
        boolean flipped = flippedByPerk.getOrDefault(perkId, Set.of()).contains(kind);
        return kind.onByDefault() != flipped;
    }

    /** A copy with {@code kind} switched the other way for {@code perkId} only. */
    public FriendToggles flipped(String perkId, FriendKind kind) {
        Set<FriendKind> set = EnumSet.noneOf(FriendKind.class);
        set.addAll(flippedByPerk.getOrDefault(perkId, Set.of()));
        if (!set.remove(kind)) set.add(kind);
        Map<String, Set<FriendKind>> next = new HashMap<>(flippedByPerk);
        next.put(perkId, set);
        return new FriendToggles(next);
    }

    /** The perks that carry a Helps row. */
    public static final List<String> PERKS = List.of(LoverPerkIds.SHARE_HEARTS, LoverPerkIds.AURA, LoverPerkIds.SAVE_ALLY);
}
