package com.google.wear.input;

import android.view.View;
import android.view.Window;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/** 缺少 Google 手势服务时所有动作均不可用，不保留监听器或合成手势。 */
public final class GestureInputManager {
    public static final String ACTION_GESTURE_INPUT_SETTINGS = "com.google.wear.input.action.GESTURE_INPUT_SETTINGS";
    public static final int FLAG_HINT_STYLE_OVERLAY = 1;
    public static final int GESTURE_SUBSCRIBER_TYPE_LOCAL = 1;
    public static final int GESTURE_SUBSCRIBER_TYPE_REMOTE = 2;

    public GestureInputManager() {}

    public void addEnabledActionsChangeListener(Executor executor, Consumer<Set<Integer>> listener) {
        executor.execute(() -> listener.accept(java.util.Collections.emptySet()));
    }

    public void removeEnabledActionsChangeListener(Consumer<Set<Integer>> listener) {}

    public void addGestureEventListener(ForegroundGestureSubscriptionParams params,
            Executor executor, Consumer<GestureEvent> listener) {}

    public void addGestureEventListener(int[] actions, View view,
            Executor executor, Consumer<GestureEvent> listener) {}

    public void addGestureEventListener(int[] actions, Window window,
            Executor executor, Consumer<GestureEvent> listener) {}

    public void removeGestureEventListener(Consumer<GestureEvent> listener) {}

    public int getGestureForAction(int action) { return GestureEvent.GESTURE_UNKNOWN; }

    public int getGestureForAction(int action, int subscriberType) { return GestureEvent.GESTURE_UNKNOWN; }

    public int[] getSupportedActions() { return new int[0]; }

    public int[] getSupportedActions(int subscriberType) { return new int[0]; }

    public boolean isActionEnabled(int action) { return false; }

    public boolean isActionEnabled(int action, int subscriberType) { return false; }

    public boolean isActionSupported(int action) { return false; }

    public boolean isActionSupported(int action, int subscriberType) { return false; }

    public void notifyGestureConsumed(String packageName, int action) {}

    public void notifyHintShown(String packageName, int action) {}

    public boolean shouldShowHint(String packageName, int action) { return false; }

    public boolean shouldShowHint(String packageName, int action, int flags) { return false; }
}
