package com.google.wear.input;

import android.view.View;
import android.view.Window;
import java.util.Objects;

/** 仅保存订阅参数，不注册系统监听器。 */
public final class ForegroundGestureSubscriptionParams {
    private final int[] actions;
    private final View view;
    private final Window window;
    private final boolean ambientSupported;

    private ForegroundGestureSubscriptionParams(Builder builder) {
        actions = builder.actions.clone();
        view = builder.view;
        window = builder.window;
        ambientSupported = builder.ambientSupported;
    }

    public int[] getActions() { return actions.clone(); }

    public View getView() { return view; }

    public Window getWindow() { return window; }

    public boolean isAmbientSupported() { return ambientSupported; }

    public static final class Builder {
        private final int[] actions;
        private final View view;
        private final Window window;
        private boolean ambientSupported;

        public Builder(int[] actions, View view) {
            this.actions = Objects.requireNonNull(actions).clone();
            this.view = Objects.requireNonNull(view);
            window = null;
        }

        public Builder(int[] actions, Window window) {
            this.actions = Objects.requireNonNull(actions).clone();
            view = null;
            this.window = Objects.requireNonNull(window);
        }

        public Builder setAmbientSupported(boolean supported) {
            ambientSupported = supported;
            return this;
        }

        public ForegroundGestureSubscriptionParams build() {
            return new ForegroundGestureSubscriptionParams(this);
        }
    }
}
