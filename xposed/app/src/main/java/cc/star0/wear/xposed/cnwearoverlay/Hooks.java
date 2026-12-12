package cc.star0.wear.xposed.cnwearoverlay;

import android.util.Log;
import android.view.View;
import cc.star0.wear.lib.cnwearoverlay.runtime.CnWearOverlay;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedInterface.ExceptionMode;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Hook 安装（全部在应用进程内，不触碰 system_server / 系统服务进程）：
 *   - 目标 1：hook {@code android.view.View.performHapticFeedback(int)/(int,int)}
 *       —— 仅小米 OS3 把 CLOCK_TICK(4)/SEGMENT_FREQUENT_TICK(27) 重映射为 SEGMENT_TICK(26)；
 *       —— 旧 OPPO 的 12 直接播放 302，华为的 19/18/20 通过 VibratorEx 直接播放表冠波形，
 *          失败返回 false；其余设备与常量直接放行。
 *   - 目标 2：hook {@code androidx...rotary.HapticsKt.getCustomRotaryConstants(View)}
 *       —— 小米与华为返回 (19,18,20)、OPPO 返回 (12,12,12) 的 HapticConstants，
 *       提前返回从而不会触碰系统缺失的 com.google.wear.input.WearHapticFeedbackConstants
 *       （原逻辑在小米 API35 上会 NoClassDefFoundError，在 OPPO API30 上恒落禁用分支）。
 *   - 目标 3：仅 OPPO，将 Compose 收到的单指鼠标滚轮转换为 rotary 输入；
 *     MODERN 仅接受 oplus_crown，LEGACY 不限制设备名。
 *   - 目标 4：Settings.Global.getInt 的动态配色键被拒绝时返回 0，独立于表冠适配。
 *   - 目标 5：缺少 Google 环境模式 SDK 时，Compose 保持交互状态，独立于表冠适配。
 */
final class Hooks {

    static final String TAG = "CnWearOverlay";

    private static final String HAPTICS_KT =
            "androidx.wear.compose.foundation.rotary.HapticsKt";

    private Hooks() {}

    static void install(XposedInterface xp, ClassLoader appClassLoader) {
        try {
            DynamicColorHook.install(xp);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "dynamic color settings hook failed", t);
        }
        try {
            AmbientModeHook.install(xp, appClassLoader);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "ambient mode hook failed", t);
        }
        Platform platform = Platform.detect();
        if (!platform.isActive()) {
            return;
        }
        if (platform.isXiaomiOs3() || platform.isOppoLegacy() || platform.isHuawei()) {
            hookViewPerformHapticFeedback(xp, platform);
        }
        if (platform.isOppo()) {
            try {
                CrownMouseHook.install(xp, appClassLoader);
            } catch (Throwable t) {
                xp.log(Log.WARN, TAG, "Compose crown input hook failed", t);
            }
        }
        installMissingWearSdk(xp, appClassLoader);
        try {
            hookHapticsKt(xp, platform, appClassLoader);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "wear-compose rotary hook failed", t);
        }
    }

    private static void installMissingWearSdk(XposedInterface xp, ClassLoader appClassLoader) {
        try {
            WearSdkBridge.install(appClassLoader, xp.getModuleApplicationInfo().sourceDir);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "missing Wear SDK bridge installation failed", t);
        }
    }

    // ------------------------------------------------------------------
    // 目标 1：小米 OS3 常量重映射，以及旧 OPPO 的 12 -> 302
    // ------------------------------------------------------------------

    private static void hookViewPerformHapticFeedback(XposedInterface xp, Platform platform) {
        try {
            Method m1 = View.class.getDeclaredMethod("performHapticFeedback", int.class);
            xp.hook(m1)
                    .setExceptionMode(ExceptionMode.PROTECTIVE)
                    .intercept(
                            chain -> {
                                int fc = (Integer) chain.getArg(0);
                                if (platform.needsLegacyScrollFeedback(fc)) {
                                    return CnWearOverlay.performOppoLegacyScrollFeedback(
                                            (View) chain.getThisObject(), 0);
                                }
                                if (platform.needsHuaweiRotaryFeedback(fc)) {
                                    return CnWearOverlay.performHuaweiRotaryFeedback(
                                            (View) chain.getThisObject(), fc, 0);
                                }
                                int mapped = platform.remapFeedbackConstant(fc);
                                if (mapped != fc) {
                                    return chain.proceed(new Object[] {mapped});
                                }
                                return chain.proceed();
                            });
            deoptimize(xp, m1);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "hook View.performHapticFeedback(I) failed", t);
        }

        try {
            Method m2 =
                    View.class.getDeclaredMethod("performHapticFeedback", int.class, int.class);
            xp.hook(m2)
                    .setExceptionMode(ExceptionMode.PROTECTIVE)
                    .intercept(
                            chain -> {
                                int fc = (Integer) chain.getArg(0);
                                if (platform.needsLegacyScrollFeedback(fc)) {
                                    return CnWearOverlay.performOppoLegacyScrollFeedback(
                                            (View) chain.getThisObject(), (Integer) chain.getArg(1));
                                }
                                if (platform.needsHuaweiRotaryFeedback(fc)) {
                                    return CnWearOverlay.performHuaweiRotaryFeedback(
                                            (View) chain.getThisObject(),
                                            fc,
                                            (Integer) chain.getArg(1));
                                }
                                int mapped = platform.remapFeedbackConstant(fc);
                                if (mapped != fc) {
                                    int flags = (Integer) chain.getArg(1);
                                    return chain.proceed(new Object[] {mapped, flags});
                                }
                                return chain.proceed();
                            });
            deoptimize(xp, m2);
        } catch (Throwable t) {
            xp.log(Log.WARN, TAG, "hook View.performHapticFeedback(II) failed", t);
        }
    }

    static void deoptimize(XposedInterface xp, Method method) {
        try {
            xp.deoptimize(method);
        } catch (Throwable t) {
            // 去优化失败不表示已经安装的 hook 失败。
            xp.log(Log.WARN, TAG, "deoptimize failed for " + method, t);
        }
    }

    // ------------------------------------------------------------------
    // 目标 2：wear-compose 旋转触觉常量修正
    // ------------------------------------------------------------------

    private static void hookHapticsKt(
            XposedInterface xp, Platform platform, ClassLoader appClassLoader) {
        Class<?> hapticsKt;
        try {
            hapticsKt = appClassLoader.loadClass(HAPTICS_KT);
        } catch (ClassNotFoundException e) {
            // 未使用 Compose 或类已被 R8 改名时，由 View hook 和 SDK bridge 提供兼容。
            return;
        }

        boolean any = false;
        for (Method m : hapticsKt.getDeclaredMethods()) {
            if (isGetCustomRotaryConstants(m)) {
                xp.hook(m)
                        .setExceptionMode(ExceptionMode.PROTECTIVE)
                        .intercept(
                                chain -> platform.rotaryConstants(appClassLoader));
                any = true;
            }
        }
        if (!any) {
            xp.log(
                    Log.WARN,
                    TAG,
                    "Required getCustomRotaryConstants(View): HapticConstants signature not found");
        }
    }

    private static boolean isGetCustomRotaryConstants(Method m) {
        // Wear Compose 1.7.2 / 1.8.0-alpha05 均为普通静态方法，与 Gradle 包装条件一致。
        int modifiers = m.getModifiers();
        return Modifier.isStatic(modifiers)
                && !Modifier.isAbstract(modifiers)
                && !Modifier.isNative(modifiers)
                && m.getParameterCount() == 1
                && m.getParameterTypes()[0] == View.class
                && m.getName().equals("getCustomRotaryConstants")
                && m.getReturnType()
                        .getName()
                        .equals("androidx.wear.compose.foundation.rotary.HapticConstants");
    }

}
