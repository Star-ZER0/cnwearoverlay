package com.google.wear.services.ambient;

import android.content.Context;

/** 没有 Google 环境模式服务时保持交互态，不合成熄屏或环境模式回调。 */
public class AmbientManager {
    public AmbientManager() {}

    public Controller createController(Context context, AmbientOptions options) {
        return new Controller();
    }

    public static final class Controller {
        private Controller() {}

        public void destroy() {}

        public int getAmbientSupportLevel() {
            return AmbientOptions.AMBIENT_SUPPORT_NONE;
        }

        public boolean isAmbientSupportEnabled() { return false; }

        public boolean isAutoResumeEnabled() { return false; }

        public boolean isComponentInAmbient() { return false; }

        public boolean isSystemInAmbient() { return false; }

        public void setAmbientSupportLevel(int level) {}
    }

    public interface ConfigurationDetails {
        boolean isBurnInProtectionEnabled();

        boolean isLowBitDepthEnabled();
    }

    public interface TransitionDetails {
        int TRANSIT_TO_AMBIENT = 1;
        int TRANSIT_TO_INTERACTIVE = 2;

        long getMaxTransitionDurationMillis();

        int getTransitionDirection();
    }

    public interface AmbientComponentListener {
        default void onEnterAmbient(ConfigurationDetails details, boolean autoResume) {}

        default void onExitAmbient() {}

        default void onUpdateAmbient() {}
    }

    public interface AmbientTransitionListener {
        void onCancelAmbientTransition(boolean inAmbient);

        void onStartAmbientTransition(TransitionDetails details, AmbientTransitionFinishedNotifier notifier);
    }

    public interface AmbientTransitionFinishedNotifier {
        void notifyFinished();
    }
}
