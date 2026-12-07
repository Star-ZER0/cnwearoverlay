package cc.star0.wear.lib.cnwearoverlay.runtime;

import android.content.ContentResolver;
import android.provider.Settings;

/** 共享的动态配色设置读取兼容逻辑，不依赖表冠平台探测。 */
public final class DynamicColorSettings {
    private static final String DYNAMIC_COLOR_THEME_ENABLED = "dynamic_color_theme_enabled";

    private DynamicColorSettings() {}

    public static int getGlobalInt(ContentResolver resolver, String name, int defaultValue) {
        try {
            return Settings.Global.getInt(resolver, name, defaultValue);
        } catch (SecurityException error) {
            return onGlobalIntReadDenied(name, error);
        }
    }

    /** 仅在目标键读取被拒绝时禁用动态配色；供 Xposed 共用同一回退边界。 */
    public static int onGlobalIntReadDenied(String name, SecurityException error) {
        if (!DYNAMIC_COLOR_THEME_ENABLED.equals(name)) {
            throw error;
        }
        // 部分固件只允许 targetSdk <= 34 读取；保留正常读值，拒绝时让 Compose 使用默认主题。
        OverlayLog.failure("dynamic color setting read denied; fallback=0", error);
        return 0;
    }
}
