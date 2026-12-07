package cc.star0.wear.lib.cnwearoverlay.runtime;

/** 小米 OS3 组件：SCROLL_* 常量与旧系统的 CLOCK_TICK / SEGMENT_FREQUENT_TICK 重映射。 */
final class XiaomiOs3Haptics extends BaseOverlay {
    private static final String FRAMEWORK_CLASS = "miwear.os.VibrationEffectId";
    private static final String WEAR_CONSTANTS_CLASS =
            "com.xiaomi.miwear.input.WearHapticFeedbackConstants";

    private static final int CLOCK_TICK = 4;
    private static final int SEGMENT_FREQUENT_TICK = 27;
    private static final int SEGMENT_TICK = 26;

    XiaomiOs3Haptics() {
        // OS3 将 focus(19) 映射为 211，tick(18) / limit(20) 映射为 210 表冠反馈。
        super(19, 18, 20);
    }

    static boolean isAvailable() {
        // OS4 仍保留旧标记，必须排除 V2 framework；不依赖可选 wear-sdk.jar。
        return (hasSystemClass(FRAMEWORK_CLASS) || hasSystemClass(WEAR_CONSTANTS_CLASS))
                && !XiaomiHaptics.isAvailable();
    }

    @Override
    int remapFeedbackConstant(int feedbackConstant) {
        // OS3 把 4/27 映射到 TEXTURE_TICK(21)；26 走 EFFECT_TICK(2) -> 210 表冠旋转。
        return feedbackConstant == CLOCK_TICK || feedbackConstant == SEGMENT_FREQUENT_TICK
                ? SEGMENT_TICK : feedbackConstant;
    }
}
