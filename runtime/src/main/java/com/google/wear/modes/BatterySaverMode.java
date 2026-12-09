package com.google.wear.modes;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** 不支持的 Google 省电模式；不读取或改写厂商设置。 */
public class BatterySaverMode {
    public static final int BATTERY_SAVER_LEVEL_NORMAL = 1;
    public static final int BATTERY_SAVER_LEVEL_OFF = 0;

    BatterySaverMode() {}

    public void addActiveLevelListener(Executor executor, Consumer<Integer> listener) {
        executor.execute(() -> listener.accept(BATTERY_SAVER_LEVEL_OFF));
    }

    public void removeActiveLevelListener(Consumer<Integer> listener) {}

    public int getActiveLevel() { return BATTERY_SAVER_LEVEL_OFF; }

    public int getConfiguredLevel() { return BATTERY_SAVER_LEVEL_OFF; }

    public boolean isOverridden() { return false; }

    public long getOverriddenReasons() { return 0L; }

    public void setConfiguredLevel(int level) {}
}
