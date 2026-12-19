package games.brennan.dungeonperks.perks.host;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** How well the host game's hosts fit this build: what each lacks, and what that means for play. */
enum HostFit {
    /** Every host answers everything: perks run as the host game says. */
    FITS,
    /** Something is missing: play goes on with perks off. */
    PERKS_OFF,
    /** Perks test worlds could not be told apart, so test progress could reach real saves: loading stops. */
    STOP;

    /** In a gap set: the host itself is missing, or too broken to look at. */
    static final String WHOLE_HOST = "*";

    static final String PERKS_HOST = "games.brennan.dungeonperks.perks.host.PerksHost";

    /** {@link PerksHost} answers that must come from the host game. Never filled in. */
    static final Set<String> MUST_ANSWER = Set.of("isPerksTestWorld", "markPerksTestWorld");

    /** @param gaps what each host lacks, by interface name; an empty set for one that fits */
    static HostFit of(Map<String, Set<String>> gaps) {
        Set<String> perksHost = gaps.getOrDefault(PERKS_HOST, Set.of());
        if (perksHost.contains(WHOLE_HOST) || perksHost.stream().anyMatch(MUST_ANSWER::contains)) return STOP;
        return gaps.values().stream().allMatch(Set::isEmpty) ? FITS : PERKS_OFF;
    }

    /**
     * The names of the methods {@code type} needs that {@code host} does not have, with the same parameters
     * and return type: what the JVM links by. A method with a default body is never missing.
     */
    static Set<String> missingMethods(Class<?> type, Class<?> host) {
        Set<String> missing = new TreeSet<>();
        for (Method needed : type.getMethods()) {
            if (Modifier.isAbstract(needed.getModifiers()) && !answers(host, needed)) missing.add(needed.getName());
        }
        return missing;
    }

    private static boolean answers(Class<?> host, Method needed) {
        for (Method m : host.getMethods()) {
            if (!Modifier.isAbstract(m.getModifiers()) && m.getName().equals(needed.getName())
                && m.getReturnType() == needed.getReturnType()
                && java.util.Arrays.equals(m.getParameterTypes(), needed.getParameterTypes())) return true;
        }
        return false;
    }
}
