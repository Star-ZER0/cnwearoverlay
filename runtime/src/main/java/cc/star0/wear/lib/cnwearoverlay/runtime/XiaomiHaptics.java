package cc.star0.wear.lib.cnwearoverlay.runtime;

/** 小米 OS4 组件：补充 SCROLL_* 常量，触觉调用交由系统处理。 */
final class XiaomiHaptics extends BaseOverlay {
    private static final String FRAMEWORK_V2_CLASS = "miwear.os.VibrationEffectIdV2";

    XiaomiHaptics() {
        super(19, 18, 20);
    }

    static boolean isAvailable() {
        // OS4 的 framework.jar 新增此类；即使 ro.product.vibrate_v2=false 也存在。
        return hasSystemClass(FRAMEWORK_V2_CLASS);
    }
}
