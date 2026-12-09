package com.google.wear.services.complications;

import android.os.OutcomeReceiver;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/** 无 Google 表盘数据服务；读取返回空列表，写入通过失败回调结束。 */
public final class ComplicationsManager {
    public ComplicationsManager() {}

    public void getActiveComplicationConfigsAsync(Executor executor,
            OutcomeReceiver<List<ActiveComplicationConfig>, Throwable> receiver) {
        executor.execute(() -> receiver.onResult(Collections.emptyList()));
    }

    public void updateComplication(int id, ComplicationData data, Executor executor,
            OutcomeReceiver<Void, Throwable> receiver) {
        executor.execute(() -> receiver.onError(new UnsupportedOperationException("Google Wear complications unavailable")));
    }
}
