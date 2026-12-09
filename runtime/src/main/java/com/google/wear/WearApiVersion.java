package com.google.wear;

import java.util.Objects;

/** 缺失 Wear SDK 时仍可加载和比较的版本值；不表示设备具有相应能力。 */
public final class WearApiVersion implements Comparable<WearApiVersion> {
    private final String name;
    private final int platform;
    private final int release;

    WearApiVersion(String name, int platform, int release) {
        this.name = name;
        this.platform = platform;
        this.release = release;
    }

    @Override
    public int compareTo(WearApiVersion other) {
        Objects.requireNonNull(other);
        int result = Integer.compare(platform, other.platform);
        return result != 0 ? result : Integer.compare(release, other.release);
    }

    @Override
    public String toString() {
        return name;
    }
}
