package cc.star0.wear.lib.cnwearoverlay.gradle.asm;

import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** 在创建 AmbientModeManagerImpl 前短路；不加载或伪造 Google 环境模式类。 */
final class AmbientModeClassVisitor extends ClassVisitor {
    private static final String OWNER = "androidx/wear/compose/foundation/LocalAmbientModeManagerKt";
    private static final String MANAGER = "androidx/wear/compose/foundation/AmbientModeManager";
    private static final String COMPOSER = "androidx/compose/runtime/Composer";
    private static final String METHOD = "rememberAmbientModeManager";
    private static final String DESCRIPTOR = "(L" + COMPOSER + ";I)L" + MANAGER + ";";
    private static final String ORIGINAL = METHOD + "$cnwear$orig";

    private boolean target;
    private boolean renamed;
    private int access;
    private String signature;
    private String[] exceptions;

    AmbientModeClassVisitor(ClassVisitor next) {
        super(Opcodes.ASM9, next);
    }

    @Override
    public void visit(int version, int access, String name, String signature,
            String superName, String[] interfaces) {
        target = OWNER.equals(name);
        super.visit(version, access, name, signature, superName, interfaces);
    }

    @Override
    public MethodVisitor visitMethod(int access, String name, String descriptor,
            String signature, String[] exceptions) {
        if (target && METHOD.equals(name) && DESCRIPTOR.equals(descriptor)
                && (access & Opcodes.ACC_STATIC) != 0
                && (access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) == 0) {
            renamed = true;
            this.access = access;
            this.signature = signature;
            this.exceptions = exceptions;
            return super.visitMethod(access, ORIGINAL, descriptor, signature, exceptions);
        }
        return super.visitMethod(access, name, descriptor, signature, exceptions);
    }

    @Override
    public void visitEnd() {
        if (renamed) {
            MethodVisitor mv = super.visitMethod(access, METHOD, DESCRIPTOR, signature, exceptions);
            Label original = new Label();
            mv.visitCode();
            // Class 常量在 R8 改名后仍有效；仅将安全的 AndroidX 接口传给 runtime。
            mv.visitLdcInsn(Type.getObjectType(MANAGER));
            mv.visitMethodInsn(Opcodes.INVOKESTATIC,
                    "cc/star0/wear/lib/cnwearoverlay/runtime/AmbientModeCompat", "fallback",
                    "(Ljava/lang/Class;)Ljava/lang/Object;", false);
            mv.visitInsn(Opcodes.DUP);
            mv.visitJumpInsn(Opcodes.IFNULL, original);
            mv.visitTypeInsn(Opcodes.CHECKCAST, MANAGER);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitLabel(original);
            mv.visitFrame(Opcodes.F_NEW, 2, new Object[] {COMPOSER, Opcodes.INTEGER},
                    1, new Object[] {"java/lang/Object"});
            mv.visitInsn(Opcodes.POP);
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitVarInsn(Opcodes.ILOAD, 1);
            mv.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, ORIGINAL, DESCRIPTOR, false);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitMaxs(2, 2);
            mv.visitEnd();
        }
        super.visitEnd();
    }
}
