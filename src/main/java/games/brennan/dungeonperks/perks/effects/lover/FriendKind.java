package games.brennan.dungeonperks.perks.effects.lover;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The kinds of friend a Lover's perk can help, each switched on or off per perk on its card
 * ({@link FriendToggles}). Only Converts starts off. Card order is declaration order.
 */
public enum FriendKind {
    PLAYERS("players", true),
    FRIENDS("friends", true),
    PETS("pets", true),
    SUMMONS("summons", true),
    CONVERTS("converts", false);

    private final String id;
    private final boolean onByDefault;

    FriendKind(String id, boolean onByDefault) {
        this.id = id;
        this.onByDefault = onByDefault;
    }

    /** The saved and lang-key name. */
    public String id() {
        return id;
    }

    public boolean onByDefault() {
        return onByDefault;
    }

    @Nullable
    public static FriendKind byId(String id) {
        for (FriendKind k : values()) if (k.id.equals(id)) return k;
        return null;
    }

    /** True when a mob fights for someone: a summon ({@code summoner}) or a live convert ({@code converter}). */
    static boolean isOwned(@Nullable UUID summoner, @Nullable UUID converter) {
        return summoner != null || converter != null;
    }

    /**
     * The kind of an owned mob for the Lover {@code me}: SUMMONS or CONVERTS when it is the Lover's own,
     * null when it fights for someone else. A summon is a summon first, even a summoned PlayerMob.
     */
    @Nullable
    static FriendKind ownedKind(UUID me, @Nullable UUID summoner, @Nullable UUID converter) {
        if (summoner != null) return me.equals(summoner) ? SUMMONS : null;
        if (converter != null) return me.equals(converter) ? CONVERTS : null;
        return null;
    }
}
