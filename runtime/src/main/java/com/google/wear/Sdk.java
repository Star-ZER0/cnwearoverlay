package com.google.wear;

import android.content.Context;
import com.google.wear.input.GestureInputManager;
import com.google.wear.modes.ModeManager;
import com.google.wear.services.ambient.AmbientManager;
import com.google.wear.services.complications.ComplicationsManager;
import com.google.wear.services.media.MediaManager;
import com.google.wear.services.remoteinteractions.RemoteInteractionsManager;
import com.google.wear.services.tiles.TilesManager;
import com.google.wear.services.watchfaces.watchfacepush.WatchFacePushManager;

/**
 * Wear SDK 的缺失库回退。Android API 版本不能证明 Google 的服务存在；能力查询始终为 false。
 * parent-first 类加载保留系统真实 SDK 的优先级，不能把这些值用于 boot 平台识别。
 */
public final class Sdk {
    public static final String FEATURE_WEAR_GESTURE_DETECTION = "com.google.wear.feature.GESTURE_DETECTION";
    public static final String FEATURE_WEAR_MATERIAL_3 = "com.google.wear.feature.MATERIAL_3";
    public static final String FEATURE_WEAR_TIRAMISU_QPR1_API = "com.google.wear.api.T_QPR1";
    public static final String FEATURE_WEAR_TIRAMISU_QPR2_API = "com.google.wear.api.T_QPR2";
    public static final String FEATURE_WEAR_TIRAMISU_QPR3_API = "com.google.wear.api.T_QPR3";
    public static final String FEATURE_WEAR_TIRAMISU_QPR4_API = "com.google.wear.api.T_QPR4";

    private Sdk() {}

    public static boolean hasApiFeature(String apiFeature) {
        return false;
    }

    public static boolean isApiVersionAtLeast(WearApiVersion requiredWearApiVersion) {
        return false;
    }

    public static <T> T getWearManager(Context context, Class<T> managerClazz) {
        return getWearManager(managerClazz);
    }

    public static <T> T getWearManager(Class<T> managerClazz) {
        // Compose 和旧版 AndroidX 会直接解引用 manager；后者还可能仅根据 Android 版本
        // 进入 Wear 分支。因此已知服务提供报告不可用的对象，不能仅返回 null。
        if (managerClazz == AmbientManager.class) return managerClazz.cast(new AmbientManager());
        if (managerClazz == GestureInputManager.class) return managerClazz.cast(new GestureInputManager());
        if (managerClazz == RemoteInteractionsManager.class) return managerClazz.cast(new RemoteInteractionsManager());
        if (managerClazz == TilesManager.class) return managerClazz.cast(new TilesManager());
        if (managerClazz == MediaManager.class) return managerClazz.cast(new MediaManager());
        if (managerClazz == ModeManager.class) return managerClazz.cast(new ModeManager());
        if (managerClazz == ComplicationsManager.class) return managerClazz.cast(new ComplicationsManager());
        if (managerClazz == WatchFacePushManager.class) return managerClazz.cast(new WatchFacePushManager());
        return null;
    }

    public static final class VERSION {
        // 使用方法初始化，避免 javac 将设备能力当成编译期常量内联。
        public static final int RELEASE = unavailableVersion();
        public static final int WEAR_SDK_INT = unavailableVersion();

        private VERSION() {}

        public static boolean isIncrementalRelease() {
            return false;
        }

        private static int unavailableVersion() {
            return 0;
        }
    }

    public static final class VERSION_CODES {
        public static final WearApiVersion WEAR_TIRAMISU_1 = new WearApiVersion("WEAR_TIRAMISU_1", 33, 1);
        public static final WearApiVersion WEAR_TIRAMISU_2 = new WearApiVersion("WEAR_TIRAMISU_2", 33, 2);
        public static final WearApiVersion WEAR_TIRAMISU_3 = new WearApiVersion("WEAR_TIRAMISU_3", 33, 3);
        public static final WearApiVersion WEAR_TIRAMISU_4 = new WearApiVersion("WEAR_TIRAMISU_4", 33, 4);
        public static final WearApiVersion WEAR_UDC_1 = new WearApiVersion("WEAR_UDC_1", 34, 1);
        public static final WearApiVersion WEAR_VIC_1 = new WearApiVersion("WEAR_VIC_1", 35, 1);
        public static final WearApiVersion WEAR_BAKLAVA_0 = new WearApiVersion("WEAR_BAKLAVA_0", 36, 0);
        public static final WearApiVersion WEAR_BAKLAVA_1 = new WearApiVersion("WEAR_BAKLAVA_1", 36, 1);
        public static final WearApiVersion WEAR_CINNAMON_BUN_0 = new WearApiVersion("WEAR_CINNAMON_BUN_0", 37, 0);

        private VERSION_CODES() {}

        public static WearApiVersion lookup(String name) {
            if (name == null) return null;
            switch (name) {
                case "WEAR_TIRAMISU_1": return WEAR_TIRAMISU_1;
                case "WEAR_TIRAMISU_2": return WEAR_TIRAMISU_2;
                case "WEAR_TIRAMISU_3": return WEAR_TIRAMISU_3;
                case "WEAR_TIRAMISU_4": return WEAR_TIRAMISU_4;
                case "WEAR_UDC_1": return WEAR_UDC_1;
                case "WEAR_VIC_1": return WEAR_VIC_1;
                case "WEAR_BAKLAVA_0": return WEAR_BAKLAVA_0;
                case "WEAR_BAKLAVA_1": return WEAR_BAKLAVA_1;
                case "WEAR_CINNAMON_BUN_0": return WEAR_CINNAMON_BUN_0;
                default: return null;
            }
        }
    }
}
