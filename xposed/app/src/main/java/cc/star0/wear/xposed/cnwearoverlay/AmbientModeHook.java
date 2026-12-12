package cc.star0.wear.xposed.cnwearoverlay;

import cc.star0.wear.lib.cnwearoverlay.runtime.AmbientModeCompat;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** 在 Google 环境模式类缺失时替换工厂，避免构造 AmbientModeManagerImpl。 */
final class AmbientModeHook {
    private AmbientModeHook() {}

    static void install(XposedInterface xp, ClassLoader loader) throws ReflectiveOperationException {
        if (AmbientModeCompat.isAmbientSdkAvailable()) {
            return;
        }
        Class<?> factory;
        try {
            factory = Class.forName("androidx.wear.compose.foundation.LocalAmbientModeManagerKt", false, loader);
        } catch (ClassNotFoundException e) {
            return;
        }
        Class<?> composer = Class.forName("androidx.compose.runtime.Composer", false, loader);
        Method method = factory.getDeclaredMethod("rememberAmbientModeManager", composer, int.class);
        int modifiers = method.getModifiers();
        if (!Modifier.isStatic(modifiers) || Modifier.isAbstract(modifiers) || Modifier.isNative(modifiers)
                || !method.getReturnType().getName().equals("androidx.wear.compose.foundation.AmbientModeManager")) {
            return;
        }
        try {
            // 已由 Gradle 包装时让应用自身的 runtime 处理，避免重复代理。
            factory.getDeclaredMethod("rememberAmbientModeManager$cnwear$orig", composer, int.class);
            return;
        } catch (NoSuchMethodException expected) {
            // 未插桩的应用使用下面的进程内 Hook。
        }
        Object fallback = AmbientModeCompat.fallback(method.getReturnType());
        xp.hook(method).setExceptionMode(ExceptionMode.PASSTHROUGH).intercept(chain -> fallback);
        Hooks.deoptimize(xp, method);
    }
}
