package cc.star0.wear.xposed.cnwearoverlay;

/**
 * 目标平台识别与触觉常量（与 Gradle 插件注入的运行时保持同一套语义）。
 * 判定依据：
 *   - 只探测 boot classpath 的小米 framework / SDK 类或 OPPO 线性马达类，不依赖厂商名称。
 *   - 小米手表：wear-compose 走 Wear4 常量 (19,18,20) 即 SCROLL_ITEM_FOCUS/SCROLL_TICK/
 *       SCROLL_LIMIT；有 VibrationEffectIdV2 为 XIAOMI（OS4），触觉常量原样透传；
 *       仅有旧标记为 XIAOMI_OS3，18/20 映射为 210 表冠旋转、19 映射为 211 键盘反馈。
 *       仅 OS3 把 CLOCK_TICK(4)/SEGMENT_FREQUENT_TICK(27) 重映射为 SEGMENT_TICK(26)。
 *   - OPPO 手表：同时有 LinearmotorVibrator 和 HapticScrollFeedbackProvider 为 MODERN，
 *       只有前者为 LEGACY；均向 Compose 提供 12，LEGACY 由 View Hook 直接播放波形 302。
 *   - 华为手表（HUAWEI）：存在 com.huawei.android.os.VibratorEx；向 Compose 提供 (19,18,20)，
 *       View Hook 拦截并调用 VibratorEx.setHwVibrator("watchhaptic.crown.*")。
 *   - 真 Wear OS：boot classpath 存在 com.google.wear.input.WearHapticFeedbackConstants，
 *       一律不介入（含 OPPO/OnePlus 的 Wear OS 版手表）。
 */
final class Platform {

    // android.view.HapticFeedbackConstants（公开 SDK 与设备端编号一致，已实证）
    public static final int CLOCK_TICK = 4;
    public static final int SEGMENT_FREQUENT_TICK = 27;
    public static final int SEGMENT_TICK = 26;

    private static final int XIAOMI_FOCUS = 19;
    private static final int XIAOMI_TICK = 18;
    private static final int XIAOMI_LIMIT = 20;
    private static final int OPPO_FOCUS = 12;
    private static final int OPPO_TICK = 12;
    private static final int OPPO_LIMIT = 12;
    private static final int HUAWEI_FOCUS = 19;
    private static final int HUAWEI_TICK = 18;
    private static final int HUAWEI_LIMIT = 20;

    private static final String GOOGLE_WEAR_CONSTANTS =
            "com.google.wear.input.WearHapticFeedbackConstants";
    private static final String XIAOMI_WEAR_CONSTANTS =
            "com.xiaomi.miwear.input.WearHapticFeedbackConstants";
    // framework.jar 中的稳定标记，不依赖可选 wear-sdk.jar 的加载方式。
    private static final String XIAOMI_FRAMEWORK = "miwear.os.VibrationEffectId";
    // OS4 新增此类；类的存在不表示系统已启用 ro.product.vibrate_v2。
    private static final String XIAOMI_FRAMEWORK_V2 = "miwear.os.VibrationEffectIdV2";
    // 两代 OPPO 都有此客户端，需结合滚动反馈类判断 12 是否由系统路由到 302。
    private static final String OPPO_VIBRATOR =
            "android.os.linearmotorvibrator.LinearmotorVibrator";
    private static final String OPPO_SCROLL_FEEDBACK = "android.view.HapticScrollFeedbackProvider";
    private static final String HUAWEI_VIBRATOR_EX = "com.huawei.android.os.VibratorEx";

    static final int STATE_INACTIVE = 0;
    static final int STATE_XIAOMI_OS3 = 1;
    static final int STATE_OPPO_MODERN = 2;
    static final int STATE_OPPO_LEGACY = 3;
    static final int STATE_HUAWEI = 4;
    static final int STATE_XIAOMI = 5;

    private final int state;
    private Platform(int state) {
        this.state = state;
    }

    static Platform detect() {
        boolean google = hasSystemClass(GOOGLE_WEAR_CONSTANTS);
        boolean xiaomiV2 = hasSystemClass(XIAOMI_FRAMEWORK_V2);
        boolean xiaomiFramework = hasSystemClass(XIAOMI_FRAMEWORK);
        boolean xiaomiSdk = hasSystemClass(XIAOMI_WEAR_CONSTANTS);
        boolean oppo = hasSystemClass(OPPO_VIBRATOR);
        boolean huawei = hasSystemClass(HUAWEI_VIBRATOR_EX);
        // 真 Wear OS（三星、TicWatch、OPPO Watch Wear OS 版等）不介入
        if (google) {
            return new Platform(STATE_INACTIVE);
        }
        if (xiaomiV2) {
            return new Platform(STATE_XIAOMI);
        }
        if (xiaomiFramework || xiaomiSdk) {
            return new Platform(STATE_XIAOMI_OS3);
        }
        if (oppo) {
            return new Platform(hasSystemClass(OPPO_SCROLL_FEEDBACK)
                    ? STATE_OPPO_MODERN : STATE_OPPO_LEGACY);
        }
        if (huawei) {
            return new Platform(STATE_HUAWEI);
        }
        return new Platform(STATE_INACTIVE);
    }

    /** 只探测系统类且不初始化，避免命中目标 app / 模块内的 Google 桩类或厂商 SDK。 */
    private static boolean hasSystemClass(String name) {
        try {
            ClassLoader boot = Platform.class.getClassLoader();
            while (boot != null && boot.getParent() != null) {
                boot = boot.getParent();
            }
            Class.forName(name, false, boot);
            return true;
        } catch (ClassNotFoundException | LinkageError | SecurityException ignored) {
            return false;
        }
    }

    boolean isActive() {
        return state != STATE_INACTIVE;
    }

    boolean isXiaomi() {
        return state == STATE_XIAOMI || isXiaomiOs3();
    }

    boolean isXiaomiOs3() {
        return state == STATE_XIAOMI_OS3;
    }

    boolean isOppo() {
        return isOppoModern() || isOppoLegacy();
    }

    boolean isOppoModern() {
        return state == STATE_OPPO_MODERN;
    }

    boolean isOppoLegacy() {
        return state == STATE_OPPO_LEGACY;
    }

    boolean isHuawei() {
        return state == STATE_HUAWEI;
    }

    boolean needsLegacyScrollFeedback(int feedbackConstant) {
        return isOppoLegacy() && feedbackConstant == OPPO_TICK;
    }

    boolean needsHuaweiRotaryFeedback(int feedbackConstant) {
        return isHuawei()
                && (feedbackConstant == HUAWEI_FOCUS
                        || feedbackConstant == HUAWEI_TICK
                        || feedbackConstant == HUAWEI_LIMIT);
    }

    /** 目标 2：仅小米 OS3 上把 4/27 重映射为 26；其余原样透传。 */
    int remapFeedbackConstant(int feedbackConstant) {
        if (isXiaomiOs3()
                && (feedbackConstant == CLOCK_TICK
                        || feedbackConstant == SEGMENT_FREQUENT_TICK)) {
            return SEGMENT_TICK;
        }
        return feedbackConstant;
    }

    /**
     * 目标 1：构造 androidx.wear.compose.foundation.rotary.HapticConstants 实例。
     *
     * @return 当前 wear-compose 结构的平台常量实例
     */
    Object rotaryConstants(ClassLoader appClassLoader) throws ReflectiveOperationException {
        Class<?> hc =
                appClassLoader.loadClass(
                        "androidx.wear.compose.foundation.rotary.HapticConstants");
        int focus = isOppo() ? OPPO_FOCUS : isHuawei() ? HUAWEI_FOCUS : XIAOMI_FOCUS;
        int tick = isOppo() ? OPPO_TICK : isHuawei() ? HUAWEI_TICK : XIAOMI_TICK;
        int limit = isOppo() ? OPPO_LIMIT : isHuawei() ? HUAWEI_LIMIT : XIAOMI_LIMIT;
        return newHapticConstants(hc, focus, tick, limit);
    }

    private static Object newHapticConstants(Class<?> hc, int focus, int tick, int limit)
            throws ReflectiveOperationException {
        // 1.7.2 / 1.8.0-alpha05 的基类仍为 abstract；创建独立实例，不修改 Kotlin 单例。
        Class<?> concrete = Class.forName(
                hc.getName() + "$Wear4RotaryHapticConstants", true, hc.getClassLoader());
        java.lang.reflect.Constructor<?> constructor = concrete.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object constants = constructor.newInstance();
        setConstant(hc, constants, "scrollFocus", focus);
        setConstant(hc, constants, "scrollTick", tick);
        setConstant(hc, constants, "scrollLimit", limit);
        return constants;
    }

    private static void setConstant(Class<?> hc, Object instance, String name, int value)
            throws ReflectiveOperationException {
        java.lang.reflect.Field field = hc.getDeclaredField(name);
        field.setAccessible(true);
        field.set(instance, value);
    }
}
