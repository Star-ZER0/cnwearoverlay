package com.google.wear.services.complications;

import android.content.ComponentName;
import com.google.wear.services.watchfaces.WatchFaceId;
import java.util.Objects;

/** 进程内使用的配置值，不向系统注册数据源。 */
public final class ComplicationSlotConfig {
    private final int id;
    private final WatchFaceId watchFaceId;
    private final int watchFaceSlotId;
    private final int dataType;
    private final ComponentName provider;

    private ComplicationSlotConfig(Builder builder) {
        id = builder.id;
        watchFaceId = builder.watchFaceId;
        watchFaceSlotId = builder.watchFaceSlotId;
        dataType = builder.dataType;
        provider = builder.provider;
    }

    public int getId() { return id; }
    public WatchFaceId getWatchFaceId() { return watchFaceId; }
    public int getWatchFaceSlotId() { return watchFaceSlotId; }
    public int getDataType() { return dataType; }
    public ComponentName getProviderComponent() { return provider; }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof ComplicationSlotConfig)) return false;
        ComplicationSlotConfig config = (ComplicationSlotConfig) other;
        return id == config.id && watchFaceSlotId == config.watchFaceSlotId && dataType == config.dataType
                && watchFaceId.equals(config.watchFaceId) && Objects.equals(provider, config.provider);
    }

    @Override
    public int hashCode() { return Objects.hash(id, watchFaceId, watchFaceSlotId, dataType, provider); }

    @Override
    public String toString() { return "ComplicationSlotConfig{" + id + ", " + watchFaceId + "}"; }

    public static final class Builder {
        private final int id;
        private final WatchFaceId watchFaceId;
        private final int watchFaceSlotId;
        private int dataType;
        private ComponentName provider;

        public Builder(int id, WatchFaceId watchFaceId, int watchFaceSlotId) {
            this.id = id;
            this.watchFaceId = Objects.requireNonNull(watchFaceId);
            this.watchFaceSlotId = watchFaceSlotId;
        }

        public Builder(ComplicationSlotConfig config) {
            this(config.id, config.watchFaceId, config.watchFaceSlotId);
            dataType = config.dataType;
            provider = config.provider;
        }

        public Builder setDataType(int dataType) { this.dataType = dataType; return this; }
        public Builder setProviderComponent(ComponentName provider) { this.provider = provider; return this; }
        public ComplicationSlotConfig build() { return new ComplicationSlotConfig(this); }
    }
}
