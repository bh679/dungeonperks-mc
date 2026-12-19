package games.brennan.dungeonperks.perks.host;

import com.mojang.logging.LogUtils;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.slf4j.Logger;

/**
 * A host for a mismatched pair of builds: the host game answers what it can, the standalone host the rest.
 * Only used while perks are off ({@link HostMismatch}), so a filled-in answer keeps the game running and
 * never reaches a save.
 */
final class GapFillingHost<T> implements InvocationHandler {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Class<T> type;
    private final T host;
    private final Set<String> missing;
    private final Map<String, Object> fixed;
    private final Set<String> mustAnswer;
    private final Supplier<T> standaloneFactory;
    private final Set<String> reported = ConcurrentHashMap.newKeySet();
    private volatile T standalone;

    private GapFillingHost(Class<T> type, T host, Set<String> missing, Map<String, Object> fixed,
                           Set<String> mustAnswer, Supplier<T> standaloneFactory) {
        this.type = type;
        this.host = host;
        this.missing = Set.copyOf(missing);
        this.fixed = Map.copyOf(fixed);
        this.mustAnswer = Set.copyOf(mustAnswer);
        this.standaloneFactory = standaloneFactory;
    }

    /**
     * @param host       the host game's host, or null when it has none
     * @param missing    names of the methods {@code host} lacks
     * @param fixed      answers given whatever the hosts say, by method name
     * @param mustAnswer methods whose failure comes through instead of being filled in
     */
    static <T> T wrap(Class<T> type, T host, Set<String> missing, Map<String, Object> fixed, Set<String> mustAnswer,
                      Supplier<T> standalone) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
            new GapFillingHost<>(type, host, missing, fixed, mustAnswer, standalone)));
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        if (method.getDeclaringClass() == Object.class) return objectMethod(proxy, name, args);
        if (fixed.containsKey(name)) return fixed.get(name);
        if (host != null && !missing.contains(name)) {
            try {
                return call(host, method, args);
            } catch (LinkageError e) {
                if (mustAnswer.contains(name)) throw e;
                if (reported.add(name)) {
                    LOGGER.warn("[DungeonPerks] {}.{} failed to link; filled in", type.getSimpleName(), name, e);
                }
            }
        }
        return call(standalone(), method, args);
    }

    private static Object call(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private Object objectMethod(Object proxy, String name, Object[] args) {
        return switch (name) {
            case "equals" -> proxy == args[0];
            case "hashCode" -> System.identityHashCode(proxy);
            default -> "GapFilling" + type.getSimpleName();
        };
    }

    private T standalone() {
        T made = standalone;
        if (made == null) {
            synchronized (this) {
                made = standalone;
                if (made == null) standalone = made = standaloneFactory.get();
            }
        }
        return made;
    }
}
