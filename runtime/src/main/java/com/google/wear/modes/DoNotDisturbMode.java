package com.google.wear.modes;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** 不支持的 Google 模式；不代表厂商系统的真实状态。 */
public class DoNotDisturbMode {
    DoNotDisturbMode() {}

    public void addIsActiveListener(Executor executor, Consumer<Boolean> listener) {
        executor.execute(() -> listener.accept(false));
    }

    public void removeIsActiveListener(Consumer<Boolean> listener) {}

    public boolean isActive() { return false; }

    public boolean isConfigured() { return false; }

    public boolean isOverridden() { return false; }

    public long getOverriddenReasons() { return 0L; }

    public void setConfigured(boolean configured) {}
}
