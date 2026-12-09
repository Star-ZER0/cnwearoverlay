package cc.star0.wear.xposed.cnwearoverlay;

import static org.junit.Assert.*;

import cc.star0.wear.lib.cnwearoverlay.runtime.WearSdkClasses;
import org.junit.Test;

public class WearSdkBridgeTest {
    @Test
    public void appendPreservesExistingDexPrecedence() {
        String[] original = {"system-or-app"};
        String[] fallback = {"fallback"};
        assertArrayEquals(new String[] {"system-or-app", "fallback"},
                (String[]) WearSdkBridge.appendElements(original, fallback));
        assertArrayEquals(new String[] {"system-or-app"}, original);
    }

    @Test
    public void fullFallbackInventoryResolves() throws Exception {
        ClassLoader loader = getClass().getClassLoader();
        WearSdkClasses.verify(loader);
        assertTrue(WearSdkClasses.isComplete(loader));
    }

    @Test
    public void existingHapticClassDoesNotHideMissingSdk() {
        ClassLoader partial = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.equals("com.google.wear.Sdk")) throw new ClassNotFoundException(name);
                return super.loadClass(name, resolve);
            }
        };
        assertFalse(WearSdkClasses.isComplete(partial));
    }

    @Test
    public void brokenSdkLinkageCountsAsIncomplete() {
        ClassLoader broken = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.equals("com.google.wear.Sdk")) throw new NoClassDefFoundError("partial dependency");
                return super.loadClass(name, resolve);
            }
        };
        assertFalse(WearSdkClasses.isComplete(broken));
    }

    @Test
    public void inventoryCannotBeChangedByCaller() {
        String original = WearSdkClasses.names()[0];
        WearSdkClasses.names()[0] = "replaced";
        assertEquals(original, WearSdkClasses.names()[0]);
    }
}
