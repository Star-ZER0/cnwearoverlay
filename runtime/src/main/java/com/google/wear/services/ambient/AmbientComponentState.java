package com.google.wear.services.ambient;

/** 无 Google 环境模式服务时可安全接收生命周期通知的注册对象。 */
public class AmbientComponentState {
    private AmbientComponentState() {}

    public static ActivityStateRegistry makeActivityStateRegistry() {
        return new ActivityStateRegistry();
    }

    public static WatchFaceStateRegistry makeWatchFaceStateRegistry() {
        return new WatchFaceStateRegistry();
    }

    public static final class ActivityStateRegistry {
        private ActivityStateRegistry() {}

        public void onPause() {}

        public void onResume() {}
    }

    public static final class WatchFaceStateRegistry {
        private WatchFaceStateRegistry() {}

        public void onVisibilityChanged(boolean visible) {}
    }
}
