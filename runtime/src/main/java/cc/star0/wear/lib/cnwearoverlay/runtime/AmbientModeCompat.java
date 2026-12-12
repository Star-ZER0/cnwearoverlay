package cc.star0.wear.lib.cnwearoverlay.runtime;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Gradle 与 Xposed 共用的环境模式降级，不依赖 Compose 或 Kotlin 编译类路径。 */
public final class AmbientModeCompat {
    private static final String AMBIENT = "com.google.wear.services.ambient.";
    private static final Map<Class<?>, Object> FALLBACKS = new HashMap<>();

    private AmbientModeCompat() {}

    private static final class Availability {
        // 固定的系统类路径只探测一次；与触觉常量桩及厂商品牌识别无关。
        static final boolean AVAILABLE = probeSdk();
    }

    public static boolean isAmbientSdkAvailable() {
        return Availability.AVAILABLE;
    }

    private static boolean probeSdk() {
        for (String name : new String[] {
                "com.google.wear.Sdk",
                AMBIENT + "AmbientComponentState",
                AMBIENT + "AmbientComponentState$ActivityStateRegistry",
                AMBIENT + "AmbientManager",
                AMBIENT + "AmbientManager$Controller",
                AMBIENT + "AmbientManager$AmbientComponentListener",
                AMBIENT + "AmbientManager$AmbientTransitionListener",
                AMBIENT + "AmbientManager$ConfigurationDetails",
                AMBIENT + "AmbientOptions"
        }) {
            if (!BaseOverlay.hasSystemClass(name)) {
                return false;
            }
        }
        return true;
    }

    /** SDK 完整时返回 null，让包装方法原样执行；缺失时返回稳定的交互态管理器。 */
    public static Object fallback(Class<?> managerType) {
        if (isAmbientSdkAvailable()) {
            return null;
        }
        synchronized (FALLBACKS) {
            Object existing = FALLBACKS.get(managerType);
            if (existing != null) {
                return existing;
            }
            Object created = createFallback(managerType);
            FALLBACKS.put(managerType, created);
            return created;
        }
    }

    private static Object createFallback(Class<?> managerType) {
        try {
            Method currentMode = managerType.getMethod("getCurrentAmbientMode");
            ClassLoader loader = managerType.getClassLoader();
            Class<?> interactive = Class.forName(
                    currentMode.getReturnType().getName() + "$Interactive", true, loader);
            Object interactiveMode = interactive.getField("INSTANCE").get(null);
            Class<?> continuation = Class.forName("kotlin.coroutines.Continuation", false, loader);
            Method awaitCancellation = Class.forName("kotlinx.coroutines.DelayKt", false, loader)
                    .getMethod("awaitCancellation", continuation);
            Object manager = Proxy.newProxyInstance(loader, new Class<?>[] {managerType},
                    (proxy, method, args) -> {
                        if (method.getDeclaringClass() == Object.class) {
                            switch (method.getName()) {
                                case "equals": return proxy == args[0];
                                case "hashCode": return System.identityHashCode(proxy);
                                case "toString": return "CnWearOverlay.InteractiveAmbientModeManager";
                                default: throw new UnsupportedOperationException(method.toString());
                            }
                        }
                        if (method.equals(currentMode)) {
                            return interactiveMode;
                        }
                        if ("withAmbientTick".equals(method.getName()) && args != null
                                && args.length == 2 && method.getParameterTypes()[1] == continuation) {
                            // 没有环境 tick 时一直可取消地挂起，不能立即返回造成调用方忙循环。
                            try {
                                return awaitCancellation.invoke(null, args[1]);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                        }
                        throw new UnsupportedOperationException(method.toString());
                    });
            OverlayLog.debug("ambient SDK unavailable; keeping Interactive mode");
            return manager;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Unsupported wear-compose AmbientModeManager structure", e);
        }
    }
}
