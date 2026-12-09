package com.google.wear.services.tiles;

import android.content.ComponentName;

/** 保留 TileInstance 的返回类型；没有对应的 Google 系统卡片。 */
public class TileProvider {
    private TileProvider() {}

    public ComponentName getComponentName() { return null; }

    public int getContainerType() { return TilesManager.WIDGET_CONTAINER_TYPE_FULLSCREEN; }

    public String getGroup() { return ""; }
}
