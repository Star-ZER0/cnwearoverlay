package com.google.wear.settings;

import android.content.Context;

/** 不访问 Google 私有设置；缺失服务时采用关闭的默认值。 */
public class WearSettings {
    private WearSettings() {}

    public static boolean isDynamicColorThemingEnabled(Context context) { return false; }

    public static boolean isWristDetectionAutoLockingEnabled(Context context) { return false; }
}
