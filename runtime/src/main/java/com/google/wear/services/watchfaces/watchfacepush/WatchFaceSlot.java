package com.google.wear.services.watchfaces.watchfacepush;

import java.util.Collections;
import java.util.List;

/** 保留服务响应的签名类型；回退服务不会创建虚假的槽位。 */
public final class WatchFaceSlot {
    private WatchFaceSlot() {}

    public List<String> getMetaDataValues(String key) { return Collections.emptyList(); }

    public String getPackageName() { return ""; }

    public String getSlotId() { return ""; }

    public long getVersionCode() { return 0L; }
}
