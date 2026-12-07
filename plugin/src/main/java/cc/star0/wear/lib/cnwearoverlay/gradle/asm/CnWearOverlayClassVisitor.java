package cc.star0.wear.lib.cnwearoverlay.gradle.asm;

import java.util.function.Predicate;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * 核心字节码访问器，对每个被 instrument 的类做四类改写：
 *
 * A. HapticsKt 补丁（仅当类为 androidx.wear.compose.foundation.rotary.HapticsKt）：
 * 采用「重命名原方法 + 新增同名包装方法」的方式，避免对原方法做帧表手术：
 *
 * // 层 1：常量选择（分支仅一个跳转目标，手工补一帧 F_NEW）
 * public static HapticConstants getCustomRotaryConstants(View view) {
 *     Object c = CnWearOverlay.rotaryConstants(HapticConstants.class); // 小米/OPPO 时返回平台常量，否则 null
 *     if (c != null) return (HapticConstants) c;
 *     return HapticsKt.getCustomRotaryConstants$cnwear$orig(view);      // 原始逻辑
 * }
 * // 层 2：WearSDK 判定（无分支，无需 StackMapTable）
 * private static boolean hasWearSDK(Context context) {
 *     return CnWearOverlay.forceWearSdk() | HapticsKt.hasWearSDK$cnwear$orig(context);
 * }
 *
 * 调用方（rememberRotaryHapticFeedbackProvider）按名称绑定到新的包装方法，行为不变。
 *
 * B. 层 3 调用点重写（remap 开启时的所有类，含 owner 为 View 子类的调用）：
 * invokevirtual android/view/View.performHapticFeedback(I)Z
 *     -> invokestatic cc/star0/wear/lib/cnwearoverlay/runtime/CnWearOverlay.performHapticFeedback(Landroid/view/View;I)Z
 * invokevirtual android/view/View.performHapticFeedback(II)Z
 *     -> invokestatic cc/star0/wear/lib/cnwearoverlay/runtime/CnWearOverlay.performHapticFeedback(Landroid/view/View;II)Z
 *
 * 栈形状完全一致（receiver+args -> Z），不引入分支，不影响帧表与 maxStack/maxLocals。
 *
 * C. 包装 AndroidComposeView.dispatchGenericMotionEvent：把 OPPO 的单指
 * SOURCE_MOUSE 滚动副本转为标准 rotary 输入；未消费则重试原输入，finally 回收副本。
 *
 * D. Settings.Global.getInt(ContentResolver, String, int) 静态调用代理至 DynamicColorSettings，
 * 仅在动态配色键读取被拒绝时返回 0；参数、返回值与栈形状均不变。
 */
final class CnWearOverlayClassVisitor extends ClassVisitor {

    private static final String HAPTICS_KT = "androidx/wear/compose/foundation/rotary/HapticsKt";
    private static final String ROTARY_PACKAGE = "androidx/wear/compose/foundation/rotary/";
    private static final String COMPOSE_VIEW = "androidx/compose/ui/platform/AndroidComposeView";
    private static final String MOTION_EVENT = "android/view/MotionEvent";
    private static final String DESC_DISPATCH = "(Landroid/view/MotionEvent;)Z";
    private static final String HAPTIC_CONSTANTS =
            "androidx/wear/compose/foundation/rotary/HapticConstants";
    private static final String HELPER = "cc/star0/wear/lib/cnwearoverlay/runtime/CnWearOverlay";
    private static final String ORIG_SUFFIX = "$cnwear$orig";

    private static final String DESC_GET_CUSTOM_ROTARY_CONSTANTS =
            "(Landroid/view/View;)Landroidx/wear/compose/foundation/rotary/HapticConstants;";
    private static final String DESC_HAS_WEAR_SDK = "(Landroid/content/Context;)Z";

    private final boolean patchHaptics;
    private final boolean patchHasWearSdk;
    private final boolean remap;
    private final boolean patchDynamicColor;
    private final Predicate<String> isViewSubclass;

    private boolean isHapticsKt = false;
    private boolean isRotaryClass = false;
    private boolean isComposeView = false;
    private boolean renamedDispatch = false;
    private int dispatchAccess;

    private boolean renamedGcrc = false;
    private int gcrcAccess;
    private String gcrcName;
    private String gcrcDesc;

    private boolean renamedHws = false;
    private int hwsAccess;

    CnWearOverlayClassVisitor(
            ClassVisitor next, boolean patchHaptics, boolean patchHasWearSdk, boolean remap,
            boolean patchDynamicColor,
            Predicate<String> isViewSubclass) {
        super(Opcodes.ASM9, next);
        this.patchHaptics = patchHaptics;
        this.patchHasWearSdk = patchHasWearSdk;
        this.remap = remap;
        this.patchDynamicColor = patchDynamicColor;
        this.isViewSubclass = isViewSubclass;
    }

    @Override
    public void visit(
            int version,
            int access,
            String name,
            String signature,
            String superName,
            String[] interfaces) {
        isHapticsKt = HAPTICS_KT.equals(name);
        isRotaryClass = name.startsWith(ROTARY_PACKAGE);
        isComposeView = COMPOSE_VIEW.equals(name);
        super.visit(version, access, name, signature, superName, interfaces);
    }

    @Override
    public MethodVisitor visitMethod(
            int access, String name, String descriptor, String signature, String[] exceptions) {
        if (isComposeView && patchHaptics
                && "dispatchGenericMotionEvent".equals(name) && DESC_DISPATCH.equals(descriptor)
                && (access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0) {
            renamedDispatch = true;
            dispatchAccess = access;
            return wrap(super.visitMethod(access, name + ORIG_SUFFIX, descriptor, signature, exceptions));
        }
        // Wear Compose 1.7.2 / 1.8.0-alpha05 的两个入口均为带方法体的静态方法。
        boolean isStaticMethod = (access & Opcodes.ACC_STATIC) != 0
                && (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0;
        // 层 1：仅匹配当前 getCustomRotaryConstants 签名。
        if (isHapticsKt
                && patchHaptics
                && isStaticMethod
                && "getCustomRotaryConstants".equals(name)
                && DESC_GET_CUSTOM_ROTARY_CONSTANTS.equals(descriptor)) {
            renamedGcrc = true;
            gcrcAccess = access;
            gcrcName = name;
            gcrcDesc = descriptor;
            return wrap(
                    super.visitMethod(access, name + ORIG_SUFFIX, descriptor, signature, exceptions));
        }
        // 层 2：重命名 hasWearSDK
        if (isHapticsKt
                && patchHasWearSdk
                && isStaticMethod
                && "hasWearSDK".equals(name)
                && DESC_HAS_WEAR_SDK.equals(descriptor)) {
            renamedHws = true;
            hwsAccess = access;
            return wrap(
                    super.visitMethod(access, name + ORIG_SUFFIX, descriptor, signature, exceptions));
        }
        return wrap(super.visitMethod(access, name, descriptor, signature, exceptions));
    }

    @Override
    public void visitEnd() {
        if (renamedGcrc) {
            emitGetCustomRotaryConstantsWrapper(gcrcAccess, gcrcName, gcrcDesc);
        }
        if (renamedHws) {
            emitHasWearSdkWrapper(hwsAccess);
        }
        if (renamedDispatch) {
            emitDispatchWrapper();
        }
        super.visitEnd();
    }

    /** 只分发一次已消费的 rotary；没有 rotary 消费者时回落原滚轮路径，并确保副本被回收。 */
    private void emitDispatchWrapper() {
        MethodVisitor mv = super.visitMethod(
                dispatchAccess, "dispatchGenericMotionEvent", DESC_DISPATCH, null, null);
        Label start = new Label();
        Label end = new Label();
        Label failed = new Label();
        mv.visitCode();
        mv.visitTryCatchBlock(start, end, failed, null);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, HELPER, "rotaryEvent",
                "(Landroid/view/MotionEvent;)Landroid/view/MotionEvent;", false);
        mv.visitVarInsn(Opcodes.ASTORE, 2);
        mv.visitLabel(start);
        emitDispatchCall(mv, 2);
        mv.visitVarInsn(Opcodes.ISTORE, 3);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitVarInsn(Opcodes.ILOAD, 3);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, HELPER, "logRotaryDispatch",
                "(Landroid/view/MotionEvent;Landroid/view/MotionEvent;Z)V", false);
        mv.visitVarInsn(Opcodes.ILOAD, 3);
        mv.visitJumpInsn(Opcodes.IFNE, end);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitJumpInsn(Opcodes.IF_ACMPEQ, end);
        emitDispatchCall(mv, 1);
        mv.visitVarInsn(Opcodes.ISTORE, 3);
        mv.visitLabel(end);
        mv.visitFrame(Opcodes.F_NEW, 4,
                new Object[] {COMPOSE_VIEW, MOTION_EVENT, MOTION_EVENT, Opcodes.INTEGER}, 0, new Object[0]);
        emitRecycle(mv);
        mv.visitVarInsn(Opcodes.ILOAD, 3);
        mv.visitInsn(Opcodes.IRETURN);
        mv.visitLabel(failed);
        mv.visitFrame(Opcodes.F_NEW, 3,
                new Object[] {COMPOSE_VIEW, MOTION_EVENT, MOTION_EVENT}, 1,
                new Object[] {"java/lang/Throwable"});
        mv.visitVarInsn(Opcodes.ASTORE, 3);
        emitRecycle(mv);
        mv.visitVarInsn(Opcodes.ALOAD, 3);
        mv.visitInsn(Opcodes.ATHROW);
        mv.visitMaxs(3, 4);
        mv.visitEnd();
    }

    private static void emitDispatchCall(MethodVisitor mv, int eventSlot) {
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, eventSlot);
        mv.visitMethodInsn(Opcodes.INVOKESPECIAL, COMPOSE_VIEW,
                "dispatchGenericMotionEvent" + ORIG_SUFFIX, DESC_DISPATCH, false);
    }

    private static void emitRecycle(MethodVisitor mv) {
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, HELPER, "recycleRotaryEvent",
                "(Landroid/view/MotionEvent;Landroid/view/MotionEvent;)V", false);
    }

    /** 设置读取代理独立启用；Compose 的旧 OPPO / 华为触觉代理不依赖小米重映射开关。 */
    private MethodVisitor wrap(MethodVisitor mv) {
        if (patchDynamicColor) {
            mv = new DynamicColorSettingsRewriter(api, mv);
        }
        if (remap) {
            return new PerformHapticFeedbackRewriter(api, mv, isViewSubclass, "performHapticFeedback");
        }
        if (patchHaptics && isRotaryClass) {
            return new PerformHapticFeedbackRewriter(api, mv, isViewSubclass, "performRotaryHapticFeedback");
        }
        return mv;
    }

    /**
     * 生成分支包装方法；唯一分支目标处补一帧 F_NEW。
     * locals = [view]，stack = [helper 返回的 Object]。
     */
    private void emitGetCustomRotaryConstantsWrapper(int access, String name, String descriptor) {
        MethodVisitor mv = super.visitMethod(access, name, descriptor, null, null);
        Label lNull = new Label();
        mv.visitCode();
        // 传 HapticConstants.class（LDC 类型常量，R8 混淆下仍保持引用有效）
        mv.visitLdcInsn(Type.getObjectType(HAPTIC_CONSTANTS));
        mv.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                HELPER,
                "rotaryConstants",
                "(Ljava/lang/Class;)Ljava/lang/Object;",
                false);
        mv.visitInsn(Opcodes.DUP);
        mv.visitJumpInsn(Opcodes.IFNULL, lNull);
        mv.visitTypeInsn(Opcodes.CHECKCAST, HAPTIC_CONSTANTS);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitLabel(lNull);
        mv.visitFrame(
                Opcodes.F_NEW,
                1,
                new Object[] {"android/view/View"},
                1,
                new Object[] {"java/lang/Object"});
        mv.visitInsn(Opcodes.POP);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, HAPTICS_KT, name + ORIG_SUFFIX, descriptor, false);
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(2, 1);
        mv.visitEnd();
    }

    /** 生成无分支包装方法：forceWearSdk() | hasWearSDK$cnwear$orig(context)。 */
    private void emitHasWearSdkWrapper(int access) {
        MethodVisitor mv =
                super.visitMethod(access, "hasWearSDK", DESC_HAS_WEAR_SDK, null, null);
        mv.visitCode();
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, HELPER, "forceWearSdk", "()Z", false);
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                HAPTICS_KT,
                "hasWearSDK" + ORIG_SUFFIX,
                DESC_HAS_WEAR_SDK,
                false);
        mv.visitInsn(Opcodes.IOR);
        mv.visitInsn(Opcodes.IRETURN);
        mv.visitMaxs(2, 1);
        mv.visitEnd();
    }

    /** 精确匹配已核实的 Settings 读取签名；不依赖 Wear Compose 类名或方法名。 */
    private static final class DynamicColorSettingsRewriter extends MethodVisitor {
        private static final String GLOBAL_GET_INT =
                "(Landroid/content/ContentResolver;Ljava/lang/String;I)I";

        DynamicColorSettingsRewriter(int api, MethodVisitor mv) {
            super(api, mv);
        }

        @Override
        public void visitMethodInsn(
                int opcode, String owner, String name, String descriptor, boolean isInterface) {
            if (opcode == Opcodes.INVOKESTATIC
                    && !isInterface
                    && "android/provider/Settings$Global".equals(owner)
                    && "getInt".equals(name)
                    && GLOBAL_GET_INT.equals(descriptor)) {
                super.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "cc/star0/wear/lib/cnwearoverlay/runtime/DynamicColorSettings",
                        "getGlobalInt", descriptor, false);
                return;
            }
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }
    }

    /** 把 View 及其子类的虚调用替换为运行时代理（栈形状不变）。 */
    private static final class PerformHapticFeedbackRewriter extends MethodVisitor {
        private final Predicate<String> isViewSubclass;
        private final String helperMethod;

        PerformHapticFeedbackRewriter(
                int api, MethodVisitor mv, Predicate<String> isViewSubclass, String helperMethod) {
            super(api, mv);
            this.isViewSubclass = isViewSubclass;
            this.helperMethod = helperMethod;
        }

        @Override
        public void visitMethodInsn(
                int opcode, String owner, String name, String descriptor, boolean isInterface) {
            // super 调用使用 INVOKESPECIAL，必须保留；代理的虚分派会重新进入子类并递归。
            if (opcode == Opcodes.INVOKEVIRTUAL
                    && "performHapticFeedback".equals(name)
                    && ("(I)Z".equals(descriptor) || "(II)Z".equals(descriptor))
                    && ("android/view/View".equals(owner) || isViewSubclass.test(owner))) {
                super.visitMethodInsn(
                        Opcodes.INVOKESTATIC,
                        HELPER,
                        helperMethod,
                        "(Landroid/view/View;" + descriptor.substring(1),
                        false);
                return;
            }
            super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
        }
    }
}
