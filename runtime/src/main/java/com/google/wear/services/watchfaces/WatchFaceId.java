package com.google.wear.services.watchfaces;

import java.util.Objects;

/** 进程内使用的表盘标识，不安装或修改表盘。 */
public final class WatchFaceId {
    private final String packageName;
    private final String className;

    public WatchFaceId(String packageName) { this(packageName, ""); }

    public WatchFaceId(String packageName, String className) {
        this.packageName = Objects.requireNonNull(packageName);
        this.className = Objects.requireNonNull(className);
    }

    public String getPackageName() { return packageName; }

    public String getClassName() { return className; }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof WatchFaceId)) return false;
        WatchFaceId id = (WatchFaceId) other;
        return packageName.equals(id.packageName) && className.equals(id.className);
    }

    @Override
    public int hashCode() { return Objects.hash(packageName, className); }

    @Override
    public String toString() { return packageName + "/" + className; }
}
