package games.brennan.dungeonperks.host.standalone;

import java.lang.reflect.Method;
import java.util.Optional;

/** Whether an Iris shader pack is rendering, read through Iris' public API by reflection (Iris is optional). */
final class IrisShaders {

    private static final Method INSTANCE = find("net.irisshaders.iris.api.v0.IrisApi", "getInstance");
    private static final Method IN_USE = INSTANCE == null ? null : find("net.irisshaders.iris.api.v0.IrisApi", "isShaderPackInUse");
    private static final Method PACK_NAME = find("net.irisshaders.iris.Iris", "getCurrentPackName");

    private IrisShaders() {}

    static boolean inUse() {
        if (IN_USE == null) return false;
        try {
            return (Boolean) IN_USE.invoke(INSTANCE.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    static String packName() {
        if (PACK_NAME == null || !inUse()) return "";
        try {
            Object name = PACK_NAME.invoke(null);
            if (name instanceof Optional<?> o) name = o.orElse(null);
            return name == null ? "" : name.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    private static Method find(String cls, String method) {
        try {
            return Class.forName(cls).getMethod(method);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }
}
