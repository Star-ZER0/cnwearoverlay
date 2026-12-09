package com.google.wear.services.complications;

/** 保留服务列表的签名类型；回退服务不创建虚假的活动配置。 */
public final class ActiveComplicationConfig {
    private ActiveComplicationConfig() {}

    public ComplicationSlotConfig getConfig() { return null; }

    public int getTargetWatchFaceSafety() { return TargetWatchFaceSafety.UNKNOWN; }
}
