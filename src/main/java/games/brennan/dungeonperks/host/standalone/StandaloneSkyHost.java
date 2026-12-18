package games.brennan.dungeonperks.host.standalone;

import games.brennan.dungeonperks.client.perks.host.SkyHost;

/**
 * No sky through blocks without Dungeon Train: the constellation windows and Engine Star floors that
 * show it are the train's own blocks.
 */
public final class StandaloneSkyHost implements SkyHost {

    @Override
    public Cubes windows() {
        return Cubes.NONE;
    }

    @Override
    public Cubes stars() {
        return Cubes.NONE;
    }

    @Override
    public boolean stencilAvailable() {
        return false;
    }

    @Override
    public void beginMarkPass(int bit) {}

    @Override
    public String boundStencil() {
        return "none";
    }

    @Override
    public boolean shadersActive() {
        return false;
    }

    @Override
    public String shaderPackName() {
        return "";
    }

    @Override
    public boolean allowsHiddenBlocks() {
        return false;
    }
}
