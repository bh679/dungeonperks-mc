package games.brennan.dungeonperks.host.standalone;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings for perks played without Dungeon Train. A server config ({@code serverconfig/dungeonperks-server.toml}
 * in each world), which NeoForge sends to every joining client, so the menu and the server agree.
 * Dungeon Train ignores it: on the train, unlock points are spent after death.
 */
public final class StandaloneConfig {

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue UNLOCK_ANY_TIME;

    /** The default: spend unlock points whenever the menu is open. */
    public static final boolean DEFAULT_UNLOCK_ANY_TIME = true;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        UNLOCK_ANY_TIME = b
            .comment("Spend unlock points whenever the perks menu is open (true), or only after death, from the",
                     "Perks button on the death screen (false). Default true.")
            .define("unlockAnyTime", DEFAULT_UNLOCK_ANY_TIME);
        SPEC = b.build();
    }

    private StandaloneConfig() {}

    /** Dev self-test only: switch the setting in the running world. */
    public static void setForSelfTest(boolean on) {
        UNLOCK_ANY_TIME.set(on);
    }

    /** True when unlock points may be spent in play. Reads the default before the config loads. */
    public static boolean unlockAnyTime() {
        return SPEC.isLoaded() ? UNLOCK_ANY_TIME.get() : DEFAULT_UNLOCK_ANY_TIME;
    }
}
