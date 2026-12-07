package cc.star0.wear.xposed.cnwearoverlay;

import android.content.ContentResolver;
import android.provider.Settings;
import cc.star0.wear.lib.cnwearoverlay.runtime.DynamicColorSettings;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedInterface.Chain;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import java.lang.reflect.Method;

/** 在目标应用进程内兼容动态配色设置读取，不依赖 Compose 名称或表冠平台。 */
final class DynamicColorHook {
    private DynamicColorHook() {}

    static void install(XposedInterface xp) throws NoSuchMethodException {
        Method getInt = Settings.Global.class.getDeclaredMethod(
                "getInt", ContentResolver.class, String.class, int.class);
        xp.hook(getInt)
                .setExceptionMode(ExceptionMode.PASSTHROUGH)
                .intercept(DynamicColorHook::intercept);
        Hooks.deoptimize(xp, getInt);
    }

    static Object intercept(Chain chain) throws Throwable {
        try {
            return chain.proceed();
        } catch (SecurityException error) {
            return DynamicColorSettings.onGlobalIntReadDenied((String) chain.getArg(1), error);
        }
    }
}
