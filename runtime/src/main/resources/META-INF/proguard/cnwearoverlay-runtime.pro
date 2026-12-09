# 运行时以基类名拼接子类名：保留基类名称，但允许裁剪未使用的类及优化实现。
-keep,allowshrinking,allowoptimization class androidx.wear.compose.foundation.rotary.HapticConstants {}

# 只保护反射写入的字段；禁止常量传播，确保小米 / OPPO 的赋值仍影响 getter。
-keepclassmembers class androidx.wear.compose.foundation.rotary.HapticConstants {
    java.lang.Integer scrollFocus;
    java.lang.Integer scrollTick;
    java.lang.Integer scrollLimit;
}

# 仅在反射入口被使用时保留具体子类及无参构造；单例、getter 等按实际引用处理。
-if class cc.star0.wear.lib.cnwearoverlay.runtime.CnWearOverlay {
    public static java.lang.Object rotaryConstants(java.lang.Class);
}
-keep,allowoptimization class androidx.wear.compose.foundation.rotary.HapticConstants$Wear4RotaryHapticConstants {
    <init>();
}

# 系统的真实 Wear SDK 应在 parent-first 加载时覆盖回退实现。
# 保留类与成员名称并禁止优化，避免把 false / 0 内联到调用方、或改名绕开真实系统类。
# 仍允许裁剪不可达类型；未使用的 API 无需留在使用方 APK 中。
-keep,allowshrinking class com.google.wear.** { *; }
