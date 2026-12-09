package com.google.wear.services.tiles;

import android.os.OutcomeReceiver;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/** 没有 Google Tiles 服务时返回空列表，不声称读取了厂商的卡片。 */
public class TilesManager {
    public static final int WIDGET_CONTAINER_TYPE_FULLSCREEN = 0;
    public static final int WIDGET_CONTAINER_TYPE_LARGE = 1;
    public static final int WIDGET_CONTAINER_TYPE_SMALL = 2;

    public TilesManager() {}

    public void getActiveTiles(Executor executor, OutcomeReceiver<List<TileInstance>, Exception> receiver) {
        executor.execute(() -> receiver.onResult(Collections.emptyList()));
    }
}
