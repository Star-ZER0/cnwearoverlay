package com.google.wear.services.watchfaces.watchfacepush;

import java.util.Collections;
import java.util.List;

/** 无 Google 服务时没有可用安装槽位。 */
public class ListWatchFaceSlotsResponse {
    ListWatchFaceSlotsResponse() {}

    public int getAvailableSlotCount() { return 0; }

    public List<WatchFaceSlot> getInstalledWatchFaceSlots() { return Collections.emptyList(); }

    @Override
    public boolean equals(Object other) { return other instanceof ListWatchFaceSlotsResponse; }

    @Override
    public int hashCode() { return 0; }
}
