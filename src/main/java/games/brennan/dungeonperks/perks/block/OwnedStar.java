package games.brennan.dungeonperks.perks.block;

import java.util.UUID;

/** The Engine Star's block entity: it remembers whose star it is. */
public interface OwnedStar {

    void setOwner(UUID owner);
}
