package cc.star0.wear.xposed.cnwearoverlay;

import static org.junit.Assert.*;

import cc.star0.wear.lib.cnwearoverlay.runtime.WearSdkClasses;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipFile;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** 直接对照已安装的官方 SDK，避免遗漏被验证器、签名或接口继承间接引用的类型。 */
public class WearSdkApiTest {
    @Test
    public void fallbackPreservesOfficialTypesMembersAndConstants() throws Exception {
        Set<String> officialNames = new HashSet<>();
        try (ZipFile sdk = new ZipFile(System.getProperty("cnwearoverlay.wearSdkReference"))) {
            for (java.util.zip.ZipEntry entry : java.util.Collections.list(sdk.entries())) {
                if (!entry.getName().endsWith(".class")) continue;
                Abi expected;
                try (InputStream source = sdk.getInputStream(entry)) { expected = read(source); }
                officialNames.add(expected.name.replace('/', '.'));
                Abi actual = fallback(expected.name);
                assertNotNull("Missing " + expected.name, actual);
                assertEquals(expected.name + " class/interface", expected.access & Opcodes.ACC_INTERFACE,
                        actual.access & Opcodes.ACC_INTERFACE);
                assertEquals(expected.name + " superclass", expected.parent, actual.parent);
                assertTrue(expected.name + " interfaces", actual.interfaces.containsAll(expected.interfaces));
                compareMembers(expected, actual, expected.fields, false);
                compareMembers(expected, actual, expected.methods, true);
            }
        }
        assertEquals("Bridge inventory must match the official public types", officialNames,
                new HashSet<>(Arrays.asList(WearSdkClasses.names())));
    }

    private static void compareMembers(Abi expected, Abi actual, Map<String, Member> members,
            boolean methods) throws Exception {
        for (Map.Entry<String, Member> entry : members.entrySet()) {
            Member member = entry.getValue();
            if ((member.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
            String label = expected.name + "." + entry.getKey();
            Member found = find(actual, entry.getKey(), methods);
            assertNotNull("Missing " + label, found);
            int mask = Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_STATIC;
            assertEquals(label + " access/static", member.access & mask, found.access & mask);
            if (!methods && member.constant != null) assertEquals(label + " constant", member.constant, found.constant);
        }
    }

    private static Member find(Abi actual, String key, boolean methods) throws Exception {
        Member found = (methods ? actual.methods : actual.fields).get(key);
        if (found != null || key.startsWith("<init>")) return found;
        if (actual.parent != null) {
            Abi parent = fallback(actual.parent);
            if (parent != null) {
                found = find(parent, key, methods);
                if (found != null) return found;
            }
        }
        for (String name : actual.interfaces) {
            Abi iface = fallback(name);
            if (iface != null && (found = find(iface, key, methods)) != null) return found;
        }
        return null;
    }

    private static Abi fallback(String name) throws Exception {
        try (InputStream source = WearSdkApiTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            return source == null ? null : read(source);
        }
    }

    private static Abi read(InputStream source) throws Exception {
        Abi result = new Abi();
        new ClassReader(source).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String name, String signature, String parent, String[] interfaces) {
                result.name = name;
                result.access = access;
                result.parent = parent;
                result.interfaces.addAll(Arrays.asList(interfaces));
            }

            @Override
            public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
                result.fields.put(name + descriptor, new Member(access, value));
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                result.methods.put(name + descriptor, new Member(access, null));
                return null;
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return result;
    }

    private static final class Abi {
        String name;
        String parent;
        int access;
        final Set<String> interfaces = new HashSet<>();
        final Map<String, Member> fields = new HashMap<>();
        final Map<String, Member> methods = new HashMap<>();
    }

    private static final class Member {
        final int access;
        final Object constant;

        Member(int access, Object constant) { this.access = access; this.constant = constant; }
    }
}
