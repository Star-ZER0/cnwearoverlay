package com.google.wear.modes;

import java.util.concurrent.Executor;
import java.util.function.BiConsumer;

/** 没有 Google 模式服务时报告不支持，不读取或改写厂商设置。 */
public final class ModeManager {
    public static final long FLAG_OVERRIDDEN_BY_BATTERY_SAVER_MODE = 8L;
    public static final long FLAG_OVERRIDDEN_BY_BEDTIME_MODE = 4L;
    public static final long FLAG_OVERRIDDEN_BY_DOWNTIME_MODE = 64L;
    public static final long FLAG_OVERRIDDEN_BY_SCHOOL_MODE = 32L;
    public static final long FLAG_OVERRIDDEN_BY_SCREEN_READER = 2L;
    public static final long FLAG_OVERRIDDEN_BY_THEATER_MODE = 16L;
    public static final long FLAG_OVERRIDDEN_BY_UNKNOWN_REASON = 1L;
    public static final int MODE_SUPPORT_STATUS_NOT_SUPPORTED = 3;
    public static final int MODE_SUPPORT_STATUS_SUPPORTED = 2;
    public static final int MODE_SUPPORT_STATUS_UNKNOWN = 1;

    public ModeManager() {}

    public int getModeSupportStatus(Class<?> mode) { return MODE_SUPPORT_STATUS_NOT_SUPPORTED; }

    public void addModeSupportStatusListener(Executor executor, BiConsumer<Class<?>, Integer> listener) {
        executor.execute(() -> {
            for (Class<?> mode : new Class<?>[] {AmbientMode.class, BatterySaverMode.class,
                    BedtimeMode.class, DoNotDisturbMode.class, DowntimeMode.class, SchoolMode.class,
                    TheaterMode.class, TiltToWake.class, TouchLockMode.class}) {
                listener.accept(mode, MODE_SUPPORT_STATUS_NOT_SUPPORTED);
            }
        });
    }

    public void removeModeSupportStatusListener(BiConsumer<Class<?>, Integer> listener) {}

    public AmbientMode getAmbientMode() { return new AmbientMode(); }

    public BatterySaverMode getBatterySaverMode() { return new BatterySaverMode(); }

    public BedtimeMode getBedtimeMode() { return new BedtimeMode(); }

    public DoNotDisturbMode getDoNotDisturbMode() { return new DoNotDisturbMode(); }

    public DowntimeMode getDowntimeMode() { return new DowntimeMode(); }

    public SchoolMode getSchoolMode() { return new SchoolMode(); }

    public TheaterMode getTheaterMode() { return new TheaterMode(); }

    public TiltToWake getTiltToWake() { return new TiltToWake(); }

    public TouchLockMode getTouchLockMode() { return new TouchLockMode(); }
}
