package com.google.wear.services.remoteinteractions;

import android.net.Uri;
import android.os.OutcomeReceiver;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** 缺少手机交互服务时报告不可用，异步请求以失败回调结束，避免调用方一直等待。 */
public final class RemoteInteractionsManager {
    public static final int STATUS_AVAILABLE = 3;
    public static final int STATUS_TEMPORARILY_UNAVAILABLE = 2;
    public static final int STATUS_UNAVAILABLE = 1;
    public static final int STATUS_UNKNOWN = 0;

    public RemoteInteractionsManager() {}

    public void registerContinueActivityOnPhoneWithUnlockStatusListener(Executor executor, Consumer<Integer> listener) {
        executor.execute(() -> listener.accept(STATUS_UNAVAILABLE));
    }

    public void registerRemoteActivityHelperStatusListener(Executor executor, Consumer<Integer> listener) {
        executor.execute(() -> listener.accept(STATUS_UNAVAILABLE));
    }

    public void registerRemoteAuthClientStatusListener(Executor executor, Consumer<Integer> listener) {
        executor.execute(() -> listener.accept(STATUS_UNAVAILABLE));
    }

    public void unregisterContinueActivityOnPhoneWithUnlockStatusListener(Consumer<Integer> listener) {}

    public void unregisterRemoteActivityHelperStatusListener(Consumer<Integer> listener) {}

    public void unregisterRemoteAuthClientStatusListener(Consumer<Integer> listener) {}

    public void startRemoteActivity(Uri uri, List<String> categories,
            Executor executor, OutcomeReceiver<Void, Throwable> receiver) {
        executor.execute(() -> receiver.onError(new UnsupportedOperationException("Google Wear remote interactions unavailable")));
    }

    public void continueActivityOnPhoneWithUnlock(String packageName, String activityName,
            Uri uri, List<String> categories, String title,
            Executor executor, OutcomeReceiver<Void, Throwable> receiver) {
        executor.execute(() -> receiver.onError(new UnsupportedOperationException("Google Wear remote interactions unavailable")));
    }
}
